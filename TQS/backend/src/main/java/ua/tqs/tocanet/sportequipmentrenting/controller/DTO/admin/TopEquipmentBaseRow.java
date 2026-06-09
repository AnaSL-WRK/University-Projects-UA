package ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin;

/**
 * Base dataset for top equipments (bookings count from DB).
 * Revenue is computed separately (preferably from Stripe).
 */
public record TopEquipmentBaseRow(
        long equipmentId,
        String name,
        String category,
        long ownerId,
        long bookingsCount
) {}
