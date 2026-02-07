package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.MarketRealityService;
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
@RequestMapping("/api/v1/market-reality")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Market Reality", description = "Data quality and execution monitoring")
public class MarketRealityController {

    private final MarketRealityService marketRealityService;

    @GetMapping("/data-sources")
    @Operation(summary = "List data sources")
    @ApiResponse(responseCode = "200", description = "Data sources retrieved")
    public ResponseEntity<List<DataSourceDTO>> listDataSources() {
        log.info("GET /api/v1/market-reality/data-sources - Listing data sources");
        return ResponseEntity.ok(marketRealityService.listDataSources());
    }

    @PutMapping("/data-sources")
    @Operation(summary = "Upsert data source")
    @ApiResponse(responseCode = "200", description = "Data source updated")
    public ResponseEntity<DataSourceDTO> upsertDataSource(@RequestBody DataSourceDTO request) {
        log.info("PUT /api/v1/market-reality/data-sources - Upserting data source");
        return ResponseEntity.ok(marketRealityService.upsertDataSource(request));
    }

    @GetMapping("/price-confidence/{symbol}")
    @Operation(summary = "Get price confidence")
    @ApiResponse(responseCode = "200", description = "Price confidence retrieved")
    public ResponseEntity<PriceConfidenceDTO> getPriceConfidence(@PathVariable String symbol) {
        log.info("GET /api/v1/market-reality/price-confidence/{} - Fetching price confidence", symbol);
        return ResponseEntity.ok(marketRealityService.getPriceConfidence(symbol));
    }

    @PostMapping("/price-confidence")
    @Operation(summary = "Record price confidence")
    @ApiResponse(responseCode = "201", description = "Price confidence recorded")
    public ResponseEntity<PriceConfidenceDTO> recordPriceConfidence(@RequestBody PriceConfidenceDTO request) {
        log.info("POST /api/v1/market-reality/price-confidence - Recording price confidence");
        return ResponseEntity.status(HttpStatus.CREATED).body(marketRealityService.recordPriceConfidence(request));
    }

    @GetMapping("/executions")
    @Operation(summary = "List executions")
    @ApiResponse(responseCode = "200", description = "Executions retrieved")
    public ResponseEntity<List<OrderExecutionDTO>> listExecutions() {
        log.info("GET /api/v1/market-reality/executions - Listing executions");
        return ResponseEntity.ok(marketRealityService.listExecutions());
    }

    @PostMapping("/executions")
    @Operation(summary = "Record execution")
    @ApiResponse(responseCode = "201", description = "Execution recorded")
    public ResponseEntity<OrderExecutionDTO> recordExecution(@RequestBody OrderExecutionDTO request) {
        log.info("POST /api/v1/market-reality/executions - Recording execution");
        return ResponseEntity.status(HttpStatus.CREATED).body(marketRealityService.recordExecution(request));
    }

    @GetMapping("/slippage")
    @Operation(summary = "Get slippage report")
    @ApiResponse(responseCode = "200", description = "Slippage report retrieved")
    public ResponseEntity<SlippageReportDTO> getSlippageReport() {
        log.info("GET /api/v1/market-reality/slippage - Fetching slippage report");
        return ResponseEntity.ok(marketRealityService.getSlippageReport());
    }

    @PutMapping("/slippage")
    @Operation(summary = "Update slippage report")
    @ApiResponse(responseCode = "200", description = "Slippage report updated")
    public ResponseEntity<SlippageReportDTO> updateSlippageReport(@RequestBody SlippageReportDTO request) {
        log.info("PUT /api/v1/market-reality/slippage - Updating slippage report");
        return ResponseEntity.ok(marketRealityService.updateSlippageReport(request));
    }
}
