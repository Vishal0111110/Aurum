package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.ResearchService;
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
@RequestMapping("/api/v1/research")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Research Lab", description = "Hypotheses, backtests, and paper trading")
public class ResearchController {

    private final ResearchService researchService;

    @GetMapping("/hypotheses")
    @Operation(summary = "List hypotheses")
    @ApiResponse(responseCode = "200", description = "Hypotheses retrieved")
    public ResponseEntity<List<HypothesisDTO>> listHypotheses() {
        log.info("GET /api/v1/research/hypotheses - Listing hypotheses");
        return ResponseEntity.ok(researchService.listHypotheses());
    }

    @PostMapping("/hypotheses")
    @Operation(summary = "Create hypothesis")
    @ApiResponse(responseCode = "201", description = "Hypothesis created")
    public ResponseEntity<HypothesisDTO> createHypothesis(@RequestBody HypothesisDTO request) {
        log.info("POST /api/v1/research/hypotheses - Creating hypothesis");
        return ResponseEntity.status(HttpStatus.CREATED).body(researchService.createHypothesis(request));
    }

    @GetMapping("/hypotheses/{id}")
    @Operation(summary = "Get hypothesis")
    @ApiResponse(responseCode = "200", description = "Hypothesis retrieved")
    public ResponseEntity<HypothesisDTO> getHypothesis(@PathVariable Long id) {
        log.info("GET /api/v1/research/hypotheses/{} - Fetching hypothesis", id);
        return ResponseEntity.ok(researchService.getHypothesis(id));
    }

    @PutMapping("/hypotheses/{id}")
    @Operation(summary = "Update hypothesis")
    @ApiResponse(responseCode = "200", description = "Hypothesis updated")
    public ResponseEntity<HypothesisDTO> updateHypothesis(@PathVariable Long id, @RequestBody HypothesisDTO request) {
        log.info("PUT /api/v1/research/hypotheses/{} - Updating hypothesis", id);
        return ResponseEntity.ok(researchService.updateHypothesis(id, request));
    }

    @PostMapping("/hypotheses/{id}/archive")
    @Operation(summary = "Archive hypothesis")
    @ApiResponse(responseCode = "200", description = "Hypothesis archived")
    public ResponseEntity<HypothesisDTO> archiveHypothesis(@PathVariable Long id) {
        log.info("POST /api/v1/research/hypotheses/{}/archive - Archiving hypothesis", id);
        return ResponseEntity.ok(researchService.archiveHypothesis(id));
    }

    @PostMapping("/hypotheses/{id}/backtests")
    @Operation(summary = "Run backtest")
    @ApiResponse(responseCode = "201", description = "Backtest created")
    public ResponseEntity<BacktestRunDTO> runBacktest(@PathVariable Long id, @RequestBody BacktestRequestDTO request) {
        log.info("POST /api/v1/research/hypotheses/{}/backtests - Running backtest", id);
        return ResponseEntity.status(HttpStatus.CREATED).body(researchService.runBacktest(id, request));
    }

    @GetMapping("/hypotheses/{id}/backtests")
    @Operation(summary = "List backtests")
    @ApiResponse(responseCode = "200", description = "Backtests retrieved")
    public ResponseEntity<List<BacktestRunDTO>> listBacktests(@PathVariable Long id) {
        log.info("GET /api/v1/research/hypotheses/{}/backtests - Listing backtests", id);
        return ResponseEntity.ok(researchService.listBacktests(id));
    }

    @PostMapping("/hypotheses/{id}/paper-trading/start")
    @Operation(summary = "Start paper trading")
    @ApiResponse(responseCode = "200", description = "Paper trading started")
    public ResponseEntity<PaperTradeSessionDTO> startPaperTrading(@PathVariable Long id, @RequestBody PaperTradeSessionDTO request) {
        log.info("POST /api/v1/research/hypotheses/{}/paper-trading/start - Starting paper trading", id);
        return ResponseEntity.ok(researchService.startPaperTrading(id, request));
    }

    @PostMapping("/hypotheses/{id}/paper-trading/stop")
    @Operation(summary = "Stop paper trading")
    @ApiResponse(responseCode = "200", description = "Paper trading stopped")
    public ResponseEntity<PaperTradeSessionDTO> stopPaperTrading(@PathVariable Long id) {
        log.info("POST /api/v1/research/hypotheses/{}/paper-trading/stop - Stopping paper trading", id);
        return ResponseEntity.ok(researchService.stopPaperTrading(id));
    }

    @GetMapping("/hypotheses/{id}/paper-trading")
    @Operation(summary = "Get paper trading status")
    @ApiResponse(responseCode = "200", description = "Paper trading status retrieved")
    public ResponseEntity<PaperTradeSessionDTO> getPaperTradingStatus(@PathVariable Long id) {
        log.info("GET /api/v1/research/hypotheses/{}/paper-trading - Fetching paper trading status", id);
        return ResponseEntity.ok(researchService.getPaperTradingStatus(id));
    }

    @GetMapping("/hypotheses/{id}/promotion")
    @Operation(summary = "Get promotion checklist")
    @ApiResponse(responseCode = "200", description = "Promotion checklist retrieved")
    public ResponseEntity<PromotionChecklistDTO> getPromotionChecklist(@PathVariable Long id) {
        log.info("GET /api/v1/research/hypotheses/{}/promotion - Fetching promotion checklist", id);
        return ResponseEntity.ok(researchService.getPromotionChecklist(id));
    }

    @PostMapping("/hypotheses/{id}/promotion/request")
    @Operation(summary = "Request promotion")
    @ApiResponse(responseCode = "200", description = "Promotion request evaluated")
    public ResponseEntity<PromotionChecklistDTO> requestPromotion(@PathVariable Long id) {
        log.info("POST /api/v1/research/hypotheses/{}/promotion/request - Requesting promotion", id);
        return ResponseEntity.ok(researchService.requestPromotion(id));
    }
}
