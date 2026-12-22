package com.rubsaltech.smartdine.order.service;

import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.events.EventType;
import com.rubsaltech.smartdine.events.service.EventRecorder;
import com.rubsaltech.smartdine.order.DeliveryDetails;
import com.rubsaltech.smartdine.order.DeliveryStatus;
import com.rubsaltech.smartdine.order.dto.DeliveryStatusUpdateRequest;
import com.rubsaltech.smartdine.order.repository.DeliveryDetailsRepository;
import com.rubsaltech.smartdine.platform.AppUser;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** POS-14: restaurant-managed delivery, no driver app. Delivered does not imply paid. */
@Service
public class DeliveryService {

    private final DeliveryDetailsRepository deliveryDetailsRepository;
    private final AppUserRepository appUserRepository;
    private final EventRecorder eventRecorder;

    public DeliveryService(DeliveryDetailsRepository deliveryDetailsRepository, AppUserRepository appUserRepository,
                            EventRecorder eventRecorder) {
        this.deliveryDetailsRepository = deliveryDetailsRepository;
        this.appUserRepository = appUserRepository;
        this.eventRecorder = eventRecorder;
    }

    @Transactional(readOnly = true)
    public DeliveryDetails get(UUID orderId) {
        return deliveryDetailsRepository.findByOrderId(orderId)
                .orElseThrow(() -> new NotFoundException("This order has no delivery details"));
    }

    /** POS phone orders: the caller's last delivery on this branch, to fill in name and address. */
    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @Transactional(readOnly = true)
    public java.util.Optional<DeliveryDetails> lastForPhone(UUID branchId, String phone) {
        com.rubsaltech.smartdine.platform.service.BranchService.requireBranchScope(branchId);
        String digits = phone == null ? "" : phone.replaceAll("[^0-9]", "");
        if (digits.length() < 6) {
            return java.util.Optional.empty();
        }
        return deliveryDetailsRepository.findByBranchAndPhoneDigits(branchId, digits,
                org.springframework.data.domain.PageRequest.of(0, 1)).stream().findFirst();
    }

    @PreAuthorize("hasAnyRole('CASHIER_WAITER','MANAGER','OWNER')")
    @Transactional
    public DeliveryDetails updateStatus(UUID orderId, DeliveryStatusUpdateRequest request) {
        DeliveryDetails details = deliveryDetailsRepository.findByOrderId(orderId)
                .orElseThrow(() -> new NotFoundException("This order has no delivery details"));

        if (!details.getStatus().canTransitionTo(request.status())) {
            throw new ConflictException("Cannot move delivery from " + details.getStatus() + " to " + request.status());
        }
        if (request.status() == DeliveryStatus.FAILED && (request.failureReason() == null || request.failureReason().isBlank())) {
            throw new ConflictException("A failure reason is required");
        }

        AppUser actor = appUserRepository.findById(CurrentUser.get().userId()).orElse(null);

        switch (request.status()) {
            case OUT_FOR_DELIVERY -> {
                details.setDispatchedAt(Instant.now());
                details.setDispatchedBy(actor);
            }
            case DELIVERED -> {
                details.setDeliveredAt(Instant.now());
                if (request.collectedAmountMinor() != null) {
                    details.setCollectedAmountMinor(request.collectedAmountMinor());
                    details.setCollectedAt(Instant.now());
                    details.setCollectedBy(actor);
                }
            }
            case FAILED -> {
                details.setFailedAt(Instant.now());
                details.setFailureReason(request.failureReason());
            }
            default -> throw new ConflictException("Unsupported delivery transition");
        }
        details.setStatus(request.status());
        details = deliveryDetailsRepository.save(details);

        EventType eventType = request.status() == DeliveryStatus.OUT_FOR_DELIVERY
                ? EventType.DELIVERY_DISPATCHED : EventType.DELIVERY_COMPLETED;
        if (request.status() != DeliveryStatus.FAILED) {
            eventRecorder.emit("Order", orderId, eventType, details.getBranch().getId(), Map.of("status", request.status().name()));
        }
        eventRecorder.audit("DELIVERY_" + request.status().name(), "DeliveryDetails", details.getId(),
                details.getBranch().getId(), request.failureReason(), Map.of());

        return details;
    }
}
