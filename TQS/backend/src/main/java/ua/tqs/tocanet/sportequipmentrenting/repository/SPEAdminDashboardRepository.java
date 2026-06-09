package ua.tqs.tocanet.sportequipmentrenting.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.AdminPaymentRow;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopEquipmentBaseRow;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopEquipmentRow;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopOwnerBaseRow;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopOwnerRow;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;

@Repository
public class SPEAdminDashboardRepository {

    @PersistenceContext
    private EntityManager em;

    /**
     * "Active" = distinct renters with bookings starting in the window.
     * (Booking has no createdAt, so we use startDate as a proxy.)
     */
    public long countActiveUsers(LocalDate fromInclusive) {
        Long n = em.createQuery(
                        "SELECT COUNT(DISTINCT b.renter.id) FROM Booking b WHERE b.startDate >= :from",
                        Long.class
                )
                .setParameter("from", fromInclusive)
                .getSingleResult();
        return n == null ? 0L : n;
    }

    public long countActiveListings(EquipmentAvailability status) {
        Long n = em.createQuery(
                        "SELECT COUNT(e) FROM Equipment e WHERE e.availabilityStatus = :st",
                        Long.class
                )
                .setParameter("st", status)
                .getSingleResult();
        return n == null ? 0L : n;
    }

    public long countTotalBookings() {
        Long n = em.createQuery("SELECT COUNT(b) FROM Booking b", Long.class)
                .getSingleResult();
        return n == null ? 0L : n;
    }

    public long sumTransactionValueCents(PaymentStatus status) {
        Long total = em.createQuery(
                        "SELECT COALESCE(SUM(p.amountCents), 0) FROM Payment p WHERE p.status = :st",
                        Long.class
                )
                .setParameter("st", status)
                .getSingleResult();
        return total == null ? 0L : total;
    }

    /**
     * Payments used for admin analytics. We keep a DB fallback amount, but the dashboard can
     * prefer Stripe's amount/status whenever possible.
     */
    public List<AdminPaymentRow> listPaymentsByStatus(PaymentStatus status) {
        Query q = em.createQuery(
                "SELECT p.stripePaymentIntentId, COALESCE(p.amountCents, 0), p.currency, p.createdAt, " +
                        "e.id, e.name, e.category, e.ownerId, " +
                        "u.name, u.email " +
                        "FROM Payment p " +
                        "JOIN p.booking b " +
                        "JOIN b.equipment e " +
                        "LEFT JOIN User u ON u.id = e.ownerId " +
                        "WHERE p.status = :st " +
                        "ORDER BY p.createdAt DESC"
        );
        q.setParameter("st", status);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();

        List<AdminPaymentRow> out = new ArrayList<>();
        for (Object[] r : rows) {
            String intentId = (String) r[0];
            long fallbackCents = r[1] == null ? 0L : ((Number) r[1]).longValue();
            String currency = (String) r[2];
            LocalDateTime createdAt = (LocalDateTime) r[3];
            long equipmentId = r[4] == null ? 0L : ((Number) r[4]).longValue();
            String equipmentName = (String) r[5];
            String equipmentCategory = r[6] == null ? null : String.valueOf(r[6]);
            long ownerId = r[7] == null ? 0L : ((Number) r[7]).longValue();
            String ownerName = (String) r[8];
            String ownerEmail = (String) r[9];

            out.add(new AdminPaymentRow(
                    intentId,
                    fallbackCents,
                    currency,
                    createdAt,
                    equipmentId,
                    equipmentName,
                    equipmentCategory,
                    ownerId,
                    ownerName,
                    ownerEmail
            ));
        }
        return out;
    }

    /**
     * Base list for "Top equipments" (bookings count from DB). Revenue can be overlaid in the service
     * using Stripe amounts.
     *
     * FIX: Start from Booking and join to Equipment (Booking -> Equipment is mapped).
     */
    public List<TopEquipmentBaseRow> topEquipmentsByBookings(int limit) {
        Query q = em.createQuery(
                """
                SELECT e.id, e.name, e.category, e.ownerId, COUNT(b.id)
                FROM Booking b
                JOIN b.equipment e
                GROUP BY e.id, e.name, e.category, e.ownerId
                ORDER BY COUNT(b.id) DESC
                """
        );
        q.setMaxResults(limit);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();

        List<TopEquipmentBaseRow> out = new ArrayList<>();
        for (Object[] r : rows) {
            out.add(new TopEquipmentBaseRow(
                    ((Number) r[0]).longValue(),
                    (String) r[1],
                    r[2] == null ? null : String.valueOf(r[2]),
                    r[3] == null ? 0L : ((Number) r[3]).longValue(),
                    r[4] == null ? 0L : ((Number) r[4]).longValue()
            ));
        }
        return out;
    }

