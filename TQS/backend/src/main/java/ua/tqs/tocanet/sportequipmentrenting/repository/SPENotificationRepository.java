package ua.tqs.tocanet.sportequipmentrenting.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ua.tqs.tocanet.sportequipmentrenting.model.Notification;

import java.util.List;

public interface SPENotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipient_IdOrderByCreatedAtDesc(Long userId);

    List<Notification> findByRecipient_IdAndReadFalseOrderByCreatedAtDesc(Long userId);
}
