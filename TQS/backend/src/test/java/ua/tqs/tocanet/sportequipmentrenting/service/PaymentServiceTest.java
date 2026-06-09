package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.ConfirmPaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private SPEBookingRepository bookingRepository;

    @Mock
    private SPEPaymentRepository paymentRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PaymentService paymentService;

    // ----------------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------------

    private ConfirmPaymentRequest reqConfirm(Long bookingId, Long amount, String currency, String pi) {
        ConfirmPaymentRequest r = new ConfirmPaymentRequest();
        r.setBookingId(bookingId);
        r.setAmountCents(amount);
        r.setCurrency(currency);
        r.setPaymentIntentId(pi);
        return r;
    }

    // ----------------------------------------------------------------------
    // expireOldPendingPayments()
    // ----------------------------------------------------------------------

    @Test
    void whenOldPendingPaymentWithPendingBooking_thenBookingCancelled_PaymentExpired_andUserNotified() {
        // payment PENDING criado há mais de 1h
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(LocalDateTime.now().minusHours(2));

        Booking booking = new Booking();
        booking.setId(10L);
        booking.setStatus(BookingStatus.PENDING);

        User renter = new User();
        renter.setId(100L);
        renter.setName("Ana Renter");
        booking.setRenter(renter);

        Equipment eq = new Equipment();
        eq.setId(200L);
        eq.setName("Bola de Futebol");
        booking.setEquipment(eq);

        payment.setBooking(booking);

        when(paymentRepository.findByStatusAndCreatedAtBefore(
                eq(PaymentStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of(payment));

        // when
        paymentService.expireOldPendingPayments();

        // then
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals(PaymentStatus.EXPIRED, payment.getStatus());

        verify(bookingRepository).save(booking);
        verify(paymentRepository).save(payment);
        verify(notificationService).notifyUserBookingCancelledNoPayment(booking);
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void whenOldPendingPaymentButBookingNotPending_thenOnlyPaymentExpired_andNoNotification() {
        Payment payment = new Payment();
        payment.setId(2L);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(LocalDateTime.now().minusHours(3));

        Booking booking = new Booking();
        booking.setId(20L);
        booking.setStatus(BookingStatus.CONFIRMED); // já não está PENDING

        payment.setBooking(booking);

        when(paymentRepository.findByStatusAndCreatedAtBefore(
                eq(PaymentStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of(payment));

        // when
        paymentService.expireOldPendingPayments();

        // then
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(PaymentStatus.EXPIRED, payment.getStatus());

        verify(bookingRepository, never()).save(any(Booking.class));
        verify(paymentRepository).save(payment);
        verifyNoInteractions(notificationService);
    }

    @Test
    void whenNoOldPendingPayments_thenNothingHappens() {
        when(paymentRepository.findByStatusAndCreatedAtBefore(
                eq(PaymentStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(Collections.emptyList());

        paymentService.expireOldPendingPayments();

        verify(bookingRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(notificationService);
    }

    // ----------------------------------------------------------------------
    // confirmPayment()
    // ----------------------------------------------------------------------

    @Test
    void confirmPayment_happyPath_createsSuccessPaymentAndConfirmsBooking() {
        Long bookingId = 10L;
        Long amountCents = 1500L;
        String currency = "eur";
        String piId = "pi_123";

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus(BookingStatus.PENDING);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmountCents(amountCents);
        payment.setCurrency(currency);
        payment.setStripePaymentIntentId(piId);
        payment.setStatus(PaymentStatus.PENDING);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(paymentRepository.findByStripePaymentIntentId(piId)).thenReturn(Optional.of(payment));

        ConfirmPaymentRequest request = reqConfirm(bookingId, amountCents, currency, piId);

        // when
        Payment result = paymentService.confirmPayment(request);

        // then
        assertSame(payment, result);
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        verify(paymentRepository).save(payment);
        verify(bookingRepository).save(booking);
        verifyNoInteractions(notificationService);
    }

    @Test
    void confirmPayment_whenBookingNotFound_throwsNotFound() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        ConfirmPaymentRequest request = reqConfirm(99L, 1000L, "eur", "pi_xxx");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(request)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Booking not found"));
    }

    @Test
    void confirmPayment_whenBookingNotPending_throwsConflict() {
        Long bookingId = 12L;

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus(BookingStatus.CONFIRMED); // não está PENDING

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        ConfirmPaymentRequest request = reqConfirm(bookingId, 1000L, "eur", "pi_yyy");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().contains("not pending"));
    }

    @Test
    void confirmPayment_whenPaymentNotFound_throwsNotFound() {
        Long bookingId = 13L;

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus(BookingStatus.PENDING);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(paymentRepository.findByStripePaymentIntentId("pi_missing"))
                .thenReturn(Optional.empty());

        ConfirmPaymentRequest request = reqConfirm(bookingId, 1000L, "eur", "pi_missing");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(request)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Payment record not found"));
    }

    @Test
    void confirmPayment_whenPaymentBelongsToOtherBooking_throwsConflict() {
        Long bookingId = 14L;
        Long otherBookingId = 99L;
        String piId = "pi_other";

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus(BookingStatus.PENDING);

        Booking otherBooking = new Booking();
        otherBooking.setId(otherBookingId);
        otherBooking.setStatus(BookingStatus.PENDING);

        Payment payment = new Payment();
        payment.setBooking(otherBooking);
        payment.setAmountCents(1000L);
        payment.setCurrency("eur");
        payment.setStripePaymentIntentId(piId);
        payment.setStatus(PaymentStatus.PENDING);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(paymentRepository.findByStripePaymentIntentId(piId))
                .thenReturn(Optional.of(payment));

        ConfirmPaymentRequest request = reqConfirm(bookingId, 1000L, "eur", piId);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().contains("does not belong to this booking"));
    }

    @Test
    void confirmPayment_whenAmountMismatch_throwsBadRequest() {
        Long bookingId = 15L;
        String piId = "pi_amount";

        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setStatus(BookingStatus.PENDING);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmountCents(2000L);
        payment.setCurrency("eur");
        payment.setStripePaymentIntentId(piId);
        payment.setStatus(PaymentStatus.PENDING);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(paymentRepository.findByStripePaymentIntentId(piId))
                .thenReturn(Optional.of(payment));

        ConfirmPaymentRequest request = reqConfirm(bookingId, 1000L, "eur", piId); // 1000 != 2000

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Amount mismatch"));
    }

    @Test
    void confirmPayment_whenBookingIdNull_throwsBadRequest() {
        ConfirmPaymentRequest request = reqConfirm(null, 1000L, "eur", "pi_123");
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(request)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("bookingId is required"));
    }

    @Test
    void confirmPayment_whenAmountInvalid_throwsBadRequest() {
        ConfirmPaymentRequest reqZero = reqConfirm(1L, 0L, "eur", "pi_1");
        ConfirmPaymentRequest reqNeg  = reqConfirm(1L, -10L, "eur", "pi_2");
        ConfirmPaymentRequest reqNull = reqConfirm(1L, null, "eur", "pi_3");

        ResponseStatusException ex1 = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(reqZero)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        ResponseStatusException ex2 = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(reqNeg)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());

        ResponseStatusException ex3 = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(reqNull)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex3.getStatusCode());
    }

    @Test
    void confirmPayment_whenPaymentIntentIdMissing_throwsBadRequest() {
        ConfirmPaymentRequest reqBlank = reqConfirm(1L, 1000L, "eur", " ");
        ConfirmPaymentRequest reqNull  = reqConfirm(1L, 1000L, "eur", null);

        ResponseStatusException ex1 = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(reqBlank)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        ResponseStatusException ex2 = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(reqNull)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());
    }
}
