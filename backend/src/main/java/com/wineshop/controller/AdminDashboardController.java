package com.wineshop.controller;

import com.wineshop.dto.response.ChartPointResponse;
import com.wineshop.dto.response.DashboardStatsResponse;
import com.wineshop.service.ReportService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final ReportService reportService;

    public AdminDashboardController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public DashboardStatsResponse stats() {
        return reportService.getAdminDashboardStats();
    }

    @GetMapping("/charts")
    public List<ChartPointResponse> charts(@RequestParam(defaultValue = "daily") String range) {
        return reportService.getSalesChart(range);
    }
}
