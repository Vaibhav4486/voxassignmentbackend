package com.vaibhav.resolviq.repository;

import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    Optional<Ticket> findByTicketNumber(String ticketNumber);

    List<Ticket> findByCreatedByOrderByCreatedAtDesc(User createdBy);

    List<Ticket> findByAssignedAgentOrderByCreatedAtDesc(User agent);

    Page<Ticket> findByCreatedBy(User createdBy, Pageable pageable);

    Page<Ticket> findByAssignedAgent(User agent, Pageable pageable);

    Long countByStatus(String status);

    Long countBySlaBreachedTrue();

    Long countByAssignedAgentAndStatus(User agent, String status);

    List<Ticket> findBySlaBreachedFalseAndSlaDeadlineBeforeAndStatusNotIn(
            LocalDateTime now, List<String> excludedStatuses);

    @Query("SELECT t FROM Ticket t WHERE " +
           "(:status IS NULL OR t.status = :status) AND " +
           "(:priority IS NULL OR t.priority = :priority) AND " +
           "(:assigneeId IS NULL OR t.assignedAgent.id = :assigneeId) AND " +
           "(:search IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "   OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Ticket> findWithFilters(
            @Param("status") String status,
            @Param("priority") String priority,
            @Param("assigneeId") Long assigneeId,
            @Param("search") String search,
            Pageable pageable);
}
