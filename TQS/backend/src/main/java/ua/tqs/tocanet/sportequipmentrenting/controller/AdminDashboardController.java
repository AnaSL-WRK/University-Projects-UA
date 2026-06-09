package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.AdminDashboardResponse;
import ua.tqs.tocanet.sportequipmentrenting.service.AdminDashboardService;

@RestController
@RequestMapping("/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;

    public AdminDashboardController(AdminDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public AdminDashboardResponse dashboard(
            @RequestParam(required = false) Integer days,
            @RequestParam(required = false, defaultValue = "DAY") String bucket,
            @RequestParam(required = false, defaultValue = "5") Integer limit,
            @RequestParam(required = false, defaultValue = "30") Integer activeWindowDays
    ) {
        return dashboardService.buildDashboard(days, bucket, limit, activeWindowDays);
    }
}
