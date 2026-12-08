package com.vaibhav.resolviq.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class TicketResponseDTO {
    private Long id;
    private String ticketNumber;
    private String title;
    private String description;
    private String category;
    private String priority;
    private String status;
    private String createdByName;
    private String assignedAgentName;
    private LocalDateTime slaDeadline;
    private boolean slaBreached;
    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
