package com.vaibhav.resolviq.dto.response;

import lombok.*;
import java.util.Map;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class DashboardResponseDTO {
    private long totalOpen;
    private long totalAssigned;
    private long totalInProgress;
    private long totalResolved;
    private long totalClosed;
    private long totalSLABreached;
    private Map<String, Long> ticketsByPriority;
    private Map<String, Long> ticketsByCategory;
}
