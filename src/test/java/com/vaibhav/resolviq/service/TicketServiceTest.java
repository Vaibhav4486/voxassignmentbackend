package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.request.CreateTicketRequestDTO;
import com.vaibhav.resolviq.dto.request.UpdateTicketRequestDTO;
import com.vaibhav.resolviq.dto.response.TicketResponseDTO;
import com.vaibhav.resolviq.entity.AgentWorkload;
import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.exception.InvalidStateTransitionException;
import com.vaibhav.resolviq.repository.AgentWorkloadRepository;
import com.vaibhav.resolviq.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private AssignmentService assignmentService;
    @Mock private AuditService auditService;

    @InjectMocks private TicketService ticketService;

    private User employee;
    private User agent;
    private User manager;

    @BeforeEach
    void setUp() {
        employee = User.builder().id(1L).name("Alice").email("alice@test.com")
                .role("EMPLOYEE").active(true).build();
        agent = User.builder().id(2L).name("Bob").email("bob@test.com")
                .role("AGENT").active(true).build();
        manager = User.builder().id(3L).name("Carol").email("carol@test.com")
                .role("MANAGER").active(true).build();
    }

    // ── TICKET CREATION ───────────────────────────────────────────────────────

    @Test
    @DisplayName("createTicket: sets status OPEN and calculates SLA deadline")
    void createTicket_setsOpenStatusAndSlaDeadline() {
        CreateTicketRequestDTO req = new CreateTicketRequestDTO();
        req.setTitle("Keyboard broken");
        req.setDescription("Keys not working");
        req.setCategory("HARDWARE");
        req.setPriority("HIGH");   // SLA = 8 hours

        when(ticketRepository.count()).thenReturn(0L);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponseDTO result = ticketService.createTicket(req, employee);

        assertThat(result.getStatus()).isEqualTo("OPEN");
        assertThat(result.getSlaDeadline()).isNotNull();
        // SLA deadline should be approximately now + 8 hours
        assertThat(result.getSlaDeadline()).isBefore(LocalDateTime.now().plusHours(9));
        assertThat(result.getSlaDeadline()).isAfter(LocalDateTime.now().plusHours(7));
        verify(assignmentService).autoAssign(any(Ticket.class));
    }

    // ── SLA CALCULATION ───────────────────────────────────────────────────────

    @Test
    @DisplayName("SLA: CRITICAL ticket gets 2-hour deadline")
    void createTicket_critical_gets2HourDeadline() {
        CreateTicketRequestDTO req = new CreateTicketRequestDTO();
        req.setTitle("Server down");
        req.setDescription("Production server not responding");
        req.setCategory("IT_SUPPORT");
        req.setPriority("CRITICAL");

        when(ticketRepository.count()).thenReturn(5L);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponseDTO result = ticketService.createTicket(req, employee);

        assertThat(result.getSlaDeadline())
                .isBefore(LocalDateTime.now().plusHours(3))
                .isAfter(LocalDateTime.now().plusHours(1));
    }

    @Test
    @DisplayName("SLA: LOW ticket gets 48-hour deadline")
    void createTicket_low_gets48HourDeadline() {
        CreateTicketRequestDTO req = new CreateTicketRequestDTO();
        req.setTitle("Mouse scroll broken");
        req.setDescription("Middle mouse button not working");
        req.setCategory("HARDWARE");
        req.setPriority("LOW");

        when(ticketRepository.count()).thenReturn(10L);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponseDTO result = ticketService.createTicket(req, employee);

        assertThat(result.getSlaDeadline())
                .isBefore(LocalDateTime.now().plusHours(49))
                .isAfter(LocalDateTime.now().plusHours(47));
    }

    // ── VALID STATUS TRANSITIONS ──────────────────────────────────────────────

    @Test
    @DisplayName("updateStatus: ASSIGNED → IN_PROGRESS by assigned agent succeeds")
    void updateStatus_assignedToInProgress_byAgent_succeeds() {
        Ticket ticket = Ticket.builder()
                .id(1L).ticketNumber("TKT-2026-00001")
                .title("Test").description("Test").category("SOFTWARE").priority("MEDIUM")
                .status("ASSIGNED").createdBy(employee).assignedAgent(agent)
                .slaDeadline(LocalDateTime.now().plusHours(24))
                .slaBreached(false).build();

        UpdateTicketRequestDTO req = new UpdateTicketRequestDTO();
        req.setStatus("IN_PROGRESS");
        req.setReason("Starting work");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TicketResponseDTO result = ticketService.updateStatus(1L, req, agent);

        assertThat(result.getStatus()).isEqualTo("IN_PROGRESS");
    }

    @Test
    @DisplayName("updateStatus: IN_PROGRESS → RESOLVED by assigned agent succeeds")
    void updateStatus_inProgressToResolved_byAgent_succeeds() {
        Ticket ticket = Ticket.builder()
                .id(1L).ticketNumber("TKT-2026-00001")
                .title("Test").description("Test").category("SOFTWARE").priority("MEDIUM")
                .status("IN_PROGRESS").createdBy(employee).assignedAgent(agent)
                .slaDeadline(LocalDateTime.now().plusHours(24))
                .slaBreached(false).build();

        UpdateTicketRequestDTO req = new UpdateTicketRequestDTO();
        req.setStatus("RESOLVED");
        req.setReason("Issue fixed");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TicketResponseDTO result = ticketService.updateStatus(1L, req, agent);

        assertThat(result.getStatus()).isEqualTo("RESOLVED");
        assertThat(result.getResolvedAt()).isNotNull();
        verify(assignmentService).releaseFromAgent(agent);
    }

    // ── INVALID STATUS TRANSITIONS ────────────────────────────────────────────

    @Test
    @DisplayName("updateStatus: OPEN → RESOLVED throws InvalidStateTransitionException")
    void updateStatus_invalidTransition_throwsException() {
        Ticket ticket = Ticket.builder()
                .id(1L).ticketNumber("TKT-2026-00001")
                .title("Test").description("Test").category("SOFTWARE").priority("MEDIUM")
                .status("OPEN").createdBy(employee).assignedAgent(agent)
                .slaDeadline(LocalDateTime.now().plusHours(24))
                .slaBreached(false).build();

        UpdateTicketRequestDTO req = new UpdateTicketRequestDTO();
        req.setStatus("RESOLVED");
        req.setReason("Skip to resolved");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateStatus(1L, req, agent))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("Cannot move from OPEN to RESOLVED");
    }

    @Test
    @DisplayName("updateStatus: CLOSED → IN_PROGRESS throws InvalidStateTransitionException")
    void updateStatus_fromClosed_throwsException() {
        Ticket ticket = Ticket.builder()
                .id(1L).ticketNumber("TKT-2026-00001")
                .title("Test").description("Test").category("SOFTWARE").priority("MEDIUM")
                .status("CLOSED").createdBy(employee).assignedAgent(agent)
                .slaDeadline(LocalDateTime.now().plusHours(24))
                .slaBreached(false).build();

        UpdateTicketRequestDTO req = new UpdateTicketRequestDTO();
        req.setStatus("IN_PROGRESS");
        req.setReason("Reopen closed");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateStatus(1L, req, manager))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    @DisplayName("updateStatus: non-assigned agent cannot move to IN_PROGRESS")
    void updateStatus_wrongAgent_throwsException() {
        User otherAgent = User.builder().id(99L).name("Other").email("other@test.com")
                .role("AGENT").active(true).build();

        Ticket ticket = Ticket.builder()
                .id(1L).ticketNumber("TKT-2026-00001")
                .title("Test").description("Test").category("SOFTWARE").priority("MEDIUM")
                .status("ASSIGNED").createdBy(employee).assignedAgent(agent)
                .slaDeadline(LocalDateTime.now().plusHours(24))
                .slaBreached(false).build();

        UpdateTicketRequestDTO req = new UpdateTicketRequestDTO();
        req.setStatus("IN_PROGRESS");
        req.setReason("My agent picks this up");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateStatus(1L, req, otherAgent))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Only the assigned agent");
    }

    // ── REOPEN RULE ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateStatus: RESOLVED → IN_PROGRESS (reopen) by creator succeeds")
    void updateStatus_reopen_byCreator_succeeds() {
        Ticket ticket = Ticket.builder()
                .id(1L).ticketNumber("TKT-2026-00001")
                .title("Test").description("Test").category("SOFTWARE").priority("MEDIUM")
                .status("RESOLVED").createdBy(employee).assignedAgent(agent)
                .slaDeadline(LocalDateTime.now().plusHours(24))
                .resolvedAt(LocalDateTime.now().minusHours(1))
                .slaBreached(false).build();

        UpdateTicketRequestDTO req = new UpdateTicketRequestDTO();
        req.setStatus("IN_PROGRESS");
        req.setReason("Issue not actually fixed");

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TicketResponseDTO result = ticketService.updateStatus(1L, req, employee);

        assertThat(result.getStatus()).isEqualTo("IN_PROGRESS");
    }

    // ── INVALID INPUT ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("createTicket: invalid priority throws RuntimeException")
    void createTicket_invalidPriority_throwsException() {
        CreateTicketRequestDTO req = new CreateTicketRequestDTO();
        req.setTitle("Test"); req.setDescription("Test"); req.setCategory("SOFTWARE");
        req.setPriority("SUPER_URGENT");

        assertThatThrownBy(() -> ticketService.createTicket(req, employee))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Invalid priority");
    }

    @Test
    @DisplayName("getTicketById: ticket not found throws RuntimeException")
    void getTicketById_notFound_throwsException() {
        when(ticketRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getTicketById(999L, manager))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Ticket not found");
    }
}
