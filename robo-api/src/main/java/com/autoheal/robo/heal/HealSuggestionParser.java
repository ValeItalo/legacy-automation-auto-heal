package com.autoheal.robo.heal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class HealSuggestionParser {

    private final ObjectMapper objectMapper;

    public HealSuggestionParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public HealSuggestion parse(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new IllegalArgumentException("Empty LLM response");
        }
        String cleaned = stripCodeFences(rawResponse.trim());
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("No JSON object found in LLM response: " + rawResponse);
        }
        String jsonSlice = cleaned.substring(start, end + 1);

        try {
            JsonNode root = objectMapper.readTree(jsonSlice);
            String selector = root.path("selector").asText("").trim();
            if (selector.isBlank()) {
                throw new IllegalArgumentException("LLM response is missing non-blank 'selector'");
            }
            double confidence = root.path("confidence").asDouble(-1.0);
            if (confidence < 0.0 || confidence > 1.0) {
                throw new IllegalArgumentException("LLM response 'confidence' must be between 0.0 and 1.0");
            }
            String reasoning = root.path("reasoning").asText("No reasoning provided").trim();
            return new HealSuggestion(selector, confidence, reasoning);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to parse LLM JSON suggestion: " + ex.getMessage(), ex);
        }
    }

    private String stripCodeFences(String text) {
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            if (firstNewline > 0) {
                text = text.substring(firstNewline + 1);
            }
            if (text.endsWith("```")) {
                text = text.substring(0, text.length() - 3);
            }
        }
        return text.trim();
    }
}
