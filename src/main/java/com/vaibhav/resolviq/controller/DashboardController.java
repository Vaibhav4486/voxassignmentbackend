package com.vaibhav.resolviq.controller;

import com.vaibhav.resolviq.dto.response.AgentWorkloadResponseDTO;
import com.vaibhav.resolviq.dto.response.DashboardResponseDTO;
import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final AnalyticsService analyticsService;

    // GET /api/dashboard/summary
    @GetMapping("/summary")
    public ResponseEntity<DashboardResponseDTO> getSummary(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(analyticsService.getDashboard(currentUser));
    }

    // GET /api/dashboard/agent-workloads — MANAGER only
    @GetMapping("/agent-workloads")
    public ResponseEntity<List<AgentWorkloadResponseDTO>> getAgentWorkloads(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(analyticsService.getAgentWorkloads(currentUser));
    }
}
