package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.*;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.service.EquipmentService;
import ua.tqs.tocanet.sportequipmentrenting.service.NotificationService;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EquipmentControllerUpdateTest {

    private SPERepositoryJpa repo;
    private SPEBookingRepository bookingRepo;
    private EquipmentService service;
    private NotificationService notificationService;

    private EquipmentController controller;

    @BeforeEach
    void setup() {
        repo = mock(SPERepositoryJpa.class);
        bookingRepo = mock(SPEBookingRepository.class);
        service = mock(EquipmentService.class);
        notificationService = mock(NotificationService.class);

        controller = new EquipmentController(
                repo,
                service,
                bookingRepo,
                notificationService
        );
    }

    private Equipment existingEquipment() {
        Equipment e = new Equipment();
        e.setId(1L);
        e.setName("Bola");
        e.setDescription("Descrição original");
        e.setCategory(EquipmentCategory.FOOTBALL);
        e.setHourRate(new BigDecimal("5.00"));
        e.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);
        e.setCondition(EquipmentCondition.EXCELLENT);
        e.setBrand("Nike");
        e.setModel("X");
        e.setSize("M");
        e.setOwnerId(10L);
        e.setDistrict(District.AVEIRO);
        return e;
    }

    /* =========================
       1. Atualizar apenas um campo
       ========================= */
    @Test
    void update_onlyName_isUpdated() {
        Equipment existing = existingEquipment();
        Equipment updates = new Equipment();
        updates.setName("Nova Bola");

        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        Equipment result = controller.updateItem(1L, updates).getBody();

        assertNotNull(result);
        assertEquals("Nova Bola", result.getName());
        assertEquals("Descrição original", result.getDescription()); // não mudou

        verify(repo).save(existing);
    }

    /* =========================
       2. Atualizar múltiplos campos
       ========================= */
    @Test
    void update_multipleFields_areUpdated() {
        Equipment existing = existingEquipment();
        Equipment updates = new Equipment();
        updates.setDescription("Nova descrição");
        updates.setHourRate(new BigDecimal("7.50"));
        updates.setCategory(EquipmentCategory.TENNIS);

        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        Equipment result = controller.updateItem(1L, updates).getBody();

        assertNotNull(result);
        assertEquals("Nova descrição", result.getDescription());
        assertEquals(new BigDecimal("7.50"), result.getHourRate());
        assertEquals(EquipmentCategory.TENNIS, result.getCategory());
    }

    /* =========================
       3. Campo vazio NÃO sobrescreve
       ========================= */
    @Test
    void update_blankString_isIgnored() {
        Equipment existing = existingEquipment();
        Equipment updates = new Equipment();
        updates.setName("   "); // blank

        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        Equipment result = controller.updateItem(1L, updates).getBody();

        assertEquals("Bola", result.getName()); // mantém original
    }

    /* =========================
       4. Campo null NÃO sobrescreve
       ========================= */
    @Test
    void update_nullField_isIgnored() {
        Equipment existing = existingEquipment();
        Equipment updates = new Equipment();
        updates.setBrand(null);

        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        Equipment result = controller.updateItem(1L, updates).getBody();

        assertEquals("Nike", result.getBrand());
    }

    /* =========================
       5. Atualizar enum availability
       ========================= */
    @Test
    void update_availabilityStatus_isUpdated() {
        Equipment existing = existingEquipment();
        Equipment updates = new Equipment();
        updates.setAvailabilityStatus(EquipmentAvailability.UNAVAILABLE);

        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        Equipment result = controller.updateItem(1L, updates).getBody();

        assertEquals(EquipmentAvailability.UNAVAILABLE, result.getAvailabilityStatus());
    }

    /* =========================
       6. Item não existe → 404
       ========================= */
    @Test
    void update_itemNotFound_throws404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.updateItem(99L, new Equipment())
        );

        assertEquals(404, ex.getStatusCode().value());
    }
}
