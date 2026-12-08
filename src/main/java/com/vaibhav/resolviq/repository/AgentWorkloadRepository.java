package com.vaibhav.resolviq.repository;

import com.vaibhav.resolviq.entity.AgentWorkload;
import com.vaibhav.resolviq.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AgentWorkloadRepository extends JpaRepository<AgentWorkload, Long> {

    Optional<AgentWorkload> findByAgent(User agent);

    // Key assignment query: fewest active tickets first, longest ago assigned second (round-robin tiebreak)
    List<AgentWorkload> findAllByOrderByActiveTicketCountAscLastAssignedAtAsc();

    List<AgentWorkload> findAllByOrderByActiveTicketCountAsc();
}
