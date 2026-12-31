package com.resolva.support.repository;

import com.resolva.support.entity.Ticket;
import com.resolva.support.entity.TicketStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    Page<Ticket> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Ticket> findByCustomerIdAndStatus(UUID customerId, TicketStatus status, Pageable pageable);

    Page<Ticket> findByAssignedAgentId(UUID agentId, Pageable pageable);

    Page<Ticket> findByAssignedAgentIdAndStatus(UUID agentId, TicketStatus status, Pageable pageable);

    Page<Ticket> findByStatus(TicketStatus status, Pageable pageable);
}
