package com.example.application.service;

import com.example.api.dto.*;
import com.example.domain.entity.*;
import com.example.domain.exception.*;
import com.example.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * PortfolioService - Core business logic for portfolio management
 * 
 * Design Patterns:
 * - Service Facade: Orchestrates domain entities and repositories
 * - Transaction Script: Manages complex workflows with transactions
 * - Data Transfer Object: Converts between domain and API layers
 * 
 * SOLID Principles:
 * - S: Single Responsibility - portfolio operations only
 * - O: Open/Closed - extensible for new features
 * - D: Dependency Inversion - depends on repository abstractions
 * 
 * Transaction Boundaries:
 * - @Transactional on write operations ensures ACID guarantees
 * - Read-only transactions for queries
 * - Lazy loading strategy for performance
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final AssetRepository assetRepository;
    private final PositionRepository positionRepository;
    private final TransactionRepository transactionRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final PortfolioSnapshotRepository portfolioSnapshotRepository;
    private final PositionSnapshotRepository positionSnapshotRepository;

    /**
     * Creates a new portfolio
     * 
     * @param dto portfolio creation request
     * @return created portfolio data
     */
    @Transactional
    public PortfolioDTO createPortfolio(PortfolioDTO dto) {
        log.info("Creating portfolio with name: {}", dto.getName());

        // Enforce single-portfolio constraint
        if (portfolioRepository.count() > 0) {
            log.warn("Attempt to create multiple portfolios in single-user system");
            throw new BusinessException("SINGLE_PORTFOLIO_CONSTRAINT", 
                "Only one portfolio allowed in single-user system");
        }

        Portfolio portfolio = Portfolio.builder()
            .name(dto.getName())
            .baseCurrency(dto.getBaseCurrency())
            .build();

        Portfolio saved = portfolioRepository.save(portfolio);
        log.info("Portfolio created successfully with ID: {}", saved.getId());

        return mapPortfolioToDTO(saved);
    }

    /**
     * Retrieves the primary portfolio with all positions
     * 
     * @return portfolio with current metrics
     */
    @Transactional(readOnly = true)
    public PortfolioDTO getPortfolioOverview() {
        log.debug("Fetching portfolio overview");

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        return mapPortfolioToDTO(portfolio);
    }

    /**
     * Adds or updates a position in the portfolio (BUY transaction)
     * 
     * Workflow:
     * 1. Find or create asset
     * 2. Find or create position
     * 3. Calculate new average cost using weighted average formula
     * 4. Update position quantity and average cost
     * 5. Record transaction for audit trail
     * 
     * @param request position addition request
     * @return updated position
     */
    @Transactional
    public PositionResponseDTO addPosition(AddPositionRequestDTO request) {
        log.info("Adding position: {} qty={} price={}", 
            request.getTicker(), request.getQuantity(), request.getPrice());

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        // Find or create asset
        Asset asset = assetRepository.findByTicker(request.getTicker())
            .orElseGet(() -> createAsset(request));

        // Find or create position
        Position position = positionRepository.findByPortfolioIdAndAssetId(
                portfolio.getId(), asset.getId())
            .orElseGet(() -> {
                Position newPosition = Position.builder()
                    .portfolio(portfolio)
                    .asset(asset)
                    .quantity(BigDecimal.ZERO)
                    .avgCost(BigDecimal.ZERO)
                    .build();
                return positionRepository.save(newPosition);
            });

        // Calculate new weighted average cost
        BigDecimal oldTotalCost = position.calculateTotalCost();
        BigDecimal newTotalCost = request.getPrice().multiply(request.getQuantity());
        BigDecimal newQuantity = position.getQuantity().add(request.getQuantity());

        BigDecimal newAvgCost;
        if (newQuantity.compareTo(BigDecimal.ZERO) == 0) {
            newAvgCost = BigDecimal.ZERO;
        } else {
            newAvgCost = oldTotalCost.add(newTotalCost)
                .divide(newQuantity, 8, java.math.RoundingMode.HALF_UP);
        }

        position.updatePosition(newQuantity, newAvgCost);
        Position updated = positionRepository.save(position);

        // Record price snapshot for current market price
        PriceSnapshot priceSnapshot = PriceSnapshot.builder()
            .asset(asset)
            .price(request.getPrice())
            .source("TRANSACTION")
            .build();
        priceSnapshotRepository.save(priceSnapshot);
        asset.recordPriceSnapshot(priceSnapshot);

        // Record transaction for audit trail
        Transaction txn = Transaction.builder()
            .portfolio(portfolio)
            .asset(asset)
            .type(Transaction.TransactionType.BUY)
            .quantity(request.getQuantity())
            .price(request.getPrice())
            .build();
        transactionRepository.save(txn);

        log.info("Position added successfully for asset: {}", request.getTicker());
        return mapPositionToDTO(updated);
    }

    /**
     * Reduces or sells a position from the portfolio
     * 
     * Workflow:
     * 1. Find position in portfolio
     * 2. Verify sufficient quantity available
     * 3. Update position quantity
     * 4. Record transaction for audit trail
     * 5. Remove position if quantity becomes zero
     * 
     * @param request position sale request
     * @return updated position
     */
    @Transactional
    public PositionResponseDTO sellPosition(SellPositionRequestDTO request) {
        log.info("Selling position: {} qty={} price={}", 
            request.getTicker(), request.getQuantity(), request.getPrice());

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        Position position = positionRepository.findByPortfolioIdAndAssetTicker(
                portfolio.getId(), request.getTicker())
            .orElseThrow(() -> new PositionNotFoundException(request.getTicker()));

        // Verify sufficient quantity
        if (position.getQuantity().compareTo(request.getQuantity()) < 0) {
            log.warn("Insufficient quantity for sale: ticker={}, held={}, attempting={}", 
                request.getTicker(), position.getQuantity(), request.getQuantity());
            throw new InsufficientQuantityException(
                request.getTicker(), position.getQuantity(), request.getQuantity());
        }

        BigDecimal newQuantity = position.getQuantity().subtract(request.getQuantity());
        
        // Eagerly fetch and cache all data we'll need after deletion
        Long positionId = position.getId();
        BigDecimal quantity = position.getQuantity();
        BigDecimal avgCost = position.getAvgCost();
        LocalDateTime createdAt = position.getCreatedAt();
        LocalDateTime updatedAt = position.getUpdatedAt();
        
        Asset asset = position.getAsset();
        Long assetId = asset.getId();
        String ticker = asset.getTicker();
        String assetType = asset.getAssetType() != null ? asset.getAssetType().name() : "UNKNOWN";
        
        // Get current price before deletion
        BigDecimal currentPrice = priceSnapshotRepository.findLatestByAssetId(assetId)
            .map(PriceSnapshot::getPrice)
            .orElse(avgCost);
        
        // If quantity becomes 0, remove position; otherwise update it
        if (newQuantity.compareTo(BigDecimal.ZERO) == 0) {
            // Remove dependent snapshots to avoid FK constraint issues
            positionSnapshotRepository.deleteByPositionId(positionId);

            portfolio.removePosition(position);
            positionRepository.delete(position);
            log.info("Position closed completely for asset: {}", ticker);
            
            // Build response with cached data
            PositionResponseDTO response = PositionResponseDTO.builder()
                .positionId(positionId)
                .ticker(ticker)
                .assetType(assetType)
                .quantity(newQuantity)
                .avgCost(avgCost)
                .currentPrice(currentPrice)
                .marketValue(newQuantity.multiply(currentPrice))
                .totalCost(BigDecimal.ZERO)
                .unrealizedPnL(BigDecimal.ZERO)
                .returnPercentage(BigDecimal.ZERO)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
            
            // Record transaction for audit trail
            Transaction txn = Transaction.builder()
                .portfolio(portfolio)
                .asset(asset)
                .type(Transaction.TransactionType.SELL)
                .quantity(request.getQuantity().negate())
                .price(request.getPrice())
                .build();
            transactionRepository.save(txn);
            
            log.info("Position sold successfully for asset: {}", ticker);
            return response;
        } else {
            position.updatePosition(newQuantity, avgCost);
            positionRepository.save(position);
            
            // Build response with updated data
            BigDecimal totalCost = newQuantity.multiply(avgCost);
            BigDecimal unrealizedPnL = newQuantity.multiply(currentPrice).subtract(totalCost);
            BigDecimal returnPercentage = totalCost.compareTo(BigDecimal.ZERO) > 0
                ? unrealizedPnL.divide(totalCost, 4, java.math.RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
                : BigDecimal.ZERO;
            
            PositionResponseDTO response = PositionResponseDTO.builder()
                .positionId(positionId)
                .ticker(ticker)
                .assetType(assetType)
                .quantity(newQuantity)
                .avgCost(avgCost)
                .currentPrice(currentPrice)
                .marketValue(newQuantity.multiply(currentPrice))
                .totalCost(totalCost)
                .unrealizedPnL(unrealizedPnL)
                .returnPercentage(returnPercentage)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
            
            // Record transaction for audit trail
            Transaction txn = Transaction.builder()
                .portfolio(portfolio)
                .asset(asset)
                .type(Transaction.TransactionType.SELL)
                .quantity(request.getQuantity().negate())
                .price(request.getPrice())
                .build();
            transactionRepository.save(txn);

            log.info("Position sold successfully for asset: {}", ticker);
            return response;
        }
    }

    /**
     * Removes a position completely from the portfolio
     * 
     * @param ticker asset ticker
     */
    @Transactional
    public void removePosition(String ticker) {
        log.info("Removing position completely: {}", ticker);

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        Position position = positionRepository.findByPortfolioIdAndAssetTicker(
                portfolio.getId(), ticker)
            .orElseThrow(() -> new PositionNotFoundException(ticker));

        // Remove dependent snapshots to avoid FK constraint issues
        positionSnapshotRepository.deleteByPositionId(position.getId());

        portfolio.removePosition(position);
        positionRepository.delete(position);

        log.info("Position removed successfully for asset: {}", ticker);
    }

    /**
     * Retrieves all positions in the portfolio
     * 
     * @return list of positions with current market data
     */
    @Transactional(readOnly = true)
    public List<PositionResponseDTO> listPositions() {
        log.debug("Listing all positions");

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        return positionRepository.findAllByPortfolioId(portfolio.getId())
            .stream()
            .filter(Position::hasHoldings)
            .map(this::mapPositionToDTO)
            .collect(Collectors.toList());
    }

    /**
     * Retrieves current performance metrics
     * 
     * @return current performance
     */
    @Transactional(readOnly = true)
    public PerformanceResponseDTO getPerformance() {
        log.debug("Calculating performance metrics");

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        // Calculate values manually to avoid lazy loading issues
        List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
        
        BigDecimal totalMarketValue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        
        for (Position position : positions) {
            if (position.hasHoldings()) {
                totalCost = totalCost.add(position.calculateTotalCost());
                
                BigDecimal currentPrice = priceSnapshotRepository.findLatestByAssetId(position.getAsset().getId())
                    .map(PriceSnapshot::getPrice)
                    .orElse(position.getAvgCost());
                
                totalMarketValue = totalMarketValue.add(position.getQuantity().multiply(currentPrice));
            }
        }
        
        BigDecimal unrealizedPnL = totalMarketValue.subtract(totalCost);
        BigDecimal returnPercentage = totalCost.compareTo(BigDecimal.ZERO) > 0
            ? unrealizedPnL.divide(totalCost, 6, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;

        return PerformanceResponseDTO.builder()
            .totalValue(totalMarketValue)
            .totalCost(totalCost)
            .unrealizedPnL(unrealizedPnL)
            .returnPercentage(returnPercentage)
            .activePositions((int) positionRepository.countActivePositions(portfolio.getId()))
            .totalTransactions(transactionRepository.countByPortfolioId(portfolio.getId()))
            .calculatedAt(LocalDateTime.now())
            .build();
    }

    /**
     * Retrieves performance history for a specific time period
     * 
     * @param period time period (today, week, month, ytd, all)
     * @return performance history
     */
    @Transactional(readOnly = true)
    public PerformanceHistoryResponseDTO getPerformanceHistory(String period) {
        log.debug("Getting performance history for period: {}", period);

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        // Calculate current values
        BigDecimal currentValue = portfolio.calculateTotalMarketValue();
        BigDecimal currentCost = portfolio.calculateTotalCost();

        // Fetch historical snapshots from database
        LocalDateTime startTime = LocalDateTime.now().minusDays(getPerformanceDaysForPeriod(period));
        List<PortfolioSnapshot> snapshots = portfolioSnapshotRepository.findByPortfolioIdAndTimeRange(
            portfolio.getId(), startTime, LocalDateTime.now()
        );

        // Convert snapshots to data points
        List<PerformanceHistoryPointDTO> dataPoints;
        if (snapshots.isEmpty()) {
            // Fallback if no snapshots exist yet
            dataPoints = List.of(
                PerformanceHistoryPointDTO.builder()
                    .timestamp(startTime)
                    .portfolioValue(currentCost)
                    .costBasis(currentCost)
                    .unrealizedPnL(BigDecimal.ZERO)
                    .returnPercentage(BigDecimal.ZERO)
                    .build(),
                PerformanceHistoryPointDTO.builder()
                    .timestamp(LocalDateTime.now())
                    .portfolioValue(currentValue)
                    .costBasis(currentCost)
                    .unrealizedPnL(portfolio.calculateUnrealizedPnL())
                    .returnPercentage(portfolio.calculateReturnPercentage())
                    .build()
            );
        } else {
            // Use actual snapshot data
            dataPoints = snapshots.stream()
                .map(snapshot -> PerformanceHistoryPointDTO.builder()
                    .timestamp(snapshot.getTimestamp())
                    .portfolioValue(snapshot.getTotalMarketValue())
                    .costBasis(snapshot.getTotalCost())
                    .unrealizedPnL(snapshot.getUnrealizedPnL())
                    .returnPercentage(snapshot.getReturnPercentage())
                    .build())
                .collect(Collectors.toList());
        }

        // Calculate change from first to last snapshot
        BigDecimal startValue = dataPoints.isEmpty() ? currentCost : dataPoints.get(0).getPortfolioValue();
        BigDecimal change = currentValue.subtract(startValue);
        BigDecimal changePercent = startValue.compareTo(BigDecimal.ZERO) > 0 
            ? change.divide(startValue, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;

        return PerformanceHistoryResponseDTO.builder()
            .period(period)
            .currentValue(currentValue)
            .startValue(startValue)
            .change(change)
            .changePercent(changePercent)
            .dataPoints(dataPoints)
            .build();
    }

    /**
     * Retrieves performance history for a specific position since purchase
     * 
     * @param ticker asset ticker symbol
     * @return position performance history from purchase date
     */
    @Transactional(readOnly = true)
    public PositionPerformanceHistoryDTO getPositionPerformanceHistory(String ticker) {
        log.debug("Getting position performance history for: {}", ticker);

        Portfolio portfolio = portfolioRepository.findPrimaryPortfolio()
            .orElseThrow(() -> new PortfolioNotFoundException("No portfolio found"));

        Position position = positionRepository.findByPortfolioIdAndAssetTicker(
                portfolio.getId(), ticker)
            .orElseThrow(() -> new PositionNotFoundException(ticker));

        // Fetch all snapshots since position creation
        List<PositionSnapshot> snapshots = positionSnapshotRepository.findAllSincePositionCreation(position.getId());

        // Get current price
        BigDecimal currentPrice = priceSnapshotRepository.findLatestByAssetId(position.getAsset().getId())
            .map(PriceSnapshot::getPrice)
            .orElse(position.getAvgCost());

        BigDecimal currentMarketValue = position.getQuantity().multiply(currentPrice);
        BigDecimal costBasis = position.calculateTotalCost();
        BigDecimal unrealizedPnL = currentMarketValue.subtract(costBasis);
        BigDecimal returnPercentage = costBasis.compareTo(BigDecimal.ZERO) > 0
            ? unrealizedPnL.divide(costBasis, 6, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;

        // Convert snapshots to data points
        List<PositionSnapshotPointDTO> dataPoints = snapshots.stream()
            .map(snapshot -> PositionSnapshotPointDTO.builder()
                .timestamp(snapshot.getTimestamp())
                .currentPrice(snapshot.getCurrentPrice())
                .marketValue(snapshot.getMarketValue())
                .unrealizedPnL(snapshot.getUnrealizedPnL())
                .returnPercentage(snapshot.getReturnPercentage())
                .build())
            .collect(Collectors.toList());

        // Add current state as the latest data point if no snapshots exist yet
        if (dataPoints.isEmpty()) {
            dataPoints.add(PositionSnapshotPointDTO.builder()
                .timestamp(LocalDateTime.now())
                .currentPrice(currentPrice)
                .marketValue(currentMarketValue)
                .unrealizedPnL(unrealizedPnL)
                .returnPercentage(returnPercentage)
                .build());
        }

        return PositionPerformanceHistoryDTO.builder()
            .positionId(position.getId())
            .ticker(ticker)
            .currentPrice(currentPrice)
            .currentMarketValue(currentMarketValue)
            .costBasis(costBasis)
            .unrealizedPnL(unrealizedPnL)
            .returnPercentage(returnPercentage)
            .purchaseDate(position.getCreatedAt())
            .dataPoints(dataPoints)
            .build();
    }

    private int getPerformanceDaysForPeriod(String period) {
        return switch (period.toLowerCase()) {
            case "today", "intraday" -> 1;
            case "week" -> 7;
            case "month" -> 30;
            case "ytd" -> 90; // Simplified
            default -> 365;
        };
    }

    /**
     * Helper: Creates a new asset from request
     */
    private Asset createAsset(AddPositionRequestDTO request) {
        log.info("Creating new asset: {} type={}", request.getTicker(), request.getAssetType());

        Asset.AssetType assetType = parseAssetType(request.getAssetType());

        Asset asset = Asset.builder()
            .ticker(request.getTicker())
            .assetType(assetType)
            .exchange(request.getExchange())
            .currency("USD") // Default currency
            .build();

        return assetRepository.save(asset);
    }

    /**
     * Helper: Parses asset type string
     */
    private Asset.AssetType parseAssetType(String type) {
        try {
            return Asset.AssetType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid asset type: {}", type);
            throw new InvalidAssetTypeException(type);
        }
    }

    /**
     * Helper: Maps Portfolio entity to DTO
     */
    private PortfolioDTO mapPortfolioToDTO(Portfolio portfolio) {
        // Fetch all positions with their current prices
        List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
        
        // Calculate total market value and cost manually to avoid lazy loading
        BigDecimal totalMarketValue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        
        for (Position position : positions) {
            if (position.hasHoldings()) {
                totalCost = totalCost.add(position.calculateTotalCost());
                
                // Get current price from repository
                BigDecimal currentPrice = priceSnapshotRepository.findLatestByAssetId(position.getAsset().getId())
                    .map(PriceSnapshot::getPrice)
                    .orElse(position.getAvgCost());
                
                totalMarketValue = totalMarketValue.add(position.getQuantity().multiply(currentPrice));
            }
        }
        
        BigDecimal unrealizedPnL = totalMarketValue.subtract(totalCost);
        BigDecimal returnPercentage = totalCost.compareTo(BigDecimal.ZERO) > 0
            ? unrealizedPnL.divide(totalCost, 6, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;
        
        return PortfolioDTO.builder()
            .portfolioId(portfolio.getId())
            .name(portfolio.getName())
            .baseCurrency(portfolio.getBaseCurrency())
            .totalMarketValue(totalMarketValue)
            .totalCost(totalCost)
            .unrealizedPnL(unrealizedPnL)
            .returnPercentage(returnPercentage)
            .createdAt(portfolio.getCreatedAt())
            .lastUpdated(portfolio.getUpdatedAt())
            .build();
    }

    /**
     * Helper: Maps Position entity to DTO
     */
    private PositionResponseDTO mapPositionToDTO(Position position) {
        // Fetch current price from repository to avoid lazy loading issues
        BigDecimal currentPrice = priceSnapshotRepository.findLatestByAssetId(position.getAsset().getId())
            .map(PriceSnapshot::getPrice)
            .orElse(position.getAvgCost()); // Fallback to avg cost if no price snapshot exists
        
        return mapPositionToDTO(position, currentPrice);
    }

    /**
     * Helper: Maps Position entity to DTO with provided price
     */
    private PositionResponseDTO mapPositionToDTO(Position position, BigDecimal currentPrice) {
        Asset asset = position.getAsset();
        String assetType = asset.getAssetType() != null ? asset.getAssetType().name() : "UNKNOWN";
        
        return PositionResponseDTO.builder()
            .positionId(position.getId())
            .ticker(asset.getTicker())
            .assetType(assetType)
            .quantity(position.getQuantity())
            .avgCost(position.getAvgCost())
            .currentPrice(currentPrice)
            .marketValue(position.getQuantity().multiply(currentPrice))
            .totalCost(position.calculateTotalCost())
            .unrealizedPnL(position.getQuantity().multiply(currentPrice).subtract(position.calculateTotalCost()))
            .returnPercentage(position.calculateReturnPercentage())
            .createdAt(position.getCreatedAt())
            .updatedAt(position.getUpdatedAt())
            .build();
    }
}
