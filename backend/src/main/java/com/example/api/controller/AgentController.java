package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.AgentService;
import com.example.domain.entity.AgentAssessment;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/agents")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Agent Advisory", description = "Agent assessments, signals, and arbitration")
public class AgentController {

    private final AgentService agentService;

    @GetMapping("/assessments/{agentType}")
    @Operation(summary = "Get latest agent assessment")
    @ApiResponse(responseCode = "200", description = "Assessment retrieved")
    public ResponseEntity<AgentAssessmentDTO> getAssessment(@PathVariable AgentAssessment.AgentType agentType) {
        log.info("GET /api/v1/agents/assessments/{} - Fetching assessment", agentType);
        return ResponseEntity.ok(agentService.getLatestAssessment(agentType));
    }

    @GetMapping("/signals/{agentType}")
    @Operation(summary = "List agent signals")
    @ApiResponse(responseCode = "200", description = "Signals retrieved")
    public ResponseEntity<List<AgentSignalDTO>> listSignals(@PathVariable AgentAssessment.AgentType agentType) {
        log.info("GET /api/v1/agents/signals/{} - Listing signals", agentType);
        return ResponseEntity.ok(agentService.listSignals(agentType));
    }

    @PostMapping("/signals")
    @Operation(summary = "Add agent signal")
    @ApiResponse(responseCode = "201", description = "Signal created")
    public ResponseEntity<AgentSignalDTO> addSignal(@RequestBody AgentSignalDTO request) {
        log.info("POST /api/v1/agents/signals - Adding signal");
        return ResponseEntity.status(HttpStatus.CREATED).body(agentService.addSignal(request));
    }

    @GetMapping("/arbitration")
    @Operation(summary = "Get arbitration summary")
    @ApiResponse(responseCode = "200", description = "Arbitration summary retrieved")
    public ResponseEntity<ArbitrationSummaryDTO> getArbitrationSummary() {
        log.info("GET /api/v1/agents/arbitration - Fetching arbitration summary");
        return ResponseEntity.ok(agentService.getArbitrationSummary());
    }

    @PutMapping("/arbitration")
    @Operation(summary = "Update arbitration summary")
    @ApiResponse(responseCode = "200", description = "Arbitration summary updated")
    public ResponseEntity<ArbitrationSummaryDTO> updateArbitrationSummary(@RequestBody ArbitrationSummaryDTO request) {
        log.info("PUT /api/v1/agents/arbitration - Updating arbitration summary");
        return ResponseEntity.ok(agentService.updateArbitrationSummary(request));
    }

    @GetMapping("/reliability")
    @Operation(summary = "Get agent reliability")
    @ApiResponse(responseCode = "200", description = "Reliability retrieved")
    public ResponseEntity<List<AgentReliabilityDTO>> getReliability() {
        log.info("GET /api/v1/agents/reliability - Fetching reliability");
        return ResponseEntity.ok(agentService.getReliability());
    }

    @PutMapping("/reliability")
    @Operation(summary = "Upsert agent reliability")
    @ApiResponse(responseCode = "200", description = "Reliability updated")
    public ResponseEntity<AgentReliabilityDTO> upsertReliability(@RequestBody AgentReliabilityDTO request) {
        log.info("PUT /api/v1/agents/reliability - Updating reliability");
        return ResponseEntity.ok(agentService.upsertReliability(request));
    }

    @GetMapping("/alerts")
    @Operation(summary = "Get agent alerts")
    @ApiResponse(responseCode = "200", description = "Alerts retrieved")
    public ResponseEntity<List<AgentAlertDTO>> getAlerts() {
        log.info("GET /api/v1/agents/alerts - Fetching alerts");
        return ResponseEntity.ok(agentService.getAlerts());
    }

    @PostMapping("/alerts/refresh")
    @Operation(summary = "Refresh agent alerts with latest AI insights")
    @ApiResponse(responseCode = "200", description = "Alerts refreshed successfully")
    public ResponseEntity<Void> refreshAlerts() {
        log.info("POST /api/v1/agents/alerts/refresh - Refreshing alerts with AI insights");
        agentService.generateAndSaveAlerts();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/comprehensive-insights")
    @Operation(summary = "Get comprehensive AI-powered agent insights")
    @ApiResponse(responseCode = "200", description = "Comprehensive insights retrieved")
    public ResponseEntity<ComprehensiveAgentInsightsDTO> getComprehensiveInsights() {
        log.info("GET /api/v1/agents/comprehensive-insights - Fetching comprehensive insights");
        return ResponseEntity.ok(agentService.getComprehensiveInsights());
    }

    @GetMapping("/debates")
    @Operation(summary = "Get AI agent debates about portfolio")
    @ApiResponse(responseCode = "200", description = "Agent debates retrieved")
    public ResponseEntity<AgentDebatesDTO> getAgentDebates() {
        log.info("GET /api/v1/agents/debates - Fetching agent debates");
        return ResponseEntity.ok(agentService.getAgentDebates());
    }
}
