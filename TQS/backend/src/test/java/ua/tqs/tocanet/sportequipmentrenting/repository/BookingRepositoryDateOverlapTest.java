package ua.tqs.tocanet.sportequipmentrenting.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class BookingRepositoryDateOverlapTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private SPEBookingRepository bookingRepository;

    private Equipment equipment;
    private User renter;

    @BeforeEach
    void setUp() {
        // Criar um Equipment completo (campos mínimos obrigatórios)
        equipment = new Equipment(
                "Bicicleta BTT",
                "BTT iniciante",
                EquipmentCategory.CYCLING,
                new BigDecimal("5.00"),
                EquipmentAvailability.AVAILABLE,
                EquipmentCondition.EXCELLENT,
                "Trek",
                "X-Caliber",
                "M",
                101L, // ownerId
                District.AVEIRO
        );
        em.persist(equipment);

        renter = new User();
        renter.setName("Tiago");
        renter.setEmail("tiago@test.example");
        renter.setPassword("testpass"); // Add this line
        em.persist(renter);

        // Reserva existente: 2025-05-05 a 2025-05-10 (CONFIRMED)
        Booking existing = new Booking();
        existing.setEquipment(equipment);
        existing.setRenter(renter);
        existing.setStartDate(LocalDate.of(2025, 5, 5));
        existing.setEndDate(LocalDate.of(2025, 5, 10));
        existing.setStatus(BookingStatus.CONFIRMED);
        em.persist(existing);

        em.flush();
        em.clear();
    }

    private boolean overlaps(LocalDate start, LocalDate end) {
        return bookingRepository.existsOverlappingBooking(
                equipment.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                start, end
        );
    }

    @Nested
    @DisplayName("Casos que DEVEM dar conflito")
    class OverlapTrue {

        @Test
        void totalmenteDentro() {
            assertThat(overlaps(LocalDate.of(2025,5,6), LocalDate.of(2025,5,8))).isTrue();
        }

        @Test
        void contemAReserva() {
            assertThat(overlaps(LocalDate.of(2025,5,4), LocalDate.of(2025,5,12))).isTrue();
        }

        @Test
        void tocaNoFim_Inclusivo() {
            assertThat(overlaps(LocalDate.of(2025,5,10), LocalDate.of(2025,5,15))).isTrue();
        }

        @Test
        void tocaNoInicio_Inclusivo() {
            assertThat(overlaps(LocalDate.of(2025,5,1), LocalDate.of(2025,5,5))).isTrue();
        }

        @Test
        void umDiaDentro() {
            assertThat(overlaps(LocalDate.of(2025,5,7), LocalDate.of(2025,5,7))).isTrue();
        }

        @Test
        void igualAoIntervalo() {
            assertThat(overlaps(LocalDate.of(2025,5,5), LocalDate.of(2025,5,10))).isTrue();
        }
    }

    @Nested
    @DisplayName("Casos que NÃO devem dar conflito")
    class OverlapFalse {

        @Test
        void completamenteAntes() {
            assertThat(overlaps(LocalDate.of(2025,5,1), LocalDate.of(2025,5,4))).isFalse();
        }

        @Test
        void completamenteDepois() {
            assertThat(overlaps(LocalDate.of(2025,5,11), LocalDate.of(2025,5,20))).isFalse();
        }

        @Test
        void umDiaAntes() {
            assertThat(overlaps(LocalDate.of(2025,5,4), LocalDate.of(2025,5,4))).isFalse();
        }

        @Test
        void umDiaDepois() {
            assertThat(overlaps(LocalDate.of(2025,5,11), LocalDate.of(2025,5,11))).isFalse();
        }
    }

    @Test
    @DisplayName("Reservas CANCELLED/PAST não bloqueiam; PENDING/CONFIRMED bloqueiam")
    void estadosAtivosVsInativos() {
        // adicionar uma reserva CANCELLED que sobrepõe -> não deve bloquear
        Booking cancelled = new Booking();
        cancelled.setEquipment(em.find(Equipment.class, equipment.getId()));
        cancelled.setRenter(em.find(User.class, renter.getId()));
        cancelled.setStartDate(LocalDate.of(2025,5,8));
        cancelled.setEndDate(LocalDate.of(2025,5,9));
        cancelled.setStatus(BookingStatus.CANCELLED);
        em.persist(cancelled);
        em.flush();

        // Consulta com ONLY PENDING/CONFIRMED -> CANCELLED não conta
        boolean conflict = bookingRepository.existsOverlappingBooking(
                equipment.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.of(2025,5,8),
                LocalDate.of(2025,5,9)
        );
        assertThat(conflict)
                .as("CANCELLED não deve bloquear")
                .isTrue(); // continua true por causa da reserva CONFIRMED base (5–10)

        // agora criar um equipamento “limpo” sem a CONFIRMED base, para isolar o efeito
        Equipment eq2 = new Equipment(
                "Prancha Surf", "Surf escola",
                EquipmentCategory.SURFING, new BigDecimal("9.99"),
                EquipmentAvailability.AVAILABLE, EquipmentCondition.GOOD,
                "Brand", "Model", "L", 202L, District.PORTO
        );
        em.persist(eq2);

        Booking bCancel = new Booking();
        bCancel.setEquipment(eq2);
        bCancel.setRenter(em.find(User.class, renter.getId()));
        bCancel.setStartDate(LocalDate.of(2025,5,8));
        bCancel.setEndDate(LocalDate.of(2025,5,9));
        bCancel.setStatus(BookingStatus.CANCELLED);
        em.persist(bCancel);
        em.flush();

        boolean conflictOnlyCancelled = bookingRepository.existsOverlappingBooking(
                eq2.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.of(2025,5,8),
                LocalDate.of(2025,5,9)
        );
        assertThat(conflictOnlyCancelled).isFalse();
    }
}
