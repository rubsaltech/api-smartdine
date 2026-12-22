package com.rubsaltech.smartdine.payment.web;

import com.rubsaltech.smartdine.payment.dto.PaymentAttemptRequest;
import com.rubsaltech.smartdine.payment.dto.PaymentAttemptResponse;
import com.rubsaltech.smartdine.payment.dto.RefundRequest;
import com.rubsaltech.smartdine.payment.dto.RefundResponse;
import com.rubsaltech.smartdine.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** SRS §260: POST /orders/{id}/payments, POST /payments/{id}/refunds. */
@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/api/orders/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentAttemptResponse recordPayment(@PathVariable UUID id, @Valid @RequestBody PaymentAttemptRequest request) {
        return PaymentAttemptResponse.from(paymentService.recordPayment(id, request));
    }

    @PostMapping("/api/payments/{id}/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    public RefundResponse refund(@PathVariable UUID id, @Valid @RequestBody RefundRequest request) {
        return RefundResponse.from(paymentService.refund(id, request));
    }

    @GetMapping("/api/orders/{id}/payments")
    public List<PaymentAttemptResponse> listForOrder(@PathVariable UUID id) {
        return paymentService.listForOrder(id).stream().map(PaymentAttemptResponse::from).toList();
    }
}
