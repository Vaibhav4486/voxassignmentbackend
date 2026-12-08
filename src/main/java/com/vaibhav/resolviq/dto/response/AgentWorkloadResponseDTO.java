package com.vaibhav.resolviq.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AgentWorkloadResponseDTO {
    private Long agentId;
    private String agentName;
    private Integer activeTicketCount;
    private LocalDateTime lastAssignedAt;
}
