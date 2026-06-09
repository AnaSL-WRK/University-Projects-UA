package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.*;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingServiceDateLogicTest {

    private SPEBookingRepository bookingRepository;
    private SPERepositoryJpa equipmentRepository;
    private SPEUserRepository userRepository;
    private NotificationService notificationService;

    private BookingService service;

    private Equipment eq;
    private User renter;

    @BeforeEach
    void init() {
        bookingRepository = mock(SPEBookingRepository.class);
        equipmentRepository = mock(SPERepositoryJpa.class);
        userRepository = mock(SPEUserRepository.class);
        notificationService = mock(NotificationService.class);

        service = new BookingService(bookingRepository, equipmentRepository, userRepository, notificationService);

        eq = new Equipment(
                "Patins", "Patins fitness",
                EquipmentCategory.OTHER, new BigDecimal("3.50"),
                EquipmentAvailability.AVAILABLE, EquipmentCondition.GOOD,
                "Oxelo", "Fit 3", "42",
                900L, District.BRAGA
        );

        eq.setId(55L);

        renter = new User();
        renter.setId(77L);
        renter.setName("Tomás");
        renter.setEmail("tomas@example.test");
    }

    private CreateBookingRequest req(Long eqId, Long userId, String start, String end) {
        CreateBookingRequest r = new CreateBookingRequest();
        r.setEquipmentId(eqId);
        r.setUserId(userId);
        r.setStartDate(start);
        r.setEndDate(end);
        return r;
    }

    @Test
    void createBooking_sucesso_quandoDisponivelESemConflito() {
        when(equipmentRepository.findById(55L)).thenReturn(Optional.of(eq));
        when(userRepository.findById(77L)).thenReturn(Optional.of(renter));
        when(bookingRepository.existsOverlappingBooking(eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.of(2025,5,6), LocalDate.of(2025,5,8)))
            .thenReturn(false);

        Booking saved = new Booking();
        saved.setId(999L);
        when(bookingRepository.save(any(Booking.class))).thenReturn(saved);

        Booking out = service.createBooking(req(55L, 77L, "2025-05-06", "2025-05-08"));

        assertThat(out.getId()).isEqualTo(999L);

        // ordem lógica: consulta overlap -> save -> notificação
        InOrder inOrder = inOrder(bookingRepository, notificationService);
        inOrder.verify(bookingRepository).existsOverlappingBooking(eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.of(2025,5,6), LocalDate.of(2025,5,8));
        inOrder.verify(bookingRepository).save(any(Booking.class));
        inOrder.verify(notificationService).notifyOwnerBookingCreated(any(Booking.class));
    }

    @Test
    void createBooking_conflict_quandoSobrepoe() {
        when(equipmentRepository.findById(55L)).thenReturn(Optional.of(eq));
        when(userRepository.findById(77L)).thenReturn(Optional.of(renter));
        when(bookingRepository.existsOverlappingBooking(eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.of(2025,5,5), LocalDate.of(2025,5,10)))
            .thenReturn(true);

        assertThatThrownBy(() ->
                service.createBooking(req(55L, 77L, "2025-05-05", "2025-05-10"))
        )
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("409");
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_badRequest_quandoFormatoInvalido() {
        when(equipmentRepository.findById(55L)).thenReturn(Optional.of(eq));
        when(userRepository.findById(77L)).thenReturn(Optional.of(renter));

        assertThatThrownBy(() ->
                service.createBooking(req(55L, 77L, "2025-13-40", "2025-05-10"))
        )
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("400");
    }

    @Test
    void createBooking_badRequest_quandoEndAntesDeStart() {
        when(equipmentRepository.findById(55L)).thenReturn(Optional.of(eq));
        when(userRepository.findById(77L)).thenReturn(Optional.of(renter));

        assertThatThrownBy(() ->
                service.createBooking(req(55L, 77L, "2025-05-10", "2025-05-09"))
        )
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("400");
    }

    @Test
    void createBooking_404_equipmentInexistente() {
        when(equipmentRepository.findById(123L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.createBooking(req(123L, 77L, "2025-05-06", "2025-05-08"))
        )
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("404");
    }

    @Test
    void createBooking_404_userInexistente() {
        when(equipmentRepository.findById(55L)).thenReturn(Optional.of(eq));
        when(userRepository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.createBooking(req(55L, 77L, "2025-05-06", "2025-05-08"))
        )
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("404");
    }

    @Test
    void createBooking_500_quandoEquipamentoNaoDisponivel() {
        eq.setAvailabilityStatus(EquipmentAvailability.UNAVAILABLE);
        when(equipmentRepository.findById(55L)).thenReturn(Optional.of(eq));
        when(userRepository.findById(77L)).thenReturn(Optional.of(renter));

        assertThatThrownBy(() ->
                service.createBooking(req(55L, 77L, "2025-05-06", "2025-05-08"))
        )
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("not available");

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void updatePastBookings_marcaConfirmedAntesDeHojeComoPast() {
        Booking b1 = new Booking();
        b1.setId(1L);
        b1.setStatus(BookingStatus.CONFIRMED);
        b1.setStartDate(LocalDate.now().minusDays(5));
        b1.setEndDate(LocalDate.now().minusDays(1));

        when(bookingRepository.findByStatusAndEndDateBefore(eq(BookingStatus.CONFIRMED), any(LocalDate.class)))
                .thenReturn(List.of(b1));

        service.updatePastBookings();

        ArgumentCaptor<List<Booking>> captor = ArgumentCaptor.forClass(List.class);
        verify(bookingRepository).saveAll(captor.capture());

        List<Booking> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getStatus()).isEqualTo(BookingStatus.PAST);
    }
}
