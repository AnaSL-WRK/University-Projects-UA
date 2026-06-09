package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.tqs.tocanet.sportequipmentrenting.model.*;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.NotificationType;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPENotificationRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private SPENotificationRepository notificationRepo;

    @Mock
    private SPEUserRepository userRepo;

    @InjectMocks
    private NotificationService notificationService;

    private User owner;
    private User renter;
    private Equipment equipment;
    private Booking booking;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(10L);
        owner.setName("owner1");

        renter = new User();
        renter.setId(20L);
        renter.setName("renter1");

        equipment = new Equipment();
        equipment.setId(100L);
        equipment.setName("Bola de Futebol");
        equipment.setOwnerId(owner.getId());

        booking = new Booking();
        booking.setId(200L);
        booking.setEquipment(equipment);
        booking.setRenter(renter);
        booking.setStartDate(LocalDate.of(2025, 1, 1));
        booking.setEndDate(LocalDate.of(2025, 1, 2));
    }

    @Test
    void notifyOwnerBookingCreated_savesNotificationForOwner() {
        when(userRepo.findById(owner.getId())).thenReturn(Optional.of(owner));

        notificationService.notifyOwnerBookingCreated(booking);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());

        Notification saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo(owner);
        assertThat(saved.getType()).isEqualTo(NotificationType.BOOKING_CREATED_FOR_OWNER);
        assertThat(saved.getBooking()).isEqualTo(booking);
        assertThat(saved.getEquipment()).isEqualTo(equipment);
        assertThat(saved.getTitle()).isNotBlank();
        assertThat(saved.getMessage()).contains("Novo pedido de reserva");
        assertThat(saved.isRead()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void notifyOwnerBookingCancelled_savesNotificationForOwner() {
        when(userRepo.findById(owner.getId())).thenReturn(Optional.of(owner));

        notificationService.notifyOwnerBookingCancelled(booking);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());

        Notification saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo(owner);
        assertThat(saved.getType()).isEqualTo(NotificationType.BOOKING_CANCELLED_FOR_OWNER);
        assertThat(saved.getBooking()).isEqualTo(booking);
        assertThat(saved.getEquipment()).isEqualTo(equipment);
        assertThat(saved.getTitle()).contains("Reserva cancelada");
        assertThat(saved.isRead()).isFalse();
    }

    @Test
    void notifyUserBookingStatusChanged_savesNotificationForRenter() {
        notificationService.notifyUserBookingStatusChanged(booking);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());

        Notification saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo(renter);
        assertThat(saved.getType()).isEqualTo(NotificationType.BOOKING_STATUS_CHANGED_FOR_USER);
        assertThat(saved.getBooking()).isEqualTo(booking);
        assertThat(saved.getEquipment()).isEqualTo(equipment);
        assertThat(saved.getTitle()).isNotBlank();
        assertThat(saved.getMessage()).contains("O estado da tua reserva");
    }

    @Test
    void notifyUsersEquipmentEdited_savesNotificationForEachBookingRenter() {
        Booking b1 = new Booking();
        b1.setId(1L);
        b1.setEquipment(equipment);
        b1.setRenter(renter);

        User renter2 = new User();
        renter2.setId(30L);
        renter2.setName("renter2");

        Booking b2 = new Booking();
        b2.setId(2L);
        b2.setEquipment(equipment);
        b2.setRenter(renter2);

        notificationService.notifyUsersEquipmentEdited(equipment, List.of(b1, b2));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo, times(2)).save(captor.capture());

        List<Notification> saved = captor.getAllValues();
        assertThat(saved).hasSize(2);

        assertThat(saved)
                .extracting(Notification::getRecipient)
                .containsExactlyInAnyOrder(renter, renter2);

        assertThat(saved)
                .allMatch(n ->
                        "Equipamento atualizado".equals(n.getTitle())
                                && n.getMessage().contains(equipment.getName())
                                && !n.isRead()
                );
    }

    @Test
    void notifyOwnerBookingFeedback_savesNotificationForOwner() {
        when(userRepo.findById(owner.getId())).thenReturn(Optional.of(owner));
        booking.setRating(5);
        booking.setFeedbackComment("Excelente equipamento!");

        notificationService.notifyOwnerBookingFeedback(booking);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());

        Notification saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo(owner);
        assertThat(saved.getType()).isEqualTo(NotificationType.BOOKING_FEEDBACK_FOR_OWNER);
        assertThat(saved.getBooking()).isEqualTo(booking);
        assertThat(saved.getEquipment()).isEqualTo(equipment);
        assertThat(saved.getTitle()).contains("feedback");
        assertThat(saved.getMessage()).contains("5/5");
        assertThat(saved.isRead()).isFalse();
    }

    // =====================================================
    // TESTES PARA notifyUserBookingCancelledNoPayment
    // =====================================================

    @Test
    void notifyUserBookingCancelledNoPayment_savesNotificationForRenter() {
        notificationService.notifyUserBookingCancelledNoPayment(booking);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());

        Notification saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo(renter);
        assertThat(saved.getType())
                .isEqualTo(NotificationType.BOOKING_CANCELLED_NO_PAYMENT_FOR_USER);
        assertThat(saved.getBooking()).isEqualTo(booking);
        assertThat(saved.getEquipment()).isEqualTo(equipment);
        assertThat(saved.getTitle()).contains("Reserva cancelada");
        assertThat(saved.getMessage()).contains(equipment.getName());
        assertThat(saved.isRead()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void notifyUserBookingCancelledNoPayment_doesNothingWhenRenterOrEquipmentNull() {
        Booking b = new Booking();
        b.setId(300L);

        // renter null
        b.setEquipment(equipment);
        notificationService.notifyUserBookingCancelledNoPayment(b);

        // equipment null
        b.setRenter(renter);
        b.setEquipment(null);
        notificationService.notifyUserBookingCancelledNoPayment(b);

        verify(notificationRepo, never()).save(any());
    }
}
