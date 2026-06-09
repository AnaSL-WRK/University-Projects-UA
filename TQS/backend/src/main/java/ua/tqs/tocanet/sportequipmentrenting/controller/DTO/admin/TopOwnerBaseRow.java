package ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin;

/**
 * Base dataset for top owners (listings + bookings from DB).
 * Revenue is computed separately (preferably from Stripe).
 */
public record TopOwnerBaseRow(
        long ownerId,
        String name,
        String email,
        long listingsCount,
        long bookingsCount
) {}
