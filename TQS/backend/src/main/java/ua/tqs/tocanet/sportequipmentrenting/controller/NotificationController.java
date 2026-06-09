package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import ua.tqs.tocanet.sportequipmentrenting.model.Notification;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPENotificationRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.util.List;

@RestController
@RequestMapping("/users")
public class NotificationController {

    private final SPENotificationRepository notificationRepo;
    private final SPEUserRepository userRepo;

    public NotificationController(SPENotificationRepository notificationRepo,
                                  SPEUserRepository userRepo) {
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
    }

    //GET /users/{id}/notifications?unreadOnly=true|false
    @GetMapping("/{userId}/notifications")
    public ResponseEntity<List<Notification>> getUserNotifications(
            @PathVariable Long userId,
            @RequestParam(name = "unreadOnly", defaultValue = "false") boolean unreadOnly
    ) {
        // garantir que o user existe
        userRepo.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with id: " + userId)
                );

        List<Notification> list = unreadOnly
                ? notificationRepo.findByRecipient_IdAndReadFalseOrderByCreatedAtDesc(userId)
                : notificationRepo.findByRecipient_IdOrderByCreatedAtDesc(userId);

        return ResponseEntity.ok(list);
    }
}
