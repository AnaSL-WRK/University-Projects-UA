package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

public record DashboardCards(
        long activeUsers,
        long activeListings,
        long totalBookings,
        long totalTransactionValueCents
) {}
