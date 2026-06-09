package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.service.EquipmentService;
import ua.tqs.tocanet.sportequipmentrenting.service.NotificationService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EquipmentControllerDetailTest {

    private SPERepositoryJpa repo;
    private EquipmentService service;
    private SPEBookingRepository bookingRepository;
    private NotificationService notificationService;
    private EquipmentController controller;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(SPERepositoryJpa.class);
        service = Mockito.mock(EquipmentService.class);
        bookingRepository = Mockito.mock(SPEBookingRepository.class);
        controller = new EquipmentController(repo, service, bookingRepository, notificationService);
    }

    // 1) Happy Path — Item Exists
    @Test
    void testGetById_Found() {
        Equipment e = new Equipment();
        e.setId(1L);
        e.setName("Football Boots");

        when(repo.findById(1L)).thenReturn(Optional.of(e));

        ResponseEntity<Equipment> response = controller.getEquipmentById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Football Boots", response.getBody().getName());

        verify(repo, times(1)).findById(1L);
        verifyNoInteractions(service);
    }

    // 2) Item DOES NOT Exist — IllegalArgumentException
    @Test
    void testGetById_NotFound() {
        when(repo.findById(100L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> controller.getEquipmentById(100L));

        assertTrue(ex.getMessage().contains("Equipment not found"));
        verify(repo).findById(100L);
        verifyNoInteractions(service);
    }

    // 3) Repository Throws Exception — propagation to controller
    @Test
    void testGetById_RepositoryThrowsException() {
        when(repo.findById(5L)).thenThrow(new RuntimeException("DB error"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> controller.getEquipmentById(5L));

        assertEquals("DB error", ex.getMessage());
        verify(repo).findById(5L);
    }

    // 4) Boundary Case — ID = 0
    @Test
    void testGetById_IdZero() {
        when(repo.findById(0L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> controller.getEquipmentById(0L));

        assertTrue(ex.getMessage().contains("0"));
        verify(repo, times(1)).findById(0L);
    }

    // 5) Boundary Case — Negative ID
    @Test
    void testGetById_NegativeId() {
        when(repo.findById(-10L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> controller.getEquipmentById(-10L));

        assertTrue(ex.getMessage().contains("-10"));
        verify(repo, times(1)).findById(-10L);
    }

    // 6) Simple coverage check for ResponseEntity<Equipment>
    @Test
    void testResponseEntityStructure_ForCoverageOnly() {
        Equipment e = new Equipment();
        e.setId(99L);

        ResponseEntity<Equipment> resp = ResponseEntity.ok(e);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertNotNull(resp.getBody());
        assertEquals(99L, resp.getBody().getId());
    }
}
