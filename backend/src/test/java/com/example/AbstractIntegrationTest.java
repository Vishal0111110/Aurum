package com.example;

import com.example.domain.entity.*;
import com.example.domain.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

/**
 * Base integration test class with common setup and utilities
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired
    protected RiskLimitRepository riskLimitRepository;

    @Autowired
    protected HypothesisRepository hypothesisRepository;

    @Autowired
    protected DecisionEntryRepository decisionEntryRepository;

    @Autowired
    protected AgentAssessmentRepository agentAssessmentRepository;

    @Autowired
    protected BehaviorPatternRepository behaviorPatternRepository;

    @Autowired
    protected DataSourceRepository dataSourceRepository;

    @Autowired
    protected SystemConfigRepository systemConfigRepository;

    @BeforeEach
    public void setUp() {
        cleanupDatabase();
        initializeTestData();
    }

    protected void cleanupDatabase() {
        decisionEntryRepository.deleteAll();
        hypothesisRepository.deleteAll();
        riskLimitRepository.deleteAll();
        agentAssessmentRepository.deleteAll();
        behaviorPatternRepository.deleteAll();
        dataSourceRepository.deleteAll();
        systemConfigRepository.deleteAll();
    }

    protected void initializeTestData() {
        // Create default system config
        SystemConfig config = SystemConfig.builder()
                .defaultMode("SIMULATION")
                .autoSwitchToLive(false)
                .dataRetentionYears(5)
                .researchArchiveMonths(12)
                .calculationVersion("1.0")
                .build();
        systemConfigRepository.save(config);

        // Create default risk limits
        RiskLimit riskLimit = RiskLimit.builder()
                .maxPositionSizePercent(new BigDecimal("15.0"))
                .maxSectorExposurePercent(new BigDecimal("35.0"))
                .maxSingleStockRiskAmount(new BigDecimal("50000.0"))
                .dailyLossLimitAmount(new BigDecimal("10000.0"))
                .requireJournalForLargePositions(true)
                .warnCorrelationPercent(new BigDecimal("0.75"))
                .warnDrawdownPercent(new BigDecimal("10.0"))
                .build();
        riskLimitRepository.save(riskLimit);
    }

    protected void assertSuccessResponse(ResponseEntity<?> response) {
        assert response.getStatusCode().is2xxSuccessful() :
                "Expected 2xx status, got " + response.getStatusCode();
    }

    protected void assertNotFoundResponse(ResponseEntity<?> response) {
        assert response.getStatusCode() == HttpStatus.NOT_FOUND :
                "Expected 404 status, got " + response.getStatusCode();
    }

    protected void assertBadRequestResponse(ResponseEntity<?> response) {
        assert response.getStatusCode() == HttpStatus.BAD_REQUEST :
                "Expected 400 status, got " + response.getStatusCode();
    }
}
