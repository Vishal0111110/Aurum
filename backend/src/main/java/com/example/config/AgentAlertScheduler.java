package com.example.config;

import com.example.application.service.AgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled task to periodically refresh AI-powered agent alerts.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AgentAlertScheduler {

    private final AgentService agentService;

    /**
     * Generate fresh AI alerts every 15 minutes using Gemini 2.0 Flash.
     * This ensures the Live Intelligence panel always shows recent insights
     * from all 4 agents: Risk Manager, Behavioral Analyst, Alpha Trader, and Contrarian.
     */
    @Scheduled(fixedRate = 900000) // 15 minutes = 900,000 ms
    public void refreshAgentAlerts() {
        log.info("Scheduled task: Refreshing AI-powered agent alerts...");
        try {
            agentService.generateAndSaveAlerts();
            log.info("Scheduled task: Agent alerts refreshed successfully");
        } catch (Exception e) {
            log.error("Scheduled task: Failed to refresh agent alerts", e);
        }
    }
}
