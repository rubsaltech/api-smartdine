package com.rubsaltech.smartdine.payment.service;

import com.rubsaltech.smartdine.common.exception.ConflictException;
import com.rubsaltech.smartdine.common.exception.NotFoundException;
import com.rubsaltech.smartdine.events.EventType;
import com.rubsaltech.smartdine.events.service.EventRecorder;
import com.rubsaltech.smartdine.order.Order;
import com.rubsaltech.smartdine.order.PaymentStatus;
import com.rubsaltech.smartdine.order.repository.OrderRepository;
import com.rubsaltech.smartdine.payment.PaymentAttempt;
import com.rubsaltech.smartdine.payment.PaymentAttemptStatus;
import com.rubsaltech.smartdine.payment.Refund;
import com.rubsaltech.smartdine.payment.RefundStatus;
import com.rubsaltech.smartdine.payment.dto.PaymentAttemptRequest;
import com.rubsaltech.smartdine.payment.dto.RefundRequest;
import com.rubsaltech.smartdine.payment.repository.PaymentAttemptRepository;
import com.rubsaltech.smartdine.payment.repository.RefundRepository;
import com.rubsaltech.smartdine.platform.repository.AppUserRepository;
import com.rubsaltech.smartdine.security.CurrentUser;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records payment/refund outcomes that the till/kiosk app already observed
 * from the physical terminal (or cash drawer) and keeps the order's aggregate
 * {@link PaymentStatus} in sync. Idempotency keys make client retries safe -
 * "duplicate charge prevented" (POS-06).
 */
@Service
public class PaymentService {

    private final PaymentAttemptRepository paymentAttemptRepository;
    private final RefundRepository refundRepository;
    private final OrderRepository orderRepository;
    private final AppUserRepository appUserRepository;
    private final EventRecorder eventRecorder;

    public PaymentService(PaymentAttemptRepository paymentAttemptRepository, RefundRepository refundRepository,
                           OrderRepository orderRepository, AppUserRepository appUserRepository,
                           EventRecorder eventRecorder) {
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.refundRepository = refundRepository;
        this.orderRepository = orderRepository;
        this.appUserRepository = appUserRepository;
        this.eventRecorder = eventRecorder;
    }

    @Transactional
    public PaymentAttempt recordPayment(UUID orderId, PaymentAttemptRequest request) {
        var existing = paymentAttemptRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            return existing.get();
        }

        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));

        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setBranch(order.getBranch());
        attempt.setOrder(order);
        attempt.setIdempotencyKey(request.idempotencyKey());
        attempt.setProvider(request.provider());
        attempt.setAmountMinor(request.amountMinor());
        attempt.setCurrency(order.getCurrency());
        attempt.setStatus(request.status());
        attempt.setProviderReference(request.providerReference());
        UUID requestedByUserId = CurrentUser.get().userId();
        if (requestedByUserId != null) {
            attempt.setRequestedBy(appUserRepository.findById(requestedByUserId).orElse(null));
        }
        attempt = paymentAttemptRepository.save(attempt);

        recomputeOrderPaymentStatus(order);
        orderRepository.save(order);

        EventType eventType = attempt.getStatus() == PaymentAttemptStatus.APPROVED
                ? EventType.PAYMENT_APPROVED : EventType.PAYMENT_FAILED;
        eventRecorder.emit("Order", order.getId(), eventType, order.getBranch().getId(),
                Map.of("attemptId", attempt.getId().toString(), "status", attempt.getStatus().name()));
        eventRecorder.audit("PAYMENT_" + attempt.getStatus().name(), "PaymentAttempt", attempt.getId(),
                order.getBranch().getId(), null, Map.of("amountMinor", attempt.getAmountMinor()));

        return attempt;
    }

    @PreAuthorize("hasAnyRole('MANAGER','OWNER')")
    @Transactional
    public Refund refund(UUID paymentAttemptId, RefundRequest request) {
        PaymentAttempt attempt = paymentAttemptRepository.findById(paymentAttemptId)
                .orElseThrow(() -> new NotFoundException("Payment attempt not found"));
        if (attempt.getStatus() != PaymentAttemptStatus.APPROVED) {
            throw new ConflictException("Only an approved payment can be refunded");
        }

        long alreadyRefunded = refundRepository.findAllByPaymentAttemptId(paymentAttemptId).stream()
                .filter(r -> r.getStatus() == RefundStatus.APPROVED)
                .mapToLong(Refund::getAmountMinor)
                .sum();
        if (alreadyRefunded + request.amountMinor() > attempt.getAmountMinor()) {
            throw new ConflictException("Refund exceeds the captured balance");
        }

        Refund refund = new Refund();
        refund.setBranch(attempt.getBranch());
        refund.setPaymentAttempt(attempt);
        refund.setAmountMinor(request.amountMinor());
        refund.setReason(request.reason());
        refund.setStatus(RefundStatus.APPROVED);
        UUID approverId = CurrentUser.get().userId();
        if (approverId != null) {
            refund.setApprovedBy(appUserRepository.findById(approverId).orElse(null));
        }
        refund = refundRepository.save(refund);

        Order order = attempt.getOrder();
        recomputeOrderPaymentStatus(order);
        orderRepository.save(order);

        eventRecorder.audit("REFUND_APPROVED", "Refund", refund.getId(), attempt.getBranch().getId(),
                request.reason(), Map.of("amountMinor", request.amountMinor()));

        return refund;
    }

    private void recomputeOrderPaymentStatus(Order order) {
        List<PaymentAttempt> attempts = paymentAttemptRepository.findAllByOrderId(order.getId());
        long approved = attempts.stream()
                .filter(a -> a.getStatus() == PaymentAttemptStatus.APPROVED)
                .mapToLong(PaymentAttempt::getAmountMinor)
                .sum();
        long refunded = attempts.stream()
                .filter(a -> a.getStatus() == PaymentAttemptStatus.APPROVED)
                .flatMap(a -> refundRepository.findAllByPaymentAttemptId(a.getId()).stream())
                .filter(r -> r.getStatus() == RefundStatus.APPROVED)
                .mapToLong(Refund::getAmountMinor)
                .sum();

        PaymentStatus status;
        if (refunded > 0 && refunded >= approved) {
            status = PaymentStatus.REFUNDED;
        } else if (refunded > 0) {
            status = PaymentStatus.PARTIALLY_REFUNDED;
        } else if (approved >= order.getTotalMinor() && order.getTotalMinor() > 0) {
            status = PaymentStatus.PAID;
        } else if (approved > 0) {
            status = PaymentStatus.PARTIAL;
        } else if (attempts.stream().anyMatch(a -> a.getStatus() == PaymentAttemptStatus.UNKNOWN)) {
            status = PaymentStatus.UNKNOWN;
        } else if (!attempts.isEmpty() && attempts.stream().allMatch(a -> a.getStatus() == PaymentAttemptStatus.FAILED
                || a.getStatus() == PaymentAttemptStatus.DECLINED)) {
            status = PaymentStatus.FAILED;
        } else {
            status = PaymentStatus.UNPAID;
        }
        order.setPaymentStatus(status);
    }

    @Transactional(readOnly = true)
    public List<PaymentAttempt> listForOrder(UUID orderId) {
        return paymentAttemptRepository.findAllByOrderId(orderId);
    }
}
