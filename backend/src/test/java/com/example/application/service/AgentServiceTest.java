package com.example.application.service;

import com.example.api.dto.AgentSignalDTO;
import com.example.domain.entity.AgentAssessment;
import com.example.domain.entity.AgentSignal;
import com.example.domain.repository.AgentAlertRepository;
import com.example.domain.repository.AgentAssessmentRepository;
import com.example.domain.repository.AgentReliabilityRepository;
import com.example.domain.repository.AgentSignalRepository;
import com.example.domain.repository.ArbitrationRecordRepository;
import com.example.domain.repository.PortfolioRepository;
import com.example.domain.repository.PositionRepository;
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
@DisplayName("AgentService Tests")
class AgentServiceTest {

    private AgentService agentService;

    @Mock
    private AgentAssessmentRepository agentAssessmentRepository;
    @Mock
    private AgentSignalRepository agentSignalRepository;
    @Mock
    private ArbitrationRecordRepository arbitrationRecordRepository;
    @Mock
    private AgentReliabilityRepository agentReliabilityRepository;
    @Mock
    private AgentAlertRepository agentAlertRepository;
    @Mock
    private PortfolioRepository portfolioRepository;
    @Mock
    private PositionRepository positionRepository;
    @Mock
    private YahooFinanceDataProvider yahooFinanceDataProvider;
    @Mock
    private GeminiClient geminiClient;

    @BeforeEach
    void setUp() {
        agentService = new AgentService(
            agentAssessmentRepository,
            agentSignalRepository,
            arbitrationRecordRepository,
            agentReliabilityRepository,
            agentAlertRepository,
            portfolioRepository,
            positionRepository,
            yahooFinanceDataProvider,
            geminiClient);
    }

    @Test
    @DisplayName("Should return default assessment when none exists")
    void testGetLatestAssessment_Default() {
        when(agentAssessmentRepository.findTopByAgentTypeOrderByCreatedAtDesc(AgentAssessment.AgentType.RISK))
            .thenReturn(java.util.Optional.empty());

        var response = agentService.getLatestAssessment(AgentAssessment.AgentType.RISK);

        assertEquals(AgentAssessment.AgentType.RISK, response.getAgentType());
        assertNotNull(response.getSummary());
    }

    @Test
    @DisplayName("Should add agent signal")
    void testAddSignal() {
        AgentSignal saved = AgentSignal.builder()
            .id(1L)
            .agentType(AgentAssessment.AgentType.ALPHA)
            .symbol("AAPL")
            .confidence(new BigDecimal("0.8"))
            .build();
        when(agentSignalRepository.save(any(AgentSignal.class))).thenReturn(saved);

        AgentSignalDTO response = agentService.addSignal(AgentSignalDTO.builder()
            .agentType(AgentAssessment.AgentType.ALPHA)
            .symbol("AAPL")
            .confidence(new BigDecimal("0.8"))
            .build());

        assertEquals("AAPL", response.getSymbol());
        verify(agentSignalRepository, times(1)).save(any(AgentSignal.class));
    }
}