    /**
     * Base list for "Top owners" (listings/bookings from DB). Revenue can be overlaid in the service
     * using Stripe amounts.
     */
    public List<TopOwnerBaseRow> topOwnersByBookings(int limit) {
        Query q = em.createQuery(
                """
                    SELECT u.id, u.name, u.email,
                            COUNT(DISTINCT e.id),
                            COUNT(b.id)
                    FROM User u
                    LEFT JOIN Equipment e ON e.ownerId = u.id
                    LEFT JOIN Booking b ON b.equipment = e
                    WHERE u.owner = true
                    GROUP BY u.id, u.name, u.email
                    ORDER BY COUNT(b.id) DESC
                """
        );
        q.setMaxResults(limit);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();
        List<TopOwnerBaseRow> out = new ArrayList<>();
        for (Object[] r : rows) {
            long ownerId = ((Number) r[0]).longValue();
            String name = (String) r[1];
            String email = (String) r[2];
            long listings = r[3] == null ? 0L : ((Number) r[3]).longValue();
            long bookings = r[4] == null ? 0L : ((Number) r[4]).longValue();
            out.add(new TopOwnerBaseRow(ownerId, name, email, listings, bookings));
        }
        return out;
    }

    public Map<LocalDate, Long> bookingsByDay(LocalDate from, LocalDate to) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createQuery(
                        "SELECT b.startDate, COUNT(b) " +
                                "FROM Booking b " +
                                "WHERE b.startDate BETWEEN :from AND :to " +
                                "GROUP BY b.startDate " +
                                "ORDER BY b.startDate"
                )
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();

