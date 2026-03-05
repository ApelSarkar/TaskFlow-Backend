package com.taskmanager.controller;

import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.service.impl.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * GET /api/dashboard
     * Returns summary widgets + chart data + recent tasks
     */
    @GetMapping
    public ResponseEntity<ApiResponse<DashboardService.DashboardData>> getDashboard(
            @AuthenticationPrincipal UserDetails userDetails) {
        DashboardService.DashboardData data = dashboardService.getDashboardData(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(data));
    }
}