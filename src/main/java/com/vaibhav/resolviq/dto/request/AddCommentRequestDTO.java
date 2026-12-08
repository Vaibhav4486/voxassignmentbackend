package com.vaibhav.resolviq.dto.request;

import lombok.Data;

@Data
public class AddCommentRequestDTO {
    private String content;
    private boolean internal;   // true = internal note, visible only to AGENT/MANAGER
}
