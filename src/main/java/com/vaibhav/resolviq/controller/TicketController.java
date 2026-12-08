package com.vaibhav.resolviq.controller;

import com.vaibhav.resolviq.dto.request.AssignTicketRequestDTO;
import com.vaibhav.resolviq.dto.request.CreateTicketRequestDTO;
import com.vaibhav.resolviq.dto.request.UpdateTicketRequestDTO;
import com.vaibhav.resolviq.dto.response.ApiResponseDTO;
import com.vaibhav.resolviq.dto.response.TicketHistoryResponseDTO;
import com.vaibhav.resolviq.dto.response.TicketResponseDTO;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.service.AssignmentService;
import com.vaibhav.resolviq.service.AuditService;
import com.vaibhav.resolviq.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final AssignmentService assignmentService;
    private final AuditService auditService;

    // POST /api/tickets
    @PostMapping
    public ResponseEntity<TicketResponseDTO> createTicket(
            @RequestBody CreateTicketRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketService.createTicket(request, currentUser));
    }

    // GET /api/tickets?page=0&size=10&status=OPEN&priority=HIGH&assigneeId=5&search=keyboard
    @GetMapping
    public ResponseEntity<Page<TicketResponseDTO>> listTickets(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(
                ticketService.listTickets(currentUser, status, priority, assigneeId, search, pageable));
    }

    // GET /api/tickets/{id}
    @GetMapping("/{id}")
    public ResponseEntity<TicketResponseDTO> getTicketById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ticketService.getTicketById(id, currentUser));
    }

    // PATCH /api/tickets/{id}/assign — MANAGER only
    @PatchMapping("/{id}/assign")
    public ResponseEntity<ApiResponseDTO> assign(
            @PathVariable Long id,
            @RequestBody AssignTicketRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(assignmentService.manualAssign(id, request.getAgentId(), currentUser));
    }

    // PATCH /api/tickets/{id}/status
    @PatchMapping("/{id}/status")
    public ResponseEntity<TicketResponseDTO> updateStatus(
            @PathVariable Long id,
            @RequestBody UpdateTicketRequestDTO request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ticketService.updateStatus(id, request, currentUser));
    }

    // GET /api/tickets/{id}/history
    @GetMapping("/{id}/history")
    public ResponseEntity<List<TicketHistoryResponseDTO>> getHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(auditService.getAuditTrail(id, currentUser));
    }
}
