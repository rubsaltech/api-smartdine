package com.rubsaltech.smartdine.payment.repository;

import com.rubsaltech.smartdine.payment.Refund;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, UUID> {
    List<Refund> findAllByPaymentAttemptId(UUID paymentAttemptId);
}
