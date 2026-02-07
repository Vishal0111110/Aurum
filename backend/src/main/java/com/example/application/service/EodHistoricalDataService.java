package com.example.application.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class EodHistoricalDataService {

    private static final LocalDate DEFAULT_FROM = LocalDate.parse("2020-01-05");
    private static final LocalDate DEFAULT_TO = LocalDate.parse("2020-02-10");

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String eodBaseUrl;
    private final String eodApiToken;

    public EodHistoricalDataService(
            @Value("${eodhd.api.base-url:https://eodhd.com/api}") String eodBaseUrl,
            @Value("${eodhd.api.token:}") String eodApiToken) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.eodBaseUrl = eodBaseUrl;
        this.eodApiToken = eodApiToken;
    }

    public List<BigDecimal> fetchDefaultDailyCloses(String ticker) {
        return fetchDailyCloses(ticker, DEFAULT_FROM, DEFAULT_TO);
    }

    public List<BigDecimal> fetchDailyCloses(String ticker, LocalDate from, LocalDate to) {
        String normalized = normalizeTicker(ticker);
        if (normalized == null || normalized.isBlank()) {
            return List.of();
        }
        if (eodApiToken == null || eodApiToken.isBlank()) {
            log.warn("EODHD API token is missing. Historical data fetch skipped.");
            return List.of();
        }

        try {
            String url = String.format(
                "%s/eod/%s?from=%s&to=%s&period=d&api_token=%s&fmt=json",
                eodBaseUrl,
                normalized,
                from,
                to,
                eodApiToken
            );

            String response = restTemplate.getForObject(url, String.class);
            if (response == null || response.isBlank()) {
                return List.of();
            }

            List<Map<String, Object>> rows = objectMapper.readValue(
                response,
                new TypeReference<List<Map<String, Object>>>() {}
            );

            List<PricePoint> points = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                BigDecimal close = parseBigDecimal(row.get("close"));
                LocalDate date = parseDate(row.get("date"));
                if (close != null && date != null) {
                    points.add(new PricePoint(date, close));
                }
            }

            points.sort(Comparator.comparing(p -> p.date));
            return points.stream()
                .map(p -> p.close)
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Failed to fetch EOD historical data for {}: {}", normalized, e.getMessage());
            return List.of();
        }
    }

    private String normalizeTicker(String ticker) {
        if (ticker == null) {
            return null;
        }
        String normalized = ticker.trim().toUpperCase(Locale.US);
        if (normalized.equals("MC.US") || normalized.equals("MC")) {
            return "MCD.US";
        }
        if (!normalized.contains(".")) {
            return normalized + ".US";
        }
        return normalized;
    }

    private BigDecimal parseBigDecimal(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return new BigDecimal(value.toString());
        }
        if (value instanceof String str) {
            try {
                return new BigDecimal(str);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private LocalDate parseDate(Object value) {
        if (value == null) return null;
        if (value instanceof String str) {
            try {
                return LocalDate.parse(str);
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private static class PricePoint {
        private final LocalDate date;
        private final BigDecimal close;

        private PricePoint(LocalDate date, BigDecimal close) {
            this.date = Objects.requireNonNull(date);
            this.close = Objects.requireNonNull(close);
        }
    }
}
