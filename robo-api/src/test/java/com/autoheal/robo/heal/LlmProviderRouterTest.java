package com.autoheal.robo.heal;

import com.autoheal.robo.service.LlmConfigService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LlmProviderRouterTest {

    @Mock
    private LlmProvider gemini;

    @Mock
    private LlmProvider ollama;

    @Test
    void shouldResolveProviderBasedOnActiveConfig() {
        when(gemini.name()).thenReturn("gemini");
        when(ollama.name()).thenReturn("ollama");

        LlmConfigService config = new LlmConfigService("gemini", true, "commit", 0.7);
        LlmProviderRouter router = new LlmProviderRouter(List.of(gemini, ollama), config);

        assertThat(router.resolveActive()).isSameAs(gemini);

        config.setActiveProvider("ollama");
        assertThat(router.resolveActive()).isSameAs(ollama);
    }
}
