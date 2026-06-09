package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.service.EquipmentService;
import ua.tqs.tocanet.sportequipmentrenting.service.NotificationService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EquipmentControllerActivationTest {

    private SPERepositoryJpa repo;
    private EquipmentService service;
    private SPEBookingRepository bookingRepository;
    private NotificationService notificationService;

    private EquipmentController controller;

    @BeforeEach
    void setup() {
        repo = Mockito.mock(SPERepositoryJpa.class);
        service = Mockito.mock(EquipmentService.class);
        bookingRepository = Mockito.mock(SPEBookingRepository.class);
        notificationService = Mockito.mock(NotificationService.class);

        controller = new EquipmentController(
                repo,
                service,
                bookingRepository,
                notificationService
        );
    }

    @Test
    void activateItem_setsAvailabilityToAvailable() {
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setAvailabilityStatus(EquipmentAvailability.UNAVAILABLE);

        when(repo.findById(1L)).thenReturn(Optional.of(eq));
        when(repo.save(any(Equipment.class))).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<Equipment> response =
                controller.setActive(1L, true);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                EquipmentAvailability.AVAILABLE,
                response.getBody().getAvailabilityStatus()
        );

        verify(repo).findById(1L);
        verify(repo).save(eq);
    }

    @Test
    void deactivateItem_setsAvailabilityToUnavailable() {
        Equipment eq = new Equipment();
        eq.setId(2L);
        eq.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);

        when(repo.findById(2L)).thenReturn(Optional.of(eq));
        when(repo.save(any(Equipment.class))).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<Equipment> response =
                controller.setActive(2L, false);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                EquipmentAvailability.UNAVAILABLE,
                response.getBody().getAvailabilityStatus()
        );

        verify(repo).findById(2L);
        verify(repo).save(eq);
    }

    @Test
    void setActive_itemDoesNotExist_returns404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.setActive(99L, true)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Equipment not found"));

        verify(repo).findById(99L);
        verify(repo, never()).save(any());
    }

    @Test
    void activateItem_whenAlreadyAvailable_keepsState() {
        Equipment eq = new Equipment();
        eq.setId(3L);
        eq.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);

        when(repo.findById(3L)).thenReturn(Optional.of(eq));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<Equipment> response =
                controller.setActive(3L, true);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
                EquipmentAvailability.AVAILABLE,
                response.getBody().getAvailabilityStatus()
        );

        verify(repo).save(eq);
    }

    @Test
    void deactivateItem_whenAlreadyUnavailable_keepsState() {
        Equipment eq = new Equipment();
        eq.setId(4L);
        eq.setAvailabilityStatus(EquipmentAvailability.UNAVAILABLE);

        when(repo.findById(4L)).thenReturn(Optional.of(eq));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        ResponseEntity<Equipment> response =
                controller.setActive(4L, false);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(
                EquipmentAvailability.UNAVAILABLE,
                response.getBody().getAvailabilityStatus()
        );

        verify(repo).save(eq);
    }
}
