package com.vaibhav.resolviq.dto.response;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AuthResponseDTO {
    private String token;
    private Long id;
    private String name;
    private String email;
    private String role;
}
