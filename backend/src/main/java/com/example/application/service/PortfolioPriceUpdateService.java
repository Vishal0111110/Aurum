package com.example.application.service;
import com.example.domain.entity.Asset;
import com.example.domain.entity.Portfolio;
import com.example.domain.entity.PortfolioSnapshot;
import com.example.domain.entity.Position;
import com.example.domain.repository.AssetRepository;
import com.example.domain.repository.PortfolioRepository;
import com.example.domain.repository.PortfolioSnapshotRepository;
import com.example.domain.repository.PositionRepository;
import com.example.domain.repository.PositionSnapshotRepository;
import com.example.domain.entity.PositionSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * PortfolioPriceUpdateService - Scheduled service for real-time price updates
 * 
 * Responsibilities:
 * - Fetch latest prices from Finnhub API every 5 seconds
 * - Update all position prices in the database
 * - Create portfolio snapshots for historical tracking
 * - Enable real-time PnL calculation
 * 
 * Scheduling:
 * - Fixed rate: 5 seconds
 * - Initial delay: 5 seconds (allow application startup)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PortfolioPriceUpdateService {

    private final PortfolioRepository portfolioRepository;
    private final PositionRepository positionRepository;
    private final AssetRepository assetRepository;
    private final PortfolioSnapshotRepository snapshotRepository;
    private final PositionSnapshotRepository positionSnapshotRepository;
    private final YahooFinanceDataProvider yahooFinanceDataProvider;
    private final MarketDataService marketDataService;

    /**
     * Scheduled task to update all position prices every 5 seconds
     * Fetches latest prices from Finnhub and creates portfolio snapshot
     */
    @Scheduled(fixedRate = 5000, initialDelay = 5000)
    @Transactional
    public void updatePortfolioPrices() {
        try {
            log.debug("Starting scheduled price update (every 5s)...");

            // Get the primary portfolio
            Optional<Portfolio> portfolioOpt = portfolioRepository.findPrimaryPortfolio();
            if (portfolioOpt.isEmpty()) {
                log.debug("No portfolio found, skipping price update");
                return;
            }

            Portfolio portfolio = portfolioOpt.get();
            
            // Get all active positions
            List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
            if (positions.isEmpty()) {
                log.debug("No positions found, skipping price update");
                return;
            }

            log.info("Updating prices for {} positions from Finnhub...", positions.size());

            // Update each position with latest price from Finnhub
            int updatedCount = 0;
            for (Position position : positions) {
                try {
                    String ticker = position.getAsset().getTicker();
                    
                    // Fetch latest price from Finnhub
                    Optional<BigDecimal> priceOpt = yahooFinanceDataProvider.fetchStockPrice(ticker);
                    
                    if (priceOpt.isPresent()) {
                        BigDecimal newPrice = priceOpt.get();
                        
                        // Update asset via repository (Asset doesn't have updatePrice method)
                        Asset asset = position.getAsset();
                        // Price is recorded via PriceSnapshot, Asset entity doesn't store current price
                        assetRepository.save(asset);
                        
                        // Record price snapshot using MarketDataService
                        marketDataService.recordPrice(ticker, newPrice, "FINNHUB_AUTO");
                        
                        // Create position snapshot for individual stock tracking
                        createPositionSnapshot(position, newPrice);
                        
                        updatedCount++;
                        log.debug("Updated {} price: ${}", ticker, newPrice);
                    } else {
                        log.warn("Failed to fetch price for {}", ticker);
                    }
                } catch (Exception e) {
                    log.error("Error updating price for position {}: {}", 
                        position.getAsset().getTicker(), e.getMessage());
                }
            }

            log.info("Updated {} of {} position prices", updatedCount, positions.size());

            // Create portfolio snapshot for historical tracking
            if (updatedCount > 0) {
                createPortfolioSnapshot(portfolio, positions.size());
            }

        } catch (Exception e) {
            log.error("Error during scheduled price update: {}", e.getMessage(), e);
        }
    }

    /**
     * Creates a portfolio snapshot for historical tracking
     */
    private void createPortfolioSnapshot(Portfolio portfolio, int activePositions) {
        try {
            // Calculate values manually to avoid lazy loading issues
            List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
            
            BigDecimal totalMarketValue = BigDecimal.ZERO;
            BigDecimal totalCost = BigDecimal.ZERO;
            
            for (Position position : positions) {
                if (position.hasHoldings()) {
                    totalCost = totalCost.add(position.calculateTotalCost());
                    
                    BigDecimal currentPrice = yahooFinanceDataProvider.fetchStockPrice(position.getAsset().getTicker())
                        .orElse(position.getAvgCost());
                    
                    totalMarketValue = totalMarketValue.add(position.getQuantity().multiply(currentPrice));
                }
            }
            
            BigDecimal unrealizedPnL = totalMarketValue.subtract(totalCost);
            BigDecimal returnPercentage = totalCost.compareTo(BigDecimal.ZERO) > 0
                ? unrealizedPnL.divide(totalCost, 6, java.math.RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
                : BigDecimal.ZERO;
            
            PortfolioSnapshot snapshot = PortfolioSnapshot.builder()
                .portfolio(portfolio)
                .totalMarketValue(totalMarketValue)
                .totalCost(totalCost)
                .unrealizedPnL(unrealizedPnL)
                .returnPercentage(returnPercentage)
                .activePositions(activePositions)
                .snapshotSource("AUTO_REFRESH")
                .build();
            
            snapshotRepository.save(snapshot);
            
            log.debug("Created portfolio snapshot - Value: ${}, PnL: ${}", 
                snapshot.getTotalMarketValue(), snapshot.getUnrealizedPnL());
        } catch (Exception e) {
            log.error("Error creating portfolio snapshot: {}", e.getMessage());
        }
    }

    /**
     * Creates a position snapshot for individual stock tracking
     */
    private void createPositionSnapshot(Position position, BigDecimal currentPrice) {
        try {
            PositionSnapshot snapshot = PositionSnapshot.createFromPosition(position, currentPrice);
            positionSnapshotRepository.save(snapshot);
            
            log.debug("Created position snapshot for {} - Price: ${}, PnL: ${}", 
                position.getAsset().getTicker(), currentPrice, snapshot.getUnrealizedPnL());
        } catch (Exception e) {
            log.error("Error creating position snapshot for {}: {}", 
                position.getAsset().getTicker(), e.getMessage());
        }
    }

    /**
     * Manual trigger for immediate price update
     * Can be called via API endpoint for on-demand refresh
     */
    @Transactional
    public void triggerImmediateUpdate() {
        log.info("Manual price update triggered");
        updatePortfolioPrices();
    }
}
