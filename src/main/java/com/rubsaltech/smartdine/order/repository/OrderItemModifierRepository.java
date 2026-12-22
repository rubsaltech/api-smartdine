package com.rubsaltech.smartdine.order.repository;

import com.rubsaltech.smartdine.order.OrderItemModifier;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemModifierRepository extends JpaRepository<OrderItemModifier, UUID> {
    List<OrderItemModifier> findAllByOrderItemId(UUID orderItemId);
}
