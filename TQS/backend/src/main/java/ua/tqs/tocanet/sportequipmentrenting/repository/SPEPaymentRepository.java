package ua.tqs.tocanet.sportequipmentrenting.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;

public interface SPEPaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByStripePaymentIntentId(String id);

    boolean existsByStripePaymentIntentId(String id);

    List<Payment> findByStatusAndCreatedAtBefore(
            PaymentStatus status,
            LocalDateTime before
    );

    // Necessário para obter o pagamento (caução) associado à reserva
    Optional<Payment> findByBooking(Booking booking);
}
