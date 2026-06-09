package ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin;

import java.time.LocalDateTime;

/**
 * Raw payment row used by the admin dashboard to compute Stripe-sourced revenue metrics.
 *
 * Notes:
 * - fallbackAmountCents comes from our DB (Payment.amountCents)
 * - createdAt comes from our DB (Payment.createdAt). When Stripe is available, we can prefer
 *   Stripe's "created" timestamp.
 */
public record AdminPaymentRow(
        String stripePaymentIntentId,
        long fallbackAmountCents,
        String currency,
        LocalDateTime createdAt,
        long equipmentId,
        String equipmentName,
        String equipmentCategory,
        long ownerId,
        String ownerName,
        String ownerEmail
) {}
