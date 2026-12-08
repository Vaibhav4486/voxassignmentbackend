package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.response.AgentWorkloadResponseDTO;
import com.vaibhav.resolviq.dto.response.DashboardResponseDTO;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.AgentWorkloadRepository;
import com.vaibhav.resolviq.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final TicketRepository ticketRepository;
    private final AgentWorkloadRepository agentWorkloadRepository;

    public DashboardResponseDTO getDashboard(User currentUser) {

        long open, assigned, inProgress, resolved, closed;

        if ("AGENT".equals(currentUser.getRole())) {
            open       = ticketRepository.countByAssignedAgentAndStatus(currentUser, "OPEN");
            assigned   = ticketRepository.countByAssignedAgentAndStatus(currentUser, "ASSIGNED");
            inProgress = ticketRepository.countByAssignedAgentAndStatus(currentUser, "IN_PROGRESS");
            resolved   = ticketRepository.countByAssignedAgentAndStatus(currentUser, "RESOLVED");
            closed     = ticketRepository.countByAssignedAgentAndStatus(currentUser, "CLOSED");
        } else {
            // MANAGER and EMPLOYEE see global counts
            open       = ticketRepository.countByStatus("OPEN");
            assigned   = ticketRepository.countByStatus("ASSIGNED");
            inProgress = ticketRepository.countByStatus("IN_PROGRESS");
            resolved   = ticketRepository.countByStatus("RESOLVED");
            closed     = ticketRepository.countByStatus("CLOSED");
        }

        long slaBreached = ticketRepository.countBySlaBreachedTrue();

        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (String p : List.of("CRITICAL", "HIGH", "MEDIUM", "LOW")) {
            byPriority.put(p, ticketRepository.findAll().stream()
                    .filter(t -> p.equals(t.getPriority()))
                    .count());
        }

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (String c : List.of("IT_SUPPORT", "SOFTWARE", "HARDWARE", "NETWORK", "ACCESS", "OTHER")) {
            byCategory.put(c, ticketRepository.findAll().stream()
                    .filter(t -> c.equals(t.getCategory()))
                    .count());
        }

        return DashboardResponseDTO.builder()
                .totalOpen(open)
                .totalAssigned(assigned)
                .totalInProgress(inProgress)
                .totalResolved(resolved)
                .totalClosed(closed)
                .totalSLABreached(slaBreached)
                .ticketsByPriority(byPriority)
                .ticketsByCategory(byCategory)
                .build();
    }

    public List<AgentWorkloadResponseDTO> getAgentWorkloads(User currentUser) {
        if (!"MANAGER".equals(currentUser.getRole()))
            throw new RuntimeException("Only managers can view agent workloads");

        return agentWorkloadRepository.findAllByOrderByActiveTicketCountAsc()
                .stream()
                .map(w -> AgentWorkloadResponseDTO.builder()
                        .agentId(w.getAgent().getId())
                        .agentName(w.getAgent().getName())
                        .activeTicketCount(w.getActiveTicketCount())
                        .lastAssignedAt(w.getLastAssignedAt())
                        .build())
                .collect(Collectors.toList());
    }
}
