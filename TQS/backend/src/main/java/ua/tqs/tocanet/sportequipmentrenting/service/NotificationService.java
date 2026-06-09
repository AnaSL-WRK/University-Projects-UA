package ua.tqs.tocanet.sportequipmentrenting.service;

import org.springframework.stereotype.Service;
import ua.tqs.tocanet.sportequipmentrenting.model.*;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.NotificationType;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPENotificationRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final SPENotificationRepository notificationRepo;
    private final SPEUserRepository userRepo;

    public NotificationService(SPENotificationRepository notificationRepo,
                               SPEUserRepository userRepo) {
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
    }

    // ================= OWNER =================

    // um user faz um booking -> notificar owner
    public void notifyOwnerBookingCreated(Booking booking) {
        Equipment eq = booking.getEquipment();

        User owner = userRepo.findById(eq.getOwnerId()).orElse(null);
        if (owner == null) return;

        Notification n = new Notification();
        n.setRecipient(owner);
        n.setType(NotificationType.BOOKING_CREATED_FOR_OWNER);
        n.setBooking(booking);
        n.setEquipment(eq);
        n.setTitle("Novo pedido de reserva");
        n.setMessage(String.format(
                "Novo pedido de reserva para '%s' de %s a %s pelo utilizador %s.",
                eq.getName(),
                booking.getStartDate(),
                booking.getEndDate(),
                booking.getRenter().getName()
        ));
        n.setCreatedAt(LocalDateTime.now());
        n.setRead(false);

        notificationRepo.save(n);
    }

    // um user cancela reserva -> notificar owner
    public void notifyOwnerBookingCancelled(Booking booking) {
        Equipment eq = booking.getEquipment();

        User owner = userRepo.findById(eq.getOwnerId()).orElse(null);
        if (owner == null) return;

        Notification n = new Notification();
        n.setRecipient(owner);
        n.setType(NotificationType.BOOKING_CANCELLED_FOR_OWNER);
        n.setBooking(booking);
        n.setEquipment(eq);
        n.setTitle("Reserva cancelada");
        n.setMessage(String.format(
                "O utilizador %s cancelou a reserva de '%s' (%s a %s).",
                booking.getRenter().getName(),
                eq.getName(),
                booking.getStartDate(),
                booking.getEndDate()
        ));
        n.setCreatedAt(LocalDateTime.now());
        n.setRead(false);

        notificationRepo.save(n);
    }

    // um user deixa feedback -> notificar owner
    public void notifyOwnerBookingFeedback(Booking booking) {
        Equipment eq = booking.getEquipment();
        if (eq == null) {
            return;
        }

        // owner
        User owner = userRepo.findById(eq.getOwnerId()).orElse(null);
        if (owner == null) {
            return;
        }

        Notification n = new Notification();
        n.setRecipient(owner);
        n.setType(NotificationType.BOOKING_FEEDBACK_FOR_OWNER);
        n.setEquipment(eq);
        n.setBooking(booking);

        String renterName = booking.getRenter() != null
                ? booking.getRenter().getName()
                : "Um utilizador";

        Integer rating = booking.getRating();           
        String comment = booking.getFeedbackComment(); 

        n.setTitle("Novo feedback recebido");
        n.setMessage(
            String.format(
                "%s deixou um feedback de %s/5 para o equipamento \"%s\".%s",
                renterName,
                rating != null ? rating : "0",
                eq.getName(),
                (comment != null && !comment.isBlank())
                    ? " Comentário: \"" + comment + "\""
                    : ""
            )
        );

        n.setCreatedAt(java.time.LocalDateTime.now());
        n.setRead(false);

        notificationRepo.save(n);
    }

    // ================= USER =================

    // booking aprovado / recusado -> notificar user
    public void notifyUserBookingStatusChanged(Booking booking) {
        User renter = booking.getRenter();
        Equipment eq = booking.getEquipment();

        Notification n = new Notification();
        n.setRecipient(renter);
        n.setType(NotificationType.BOOKING_STATUS_CHANGED_FOR_USER);
        n.setBooking(booking);
        n.setEquipment(eq);
        n.setTitle("Estado da reserva atualizado");
        n.setMessage(String.format(
                "O estado da tua reserva #%d para '%s' foi atualizado para %s.",
                booking.getId(),
                eq.getName(),
                booking.getStatus()
        ));
        n.setCreatedAt(LocalDateTime.now());
        n.setRead(false);

        notificationRepo.save(n);
    }

    // equipamento editado com bookings ativos -> notificar todos users com booking ativo
    public void notifyUsersEquipmentEdited(Equipment equipment, List<Booking> bookings) {
        for (Booking b : bookings) {
            Notification n = new Notification();
            n.setRecipient(b.getRenter());
            n.setType(NotificationType.EQUIPMENT_EDITED_WITH_ACTIVE_BOOKING_FOR_USER);
            n.setBooking(b);
            n.setEquipment(equipment);
            n.setTitle("Equipamento atualizado");
            n.setMessage(
                    "O equipamento \"" + equipment.getName() +
                    "\" em que tens uma reserva ativa foi atualizado pelo owner."
            );
            n.setCreatedAt(LocalDateTime.now());
            n.setRead(false);

            notificationRepo.save(n);
        }
    }

    public void notifyUserBookingCancelledNoPayment(Booking booking) {
        User renter = booking.getRenter();
        Equipment eq = booking.getEquipment();

        if (renter == null || eq == null) {
            return;
        }

        Notification n = new Notification();
        n.setRecipient(renter);
        n.setType(NotificationType.BOOKING_CANCELLED_NO_PAYMENT_FOR_USER);
        n.setBooking(booking);
        n.setEquipment(eq);

        n.setTitle("Reserva cancelada por falta de pagamento");
        n.setMessage(String.format(
                "A tua reserva #%d para o equipamento '%s' foi cancelada porque o pagamento não foi concluído dentro do prazo de 1 hora.",
                booking.getId(),
                eq.getName()
        ));
        n.setCreatedAt(java.time.LocalDateTime.now());
        n.setRead(false);

        notificationRepo.save(n);
    }

}
