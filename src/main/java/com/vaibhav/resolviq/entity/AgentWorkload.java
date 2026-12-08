package com.vaibhav.resolviq.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "agent_workloads")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AgentWorkload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false, unique = true)
    private User agent;

    @Column(nullable = false)
    private Integer activeTicketCount = 0;

    private LocalDateTime lastAssignedAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
