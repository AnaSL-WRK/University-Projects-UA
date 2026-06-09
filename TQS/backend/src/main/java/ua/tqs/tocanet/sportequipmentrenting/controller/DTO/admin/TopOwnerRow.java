package ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin;

public record TopOwnerRow(
        long ownerId,
        String name,
        String email,
        long listingsCount,
        long bookingsCount,
        long revenueCents
) {}
