package com.vaibhav.resolviq.controller;

import com.vaibhav.resolviq.dto.request.AddCommentRequestDTO;
import com.vaibhav.resolviq.dto.response.TicketCommentResponseDTO;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    // POST /api/tickets/{ticketId}/comments
    @PostMapping
    public ResponseEntity<TicketCommentResponseDTO> addComment(
            @PathVariable Long ticketId,
            @RequestBody AddCommentRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commentService.addComment(ticketId, request, currentUser));
    }

    // GET /api/tickets/{ticketId}/comments
    @GetMapping
    public ResponseEntity<List<TicketCommentResponseDTO>> getComments(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(commentService.getComments(ticketId, currentUser));
    }
}
