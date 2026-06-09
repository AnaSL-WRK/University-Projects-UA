package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ua.tqs.tocanet.sportequipmentrenting.auth.JwtUtil;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.ConfirmPaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreatePaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.PaymentResponse;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.service.PaymentService;

import org.springframework.beans.factory.annotation.Value;

import java.util.Map;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final JwtUtil jwtUtil;

    public PaymentController(PaymentService paymentService, JwtUtil jwtUtil) {
        this.paymentService = paymentService;
        this.jwtUtil = jwtUtil;
    }

    /* =========================================================
       STRIPE KEYS
       ========================================================= */

    @Value("${stripe.publishable-key}")
    private String stripePublishableKey;

    @GetMapping("/stripe-key")
    public Map<String, String> getStripePublishableKey() {
        return Map.of("publishableKey", stripePublishableKey);
    }

    /* =========================================================
       CREATE PAYMENT
       ========================================================= */

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @RequestBody CreatePaymentRequest request) {

        PaymentResponse resp = paymentService.createPaymentIntent(request);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/intent")
    public ResponseEntity<PaymentResponse> createIntent(
            @RequestBody CreatePaymentRequest request) {

        PaymentResponse response = paymentService.createPaymentIntent(request);
        return ResponseEntity.ok(response);
    }

    /* =========================================================
       CONFIRM PAYMENT
       ========================================================= */

    @PostMapping("/confirm")
    public ResponseEntity<Payment> confirmPayment(
            @RequestBody ConfirmPaymentRequest request) {

        Payment payment = paymentService.confirmPayment(request);
        return ResponseEntity.ok(payment);
    }


    // POST /payments/refund/{bookingId}
    @PostMapping("/refund/{bookingId}")
    public ResponseEntity<Payment> refundDeposit(
            @PathVariable Long bookingId,
            @RequestHeader("Authorization") String authHeader) {

        String token = authHeader.substring(7); // remove "Bearer "
        Long ownerId = jwtUtil.getUserIdFromToken(token);

        Payment payment = paymentService.refundDeposit(bookingId, ownerId);
        return ResponseEntity.ok(payment);
    }
}
