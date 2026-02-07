package com.example.application.service;

import com.example.api.dto.BehaviorPatternDTO;
import com.example.domain.entity.BehaviorPattern;
import com.example.domain.repository.AgentDisagreementRepository;
import com.example.domain.repository.BehaviorMetricRepository;
import com.example.domain.repository.BehaviorPatternRepository;
import com.example.domain.repository.PortfolioRepository;
import com.example.domain.repository.TransactionRepository;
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
@DisplayName("BehaviorService Tests")
class BehaviorServiceTest {

    private BehaviorService behaviorService;

    @Mock
    private BehaviorPatternRepository behaviorPatternRepository;
    @Mock
    private BehaviorMetricRepository behaviorMetricRepository;
    @Mock
    private AgentDisagreementRepository agentDisagreementRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private PortfolioRepository portfolioRepository;

    @BeforeEach
    void setUp() {
        behaviorService = new BehaviorService(
            behaviorPatternRepository,
            behaviorMetricRepository,
            agentDisagreementRepository,
            transactionRepository,
            portfolioRepository);
    }

    @Test
    @DisplayName("Should create behavior pattern")
    void testCreatePattern() {
        BehaviorPattern saved = BehaviorPattern.builder()
            .id(1L)
            .name("Loss Aversion")
            .confidence(new BigDecimal("78"))
            .validationStatus(BehaviorPattern.ValidationStatus.HYPOTHESIS)
            .build();
        when(behaviorPatternRepository.save(any(BehaviorPattern.class))).thenReturn(saved);

        BehaviorPatternDTO response = behaviorService.createPattern(BehaviorPatternDTO.builder()
            .name("Loss Aversion")
            .confidence(new BigDecimal("78"))
            .validationStatus(BehaviorPattern.ValidationStatus.HYPOTHESIS)
            .build());

        assertEquals("Loss Aversion", response.getName());
        verify(behaviorPatternRepository, times(1)).save(any(BehaviorPattern.class));
    }
}
