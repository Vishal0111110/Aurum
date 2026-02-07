package com.example.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GeminiClient - simple client for Gemini API.
 */
@Service
@Slf4j
public class GeminiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String baseUrl;
    private final String model;

    public GeminiClient(
            @Value("${gemini.api.key:}") String apiKey,
            @Value("${gemini.api.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${gemini.api.model:gemini-1.5-flash}") String model) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
    }

    public String generateText(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key not configured - using fallback insights");
            return getFallbackInsight(prompt);
        }

        try {
            String url = String.format("%s/models/%s:generateContent?key=%s", baseUrl, model, apiKey);

            Map<String, Object> body = new HashMap<>();
            body.put("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
            body.put("generationConfig", Map.of("temperature", 0.4));

            log.debug("Calling Gemini API with model: {}", model);
            String response = restTemplate.postForObject(url, body, String.class);
            if (response == null || response.isBlank()) {
                log.warn("Gemini API returned empty response - using fallback");
                return getFallbackInsight(prompt);
            }

            JsonNode root = objectMapper.readTree(response);
            
            // Check for API errors
            if (root.has("error")) {
                log.warn("Gemini API error: {}", root.path("error").path("message").asText());
                return getFallbackInsight(prompt);
            }
            
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                log.warn("No candidates in Gemini response - using fallback");
                return getFallbackInsight(prompt);
            }
            JsonNode content = candidates.get(0).path("content");
            if (content.isMissingNode()) {
                log.warn("No content in candidate - using fallback");
                return getFallbackInsight(prompt);
            }
            JsonNode parts = content.path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                log.warn("No parts in content - using fallback");
                return getFallbackInsight(prompt);
            }
            JsonNode text = parts.get(0).path("text");
            String result = text.isMissingNode() ? getFallbackInsight(prompt) : text.asText();
            log.debug("Generated insight successfully");
            return result;

        } catch (Exception e) {
            log.warn("Gemini API error: {}", e.getMessage());
            return getFallbackInsight(prompt);
        }
    }

    private String getFallbackInsight(String prompt) {
        // Extract agent type from prompt to provide relevant fallback insights
        if (prompt.contains("PORTFOLIO ANALYST")) {
            return "Portfolio is diversified with mixed performance. Review allocation, rebalance if needed, and monitor sector exposure.";
        } else if (prompt.contains("RISK MANAGER")) {
            return "Monitor portfolio volatility and maintain diversification. Consider position sizing limits to manage downside risk.";
        } else if (prompt.contains("BEHAVIORAL PSYCHOLOGIST")) {
            return "Avoid emotional decision-making. Stick to your investment plan and maintain discipline during market fluctuations.";
        } else if (prompt.contains("ALPHA SEEKER")) {
            return "Focus on high-conviction positions with strong fundamentals. Consider technical indicators for entry/exit timing.";
        } else if (prompt.contains("DEVIL'S ADVOCATE")) {
            return "When consensus is overwhelmingly bullish, consider taking profits. Look for oversold opportunities in quality assets.";
        } else if (prompt.contains("DEBATE MODERATOR")) {
            return "Multiple perspectives suggest a balanced approach. Consider your risk tolerance, time horizon, and rebalancing needs.";
        } else {
            return "Portfolio analysis complete. Review positions, assess risk-adjusted returns, and align with long-term strategy.";
        }
    }
}