        Map<LocalDate, Long> out = new LinkedHashMap<>();
        for (Object[] r : rows) {
            LocalDate d = (LocalDate) r[0];
            Long c = (Long) r[1];
            out.put(d, c == null ? 0L : c);
        }
        return out;
    }

    public Map<YearMonth, Long> bookingsByMonth(LocalDate from, LocalDate to) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createQuery(
                        "SELECT year(b.startDate), month(b.startDate), COUNT(b) " +
                                "FROM Booking b " +
                                "WHERE b.startDate BETWEEN :from AND :to " +
                                "GROUP BY year(b.startDate), month(b.startDate) " +
                                "ORDER BY year(b.startDate), month(b.startDate)"
                )
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();

        Map<YearMonth, Long> out = new LinkedHashMap<>();
        for (Object[] r : rows) {
            int year = ((Number) r[0]).intValue();
            int month = ((Number) r[1]).intValue();
            Long c = (Long) r[2];
            out.put(YearMonth.of(year, month), c == null ? 0L : c);
        }
        return out;
    }

    public Map<LocalDate, Long> revenueByDay(LocalDate from, LocalDate to, PaymentStatus status) {
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDtExclusive = to.plusDays(1).atStartOfDay();

        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createQuery(
                        "SELECT function('date', p.createdAt), COALESCE(SUM(p.amountCents), 0) " +
                                "FROM Payment p " +
                                "WHERE p.status = :st AND p.createdAt >= :from AND p.createdAt < :to " +
                                "GROUP BY function('date', p.createdAt) " +
                                "ORDER BY function('date', p.createdAt)"
                )
                .setParameter("st", status)
                .setParameter("from", fromDt)
                .setParameter("to", toDtExclusive)
                .getResultList();

        Map<LocalDate, Long> out = new LinkedHashMap<>();
        for (Object[] r : rows) {
            Object dayObj = r[0];
            LocalDate d;

            if (dayObj instanceof java.sql.Date sqlDate) {
                d = sqlDate.toLocalDate();
            } else if (dayObj instanceof LocalDate ld) {
                d = ld;
            } else {
                d = LocalDate.parse(String.valueOf(dayObj));
            }

            Long cents = (Long) r[1];
            out.put(d, cents == null ? 0L : cents);
        }
        return out;
    }

    public Map<YearMonth, Long> revenueByMonth(LocalDate from, LocalDate to, PaymentStatus status) {
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDtExclusive = to.plusDays(1).atStartOfDay();

        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createQuery(
                        "SELECT year(p.createdAt), month(p.createdAt), COALESCE(SUM(p.amountCents), 0) " +
                                "FROM Payment p " +
                                "WHERE p.status = :st AND p.createdAt >= :from AND p.createdAt < :to " +
                                "GROUP BY year(p.createdAt), month(p.createdAt) " +
                                "ORDER BY year(p.createdAt), month(p.createdAt)"
                )
                .setParameter("st", status)
                .setParameter("from", fromDt)
                .setParameter("to", toDtExclusive)
                .getResultList();

        Map<YearMonth, Long> out = new LinkedHashMap<>();
        for (Object[] r : rows) {
            int year = ((Number) r[0]).intValue();
            int month = ((Number) r[1]).intValue();
            Long cents = (Long) r[2];
            out.put(YearMonth.of(year, month), cents == null ? 0L : cents);
        }
        return out;
    }

    /**
     * FIX: Start from Booking and join to Equipment (Booking -> Equipment is mapped).
     * We keep Payment as LEFT JOIN because not all bookings necessarily have a payment row.
     */
    public List<TopEquipmentRow> topEquipments(int limit, PaymentStatus successStatus) {
        Query q = em.createQuery(
                """
                SELECT e.id, e.name, e.category, e.ownerId,
                       COUNT(DISTINCT b.id),
                       COALESCE(SUM(CASE WHEN p.status = :success THEN p.amountCents ELSE 0 END), 0)
                FROM Booking b
                JOIN b.equipment e
                LEFT JOIN Payment p ON p.booking = b
                WHERE b.status IN ('CONFIRMED','PAST','CANCELLED')
                GROUP BY e.id, e.name, e.category, e.ownerId
                ORDER BY
                    COUNT(DISTINCT b.id) DESC,
                    COALESCE(SUM(CASE WHEN p.status = :success THEN p.amountCents ELSE 0 END), 0) DESC
                """
        );
        q.setParameter("success", successStatus);
        q.setMaxResults(limit);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();

        List<TopEquipmentRow> out = new ArrayList<>();
        for (Object[] r : rows) {
            long id = ((Number) r[0]).longValue();
            String name = (String) r[1];
            String category = r[2] == null ? null : String.valueOf(r[2]);
            long ownerId = r[3] == null ? 0L : ((Number) r[3]).longValue();
            long bookings = r[4] == null ? 0L : ((Number) r[4]).longValue();
            long revenueCents = r[5] == null ? 0L : ((Number) r[5]).longValue();
            out.add(new TopEquipmentRow(id, name, category, ownerId, bookings, revenueCents));
        }
        return out;
    }

    public List<TopOwnerRow> topOwners(int limit, PaymentStatus successStatus) {
        Query q = em.createQuery(
                "SELECT u.id, u.name, u.email, " +
                        "COUNT(DISTINCT e.id), " +
                        "COUNT(b.id), " +
                        "COALESCE(SUM(CASE WHEN p.status = :success THEN p.amountCents ELSE 0 END), 0) " +
                        "FROM User u " +
                        "LEFT JOIN Equipment e ON e.ownerId = u.id " +
                        "LEFT JOIN Booking b ON b.equipment = e " +
                        "LEFT JOIN Payment p ON p.booking = b " +
                        "WHERE u.isOwner = true " +
                        "GROUP BY u.id, u.name, u.email " +
                        "ORDER BY " +
                        "COALESCE(SUM(CASE WHEN p.status = :success THEN p.amountCents ELSE 0 END), 0) DESC, " +
                        "COUNT(b.id) DESC"
        );
        q.setParameter("success", successStatus);
        q.setMaxResults(limit);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();

        List<TopOwnerRow> out = new ArrayList<>();
        for (Object[] r : rows) {
            long ownerId = ((Number) r[0]).longValue();
            String name = (String) r[1];
            String email = (String) r[2];
            long listings = r[3] == null ? 0L : ((Number) r[3]).longValue();
            long bookings = r[4] == null ? 0L : ((Number) r[4]).longValue();
            long revenueCents = r[5] == null ? 0L : ((Number) r[5]).longValue();
            out.add(new TopOwnerRow(ownerId, name, email, listings, bookings, revenueCents));
        }
        return out;
    }
}
