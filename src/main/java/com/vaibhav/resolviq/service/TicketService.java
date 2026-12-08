package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.request.CreateTicketRequestDTO;
import com.vaibhav.resolviq.dto.request.UpdateTicketRequestDTO;
import com.vaibhav.resolviq.dto.response.TicketResponseDTO;
import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.exception.InvalidStateTransitionException;
import com.vaibhav.resolviq.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final AssignmentService assignmentService;
    private final AuditService auditService;

    /**
     * SLA deadlines by priority (per assignment spec).
     * Map key = priority, value = hours until resolution deadline.
     */
    private static final Map<String, Integer> SLA_HOURS = Map.of(
            "CRITICAL", 2,
            "HIGH",     8,
            "MEDIUM",   24,
            "LOW",      48
    );

    /**
     * Valid state transitions.
     * Reopen rule: RESOLVED → IN_PROGRESS (by the EMPLOYEE who created the ticket).
     * This is enforced in validateStatusChangePermission().
     */
    private static final Map<String, List<String>> TRANSITIONS = Map.of(
            "OPEN",        List.of("ASSIGNED"),
            "ASSIGNED",    List.of("IN_PROGRESS"),
            "IN_PROGRESS", List.of("RESOLVED"),
            "RESOLVED",    List.of("CLOSED", "IN_PROGRESS"),   // IN_PROGRESS = reopen
            "CLOSED",      List.of()
    );

    // ── CREATE ────────────────────────────────────────────────────────────────

    public TicketResponseDTO createTicket(CreateTicketRequestDTO request, User currentUser) {

        validatePriority(request.getPriority());
        validateCategory(request.getCategory());

        int slaHours = SLA_HOURS.getOrDefault(request.getPriority(), 24);
        LocalDateTime slaDeadline = LocalDateTime.now().plusHours(slaHours);

        String ticketNumber = generateTicketNumber();

        Ticket ticket = Ticket.builder()
                .ticketNumber(ticketNumber)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .priority(request.getPriority())
                .status("OPEN")
                .createdBy(currentUser)
                .slaDeadline(slaDeadline)
                .slaBreached(false)
                .build();

        ticketRepository.save(ticket);

        auditService.log(ticket, currentUser, "status", null, "OPEN", "Ticket created");

        // auto-assign immediately after creation
        assignmentService.autoAssign(ticket);

        return mapToResponse(ticket);
    }

    // ── READ ──────────────────────────────────────────────────────────────────

    public TicketResponseDTO getTicketById(Long ticketId, User currentUser) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        verifyReadAccess(ticket, currentUser);
        return mapToResponse(ticket);
    }

    /**
     * List tickets with pagination and optional filters.
     * EMPLOYEE sees only their own tickets.
     * AGENT sees only tickets assigned to them.
     * MANAGER sees all tickets.
     */
    public Page<TicketResponseDTO> listTickets(User currentUser,
                                               String status,
                                               String priority,
                                               Long assigneeId,
                                               String search,
                                               Pageable pageable) {
        Page<Ticket> page;

        if ("EMPLOYEE".equals(currentUser.getRole())) {
            // employees only see tickets they created
            page = ticketRepository.findByCreatedBy(currentUser, pageable);
        } else if ("AGENT".equals(currentUser.getRole())) {
            // agents only see tickets assigned to them
            page = ticketRepository.findByAssignedAgent(currentUser, pageable);
        } else {
            // MANAGER sees all — with full filter support
            page = ticketRepository.findWithFilters(status, priority, assigneeId, search, pageable);
        }

        return page.map(this::mapToResponse);
    }

    // ── STATUS UPDATE ─────────────────────────────────────────────────────────

    public TicketResponseDTO updateStatus(Long ticketId, UpdateTicketRequestDTO request,
                                          User currentUser) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        String oldStatus = ticket.getStatus();
        String newStatus = request.getStatus();

        List<String> allowed = TRANSITIONS.getOrDefault(oldStatus, List.of());
        if (!allowed.contains(newStatus))
            throw new InvalidStateTransitionException(
                    "Cannot move from " + oldStatus + " to " + newStatus);

        validateStatusChangePermission(ticket, oldStatus, newStatus, currentUser);

        ticket.setStatus(newStatus);

        if ("RESOLVED".equals(newStatus)) {
            ticket.setResolvedAt(LocalDateTime.now());
            if (ticket.getAssignedAgent() != null)
                assignmentService.releaseFromAgent(ticket.getAssignedAgent());
        }

        if ("CLOSED".equals(newStatus))
            ticket.setClosedAt(LocalDateTime.now());

        ticketRepository.save(ticket);
        auditService.log(ticket, currentUser, "status", oldStatus, newStatus, request.getReason());

        return mapToResponse(ticket);
    }

    // ── SLA BREACH (called by scheduler) ─────────────────────────────────────

    public void flagSLABreaches() {
        List<String> excludeStatuses = List.of("RESOLVED", "CLOSED");
        List<Ticket> breached = ticketRepository
                .findBySlaBreachedFalseAndSlaDeadlineBeforeAndStatusNotIn(
                        LocalDateTime.now(), excludeStatuses);

        for (Ticket ticket : breached) {
            ticket.setSlaBreached(true);
            ticketRepository.save(ticket);
            auditService.log(ticket, null, "slaBreached", "false", "true", "SLA deadline exceeded");
        }
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    private String generateTicketNumber() {
        long count = ticketRepository.count();
        return String.format("TKT-%d-%05d", Year.now().getValue(), count + 1);
    }

    private void verifyReadAccess(Ticket ticket, User user) {
        String role = user.getRole();
        if ("MANAGER".equals(role)) return;
        if ("AGENT".equals(role) && ticket.getAssignedAgent() != null
                && ticket.getAssignedAgent().getId().equals(user.getId())) return;
        if ("EMPLOYEE".equals(role) && ticket.getCreatedBy().getId().equals(user.getId())) return;
        throw new RuntimeException("Access denied to this ticket");
    }

    private void validateStatusChangePermission(Ticket ticket, String from,
                                                 String to, User user) {
        String role = user.getRole();
        boolean isAssignedAgent = ticket.getAssignedAgent() != null
                && ticket.getAssignedAgent().getId().equals(user.getId());
        boolean isCreator = ticket.getCreatedBy().getId().equals(user.getId());

        if ("MANAGER".equals(role)) return;  // MANAGER can do any valid transition

        // ASSIGNED → IN_PROGRESS : only the assigned AGENT
        if ("IN_PROGRESS".equals(to) && "ASSIGNED".equals(from)) {
            if (!isAssignedAgent)
                throw new RuntimeException("Only the assigned agent can start progress");
        }

        // IN_PROGRESS → RESOLVED : only the assigned AGENT
        if ("RESOLVED".equals(to)) {
            if (!isAssignedAgent)
                throw new RuntimeException("Only the assigned agent can resolve a ticket");
        }

        // RESOLVED → CLOSED : only the EMPLOYEE who created the ticket
        if ("CLOSED".equals(to)) {
            if (!isCreator)
                throw new RuntimeException("Only the ticket creator can close a ticket");
        }

        // RESOLVED → IN_PROGRESS (reopen) : only the EMPLOYEE who created the ticket
        if ("IN_PROGRESS".equals(to) && "RESOLVED".equals(from)) {
            if (!isCreator)
                throw new RuntimeException("Only the ticket creator can reopen a resolved ticket");
        }
    }

    private void validatePriority(String priority) {
        if (!List.of("CRITICAL", "HIGH", "MEDIUM", "LOW").contains(priority))
            throw new RuntimeException("Invalid priority. Must be CRITICAL, HIGH, MEDIUM, or LOW");
    }

    private void validateCategory(String category) {
        if (!List.of("IT_SUPPORT", "SOFTWARE", "HARDWARE", "NETWORK", "ACCESS", "OTHER").contains(category))
            throw new RuntimeException("Invalid category");
    }

    public TicketResponseDTO mapToResponse(Ticket t) {
        return TicketResponseDTO.builder()
                .id(t.getId())
                .ticketNumber(t.getTicketNumber())
                .title(t.getTitle())
                .description(t.getDescription())
                .category(t.getCategory())
                .priority(t.getPriority())
                .status(t.getStatus())
                .createdByName(t.getCreatedBy().getName())
                .assignedAgentName(t.getAssignedAgent() != null ? t.getAssignedAgent().getName() : null)
                .slaDeadline(t.getSlaDeadline())
                .slaBreached(t.isSlaBreached())
                .resolvedAt(t.getResolvedAt())
                .closedAt(t.getClosedAt())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
