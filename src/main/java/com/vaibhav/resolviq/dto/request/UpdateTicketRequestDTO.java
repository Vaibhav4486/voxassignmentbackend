package com.vaibhav.resolviq.dto.request;

import lombok.Data;

@Data
public class UpdateTicketRequestDTO {
    private String status;
    private String reason;
}
