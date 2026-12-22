package com.rubsaltech.smartdine.order.repository;

import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.OrderStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {
    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    boolean existsByTenantIdAndReference(UUID tenantId, String reference);

    Optional<Order> findByTenantIdAndReference(UUID tenantId, String reference);

    boolean existsByBranchIdAndBusinessDateAndToken(UUID branchId, LocalDate businessDate, String token);

    List<Order> findAllByBranchIdAndStatus(UUID branchId, OrderStatus status);

    List<Order> findAllByBranchIdOrderByCreatedAtDesc(UUID branchId);

    List<Order> findAllByOrderByCreatedAtDesc();

    List<Order> findAllByBusinessDateBetweenOrderByCreatedAtDesc(LocalDate from, LocalDate to);

    List<Order> findAllByBranchIdAndBusinessDateBetweenOrderByCreatedAtDesc(UUID branchId, LocalDate from, LocalDate to);

    boolean existsByTableIdAndStatusIn(UUID tableId, java.util.Collection<OrderStatus> statuses);
}
