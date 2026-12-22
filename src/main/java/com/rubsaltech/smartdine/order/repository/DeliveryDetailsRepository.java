package com.rubsaltech.smartdine.order.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import java.util.List;
import com.rubsaltech.smartdine.order.DeliveryDetails;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryDetailsRepository extends JpaRepository<DeliveryDetails, UUID> {
    Optional<DeliveryDetails> findByOrderId(UUID orderId);

    /** Latest deliveries to a phone number on a branch, compared on digits only ("600 11 12 22" = "600111222"). */
    @Query("select d from DeliveryDetails d where d.branch.id = :branchId"
            + " and function('regexp_replace', d.contactPhone, '[^0-9]', '', 'g') = :digits order by d.createdAt desc")
    List<DeliveryDetails> findByBranchAndPhoneDigits(@Param("branchId") UUID branchId, @Param("digits") String digits,
                                                     Pageable pageable);
}
