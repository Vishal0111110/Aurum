package com.example.application.service;

import com.example.api.dto.DataSourceDTO;
import com.example.api.dto.OrderExecutionDTO;
import com.example.domain.entity.DataSource;
import com.example.domain.entity.OrderExecution;
import com.example.domain.repository.DataSourceRepository;
import com.example.domain.repository.OrderExecutionRepository;
import com.example.domain.repository.PriceConfidenceRepository;
import com.example.domain.repository.SlippageReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MarketRealityService Tests")
class MarketRealityServiceTest {

    private MarketRealityService marketRealityService;

    @Mock
    private DataSourceRepository dataSourceRepository;
    @Mock
    private PriceConfidenceRepository priceConfidenceRepository;
    @Mock
    private OrderExecutionRepository orderExecutionRepository;
    @Mock
    private SlippageReportRepository slippageReportRepository;

    @BeforeEach
    void setUp() {
        marketRealityService = new MarketRealityService(
            dataSourceRepository,
            priceConfidenceRepository,
            orderExecutionRepository,
            slippageReportRepository);
    }

    @Test
    @DisplayName("Should upsert data source")
    void testUpsertDataSource() {
        DataSource saved = DataSource.builder()
            .id(1L)
            .name("Yahoo")
            .status("LIVE")
            .build();
        when(dataSourceRepository.save(any(DataSource.class))).thenReturn(saved);

        DataSourceDTO response = marketRealityService.upsertDataSource(DataSourceDTO.builder()
            .name("Yahoo")
            .status("LIVE")
            .build());

        assertEquals("Yahoo", response.getName());
        verify(dataSourceRepository, times(1)).save(any(DataSource.class));
    }

    @Test
    @DisplayName("Should record execution")
    void testRecordExecution() {
        OrderExecution saved = OrderExecution.builder()
            .id(1L)
            .symbol("AAPL")
            .slippage(new BigDecimal("0.12"))
            .build();
        when(orderExecutionRepository.save(any(OrderExecution.class))).thenReturn(saved);

        OrderExecutionDTO response = marketRealityService.recordExecution(OrderExecutionDTO.builder()
            .symbol("AAPL")
            .slippage(new BigDecimal("0.12"))
            .build());

        assertEquals("AAPL", response.getSymbol());
        verify(orderExecutionRepository, times(1)).save(any(OrderExecution.class));
    }
}
