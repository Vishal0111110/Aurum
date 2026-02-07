package com.example.application.scheduler;

import com.example.api.dto.PositionResponseDTO;
import com.example.application.service.MarketNewsService;
import com.example.application.service.PortfolioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class MarketNewsScheduler {

    private final MarketNewsService marketNewsService;
    private final PortfolioService portfolioService;

    /**
     * Fetch market news for portfolio positions every 2 hours
     * Runs at: 00:00, 02:00, 04:00, 06:00, ... 22:00 UTC
     */
    @Scheduled(fixedRate = 7200000) // 2 hours in milliseconds (7,200,000 ms)
    public void fetchPortfolioNewsEveryTwoHours() {
        try {
            log.info("Starting scheduled market news fetch (every 2 hours)");
            
            // Get all positions from portfolio
            List<PositionResponseDTO> positions = portfolioService.listPositions();
            
            if (positions == null || positions.isEmpty()) {
                log.info("No positions in portfolio, skipping news fetch");
                return;
            }
            
            // Fetch news for each position symbol
            List<String> symbols = positions.stream()
                .map(PositionResponseDTO::getTicker)
                .distinct()
                .collect(Collectors.toList());
            
            log.info("Fetching market news for {} unique symbols: {}", symbols.size(), symbols);
            
            for (String symbol : symbols) {
                try {
                    // Fetch and store news for this symbol (last 7 days)
                    marketNewsService.fetchAndStoreNewsFromFinnhub(symbol, 7);
                } catch (Exception e) {
                    log.warn("Failed to fetch news for symbol {}: {}", symbol, e.getMessage());
                }
            }
            
            log.info("Completed scheduled market news fetch");
        } catch (Exception e) {
            log.error("Error in scheduled news fetch task", e);
        }
    }

    /**
     * Alternative: Run on startup and every 2 hours
     * initialDelay = delay before first execution
     * fixedRate = interval between executions
     */
    @Scheduled(initialDelay = 60000, fixedRate = 7200000) // First run after 1 minute, then every 2 hours
    public void fetchNewsWithInitialDelay() {
        // This will run 60 seconds after application starts, then every 2 hours
        // Commenting out as we're using the fixedRate scheduler above
    }
}
