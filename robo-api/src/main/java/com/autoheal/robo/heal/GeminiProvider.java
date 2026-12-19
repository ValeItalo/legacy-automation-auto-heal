package com.autoheal.robo.heal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class GeminiProvider implements LlmProvider {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final HealSuggestionParser parser;
    private final HealPromptBuilder promptBuilder;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    @Autowired
    public GeminiProvider(
            ObjectMapper objectMapper,
            HealSuggestionParser parser,
            HealPromptBuilder promptBuilder,
            @Value("${autoheal.llm.gemini.api-key:}") String apiKey,
            @Value("${autoheal.llm.gemini.model:gemini-2.5-flash}") String model,
            @Value("${autoheal.llm.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl) {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(),
                objectMapper,
                parser,
                promptBuilder,
                apiKey,
                model,
                baseUrl
        );
    }

    GeminiProvider(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            HealSuggestionParser parser,
            HealPromptBuilder promptBuilder,
            String apiKey,
            String model,
            String baseUrl) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.parser = parser;
        this.promptBuilder = promptBuilder;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Override
    public HealSuggestion suggestSelector(String goal, String failedSelector, String pageSummary) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured. Set it in .env or switch to ollama.");
        }

        String prompt = promptBuilder.build(goal, failedSelector, pageSummary);
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.1,
                        "responseMimeType", "application/json"
                )
        );

        try {
            String requestJson = objectMapper.writeValueAsString(body);
            URI uri = URI.create(baseUrl + "/v1beta/models/" + model + ":generateContent");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Gemini API error HTTP " + response.statusCode() + ": " + response.body());
            }

            JsonNode root = objectMapper.readTree(response.body());
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            return parser.parse(text);
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Failed to call Gemini API: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String name() {
        return "gemini";
    }
}
