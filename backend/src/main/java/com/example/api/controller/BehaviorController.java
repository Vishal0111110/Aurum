package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.BehaviorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/behavior")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Behavioral Analytics", description = "Behavior patterns and metrics")
public class BehaviorController {

    private final BehaviorService behaviorService;

    @GetMapping("/patterns")
    @Operation(summary = "List behavior patterns")
    @ApiResponse(responseCode = "200", description = "Patterns retrieved")
    public ResponseEntity<List<BehaviorPatternDTO>> listPatterns() {
        log.info("GET /api/v1/behavior/patterns - Listing patterns");
        return ResponseEntity.ok(behaviorService.listPatterns());
    }

    @GetMapping("/summary")
    @Operation(summary = "Get behavioral analytics summary")
    @ApiResponse(responseCode = "200", description = "Summary retrieved")
    public ResponseEntity<BehaviorSummaryDTO> getSummary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        log.info("GET /api/v1/behavior/summary - Fetching summary");
        try {
            return ResponseEntity.ok(behaviorService.getSummary(from, to));
        } catch (Exception ex) {
            log.error("Failed to build behavioral summary", ex);
            return ResponseEntity.ok(emptySummary(from, to));
        }
    }

    @GetMapping("/heatmap")
    @Operation(summary = "Get behavioral bias heatmap")
    @ApiResponse(responseCode = "200", description = "Heatmap retrieved")
    public ResponseEntity<BehaviorHeatmapDTO> getHeatmap(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        log.info("GET /api/v1/behavior/heatmap - Fetching heatmap");
        try {
            return ResponseEntity.ok(behaviorService.getHeatmap(from, to));
        } catch (Exception ex) {
            log.error("Failed to build behavioral heatmap", ex);
            return ResponseEntity.ok(emptyHeatmap(from, to));
        }
    }

    private BehaviorSummaryDTO emptySummary(LocalDate from, LocalDate to) {
        return BehaviorSummaryDTO.builder()
            .startDate(from)
            .endDate(to)
            .lastUpdated(LocalDateTime.now())
            .demo(false)
            .totalDecisions(0)
            .closedDecisions(0)
            .winRate(BigDecimal.ZERO)
            .avgHoldDays(BigDecimal.ZERO)
            .avgReturnPercent(BigDecimal.ZERO)
            .medianReturnPercent(BigDecimal.ZERO)
            .returnVolatility(BigDecimal.ZERO)
            .riskAdjustedReturn(BigDecimal.ZERO)
            .avgDrawdownPercent(BigDecimal.ZERO)
            .bestHour(null)
            .worstHour(null)
            .patterns(Collections.emptyList())
            .metrics(Collections.emptyList())
            .agentReliability(Collections.emptyList())
            .build();
    }

    private BehaviorHeatmapDTO emptyHeatmap(LocalDate from, LocalDate to) {
        return BehaviorHeatmapDTO.builder()
            .startDate(from)
            .endDate(to)
            .demo(false)
            .periods(Collections.emptyList())
            .rows(Collections.emptyList())
            .build();
    }

    @PostMapping("/patterns")
    @Operation(summary = "Create behavior pattern")
    @ApiResponse(responseCode = "201", description = "Pattern created")
    public ResponseEntity<BehaviorPatternDTO> createPattern(@RequestBody BehaviorPatternDTO request) {
        log.info("POST /api/v1/behavior/patterns - Creating pattern");
        return ResponseEntity.status(HttpStatus.CREATED).body(behaviorService.createPattern(request));
    }

    @GetMapping("/metrics")
    @Operation(summary = "List behavior metrics")
    @ApiResponse(responseCode = "200", description = "Metrics retrieved")
    public ResponseEntity<List<BehaviorMetricDTO>> listMetrics() {
        log.info("GET /api/v1/behavior/metrics - Listing metrics");
        return ResponseEntity.ok(behaviorService.listMetrics());
    }

    @PostMapping("/metrics")
    @Operation(summary = "Create behavior metric")
    @ApiResponse(responseCode = "201", description = "Metric created")
    public ResponseEntity<BehaviorMetricDTO> createMetric(@RequestBody BehaviorMetricDTO request) {
        log.info("POST /api/v1/behavior/metrics - Creating metric");
        return ResponseEntity.status(HttpStatus.CREATED).body(behaviorService.createMetric(request));
    }

    @GetMapping("/disagreements")
    @Operation(summary = "List agent disagreements")
    @ApiResponse(responseCode = "200", description = "Disagreements retrieved")
    public ResponseEntity<List<AgentDisagreementDTO>> listDisagreements() {
        log.info("GET /api/v1/behavior/disagreements - Listing disagreements");
        return ResponseEntity.ok(behaviorService.listDisagreements());
    }

    @PostMapping("/disagreements")
    @Operation(summary = "Create agent disagreement")
    @ApiResponse(responseCode = "201", description = "Disagreement created")
    public ResponseEntity<AgentDisagreementDTO> createDisagreement(@RequestBody AgentDisagreementDTO request) {
        log.info("POST /api/v1/behavior/disagreements - Creating disagreement");
        return ResponseEntity.status(HttpStatus.CREATED).body(behaviorService.createDisagreement(request));
    }
}
