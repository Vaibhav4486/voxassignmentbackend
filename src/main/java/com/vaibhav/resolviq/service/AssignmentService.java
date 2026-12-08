package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.response.ApiResponseDTO;
import com.vaibhav.resolviq.entity.AgentWorkload;
import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.AgentWorkloadRepository;
import com.vaibhav.resolviq.repository.TicketRepository;
import com.vaibhav.resolviq.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AgentWorkloadRepository agentWorkloadRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final AuditService auditService;

    /**
     * Auto-assignment on ticket creation.
     * Algorithm: Least Connections primary, Round-Robin tiebreak (lastAssignedAt ASC).
     * Query returns all agents sorted by activeTicketCount ASC, lastAssignedAt ASC.
     * First active result = best agent.
     */
    public void autoAssign(Ticket ticket) {
        List<AgentWorkload> candidates = agentWorkloadRepository
                .findAllByOrderByActiveTicketCountAscLastAssignedAtAsc();

        AgentWorkload best = candidates.stream()
                .filter(w -> w.getAgent().isActive())
                .findFirst()
                .orElse(null);

        if (best == null) {
            log.warn("No available active agent — leaving ticket {} unassigned", ticket.getTicketNumber());
            return;
        }

        String prevStatus = ticket.getStatus();
        User agent = best.getAgent();

        ticket.setAssignedAgent(agent);
        ticket.setStatus("ASSIGNED");
        ticketRepository.save(ticket);

        best.setActiveTicketCount(best.getActiveTicketCount() + 1);
        best.setLastAssignedAt(LocalDateTime.now());
        agentWorkloadRepository.save(best);

        auditService.log(ticket, null, "assignedAgent", null,
                agent.getName(), "Auto-assignment by system");
        auditService.log(ticket, null, "status", prevStatus,
                "ASSIGNED", "Auto-assignment by system");
    }

    /**
     * Manual assignment by MANAGER.
     */
    public ApiResponseDTO manualAssign(Long ticketId, Long agentId, User currentUser) {
        if (!"MANAGER".equals(currentUser.getRole()))
            throw new RuntimeException("Only managers can manually assign tickets");

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        User newAgent = userRepository.findById(agentId)
                .orElseThrow(() -> new RuntimeException("Agent not found"));

        if (!"AGENT".equals(newAgent.getRole()))
            throw new RuntimeException("Target user must be an AGENT");

        // release previous agent's workload count
        if (ticket.getAssignedAgent() != null)
            releaseFromAgent(ticket.getAssignedAgent());

        String oldAgentName = ticket.getAssignedAgent() != null
                ? ticket.getAssignedAgent().getName() : "Unassigned";

        ticket.setAssignedAgent(newAgent);
        if ("OPEN".equals(ticket.getStatus()))
            ticket.setStatus("ASSIGNED");
        ticketRepository.save(ticket);

        AgentWorkload workload = agentWorkloadRepository.findByAgent(newAgent)
                .orElse(AgentWorkload.builder().agent(newAgent).activeTicketCount(0).build());
        workload.setActiveTicketCount(workload.getActiveTicketCount() + 1);
        workload.setLastAssignedAt(LocalDateTime.now());
        agentWorkloadRepository.save(workload);

        auditService.log(ticket, currentUser, "assignedAgent",
                oldAgentName, newAgent.getName(), "Manual assignment by MANAGER");

        return new ApiResponseDTO(true, "Ticket assigned to " + newAgent.getName());
    }

    public void releaseFromAgent(User agent) {
        agentWorkloadRepository.findByAgent(agent).ifPresent(workload -> {
            workload.setActiveTicketCount(Math.max(0, workload.getActiveTicketCount() - 1));
            agentWorkloadRepository.save(workload);
        });
    }
}
