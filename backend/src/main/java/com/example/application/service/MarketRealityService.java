package com.example.application.service;

import com.example.api.dto.*;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.*;
import com.example.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MarketRealityService {

    private final DataSourceRepository dataSourceRepository;
    private final PriceConfidenceRepository priceConfidenceRepository;
    private final OrderExecutionRepository orderExecutionRepository;
    private final SlippageReportRepository slippageReportRepository;

    @Transactional(readOnly = true)
    public List<DataSourceDTO> listDataSources() {
        return dataSourceRepository.findAll().stream()
            .map(this::mapDataSource)
            .collect(Collectors.toList());
    }

    @Transactional
    public DataSourceDTO upsertDataSource(DataSourceDTO request) {
        DataSource source = request.getId() != null
            ? dataSourceRepository.findById(request.getId()).orElse(new DataSource())
            : new DataSource();

        source.setName(request.getName());
        source.setStatus(request.getStatus());
        source.setLatencyMs(request.getLatencyMs());
        source.setConfidenceBand(request.getConfidenceBand());
        source.setPriorityRank(request.getPriorityRank());

        return mapDataSource(dataSourceRepository.save(source));
    }

    @Transactional(readOnly = true)
    public PriceConfidenceDTO getPriceConfidence(String symbol) {
        return priceConfidenceRepository.findTopBySymbolOrderByCapturedAtDesc(symbol)
            .map(this::mapPriceConfidence)
            .orElse(PriceConfidenceDTO.builder().symbol(symbol).build());
    }

    @Transactional
    public PriceConfidenceDTO recordPriceConfidence(PriceConfidenceDTO request) {
        PriceConfidence confidence = PriceConfidence.builder()
            .symbol(request.getSymbol())
            .currentPrice(request.getCurrentPrice())
            .lowerBand(request.getLowerBand())
            .upperBand(request.getUpperBand())
            .stalenessSeconds(request.getStalenessSeconds())
            .build();
        return mapPriceConfidence(priceConfidenceRepository.save(confidence));
    }

    @Transactional(readOnly = true)
    public List<OrderExecutionDTO> listExecutions() {
        return orderExecutionRepository.findAll().stream()
            .map(this::mapOrderExecution)
            .collect(Collectors.toList());
    }

    @Transactional
    public OrderExecutionDTO recordExecution(OrderExecutionDTO request) {
        OrderExecution execution = OrderExecution.builder()
            .symbol(request.getSymbol())
            .side(request.getSide())
            .quantity(request.getQuantity())
            .orderType(request.getOrderType())
            .status(request.getStatus())
            .expectedFillPrice(request.getExpectedFillPrice())
            .actualFillPrice(request.getActualFillPrice())
            .slippage(request.getSlippage())
            .build();

        return mapOrderExecution(orderExecutionRepository.save(execution));
    }

    @Transactional(readOnly = true)
    public SlippageReportDTO getSlippageReport() {
        return slippageReportRepository.findTopByOrderByCreatedAtDesc()
            .map(this::mapSlippage)
            .orElse(SlippageReportDTO.builder().build());
    }

    @Transactional
    public SlippageReportDTO updateSlippageReport(SlippageReportDTO request) {
        SlippageReport report = SlippageReport.builder()
            .averageSlippage(request.getAverageSlippage())
            .averageSlippagePercent(request.getAverageSlippagePercent())
            .detailsJson(JsonMapper.toJson(request.getDetails()))
            .build();
        return mapSlippage(slippageReportRepository.save(report));
    }

    private DataSourceDTO mapDataSource(DataSource source) {
        return DataSourceDTO.builder()
            .id(source.getId())
            .name(source.getName())
            .status(source.getStatus())
            .latencyMs(source.getLatencyMs())
            .confidenceBand(source.getConfidenceBand())
            .priorityRank(source.getPriorityRank())
            .updatedAt(source.getUpdatedAt())
            .build();
    }

    private PriceConfidenceDTO mapPriceConfidence(PriceConfidence confidence) {
        return PriceConfidenceDTO.builder()
            .id(confidence.getId())
            .symbol(confidence.getSymbol())
            .currentPrice(confidence.getCurrentPrice())
            .lowerBand(confidence.getLowerBand())
            .upperBand(confidence.getUpperBand())
            .stalenessSeconds(confidence.getStalenessSeconds())
            .capturedAt(confidence.getCapturedAt())
            .build();
    }

    private OrderExecutionDTO mapOrderExecution(OrderExecution execution) {
        return OrderExecutionDTO.builder()
            .id(execution.getId())
            .symbol(execution.getSymbol())
            .side(execution.getSide())
            .quantity(execution.getQuantity())
            .orderType(execution.getOrderType())
            .status(execution.getStatus())
            .expectedFillPrice(execution.getExpectedFillPrice())
            .actualFillPrice(execution.getActualFillPrice())
            .slippage(execution.getSlippage())
            .createdAt(execution.getCreatedAt())
            .build();
    }

    private SlippageReportDTO mapSlippage(SlippageReport report) {
        return SlippageReportDTO.builder()
            .averageSlippage(report.getAverageSlippage())
            .averageSlippagePercent(report.getAverageSlippagePercent())
            .details(JsonMapper.fromJson(report.getDetailsJson()))
            .createdAt(report.getCreatedAt())
            .build();
    }
}
