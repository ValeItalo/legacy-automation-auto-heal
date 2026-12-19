package com.autoheal.robo.heal;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HealSuggestionParserTest {

    private final HealSuggestionParser parser = new HealSuggestionParser(new ObjectMapper());

    @Test
    void shouldParseRawJsonSuggestion() {
        String raw = """
                {
                  "selector": "#campo_host_02",
                  "confidence": 0.94,
                  "reasoning": "The hostname input changed id from hostname to campo_host_02."
                }
                """;

        HealSuggestion suggestion = parser.parse(raw);

        assertThat(suggestion.selector()).isEqualTo("#campo_host_02");
        assertThat(suggestion.confidence()).isEqualTo(0.94);
        assertThat(suggestion.reasoning()).contains("campo_host_02");
    }

    @Test
    void shouldStripMarkdownCodeFencesBeforeParsing() {
        String fenced = """
                ```json
                {"selector": "#btn-gravar", "confidence": 0.88, "reasoning": "Submit button renamed"}
                ```
                """;

        HealSuggestion suggestion = parser.parse(fenced);

        assertThat(suggestion.selector()).isEqualTo("#btn-gravar");
        assertThat(suggestion.confidence()).isEqualTo(0.88);
    }

    @Test
    void shouldRejectInvalidOrIncompleteJson() {
        assertThatThrownBy(() -> parser.parse("not json at all"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> parser.parse("{\"selector\": \"\", \"confidence\": 0.9, \"reasoning\": \"x\"}"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("selector");
    }
}
