package com.example.api.controller;

import com.example.api.dto.*;
import com.example.application.service.PortfolioService;
import com.example.application.service.PortfolioPriceUpdateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * PortfolioController - REST API for portfolio management
 * 
 * Design Patterns:
 * - MVC Controller: Handles HTTP requests/responses
 * - Facade: Delegates to service layer
 * - Resource-Oriented: RESTful API design
 * 
 * SOLID:
 * - S: Single Responsibility - handles HTTP protocol only
 * - D: Dependency Inversion - depends on service interface
 * 
 * API Endpoints:
 * - POST /api/v1/portfolio - Create portfolio
 * - GET /api/v1/portfolio - Get portfolio overview
 * - POST /api/v1/portfolio/positions - Add position
 * - POST /api/v1/portfolio/positions/sell - Sell position
 * - DELETE /api/v1/portfolio/positions/{ticker} - Remove position
 * - GET /api/v1/portfolio/positions - List all positions
 * - GET /api/v1/portfolio/performance - Get performance metrics
 */
@RestController
@RequestMapping("/api/v1/portfolio")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Portfolio Management", description = "Portfolio and position management APIs")
public class PortfolioController {

    private final PortfolioService portfolioService;
    private final PortfolioPriceUpdateService priceUpdateService;

    /**
     * Creates a new portfolio
     */
    @PostMapping
    @Operation(summary = "Create a new portfolio", 
               description = "Creates a new portfolio. Only one portfolio allowed per user.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Portfolio created successfully",
                     content = @Content(schema = @Schema(implementation = PortfolioDTO.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "409", description = "Portfolio already exists")
    })
    public ResponseEntity<PortfolioDTO> createPortfolio(@Valid @RequestBody PortfolioDTO request) {
        log.info("POST /api/v1/portfolio - Creating portfolio");
        PortfolioDTO response = portfolioService.createPortfolio(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Gets current portfolio overview with performance metrics
     */
    @GetMapping
    @Operation(summary = "Get portfolio overview", 
               description = "Retrieves current portfolio with all positions and performance metrics")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Portfolio retrieved successfully",
                     content = @Content(schema = @Schema(implementation = PortfolioDTO.class))),
        @ApiResponse(responseCode = "404", description = "Portfolio not found")
    })
    public ResponseEntity<PortfolioDTO> getPortfolioOverview() {
        log.info("GET /api/v1/portfolio - Getting portfolio overview");
        PortfolioDTO response = portfolioService.getPortfolioOverview();
        return ResponseEntity.ok(response);
    }

    /**
     * Adds a new position (BUY transaction)
     */
    @PostMapping("/positions")
    @Operation(summary = "Add/buy a position", 
               description = "Adds a new position to the portfolio or increases existing position. Creates asset if missing.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Position added successfully",
                     content = @Content(schema = @Schema(implementation = PositionResponseDTO.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "404", description = "Portfolio not found")
    })
    public ResponseEntity<PositionResponseDTO> addPosition(@Valid @RequestBody AddPositionRequestDTO request) {
        log.info("POST /api/v1/portfolio/positions - Adding position for {}", request.getTicker());
        PositionResponseDTO response = portfolioService.addPosition(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Sells/reduces a position (SELL transaction)
     */
    @PostMapping("/positions/sell")
    @Operation(summary = "Sell/reduce a position", 
               description = "Sells or reduces quantity of an existing position")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Position sold successfully",
                     content = @Content(schema = @Schema(implementation = PositionResponseDTO.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request or insufficient quantity"),
        @ApiResponse(responseCode = "404", description = "Position not found")
    })
    public ResponseEntity<PositionResponseDTO> sellPosition(@Valid @RequestBody SellPositionRequestDTO request) {
        log.info("POST /api/v1/portfolio/positions/sell - Selling position for {}", request.getTicker());
        PositionResponseDTO response = portfolioService.sellPosition(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Removes a position completely
     */
    @DeleteMapping("/positions/{ticker}")
    @Operation(summary = "Remove a position", 
               description = "Completely removes a position from the portfolio")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Position removed successfully"),
        @ApiResponse(responseCode = "404", description = "Position not found")
    })
    public ResponseEntity<Void> removePosition(@PathVariable String ticker) {
        log.info("DELETE /api/v1/portfolio/positions/{} - Removing position", ticker);
        portfolioService.removePosition(ticker);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lists all active positions
     */
    @GetMapping("/positions")
    @Operation(summary = "List all positions", 
               description = "Retrieves all active positions in the portfolio with market data")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Positions retrieved successfully",
                     content = @Content(schema = @Schema(implementation = PositionResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Portfolio not found")
    })
    public ResponseEntity<List<PositionResponseDTO>> listPositions() {
        log.info("GET /api/v1/portfolio/positions - Listing all positions");
        List<PositionResponseDTO> response = portfolioService.listPositions();
        return ResponseEntity.ok(response);
    }

    /**
     * Gets current performance metrics
     */
    @GetMapping("/performance")
    @Operation(summary = "Get performance metrics", 
               description = "Retrieves current portfolio performance including P&L and return percentage")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Performance retrieved successfully",
                     content = @Content(schema = @Schema(implementation = PerformanceResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Portfolio not found")
    })
    public ResponseEntity<PerformanceResponseDTO> getPerformance() {
        log.info("GET /api/v1/portfolio/performance - Getting performance metrics");
        PerformanceResponseDTO response = portfolioService.getPerformance();
        return ResponseEntity.ok(response);
    }

    /**
     * Gets performance history for a time period
     */
    @GetMapping("/performance/history")
    @Operation(summary = "Get performance history", 
               description = "Retrieves portfolio performance history for a specific time period")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Performance history retrieved successfully",
                     content = @Content(schema = @Schema(implementation = PerformanceHistoryResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Portfolio not found")
    })
    public ResponseEntity<PerformanceHistoryResponseDTO> getPerformanceHistory(
            @RequestParam(defaultValue = "week") String period) {
        log.info("GET /api/v1/portfolio/performance/history?period={} - Getting performance history", period);
        PerformanceHistoryResponseDTO response = portfolioService.getPerformanceHistory(period);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets performance history for a specific position since purchase
     */
    @GetMapping("/positions/{ticker}/performance")
    @Operation(summary = "Get position performance history", 
               description = "Retrieves individual stock performance from purchase date with historical chart data")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Position performance retrieved successfully",
                     content = @Content(schema = @Schema(implementation = PositionPerformanceHistoryDTO.class))),
        @ApiResponse(responseCode = "404", description = "Position not found")
    })
    public ResponseEntity<PositionPerformanceHistoryDTO> getPositionPerformance(@PathVariable String ticker) {
        log.info("GET /api/v1/portfolio/positions/{}/performance - Getting position performance", ticker);
        PositionPerformanceHistoryDTO response = portfolioService.getPositionPerformanceHistory(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Triggers immediate price update from Finnhub
     */
    @PostMapping("/refresh-prices")
    @Operation(summary = "Refresh prices immediately", 
               description = "Triggers immediate price update from Finnhub API for all positions")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prices refreshed successfully"),
        @ApiResponse(responseCode = "500", description = "Error refreshing prices")
    })
    public ResponseEntity<String> refreshPrices() {
        log.info("POST /api/v1/portfolio/refresh-prices - Manual price refresh triggered");
        priceUpdateService.triggerImmediateUpdate();
        return ResponseEntity.ok("Prices refreshed successfully");
    }
}
