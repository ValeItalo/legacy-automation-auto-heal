package com.autoheal.robo.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmConfigServiceTest {

    @Test
    void shouldSwitchBetweenGeminiAndOllama() {
        LlmConfigService config = new LlmConfigService("gemini", false, "commit", 0.7);

        assertThat(config.getActiveProvider()).isEqualTo("gemini");
        assertThat(config.isAutoHealEnabled()).isFalse();

        config.setActiveProvider("ollama");
        config.setAutoHealEnabled(true);

        assertThat(config.getActiveProvider()).isEqualTo("ollama");
        assertThat(config.isAutoHealEnabled()).isTrue();
    }

    @Test
    void shouldRejectUnsupportedLlmProvider() {
        LlmConfigService config = new LlmConfigService("gemini", false, "commit", 0.7);

        assertThatThrownBy(() -> config.setActiveProvider("unknown"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported LLM provider");
    }
}
