package com.autoheal.robo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class LlmConfigService {

    private static final Set<String> SUPPORTED_PROVIDERS = Set.of("gemini", "ollama");

    private final AtomicReference<String> activeProvider;
    private final AtomicBoolean autoHealEnabled;
    private final String gitMode;
    private final double minConfidence;

    public LlmConfigService(
            @Value("${autoheal.llm.provider:gemini}") String defaultProvider,
            @Value("${autoheal.enabled:false}") boolean defaultAutoHealEnabled,
            @Value("${autoheal.git.mode:commit}") String gitMode,
            @Value("${autoheal.min-confidence:0.7}") double minConfidence) {
        String normalized = normalizeProvider(defaultProvider);
        this.activeProvider = new AtomicReference<>(normalized);
        this.autoHealEnabled = new AtomicBoolean(defaultAutoHealEnabled);
        this.gitMode = gitMode;
        this.minConfidence = minConfidence;
    }

    public String getActiveProvider() {
        return activeProvider.get();
    }

    public void setActiveProvider(String provider) {
        activeProvider.set(normalizeProvider(provider));
    }

    public boolean isAutoHealEnabled() {
        return autoHealEnabled.get();
    }

    public void setAutoHealEnabled(boolean enabled) {
        autoHealEnabled.set(enabled);
    }

    public String getGitMode() {
        return gitMode;
    }

    public double getMinConfidence() {
        return minConfidence;
    }

    private String normalizeProvider(String provider) {
        if (provider == null) {
            throw new IllegalArgumentException("Unsupported LLM provider: null");
        }
        String normalized = provider.trim().toLowerCase();
        if (!SUPPORTED_PROVIDERS.contains(normalized)) {
            throw new IllegalArgumentException("Unsupported LLM provider: " + provider + ". Allowed: gemini, ollama");
        }
        return normalized;
    }
}
