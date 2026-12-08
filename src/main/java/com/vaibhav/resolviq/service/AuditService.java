package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.response.TicketHistoryResponseDTO;
import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.TicketHistory;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.TicketHistoryRepository;
import com.vaibhav.resolviq.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final TicketHistoryRepository historyRepository;
    private final TicketRepository ticketRepository;

    public void log(Ticket ticket, User changedBy, String fieldChanged,
                    String oldValue, String newValue, String reason) {
        TicketHistory history = TicketHistory.builder()
                .ticket(ticket)
                .changedBy(changedBy)   // null for system-generated entries
                .fieldChanged(fieldChanged)
                .oldValue(oldValue)
                .newValue(newValue)
                .changeReason(reason)
                .build();
        historyRepository.save(history);
    }

    public List<TicketHistoryResponseDTO> getAuditTrail(Long ticketId, User currentUser) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        return historyRepository.findByTicketOrderByTimestampAsc(ticket)
                .stream()
                .map(h -> TicketHistoryResponseDTO.builder()
                        .id(h.getId())
                        .changedByName(h.getChangedBy() != null ? h.getChangedBy().getName() : "System")
                        .fieldChanged(h.getFieldChanged())
                        .oldValue(h.getOldValue())
                        .newValue(h.getNewValue())
                        .changeReason(h.getChangeReason())
                        .timestamp(h.getTimestamp())
                        .build())
                .collect(Collectors.toList());
    }
}
