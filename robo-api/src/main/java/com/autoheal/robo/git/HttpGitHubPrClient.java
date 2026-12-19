package com.autoheal.robo.git;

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
public class HttpGitHubPrClient implements GitHubPrClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String githubToken;
    private final String githubRepo;

    @Autowired
    public HttpGitHubPrClient(
            ObjectMapper objectMapper,
            @Value("${autoheal.git.github-token:}") String githubToken,
            @Value("${autoheal.git.github-repo:}") String githubRepo) {
        this(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(),
                objectMapper,
                githubToken,
                githubRepo
        );
    }

    HttpGitHubPrClient(HttpClient httpClient, ObjectMapper objectMapper, String githubToken, String githubRepo) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.githubToken = githubToken != null ? githubToken.trim() : "";
        this.githubRepo = githubRepo != null ? githubRepo.trim() : "";
    }

    @Override
    public String createPullRequest(String headBranch, String baseBranch, String title, String body) {
        if (githubToken.isBlank() || githubRepo.isBlank()) {
            throw new IllegalStateException("GITHUB_TOKEN and GITHUB_REPO are required for autoheal.git.mode=pr");
        }
        if ("main".equals(headBranch) || "dev".equals(headBranch)) {
            throw new IllegalArgumentException("Refusing to create PR from protected branch: " + headBranch);
        }

        try {
            String json = objectMapper.writeValueAsString(Map.of(
                    "title", title,
                    "head", headBranch,
                    "base", baseBranch,
                    "body", body
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.github.com/repos/" + githubRepo + "/pulls"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer " + githubToken)
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("GitHub PR API error HTTP " + response.statusCode() + ": " + response.body());
            }
            JsonNode root = objectMapper.readTree(response.body());
            return root.path("html_url").asText("");
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Failed to open GitHub Pull Request: " + ex.getMessage(), ex);
        }
    }
}
