package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AdminDashboardResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.AdminPaymentRow;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.PaymentStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEAdminDashboardRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * NOTE:
 * We DO NOT mock StripePaymentIntentClient.
 * We inject a test double to avoid checked StripeException at compile time.
 */
class AdminDashboardServiceTest {

    private SPEAdminDashboardRepository repo;
    private AdminDashboardService service;

    private LocalDate today;

    /**
     * Test double that overrides retrieve WITHOUT throwing StripeException.
     */
    static class TestStripeClient extends StripePaymentIntentClient {

        private boolean enabled = false;
        private StripeIntentInfo info;
        private RuntimeException exception;

        void enable() { enabled = true; }
        void disable() { enabled = false; }

        void willReturn(StripeIntentInfo info) {
            this.info = info;
            this.exception = null;
        }

        void willThrow(RuntimeException ex) {
            this.exception = ex;
            this.info = null;
        }

        @Override
        public boolean isEnabled() {
            return enabled;
        }

        @Override
        public StripeIntentInfo retrieve(String paymentIntentId) {
            if (exception != null) throw exception;
            return info;
        }
    }

    private TestStripeClient stripe;

    @BeforeEach
    void setUp() {
        today = LocalDate.now();

        repo = mock(SPEAdminDashboardRepository.class);
        stripe = new TestStripeClient();

        service = new AdminDashboardService(repo, stripe);

        when(repo.countActiveUsers(any())).thenReturn(10L);
        when(repo.countActiveListings(EquipmentAvailability.AVAILABLE)).thenReturn(5L);
        when(repo.countTotalBookings()).thenReturn(20L);
        when(repo.sumTransactionValueCents(PaymentStatus.SUCCESS)).thenReturn(1000L);

        when(repo.bookingsByDay(any(), any()))
                .thenReturn(Map.of(today, 2L));
        when(repo.revenueByDay(any(), any(), eq(PaymentStatus.SUCCESS)))
                .thenReturn(Map.of(today, 200L));

        when(repo.topEquipments(anyInt(), eq(PaymentStatus.SUCCESS)))
                .thenReturn(List.of());
        when(repo.topOwners(anyInt(), eq(PaymentStatus.SUCCESS)))
                .thenReturn(List.of());
    }

    // -------------------------------------------------
    // STRIPE OFF
    // -------------------------------------------------

    @Test
    void buildDashboard_stripeDisabled() {
        stripe.disable();

        AdminDashboardResponse response =
                service.buildDashboard(null, null, null, null);

        assertThat(response).isNotNull();
    }

    // -------------------------------------------------
    // STRIPE ON — BLANK INTENT
    // -------------------------------------------------

    @Test
    void buildDashboard_stripeEnabled_blankIntent() {
        stripe.enable();

        AdminPaymentRow payment = mock(AdminPaymentRow.class);
        when(payment.fallbackAmountCents()).thenReturn(111L);
        when(payment.stripePaymentIntentId()).thenReturn("   ");

        when(repo.listPaymentsByStatus(PaymentStatus.SUCCESS))
                .thenReturn(List.of(payment));

        AdminDashboardResponse response =
                service.buildDashboard(30, "DAY", 5, 30);

        assertThat(response).isNotNull();
    }

    // -------------------------------------------------
    // STRIPE ON — SUCCEEDED
    // -------------------------------------------------

    @Test
    void buildDashboard_stripeSucceeded() {
        stripe.enable();

        AdminPaymentRow payment = mock(AdminPaymentRow.class);
        when(payment.fallbackAmountCents()).thenReturn(500L);
        when(payment.createdAt()).thenReturn(LocalDateTime.now());
        when(payment.stripePaymentIntentId()).thenReturn("pi_ok");
        when(payment.equipmentId()).thenReturn(1L);
        when(payment.ownerId()).thenReturn(2L);

        when(repo.listPaymentsByStatus(PaymentStatus.SUCCESS))
                .thenReturn(List.of(payment));

        stripe.willReturn(new StripePaymentIntentClient.StripeIntentInfo(
                "pi_ok",
                "succeeded",
                500L,
                "eur",
                LocalDateTime.now()
        ));

        AdminDashboardResponse response =
                service.buildDashboard(30, "DAY", 5, 30);

        assertThat(response).isNotNull();
    }

    // -------------------------------------------------
    // STRIPE ON — NON-SUCCEEDED
    // -------------------------------------------------

    @Test
    void buildDashboard_stripeNonSucceeded() {
        stripe.enable();

        AdminPaymentRow payment = mock(AdminPaymentRow.class);
        when(payment.fallbackAmountCents()).thenReturn(500L);
        when(payment.stripePaymentIntentId()).thenReturn("pi_fail");

        when(repo.listPaymentsByStatus(PaymentStatus.SUCCESS))
                .thenReturn(List.of(payment));

        stripe.willReturn(new StripePaymentIntentClient.StripeIntentInfo(
                "pi_fail",
                "requires_payment_method",
                500L,
                "eur",
                LocalDateTime.now()
        ));

        AdminDashboardResponse response =
                service.buildDashboard(30, "DAY", 5, 30);

        assertThat(response).isNotNull();
    }

    // -------------------------------------------------
    // STRIPE ON — EXCEPTION
    // -------------------------------------------------

    @Test
    void buildDashboard_stripeThrowsException() {
        stripe.enable();

        AdminPaymentRow payment = mock(AdminPaymentRow.class);
        when(payment.fallbackAmountCents()).thenReturn(900L);
        when(payment.stripePaymentIntentId()).thenReturn("pi_exception");

        when(repo.listPaymentsByStatus(PaymentStatus.SUCCESS))
                .thenReturn(List.of(payment));

        stripe.willThrow(new RuntimeException("Stripe down"));

        AdminDashboardResponse response =
                service.buildDashboard(30, "DAY", 5, 30);

        assertThat(response).isNotNull();
    }
}
