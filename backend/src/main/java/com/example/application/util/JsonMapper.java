package com.example.application.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * JsonMapper - Small utility for serializing/deserializing JSON payloads.
 */
public final class JsonMapper {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonMapper() {
    }

    public static String toJson(Object payload) {
        if (payload == null) {
            return "{}";
        }
        try {
            return MAPPER.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Failed to serialize JSON payload", e);
        }
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return MAPPER.readValue(json, Map.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to deserialize JSON payload", e);
        }
    }

    @SuppressWarnings("unchecked")
    public static List<String> fromJsonToList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(json, List.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to deserialize JSON list", e);
        }
    }
}
