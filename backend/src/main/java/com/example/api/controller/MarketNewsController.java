package com.example.api.controller;

import com.example.api.dto.MarketNewsDTO;
import com.example.api.dto.MarketReportDTO;
import com.example.application.service.MarketNewsService;
import com.example.application.service.MarketAuxService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/news")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Market News & Reports", description = "News feeds and analyst reports")
public class MarketNewsController {

    private final MarketNewsService marketNewsService;
    private final MarketAuxService marketAuxService;

    @GetMapping("/latest")
    @Operation(summary = "Get latest market news")
    @ApiResponse(responseCode = "200", description = "News retrieved")
    public ResponseEntity<List<MarketNewsDTO>> getLatestNews() {
        log.info("GET /api/v1/news/latest - Fetching latest news");
        return ResponseEntity.ok(marketNewsService.getLatestNews());
    }

    @GetMapping("/recent")
    @Operation(summary = "Get recent news")
    @ApiResponse(responseCode = "200", description = "News retrieved")
    public ResponseEntity<List<MarketNewsDTO>> getRecentNews(@RequestParam(defaultValue = "24") Integer hours) {
        log.info("GET /api/v1/news/recent?hours={} - Fetching recent news", hours);
        return ResponseEntity.ok(marketNewsService.getRecentNews(hours));
    }

    @GetMapping("/symbol/{symbol}")
    @Operation(summary = "Get news by symbol")
    @ApiResponse(responseCode = "200", description = "News retrieved")
    public ResponseEntity<List<MarketNewsDTO>> getNewsBySymbol(@PathVariable String symbol) {
        log.info("GET /api/v1/news/symbol/{} - Fetching news", symbol);
        return ResponseEntity.ok(marketNewsService.getNewsBySymbol(symbol));
    }

    @PostMapping
    @Operation(summary = "Create news entry")
    @ApiResponse(responseCode = "201", description = "News created")
    public ResponseEntity<MarketNewsDTO> createNews(@RequestBody MarketNewsDTO request) {
        log.info("POST /api/v1/news - Creating news");
        return ResponseEntity.status(HttpStatus.CREATED).body(marketNewsService.createNews(request));
    }

    @GetMapping("/reports/latest")
    @Operation(summary = "Get latest reports")
    @ApiResponse(responseCode = "200", description = "Reports retrieved")
    public ResponseEntity<List<MarketReportDTO>> getLatestReports() {
        log.info("GET /api/v1/news/reports/latest - Fetching latest reports");
        return ResponseEntity.ok(marketNewsService.getLatestReports());
    }

    @GetMapping("/reports/symbol/{symbol}")
    @Operation(summary = "Get reports by symbol")
    @ApiResponse(responseCode = "200", description = "Reports retrieved")
    public ResponseEntity<List<MarketReportDTO>> getReportsBySymbol(@PathVariable String symbol) {
        log.info("GET /api/v1/news/reports/symbol/{} - Fetching reports", symbol);
        return ResponseEntity.ok(marketNewsService.getReportsBySymbol(symbol));
    }

    @PostMapping("/reports")
    @Operation(summary = "Create report entry")
    @ApiResponse(responseCode = "201", description = "Report created")
    public ResponseEntity<MarketReportDTO> createReport(@RequestBody MarketReportDTO request) {
        log.info("POST /api/v1/news/reports - Creating report");
        return ResponseEntity.status(HttpStatus.CREATED).body(marketNewsService.createReport(request));
    }

    @PostMapping("/fetch/{symbol}")
    @Operation(summary = "Fetch news from Finnhub for symbol")
    @ApiResponse(responseCode = "200", description = "News fetched and stored")
    public ResponseEntity<List<MarketNewsDTO>> fetchNewsFromFinnhub(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "7") Integer days) {
        log.info("POST /api/v1/news/fetch/{} - Fetching from Finnhub (last {} days)", symbol, days);
        return ResponseEntity.ok(marketNewsService.fetchAndStoreNewsFromFinnhub(symbol, days));
    }

    @PostMapping("/fetch/{symbol}/range")
    @Operation(summary = "Fetch news from Finnhub by date range")
    @ApiResponse(responseCode = "200", description = "News fetched and stored")
    public ResponseEntity<List<MarketNewsDTO>> fetchNewsByDateRange(
            @PathVariable String symbol,
            @RequestParam String from,
            @RequestParam String to) {
        log.info("POST /api/v1/news/fetch/{}/range - Fetching from {} to {}", symbol, from, to);
        return ResponseEntity.ok(marketNewsService.fetchNewsFromFinnhubByDateRange(symbol, from, to));
    }

    @GetMapping("/marketaux/live")
    @Operation(summary = "Get live news from MarketAux with 2-hour caching")
    @ApiResponse(responseCode = "200", description = "Live news retrieved (cached or fresh)")
    public ResponseEntity<List<MarketNewsDTO>> getLiveNewsFromMarketAux(
            @RequestParam String symbols,
            @RequestParam(defaultValue = "10") Integer limit) {
        try {
            log.info("GET /api/v1/news/marketaux/live?symbols={}&limit={} - Fetching live news with caching", symbols, limit);
            
            // Parse comma-separated symbols into list
            List<String> symbolList = Arrays.stream(symbols.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
            
            log.info("Parsed symbols: {}", symbolList);
            List<MarketNewsDTO> result = marketAuxService.getLiveNews(symbolList, limit);
            log.info("Returning {} news items", result.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error fetching live news from MarketAux", e);
            throw e;
        }
    }
}
