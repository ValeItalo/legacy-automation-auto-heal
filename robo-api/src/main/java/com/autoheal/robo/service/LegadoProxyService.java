package com.autoheal.robo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Service
public class LegadoProxyService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String legadoBaseUrl;

    @org.springframework.beans.factory.annotation.Autowired
    public LegadoProxyService(
            ObjectMapper objectMapper,
            @Value("${legado.base-url:http://localhost:8081}") String legadoBaseUrl) {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                objectMapper,
                legadoBaseUrl
        );
    }

    LegadoProxyService(HttpClient httpClient, ObjectMapper objectMapper, String legadoBaseUrl) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.legadoBaseUrl = legadoBaseUrl.endsWith("/")
                ? legadoBaseUrl.substring(0, legadoBaseUrl.length() - 1)
                : legadoBaseUrl;
    }

    public Map<String, Object> getStatus() {
        return sendRequest("GET", "/admin/status");
    }

    public Map<String, Object> quebrar() {
        return sendRequest("POST", "/admin/quebrar");
    }

    public Map<String, Object> restaurar() {
        return sendRequest("POST", "/admin/restaurar");
    }

    private Map<String, Object> sendRequest(String method, String path) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(legadoBaseUrl + path))
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(5));

            if ("POST".equals(method)) {
                builder.POST(HttpRequest.BodyPublishers.noBody());
            } else {
                builder.GET();
            }

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("Legado returned HTTP " + response.statusCode());
            }
            JsonNode node = objectMapper.readTree(response.body());
            boolean broken = node.path("broken").asBoolean(false);
            return Map.of(
                    "broken", broken,
                    "mode", broken ? "QUEBRADO" : "NORMAL",
                    "online", true
            );
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Não foi possível comunicar com o sistema legado em " + legadoBaseUrl + ": " + ex.getMessage(), ex);
        }
    }
}
