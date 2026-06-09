package ua.tqs.tocanet.sportequipmentrenting.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.ConfirmPaymentRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.*;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false) // <<< CORREÇÃO CRÍTICA
class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private SPEBookingRepository bookingRepository;

    @Autowired
    private SPEPaymentRepository paymentRepository;

    @Autowired
    private SPERepositoryJpa equipmentRepository;

    @Autowired
    private SPEUserRepository userRepository;

    // --------------------------------------------------
    // Helper: cria booking PENDING válida
    // --------------------------------------------------
    private Booking newPendingBooking() {
        User renter = new User();
        renter.setName("Renter Test");
        renter.setEmail("renter@test.com");
        renter.setPassword("x");
        renter.setRenter(true);
        renter = userRepository.save(renter);

        Equipment eq = new Equipment(
                "Bola",
                "Bola de teste",
                EquipmentCategory.FOOTBALL,
                new BigDecimal("5.00"),
                "Nike",
                "X",
                "M",
                1L,
                District.AVEIRO
        );
        eq = equipmentRepository.save(eq);

        Booking b = new Booking();
        b.setRenter(renter);
        b.setEquipment(eq);
        b.setStatus(BookingStatus.PENDING);
        b.setStartDate(LocalDate.now().plusDays(1));
        b.setEndDate(LocalDate.now().plusDays(2));

        return bookingRepository.save(b);
    }

    // --------------------------------------------------
    // TESTE PRINCIPAL
    // --------------------------------------------------
    @Test
    void confirmPayment_happyPath_returns200_andUpdatesEntities() throws Exception {

        Booking booking = newPendingBooking();

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmountCents(1500L);
        payment.setCurrency("eur");
        payment.setStripePaymentIntentId("pi_test_123");
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.save(payment);

        ConfirmPaymentRequest req = new ConfirmPaymentRequest();
        req.setBookingId(booking.getId());
        req.setAmountCents(1500L);
        req.setCurrency("eur");
        req.setPaymentIntentId("pi_test_123");

        mvc.perform(post("/payments/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        Booking updatedBooking =
                bookingRepository.findById(booking.getId()).orElseThrow();
        Payment updatedPayment =
                paymentRepository.findByStripePaymentIntentId("pi_test_123").orElseThrow();

        assertThat(updatedBooking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(updatedPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }
}
