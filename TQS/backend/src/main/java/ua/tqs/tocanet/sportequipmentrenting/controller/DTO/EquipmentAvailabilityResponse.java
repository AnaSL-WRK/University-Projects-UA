package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;

public class EquipmentAvailabilityResponse {

    private Long id;
    private EquipmentAvailability availabilityStatus;

    public EquipmentAvailabilityResponse(Long id, EquipmentAvailability availabilityStatus) {
        this.id = id;
        this.availabilityStatus = availabilityStatus;
    }

    public Long getEquipmentId() {
        return id;
    }

    public EquipmentAvailability getAvailabilityStatus() {
        return availabilityStatus;
    }
}