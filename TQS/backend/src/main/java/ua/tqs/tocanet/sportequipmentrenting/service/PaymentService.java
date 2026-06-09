package ua.tqs.tocanet.sportequipmentrenting.service;

import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.ConfirmPaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreatePaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.PaymentResponse;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PaymentService {

    private final SPEBookingRepository bookingRepository;
    private final SPEPaymentRepository paymentRepository;
    private final NotificationService notificationService;

    @Value("${stripe.secret-key}")
    private String stripeSecretKey;

    public PaymentService(SPEBookingRepository bookingRepository,
                          SPEPaymentRepository paymentRepository,
                          NotificationService notificationService) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.notificationService = notificationService;
    }

    @PostConstruct
    public void initStripe() {
        com.stripe.Stripe.apiKey = stripeSecretKey;
    }

    /* =========================================================
       CREATE PAYMENT INTENT
       ========================================================= */

    @Transactional
    public PaymentResponse createPaymentIntent(CreatePaymentRequest req) {

        if (req.getBookingId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bookingId is required");
        }
        if (req.getAmountCents() == null || req.getAmountCents() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amountCents must be positive");
        }

        Booking booking = bookingRepository.findById(req.getBookingId())
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Booking not found with id: " + req.getBookingId()
            ));

        try {
            Map<String, Object> params = new HashMap<>();
            params.put("amount", req.getAmountCents());
            params.put("currency", req.getCurrency() != null ? req.getCurrency() : "eur");
            params.put("automatic_payment_methods", Map.of("enabled", true));

            Map<String, String> metadata = new HashMap<>();
            metadata.put("bookingId", String.valueOf(booking.getId()));
            if (booking.getEquipment() != null) {
                metadata.put("equipmentId", String.valueOf(booking.getEquipment().getId()));
                if (booking.getEquipment().getOwnerId() != null) {
                    metadata.put("ownerId", String.valueOf(booking.getEquipment().getOwnerId()));
                }
            }
            if (booking.getRenter() != null && booking.getRenter().getId() != null) {
                metadata.put("renterId", String.valueOf(booking.getRenter().getId()));
            }
            params.put("metadata", metadata);

            PaymentIntent intent = PaymentIntent.create(params);

            Payment payment = new Payment();
            payment.setBooking(booking);
            payment.setAmountCents(req.getAmountCents());
            payment.setCurrency(req.getCurrency() != null ? req.getCurrency() : "eur");
            payment.setStripePaymentIntentId(intent.getId());
            payment.setStatus(PaymentStatus.PENDING);
            paymentRepository.save(payment);

            return new PaymentResponse(intent.getClientSecret());

        } catch (StripeException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Error creating payment intent: " + e.getMessage()
            );
        }
    }

    /* =========================================================
       CONFIRM PAYMENT
       ========================================================= */

    @Transactional
    public Payment confirmPayment(ConfirmPaymentRequest request) {

        if (request.getBookingId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bookingId is required");
        }
        if (request.getAmountCents() == null || request.getAmountCents() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amountCents must be positive");
        }
        if (request.getPaymentIntentId() == null || request.getPaymentIntentId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "paymentIntentId is required");
        }

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Booking not found"
                ));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking is not pending, cannot confirm payment"
            );
        }

        Payment payment = paymentRepository
                .findByStripePaymentIntentId(request.getPaymentIntentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment record not found for this paymentIntentId"
                ));

        if (!payment.getBooking().getId().equals(booking.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment does not belong to this booking"
            );
        }

        if (!request.getAmountCents().equals(payment.getAmountCents())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Amount mismatch between request and stored payment"
            );
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.save(payment);

        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        return payment;
    }

    /* =========================================================
       REFUND DEPOSIT (Stripe Refund)
       ========================================================= */

    @Transactional
    public Payment refundDeposit(Long bookingId, Long ownerId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"
                        )
                );

        if (booking.getEquipment() == null ||
            booking.getEquipment().getOwnerId() == null ||
            !booking.getEquipment().getOwnerId().equals(ownerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to refund this deposit"
            );
        }

        if (booking.getStatus() != BookingStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Deposit can only be refunded if booking is CANCELLED"
            );
        }

        Payment payment = paymentRepository.findByBooking(booking)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Deposit payment not found"
                        )
                );

        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Deposit already refunded"
            );
        }

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is not in a refundable state"
            );
        }

        // 🔹 Reembolso real via Stripe
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("payment_intent", payment.getStripePaymentIntentId());
            Refund.create(params);

        } catch (StripeException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Stripe refund failed: " + e.getMessage()
            );
        }

        // 🔹 Atualizar estado local após Stripe confirmar
        payment.setStatus(PaymentStatus.CANCELLED);
        return paymentRepository.save(payment);
    }

    /* =========================================================
       EXPIRE OLD PENDING PAYMENTS
       ========================================================= */

    @Scheduled(fixedDelay = 5 * 60 * 1000L)
    @Transactional
    public void expireOldPendingPayments() {

        LocalDateTime cutoff = LocalDateTime.now().minusHours(1);

        List<Payment> oldPendings =
                paymentRepository.findByStatusAndCreatedAtBefore(
                        PaymentStatus.PENDING,
                        cutoff
                );

        for (Payment payment : oldPendings) {
            Booking booking = payment.getBooking();
            if (booking != null && booking.getStatus() == BookingStatus.PENDING) {
                booking.setStatus(BookingStatus.CANCELLED);
                bookingRepository.save(booking);

                notificationService.notifyUserBookingCancelledNoPayment(booking);
            }

            payment.setStatus(PaymentStatus.EXPIRED);
            paymentRepository.save(payment);
        }
    }
}
