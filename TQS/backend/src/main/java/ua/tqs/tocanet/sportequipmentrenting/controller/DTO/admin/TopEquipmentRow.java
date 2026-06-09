package ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin;

public record TopEquipmentRow(
        long equipmentId,
        String name,
        String category,
        long ownerId,
        long bookingsCount,
        long revenueCents
) {}
