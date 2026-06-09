package ua.tqs.tocanet.sportequipmentrenting.service;

import org.springframework.stereotype.Service;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AdminDashboardResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.DashboardCards;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.*;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEAdminDashboardRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminDashboardService {

    public enum Bucket { DAY, MONTH }

    private final SPEAdminDashboardRepository adminDashboardRepository;
    private final StripePaymentIntentClient stripeClient;

    public AdminDashboardService(SPEAdminDashboardRepository adminDashboardRepository,
                                StripePaymentIntentClient stripeClient) {
        this.adminDashboardRepository = adminDashboardRepository;
        this.stripeClient = stripeClient;
    }

    /**
     * @param days window for the charts (from today-days to today). Default 30.
     * @param bucket DAY or MONTH. Default DAY.
     * @param limit max rows for top tables. Default 5.
     * @param activeWindowDays window to consider "active users" (distinct renters with bookings starting in this window). Default 30.
     */
    public AdminDashboardResponse buildDashboard(Integer days, String bucket, Integer limit, Integer activeWindowDays) {
        int safeDays = (days == null || days <= 0) ? 30 : Math.min(days, 3650);
        int safeLimit = (limit == null || limit <= 0) ? 5 : Math.min(limit, 50);
        int safeActiveWindow = (activeWindowDays == null || activeWindowDays <= 0) ? 30 : Math.min(activeWindowDays, 3650);

        Bucket b = parseBucket(bucket);

        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(safeDays);

        // ---- payments (used for Stripe-sourced money stats) ----
        // Best effort: only for money-related metrics; bookings counts still come from the DB.
        List<AdminPaymentRow> successfulPayments = Collections.emptyList();
        if (stripeClient != null && stripeClient.isEnabled()) {
            successfulPayments = adminDashboardRepository.listPaymentsByStatus(PaymentStatus.SUCCESS);
        }

        StripeMoneyAggregate moneyAgg = (stripeClient != null && stripeClient.isEnabled())
                ? aggregateStripeMoney(successfulPayments, from, to, b)
                : null;

        DashboardCards cards = new DashboardCards(
                adminDashboardRepository.countActiveUsers(to.minusDays(safeActiveWindow)),
                adminDashboardRepository.countActiveListings(EquipmentAvailability.AVAILABLE),
                adminDashboardRepository.countTotalBookings(),
                (moneyAgg != null ? moneyAgg.totalTransactionValueCents :
                        adminDashboardRepository.sumTransactionValueCents(PaymentStatus.SUCCESS))
        );

        List<TimeSeriesPoint> bookingsSeries = bookingsOverTime(from, to, b);
        List<TimeSeriesPoint> revenueSeries = (moneyAgg != null ? moneyAgg.revenueSeries : revenueOverTime(from, to, b));

        List<TopEquipmentRow> topEquipments = (moneyAgg != null ? topEquipmentsStripe(safeLimit, moneyAgg.revenueByEquipmentId) : topEquipments(safeLimit));
        List<TopOwnerRow> topOwners = (moneyAgg != null ? topOwnersStripe(safeLimit, moneyAgg.revenueByOwnerId) : topOwners(safeLimit));

        return new AdminDashboardResponse(
                cards,
                bookingsSeries,
                revenueSeries,
                topEquipments,
                topOwners,
                b.name(),
                from.toString(),
                to.toString(),
                safeActiveWindow
        );
    }

    private Bucket parseBucket(String bucket) {
        if (bucket == null) return Bucket.DAY;
        try {
            return Bucket.valueOf(bucket.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return Bucket.DAY;
        }
    }

    private List<TimeSeriesPoint> bookingsOverTime(LocalDate from, LocalDate to, Bucket bucket) {
        if (bucket == Bucket.MONTH) {
            return fillMissingMonths(
                    from,
                    to,
                    adminDashboardRepository.bookingsByMonth(from, to)
            );
        }
        return fillMissingDays(
                from,
                to,
                adminDashboardRepository.bookingsByDay(from, to)
        );
    }

    private List<TimeSeriesPoint> revenueOverTime(LocalDate from, LocalDate to, Bucket bucket) {
        if (bucket == Bucket.MONTH) {
            return fillMissingMonths(
                    from,
                    to,
                    adminDashboardRepository.revenueByMonth(from, to, PaymentStatus.SUCCESS)
            );
        }
        return fillMissingDays(
                from,
                to,
                adminDashboardRepository.revenueByDay(from, to, PaymentStatus.SUCCESS)
        );
    }

    private List<TopEquipmentRow> topEquipments(int limit) {
        return adminDashboardRepository.topEquipments(limit, PaymentStatus.SUCCESS);
    }

    private List<TopOwnerRow> topOwners(int limit) {
        return adminDashboardRepository.topOwners(limit, PaymentStatus.SUCCESS);
    }

    private List<TopEquipmentRow> topEquipmentsStripe(int limit, Map<Long, Long> revenueByEquipmentId) {
        int candidateLimit = Math.min(Math.max(limit * 10, limit), 200);
        List<TopEquipmentBaseRow> base = adminDashboardRepository.topEquipmentsByBookings(candidateLimit);

        List<TopEquipmentRow> rows = new ArrayList<>();
        for (TopEquipmentBaseRow b : base) {
            long revenue = revenueByEquipmentId.getOrDefault(b.equipmentId(), 0L);
            rows.add(new TopEquipmentRow(
                    b.equipmentId(),
                    b.name(),
                    b.category(),
                    b.ownerId(),
                    b.bookingsCount(),
                    revenue
            ));
        }

        rows.sort(Comparator
                .comparingLong(TopEquipmentRow::bookingsCount).reversed()
                .thenComparingLong(TopEquipmentRow::revenueCents).reversed()
        );

        return rows.subList(0, Math.min(limit, rows.size()));
    }

    private List<TopOwnerRow> topOwnersStripe(int limit, Map<Long, Long> revenueByOwnerId) {
        int candidateLimit = Math.min(Math.max(limit * 10, limit), 200);
        List<TopOwnerBaseRow> base = adminDashboardRepository.topOwnersByBookings(candidateLimit);

        List<TopOwnerRow> rows = new ArrayList<>();
        for (TopOwnerBaseRow b : base) {
            long revenue = revenueByOwnerId.getOrDefault(b.ownerId(), 0L);
            rows.add(new TopOwnerRow(
                    b.ownerId(),
                    b.name(),
                    b.email(),
                    b.listingsCount(),
                    b.bookingsCount(),
                    revenue
            ));
        }

        rows.sort(Comparator
                .comparingLong(TopOwnerRow::revenueCents).reversed()
                .thenComparingLong(TopOwnerRow::bookingsCount).reversed()
        );

        return rows.subList(0, Math.min(limit, rows.size()));
    }

    /**
     * Computes revenue-related metrics using Stripe as the source of truth whenever possible.
     */
    private StripeMoneyAggregate aggregateStripeMoney(List<AdminPaymentRow> successfulPayments,
                                                      LocalDate from,
                                                      LocalDate to,
                                                      Bucket bucket) {
        Map<String, StripePaymentIntentClient.StripeIntentInfo> cache = new HashMap<>();
        Map<Long, Long> revenueByEquipmentId = new HashMap<>();
        Map<Long, Long> revenueByOwnerId = new HashMap<>();

        Map<LocalDate, Long> byDay = new HashMap<>();
        Map<YearMonth, Long> byMonth = new HashMap<>();

        long total = 0L;

        for (AdminPaymentRow p : successfulPayments) {
            StripeResolvedPayment resolved = resolvePaymentFromStripe(p, cache);
            long amount = resolved.amountCents;
            if (amount <= 0) continue;

            total += amount;

            if (p.equipmentId() > 0) {
                revenueByEquipmentId.merge(p.equipmentId(), amount, Long::sum);
            }
            if (p.ownerId() > 0) {
                revenueByOwnerId.merge(p.ownerId(), amount, Long::sum);
            }

            // Time series only within the requested window
            LocalDateTime ts = resolved.createdAt != null ? resolved.createdAt : p.createdAt();
            if (ts == null) continue;
            LocalDate d = ts.toLocalDate();
            if (d.isBefore(from) || d.isAfter(to)) continue;

            if (bucket == Bucket.MONTH) {
                byMonth.merge(YearMonth.from(d), amount, Long::sum);
            } else {
                byDay.merge(d, amount, Long::sum);
            }
        }

        List<TimeSeriesPoint> series = (bucket == Bucket.MONTH)
                ? fillMissingMonths(from, to, toYearMonthMap(byMonth))
                : fillMissingDays(from, to, toLocalDateMap(byDay));

        return new StripeMoneyAggregate(total, series, revenueByEquipmentId, revenueByOwnerId);
    }

    private StripeResolvedPayment resolvePaymentFromStripe(AdminPaymentRow p,
                                                          Map<String, StripePaymentIntentClient.StripeIntentInfo> cache) {
        // Default to DB values; override with Stripe if possible.
        long amount = p.fallbackAmountCents();
        LocalDateTime createdAt = p.createdAt();

        String intentId = p.stripePaymentIntentId();
        if (stripeClient == null || !stripeClient.isEnabled() || intentId == null || intentId.isBlank()) {
            return new StripeResolvedPayment(amount, createdAt);
        }

        StripePaymentIntentClient.StripeIntentInfo info = cache.get(intentId);
        if (!cache.containsKey(intentId)) {
            try {
                info = stripeClient.retrieve(intentId);
            } catch (Exception ex) {
                info = null;
            }
            cache.put(intentId, info);
        }

        if (info == null) {
            return new StripeResolvedPayment(amount, createdAt);
        }

        // Only count Stripe-succeeded intents. If Stripe says otherwise, treat as 0 revenue.
        if (info.status() != null && info.status().equalsIgnoreCase("succeeded")) {
            amount = info.amountCents();
            if (info.createdAt() != null) {
                createdAt = info.createdAt();
            }
        } else {
            amount = 0L;
        }

        return new StripeResolvedPayment(amount, createdAt);
    }

    private Map<LocalDate, Long> toLocalDateMap(Map<LocalDate, Long> m) {
        // Keep a deterministic order for filling (the fill methods use getOrDefault anyway).
        return m;
    }

    private Map<YearMonth, Long> toYearMonthMap(Map<YearMonth, Long> m) {
        return m;
    }

    private record StripeResolvedPayment(long amountCents, java.time.LocalDateTime createdAt) {}

    private record StripeMoneyAggregate(
            long totalTransactionValueCents,
            List<TimeSeriesPoint> revenueSeries,
            Map<Long, Long> revenueByEquipmentId,
            Map<Long, Long> revenueByOwnerId
    ) {}

    private List<TimeSeriesPoint> fillMissingDays(LocalDate from, LocalDate to, Map<LocalDate, Long> present) {
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        List<TimeSeriesPoint> out = new ArrayList<>();
        LocalDate d = from;
        while (!d.isAfter(to)) {
            long v = present.getOrDefault(d, 0L);
            out.add(new TimeSeriesPoint(d.format(fmt), v));
            d = d.plusDays(1);
        }
        return out;
    }

    private List<TimeSeriesPoint> fillMissingMonths(LocalDate from, LocalDate to, Map<YearMonth, Long> present) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        List<TimeSeriesPoint> out = new ArrayList<>();
        YearMonth ym = YearMonth.from(from);
        YearMonth end = YearMonth.from(to);
        while (!ym.isAfter(end)) {
            long v = present.getOrDefault(ym, 0L);
            out.add(new TimeSeriesPoint(ym.format(fmt), v));
            ym = ym.plusMonths(1);
        }
        return out;
    }
}
