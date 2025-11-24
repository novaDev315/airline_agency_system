package com.airline.payment.controller;

import com.airline.payment.dto.PaymentRequest;
import com.airline.payment.dto.PaymentResponse;
import com.airline.payment.dto.RefundRequest;
import com.airline.payment.dto.RefundResponse;
import com.airline.payment.service.PaymentService;
import com.airline.payment.service.RefundService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for payment operations
 *
 * Endpoints:
 * - POST /api/v1/payments/authorize - Authorize payment
 * - POST /api/v1/payments/{id}/capture - Capture authorized payment
 * - POST /api/v1/payments/{id}/cancel - Cancel authorization
 * - POST /api/v1/payments/{id}/refund - Process refund
 * - GET /api/v1/payments/{id} - Get payment details
 * - GET /api/v1/payments/booking/{bookingId} - Get payments for booking
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final RefundService refundService;

    /**
     * Authorize payment (hold funds without capturing)
     *
     * @param request Payment request with payment method ID from Stripe.js
     * @return Payment response with authorization details
     */
    @PostMapping("/authorize")
    public ResponseEntity<PaymentResponse> authorizePayment(
        @Valid @RequestBody PaymentRequest request,
        HttpServletRequest httpRequest
    ) {
        log.info("Received payment authorization request for booking: {}", request.getBookingId());

        String ipAddress = getClientIp(httpRequest);
        PaymentResponse response = paymentService.authorizePayment(request, ipAddress);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    /**
     * Capture an authorized payment
     *
     * @param id Payment ID
     * @return Updated payment response
     */
    @PostMapping("/{id}/capture")
    public ResponseEntity<PaymentResponse> capturePayment(@PathVariable UUID id) {
        log.info("Received payment capture request for payment: {}", id);

        PaymentResponse response = paymentService.capturePayment(id, "API");
        return ResponseEntity.ok(response);
    }

    /**
     * Cancel an authorized payment
     *
     * @param id Payment ID
     * @return Updated payment response
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<PaymentResponse> cancelPayment(@PathVariable UUID id) {
        log.info("Received payment cancellation request for payment: {}", id);

        PaymentResponse response = paymentService.cancelPayment(id, "API");
        return ResponseEntity.ok(response);
    }

    /**
     * Process refund for a payment
     *
     * @param id Payment ID
     * @param request Refund request with amount and reason
     * @return Refund response
     */
    @PostMapping("/{id}/refund")
    public ResponseEntity<RefundResponse> refundPayment(
        @PathVariable UUID id,
        @Valid @RequestBody RefundRequest request
    ) {
        log.info("Received refund request for payment: {}, amount: {}",
            id, request.getAmount());

        RefundResponse response = refundService.processRefund(id, request, "API");
        return ResponseEntity.ok(response);
    }

    /**
     * Get payment details by ID
     *
     * @param id Payment ID
     * @return Payment response
     */
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable UUID id) {
        log.info("Received request to get payment: {}", id);

        PaymentResponse response = paymentService.getPayment(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Get all payments for a booking
     *
     * @param bookingId Booking ID
     * @return List of payment responses
     */
    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByBooking(
        @PathVariable String bookingId
    ) {
        log.info("Received request to get payments for booking: {}", bookingId);

        List<PaymentResponse> responses = paymentService.getPaymentsByBooking(bookingId);
        return ResponseEntity.ok(responses);
    }

    /**
     * Get refund status for a payment
     *
     * @param id Payment ID
     * @return Refund response
     */
    @GetMapping("/{id}/refund-status")
    public ResponseEntity<RefundResponse> getRefundStatus(@PathVariable UUID id) {
        log.info("Received request to get refund status for payment: {}", id);

        RefundResponse response = refundService.getRefundStatus(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Extract client IP address from request
     * Checks X-Forwarded-For header for proxied requests
     */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
