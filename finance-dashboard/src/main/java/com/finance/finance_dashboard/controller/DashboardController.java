package com.finance.finance_dashboard.controller;

import com.finance.finance_dashboard.dto.DashboardSummary;
import com.finance.finance_dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Validated
public class DashboardController {

    private final DashboardService service;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('VIEWER', 'ANALYST', 'ADMIN')")
    public ResponseEntity<DashboardSummary> getSummary(
            @RequestParam(defaultValue = "5") @Min(1) @Max(20) int recentLimit,
            @RequestParam(defaultValue = "6") @Min(1) @Max(24) int monthlyPeriods,
            @RequestParam(defaultValue = "12") @Min(1) @Max(52) int weeklyPeriods
    ) {
        return ResponseEntity.ok(service.getSummary(recentLimit, monthlyPeriods, weeklyPeriods));
    }
}
