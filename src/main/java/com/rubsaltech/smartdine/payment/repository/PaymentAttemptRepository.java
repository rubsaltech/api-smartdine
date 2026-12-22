package com.rubsaltech.smartdine.payment.repository;

import com.rubsaltech.smartdine.payment.PaymentAttempt;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, UUID> {

    Optional<PaymentAttempt> findByIdempotencyKey(String idempotencyKey);

    List<PaymentAttempt> findAllByOrderId(UUID orderId);

    @Query("""
            select coalesce(sum(p.amountMinor), 0) from PaymentAttempt p
            where p.order.shift.id = :shiftId
              and p.provider = com.rubsaltech.smartdine.payment.PaymentProvider.CASH
              and p.status = com.rubsaltech.smartdine.payment.PaymentAttemptStatus.APPROVED
            """)
    long sumApprovedCashByShiftId(UUID shiftId);
}
