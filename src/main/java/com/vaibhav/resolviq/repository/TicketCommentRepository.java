package com.vaibhav.resolviq.repository;

import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.TicketComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {
    List<TicketComment> findByTicketOrderByCreatedAtAsc(Ticket ticket);
    List<TicketComment> findByTicketAndInternalFalseOrderByCreatedAtAsc(Ticket ticket);
}
