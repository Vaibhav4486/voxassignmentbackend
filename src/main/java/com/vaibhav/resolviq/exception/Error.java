package com.vaibhav.resolviq.exception;

import lombok.*;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Error {
    private int status;
    private String message;
    private LocalDateTime timestamp;
}
