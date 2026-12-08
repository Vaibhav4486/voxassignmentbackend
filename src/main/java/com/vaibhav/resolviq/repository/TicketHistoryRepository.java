package com.vaibhav.resolviq.repository;

import com.vaibhav.resolviq.entity.Ticket;
import com.vaibhav.resolviq.entity.TicketHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, Long> {
    List<TicketHistory> findByTicketOrderByTimestampAsc(Ticket ticket);
}
