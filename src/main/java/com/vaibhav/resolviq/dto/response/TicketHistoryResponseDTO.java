package com.vaibhav.resolviq.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class TicketHistoryResponseDTO {
    private Long id;
    private String changedByName;
    private String fieldChanged;
    private String oldValue;
    private String newValue;
    private String changeReason;
    private LocalDateTime timestamp;
}
