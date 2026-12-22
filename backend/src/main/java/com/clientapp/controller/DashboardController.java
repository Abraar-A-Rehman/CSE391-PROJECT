package com.clientapp.controller;

import com.clientapp.dto.DashboardDtos.DashboardResponse;
import com.clientapp.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Summary numbers for the dashboard. Staff only (admins and members): SecurityConfig blocks CLIENT logins. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping
    public DashboardResponse summary() {
        return dashboard.summary();
    }
}
