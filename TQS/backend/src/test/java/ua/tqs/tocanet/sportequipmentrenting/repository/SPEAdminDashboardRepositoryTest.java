package ua.tqs.tocanet.sportequipmentrenting.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.*;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SPEAdminDashboardRepositoryTest {

    private EntityManager em;
    private Query query;
    private TypedQuery<Long> longQuery;
    private SPEAdminDashboardRepository repo;

    @BeforeEach
    void setup() {
        em = mock(EntityManager.class);
        query = mock(Query.class);
        longQuery = mock(TypedQuery.class);

        repo = new SPEAdminDashboardRepository();
        ReflectionTestUtils.setField(repo, "em", em);

        when(em.createQuery(anyString())).thenReturn(query);
        when(em.createQuery(anyString(), eq(Long.class))).thenReturn(longQuery);

        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.setMaxResults(anyInt())).thenReturn(query);
        when(longQuery.setParameter(anyString(), any())).thenReturn(longQuery);
    }

    // -------------------------------------------------
    // COUNT / SUM
    // -------------------------------------------------

    @Test
    void countActiveUsers() {
        when(longQuery.getSingleResult()).thenReturn(5L);
        assertEquals(5L, repo.countActiveUsers(LocalDate.now()));
    }

    @Test
    void countActiveListings_nullIsZero() {
        when(longQuery.getSingleResult()).thenReturn(null);
        assertEquals(0L, repo.countActiveListings(EquipmentAvailability.AVAILABLE));
    }

    @Test
    void countTotalBookings() {
        when(longQuery.getSingleResult()).thenReturn(12L);
        assertEquals(12L, repo.countTotalBookings());
    }

    @Test
    void sumTransactionValueCents() {
        when(longQuery.getSingleResult()).thenReturn(1500L);
        assertEquals(1500L, repo.sumTransactionValueCents(PaymentStatus.SUCCESS));
    }

    // -------------------------------------------------
    // PAYMENTS
    // -------------------------------------------------

    @Test
    void listPaymentsByStatus_mapsRowsCorrectly() {
        LocalDateTime ts = LocalDateTime.now();

        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{
                "pi_1", 400L, "EUR", ts,
                2L, "Bola", "FOOTBALL",
                3L, "Owner", "owner@mail.com"
        });

        doReturn(rows).when(query).getResultList();

        List<AdminPaymentRow> result =
                repo.listPaymentsByStatus(PaymentStatus.SUCCESS);

        assertEquals(1, result.size());
        assertEquals("pi_1", result.get(0).stripePaymentIntentId());
    }

    // -------------------------------------------------
    // TOP EQUIPMENTS / OWNERS (BASE)
    // -------------------------------------------------

    @Test
    void topEquipmentsByBookings() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{1L, "Bola", "FOOTBALL", 10L, 5L});

        doReturn(rows).when(query).getResultList();

        assertEquals(1, repo.topEquipmentsByBookings(5).size());
    }

    @Test
    void topOwnersByBookings() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{1L, "Ana", "ana@mail.com", 3L, 10L});

        doReturn(rows).when(query).getResultList();

        assertEquals(1, repo.topOwnersByBookings(5).size());
    }

    // -------------------------------------------------
    // BOOKINGS / REVENUE
    // -------------------------------------------------

    @Test
    void bookingsByDay() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{LocalDate.of(2025,1,1), 3L});

        doReturn(rows).when(query).getResultList();

        Map<LocalDate, Long> m =
                repo.bookingsByDay(LocalDate.now().minusDays(1), LocalDate.now());

        assertEquals(1, m.size());
    }

    @Test
    void bookingsByMonth() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{2025, 1, 7L});

        doReturn(rows).when(query).getResultList();

        Map<YearMonth, Long> m =
                repo.bookingsByMonth(LocalDate.now().minusMonths(1), LocalDate.now());

        assertEquals(1, m.size());
    }

    @Test
    void revenueByDay() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{LocalDate.of(2025,1,1), 5000L});

        doReturn(rows).when(query).getResultList();

        Map<LocalDate, Long> m =
                repo.revenueByDay(
                        LocalDate.now().minusDays(1),
                        LocalDate.now(),
                        PaymentStatus.SUCCESS
                );

        assertEquals(1, m.size());
    }

    @Test
    void revenueByMonth() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{2025, 1, 9000L});

        doReturn(rows).when(query).getResultList();

        Map<YearMonth, Long> m =
                repo.revenueByMonth(
                        LocalDate.now().minusMonths(1),
                        LocalDate.now(),
                        PaymentStatus.SUCCESS
                );

        assertEquals(1, m.size());
    }

    // -------------------------------------------------
    // TOP EQUIPMENTS / OWNERS (FULL)
    // -------------------------------------------------

    @Test
    void topEquipments() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{1L, "Bola", "FOOTBALL", 10L, 5L, 1000L});

        doReturn(rows).when(query).getResultList();

        assertEquals(1, repo.topEquipments(5, PaymentStatus.SUCCESS).size());
    }

    @Test
    void topOwners() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{1L, "Ana", "ana@mail.com", 3L, 10L, 2000L});

        doReturn(rows).when(query).getResultList();

        assertEquals(1, repo.topOwners(5, PaymentStatus.SUCCESS).size());
    }
}
