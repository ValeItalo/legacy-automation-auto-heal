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
import java.util.Map;

@Component
public class OllamaProvider implements LlmProvider {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final HealSuggestionParser parser;
    private final HealPromptBuilder promptBuilder;
    private final String baseUrl;
    private final String model;

    @Autowired
    public OllamaProvider(
            ObjectMapper objectMapper,
            HealSuggestionParser parser,
            HealPromptBuilder promptBuilder,
            @Value("${autoheal.llm.ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${autoheal.llm.ollama.model:llama3.2}") String model) {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(),
                objectMapper,
                parser,
                promptBuilder,
                baseUrl,
                model
        );
    }

    OllamaProvider(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            HealSuggestionParser parser,
            HealPromptBuilder promptBuilder,
            String baseUrl,
            String model) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.parser = parser;
        this.promptBuilder = promptBuilder;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
    }

    @Override
    public HealSuggestion suggestSelector(String goal, String failedSelector, String pageSummary) {
        String prompt = promptBuilder.build(goal, failedSelector, pageSummary);
        Map<String, Object> body = Map.of(
                "model", model,
                "prompt", prompt,
                "format", "json",
                "stream", false
        );

        try {
            String requestJson = objectMapper.writeValueAsString(body);
            URI uri = URI.create(baseUrl + "/api/generate");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofSeconds(180))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Ollama API error HTTP " + response.statusCode() + ": " + response.body());
            }

            JsonNode root = objectMapper.readTree(response.body());
            String text = root.path("response").asText("");
            return parser.parse(text);
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Failed to call Ollama at " + baseUrl + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public String name() {
        return "ollama";
    }
}
