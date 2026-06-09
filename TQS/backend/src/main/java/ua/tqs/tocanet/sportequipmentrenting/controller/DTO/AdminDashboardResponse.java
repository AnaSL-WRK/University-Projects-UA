package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

import java.util.List;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TimeSeriesPoint;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopEquipmentRow;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin.TopOwnerRow;

public record AdminDashboardResponse(
        DashboardCards cards,
        List<TimeSeriesPoint> bookingsOverTime,
        List<TimeSeriesPoint> revenueOverTime,
        List<TopEquipmentRow> topEquipments,
        List<TopOwnerRow> topOwners,
        String bucket,
        String from,
        String to,
        int activeWindowDays
) {}
