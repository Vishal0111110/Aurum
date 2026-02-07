package com.example.application.service;

import com.example.api.dto.BacktestRequestDTO;
import com.example.api.dto.BacktestRunDTO;
import com.example.api.dto.HypothesisDTO;
import com.example.domain.entity.Hypothesis;
import com.example.domain.entity.PromotionChecklist;
import com.example.domain.repository.BacktestRunRepository;
import com.example.domain.repository.HypothesisRepository;
import com.example.domain.repository.PaperTradeSessionRepository;
import com.example.domain.repository.PromotionChecklistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ResearchService Tests")
class ResearchServiceTest {

    private ResearchService researchService;

    @Mock
    private HypothesisRepository hypothesisRepository;
    @Mock
    private BacktestRunRepository backtestRunRepository;
    @Mock
    private PaperTradeSessionRepository paperTradeSessionRepository;
    @Mock
    private PromotionChecklistRepository promotionChecklistRepository;

    @BeforeEach
    void setUp() {
        researchService = new ResearchService(
            hypothesisRepository,
            backtestRunRepository,
            paperTradeSessionRepository,
            promotionChecklistRepository);
    }

    @Test
    @DisplayName("Should create hypothesis and checklist")
    void testCreateHypothesis() {
        Hypothesis saved = Hypothesis.builder()
            .id(1L)
            .name("Mean Reversion")
            .status(Hypothesis.Status.ACTIVE)
            .build();

        when(hypothesisRepository.save(any(Hypothesis.class))).thenReturn(saved);
        when(promotionChecklistRepository.save(any(PromotionChecklist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HypothesisDTO request = HypothesisDTO.builder().name("Mean Reversion").build();
        HypothesisDTO response = researchService.createHypothesis(request);

        assertEquals("Mean Reversion", response.getName());
        verify(promotionChecklistRepository, times(1)).save(any(PromotionChecklist.class));
    }

    @Test
    @DisplayName("Should run backtest and return result")
    void testRunBacktest() {
        Hypothesis hypothesis = Hypothesis.builder().id(2L).name("Momentum").build();
        when(hypothesisRepository.findById(2L)).thenReturn(Optional.of(hypothesis));
        when(backtestRunRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        BacktestRequestDTO request = new BacktestRequestDTO();
        request.setStartDate(LocalDate.now().minusDays(30));
        request.setEndDate(LocalDate.now());
        request.setInitialCapital(new BigDecimal("100000"));

        BacktestRunDTO result = researchService.runBacktest(2L, request);

        assertEquals(new BigDecimal("100000"), result.getInitialCapital());
        assertEquals(2L, result.getHypothesisId());
    }
}
