package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

import org.junit.jupiter.api.Test;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TimeSeriesPoint;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopEquipmentRow;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopOwnerRow;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AdminDashboardResponseTest {

    @Test
    void record_accessors_equals_hashcode_tostring_are_executed() {
        DashboardCards cards = new DashboardCards(10L, 5L, 20L, 1000L);

        List<TimeSeriesPoint> bookings = List.of();
        List<TimeSeriesPoint> revenue = List.of();
        List<TopEquipmentRow> topEq = List.of();
        List<TopOwnerRow> topOwners = List.of();

        AdminDashboardResponse r1 = new AdminDashboardResponse(
                cards,
                bookings,
                revenue,
                topEq,
                topOwners,
                "DAY",
                "2025-01-01",
                "2025-01-31",
                30
        );

        // Accessors (cobrem bytecode do record)
        assertThat(r1.cards()).isSameAs(cards);
        assertThat(r1.bookingsOverTime()).isSameAs(bookings);
        assertThat(r1.revenueOverTime()).isSameAs(revenue);
        assertThat(r1.topEquipments()).isSameAs(topEq);
        assertThat(r1.topOwners()).isSameAs(topOwners);
        assertThat(r1.bucket()).isEqualTo("DAY");
        assertThat(r1.from()).isEqualTo("2025-01-01");
        assertThat(r1.to()).isEqualTo("2025-01-31");
        assertThat(r1.activeWindowDays()).isEqualTo(30);

        // equals/hashCode/toString (também contam para coverage)
        AdminDashboardResponse r2 = new AdminDashboardResponse(
                cards, bookings, revenue, topEq, topOwners, "DAY", "2025-01-01", "2025-01-31", 30
        );

        assertThat(r1).isEqualTo(r2);
        assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
        assertThat(r1.toString()).contains("bucket=DAY");
    }
}
