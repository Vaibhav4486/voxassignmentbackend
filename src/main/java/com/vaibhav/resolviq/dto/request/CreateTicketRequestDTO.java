package com.vaibhav.resolviq.dto.request;

import lombok.Data;

@Data
public class CreateTicketRequestDTO {
    private String title;
    private String description;
    private String category;   // "IT_SUPPORT","SOFTWARE","HARDWARE","NETWORK","ACCESS","OTHER"
    private String priority;   // "CRITICAL","HIGH","MEDIUM","LOW"
}
