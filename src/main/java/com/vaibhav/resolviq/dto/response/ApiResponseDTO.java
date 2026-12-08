package com.vaibhav.resolviq.dto.response;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor
public class ApiResponseDTO {
    private boolean success;
    private String message;
}
