package com.vaibhav.resolviq.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class TicketCommentResponseDTO {
    private Long id;
    private String authorName;
    private String content;
    private boolean internal;
    private LocalDateTime createdAt;
}
