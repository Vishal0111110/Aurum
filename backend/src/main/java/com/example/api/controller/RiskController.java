package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.RiskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/risk")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Risk Decomposition", description = "Risk analytics, stress tests, and limits")
public class RiskController {

    private final RiskService riskService;

    @GetMapping("/summary")
    @Operation(summary = "Get risk summary")
    @ApiResponse(responseCode = "200", description = "Risk summary retrieved")
    public ResponseEntity<RiskSummaryDTO> getRiskSummary() {
        log.info("GET /api/v1/risk/summary - Fetching risk summary");
        return ResponseEntity.ok(riskService.getSummary());
    }

    @GetMapping("/decomposition")
    @Operation(summary = "Get risk decomposition")
    @ApiResponse(responseCode = "200", description = "Risk decomposition retrieved")
    public ResponseEntity<Map<String, Object>> getRiskDecomposition() {
        log.info("GET /api/v1/risk/decomposition - Fetching risk decomposition");
        return ResponseEntity.ok(riskService.getRiskDecomposition());
    }

    @PostMapping("/stress-tests")
    @Operation(summary = "Run stress test")
    @ApiResponse(responseCode = "200", description = "Stress test completed")
    public ResponseEntity<StressTestResultDTO> runStressTest(@RequestBody StressTestRequestDTO request) {
        log.info("POST /api/v1/risk/stress-tests - Running stress test");
        return ResponseEntity.ok(riskService.runStressTest(request));
    }

    @GetMapping("/limits")
    @Operation(summary = "Get risk limits")
    @ApiResponse(responseCode = "200", description = "Risk limits retrieved")
    public ResponseEntity<RiskLimitDTO> getRiskLimits() {
        log.info("GET /api/v1/risk/limits - Fetching risk limits");
        return ResponseEntity.ok(riskService.getRiskLimits());
    }

    @PutMapping("/limits")
    @Operation(summary = "Update risk limits")
    @ApiResponse(responseCode = "200", description = "Risk limits updated")
    public ResponseEntity<RiskLimitDTO> updateRiskLimits(@RequestBody RiskLimitDTO request) {
        log.info("PUT /api/v1/risk/limits - Updating risk limits");
        return ResponseEntity.ok(riskService.updateRiskLimits(request));
    }

    @GetMapping("/exposure-creep")
    @Operation(summary = "Get exposure creep events")
    @ApiResponse(responseCode = "200", description = "Exposure creep retrieved")
    public ResponseEntity<List<ExposureCreepDTO>> getExposureCreep() {
        log.info("GET /api/v1/risk/exposure-creep - Fetching exposure creep events");
        return ResponseEntity.ok(riskService.getExposureCreepEvents());
    }

    @GetMapping("/drawdown-attribution")
    @Operation(summary = "Get drawdown attribution")
    @ApiResponse(responseCode = "200", description = "Drawdown attribution retrieved")
    public ResponseEntity<List<DrawdownAttributionDTO>> getDrawdownAttribution() {
        log.info("GET /api/v1/risk/drawdown-attribution - Fetching drawdown attribution");
        return ResponseEntity.ok(riskService.getDrawdownAttribution());
    }
}
