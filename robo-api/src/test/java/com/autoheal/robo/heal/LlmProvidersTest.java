package com.autoheal.robo.heal;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LlmProvidersTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private HttpResponse<String> httpResponse;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HealSuggestionParser parser = new HealSuggestionParser(objectMapper);
    private final HealPromptBuilder promptBuilder = new HealPromptBuilder();

    @Test
    @SuppressWarnings("unchecked")
    void geminiProviderShouldParseResponsePayload() throws Exception {
        String geminiBody = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"selector\\": \\"#campo_host_02\\", \\"confidence\\": 0.95, \\"reasoning\\": \\"Matched Hostname label\\"}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(geminiBody);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        GeminiProvider provider = new GeminiProvider(
                httpClient, objectMapper, parser, promptBuilder,
                "test-key", "gemini-2.5-flash", "https://generativelanguage.googleapis.com");

        HealSuggestion result = provider.suggestSelector("Fill hostname", "#hostname", "input#campo_host_02");

        assertThat(provider.name()).isEqualTo("gemini");
        assertThat(result.selector()).isEqualTo("#campo_host_02");
        assertThat(result.confidence()).isEqualTo(0.95);
    }

    @Test
    void geminiProviderShouldFailWhenApiKeyMissing() {
        GeminiProvider provider = new GeminiProvider(
                httpClient, objectMapper, parser, promptBuilder,
                "", "gemini-2.5-flash", "https://generativelanguage.googleapis.com");

        assertThatThrownBy(() -> provider.suggestSelector("Fill hostname", "#hostname", "summary"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("GEMINI_API_KEY");
    }

    @Test
    @SuppressWarnings("unchecked")
    void ollamaProviderShouldParseResponsePayload() throws Exception {
        String ollamaBody = """
                {
                  "response": "{\\"selector\\": \\"#btn-gravar\\", \\"confidence\\": 0.91, \\"reasoning\\": \\"Matched button Gravar equipamento\\"}"
                }
                """;
        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn(ollamaBody);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        OllamaProvider provider = new OllamaProvider(
                httpClient, objectMapper, parser, promptBuilder,
                "http://localhost:11434", "llama3.2");

        HealSuggestion result = provider.suggestSelector("Submit form", "#btn-salvar", "button#btn-gravar");

        assertThat(provider.name()).isEqualTo("ollama");
        assertThat(result.selector()).isEqualTo("#btn-gravar");
        assertThat(result.confidence()).isEqualTo(0.91);
    }
}
