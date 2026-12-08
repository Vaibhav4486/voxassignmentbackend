package com.vaibhav.resolviq.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String ticketNumber;   // e.g. TKT-2026-00042

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 3000)
    private String description;

    // "IT_SUPPORT", "SOFTWARE", "HARDWARE", "NETWORK", "ACCESS", "OTHER"
    @Column(nullable = false)
    private String category;

    // "CRITICAL", "HIGH", "MEDIUM", "LOW"
    @Column(nullable = false)
    private String priority;

    // OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED
    // Reopen rule: RESOLVED → IN_PROGRESS (by EMPLOYEE who created the ticket)
    @Column(nullable = false)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_agent_id")
    private User assignedAgent;

    // SLA deadline — set at creation from priority:
    // CRITICAL=2h, HIGH=8h, MEDIUM=24h, LOW=48h
    private LocalDateTime slaDeadline;

    @Column(nullable = false)
    private boolean slaBreached = false;

    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
