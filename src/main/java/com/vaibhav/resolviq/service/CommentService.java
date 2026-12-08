package com.vaibhav.resolviq.service;

import com.vaibhav.resolviq.dto.request.AddCommentRequestDTO;
import com.vaibhav.resolviq.dto.response.TicketCommentResponseDTO;
import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.TicketComment;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.TicketCommentRepository;
import com.vaibhav.resolviq.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final TicketCommentRepository commentRepository;
    private final TicketRepository ticketRepository;

    public TicketCommentResponseDTO addComment(Long ticketId, AddCommentRequestDTO request,
                                               User currentUser) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        verifyAccess(ticket, currentUser);

        // only AGENT and MANAGER can post internal notes
        if (request.isInternal() && "EMPLOYEE".equals(currentUser.getRole()))
            throw new RuntimeException("Employees cannot post internal notes");

        TicketComment comment = TicketComment.builder()
                .ticket(ticket)
                .author(currentUser)
                .content(request.getContent())
                .internal(request.isInternal())
                .build();

        commentRepository.save(comment);
        return mapToResponse(comment);
    }

    public List<TicketCommentResponseDTO> getComments(Long ticketId, User currentUser) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        verifyAccess(ticket, currentUser);

        List<TicketComment> comments = "EMPLOYEE".equals(currentUser.getRole())
                ? commentRepository.findByTicketAndInternalFalseOrderByCreatedAtAsc(ticket)
                : commentRepository.findByTicketOrderByCreatedAtAsc(ticket);

        return comments.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    private void verifyAccess(Ticket ticket, User user) {
        String role = user.getRole();
        if ("MANAGER".equals(role)) return;
        if ("AGENT".equals(role) && ticket.getAssignedAgent() != null
                && ticket.getAssignedAgent().getId().equals(user.getId())) return;
        if ("EMPLOYEE".equals(role) && ticket.getCreatedBy().getId().equals(user.getId())) return;
        throw new RuntimeException("Access denied to this ticket");
    }

    private TicketCommentResponseDTO mapToResponse(TicketComment c) {
        return TicketCommentResponseDTO.builder()
                .id(c.getId())
                .authorName(c.getAuthor().getName())
                .content(c.getContent())
                .internal(c.isInternal())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
