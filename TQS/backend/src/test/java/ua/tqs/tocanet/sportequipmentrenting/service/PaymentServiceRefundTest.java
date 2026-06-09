package ua.tqs.tocanet.sportequipmentrenting.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;

import com.stripe.exception.StripeException;
import com.stripe.model.Refund;

@ExtendWith(MockitoExtension.class)
class PaymentServiceRefundTest {

    @Mock
    private SPEBookingRepository bookingRepository;

    @Mock
    private SPEPaymentRepository paymentRepository;

    @Mock
    private NotificationService notificationService;

    private PaymentService paymentService;

    @BeforeEach
    void setup() {
        paymentService = new PaymentService(
                bookingRepository,
                paymentRepository,
                notificationService
        );
    }

    @Test
    void refundDeposit_success_whenCancelledAndOwnerAndPaymentSuccess() throws Exception {

        Long bookingId = 1L;
        Long ownerId = 10L;

        Equipment equipment = new Equipment();
        equipment.setOwnerId(ownerId);

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setEquipment(equipment);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setStripePaymentIntentId("pi_test_123");

        when(bookingRepository.findById(bookingId))
                .thenReturn(Optional.of(booking));

        when(paymentRepository.findByBooking(booking))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // 🔹 Mock estático do Stripe Refund
        try (MockedStatic<Refund> refundMock = mockStatic(Refund.class)) {
            refundMock.when(() -> Refund.create(anyMap()))
                      .thenReturn(mock(Refund.class));

            Payment result = paymentService.refundDeposit(bookingId, ownerId);

            assertEquals(PaymentStatus.CANCELLED, result.getStatus());
        }
    }

    @Test
    void refundDeposit_fails_whenBookingNotCancelled() {

        Long ownerId = 10L;

        Equipment equipment = new Equipment();
        equipment.setOwnerId(ownerId);

        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setEquipment(equipment);

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.refundDeposit(1L, ownerId)
        );

        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void refundDeposit_fails_whenOwnerMismatch() {

        Equipment equipment = new Equipment();
        equipment.setOwnerId(99L);

        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setEquipment(equipment);

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.refundDeposit(1L, 10L)
        );

        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    void refundDeposit_fails_whenPaymentNotSuccess() {

        Equipment equipment = new Equipment();
        equipment.setOwnerId(10L);

        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setEquipment(equipment);

        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PENDING);

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));
        when(paymentRepository.findByBooking(booking))
                .thenReturn(Optional.of(payment));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.refundDeposit(1L, 10L)
        );

        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    void refundDeposit_fails_whenStripeRefundFails() throws Exception {
        Equipment equipment = new Equipment();
        equipment.setOwnerId(10L);

        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setEquipment(equipment);

        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setStripePaymentIntentId("pi_fail");

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(paymentRepository.findByBooking(booking)).thenReturn(Optional.of(payment));

        try (MockedStatic<Refund> refundMock = mockStatic(Refund.class)) {
            // Em vez de new StripeException(...), usamos um mock:
            StripeException se = mock(StripeException.class);
            refundMock.when(() -> Refund.create(anyMap())).thenThrow(se);

            ResponseStatusException ex = assertThrows(
                    ResponseStatusException.class,
                    () -> paymentService.refundDeposit(1L, 10L)
            );
            assertEquals(502, ex.getStatusCode().value()); // BAD_GATEWAY conforme o serviço
        }
    }

}
