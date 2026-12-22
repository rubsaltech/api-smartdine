package com.rubsaltech.smartdine.kitchen.repository;

import com.rubsaltech.smartdine.kitchen.KitchenTicket;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KitchenTicketRepository extends JpaRepository<KitchenTicket, UUID> {
    List<KitchenTicket> findAllByOrderId(UUID orderId);
}
