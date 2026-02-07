package com.example.api.integration;

import com.example.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * Comprehensive Integration Tests for AURUM Backend
 * Tests all 7 modules with real REST calls
 */
public class ComprehensiveIntegrationTest extends AbstractIntegrationTest {

    // ==================== RISK MODULE ====================

    @Test
    public void testRiskModule_GetSummary() {
        var response = restTemplate.getForEntity("/api/v1/risk/summary", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testRiskModule_GetLimits() {
        var response = restTemplate.getForEntity("/api/v1/risk/limits", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== RESEARCH MODULE ====================

    @Test
    public void testResearchModule_ListHypotheses() {
        var response = restTemplate.getForEntity("/api/v1/research/hypotheses", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== DECISION JOURNAL MODULE ====================

    @Test
    public void testDecisionModule_ListEntries() {
        var response = restTemplate.getForEntity("/api/v1/journal/entries", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== AGENT MODULE ====================

    @Test
    public void testAgentModule_GetAssessment() {
        var response = restTemplate.getForEntity("/api/v1/agents/assessments/ALPHA", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testAgentModule_GetArbitration() {
        var response = restTemplate.getForEntity("/api/v1/agents/arbitration", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== BEHAVIOR MODULE ====================

    @Test
    public void testBehaviorModule_ListPatterns() {
        var response = restTemplate.getForEntity("/api/v1/behavior/patterns", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testBehaviorModule_ListMetrics() {
        var response = restTemplate.getForEntity("/api/v1/behavior/metrics", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== MARKET REALITY MODULE ====================

    @Test
    public void testMarketModule_ListDataSources() {
        var response = restTemplate.getForEntity("/api/v1/market-reality/data-sources", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testMarketModule_ListExecutions() {
        var response = restTemplate.getForEntity("/api/v1/market-reality/executions", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testMarketModule_GetSlippage() {
        var response = restTemplate.getForEntity("/api/v1/market-reality/slippage", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== CONFIGURATION MODULE ====================

    @Test
    public void testConfigModule_GetSystemConfig() {
        var response = restTemplate.getForEntity("/api/v1/config/system", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testConfigModule_ListAgentConfigs() {
        var response = restTemplate.getForEntity("/api/v1/config/agents", Object.class);
        assertSuccessResponse(response);
    }

    @Test
    public void testConfigModule_GetUserPreferences() {
        var response = restTemplate.getForEntity("/api/v1/config/preferences", Object.class);
        assertSuccessResponse(response);
    }

    // ==================== FULL SYSTEM TESTS ====================

    @Test
    public void testAllModulesRespond() {
        // Test that all 7 modules respond to requests
        testRiskModule_GetSummary();
        testResearchModule_ListHypotheses();
        testDecisionModule_ListEntries();
        testAgentModule_GetAssessment();
        testBehaviorModule_ListPatterns();
        testMarketModule_ListDataSources();
        testConfigModule_GetSystemConfig();
    }
}
