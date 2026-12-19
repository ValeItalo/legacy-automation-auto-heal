package com.autoheal.robo.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SelectorRegistryTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadSelectorsFromYamlFileAndUpdateInMemory() throws Exception {
        Path yaml = tempDir.resolve("selectors.yml");
        Files.writeString(yaml, """
                selectors:
                  form.hostname: "#hostname"
                  form.submit: "#btn-salvar"
                """);

        SelectorRegistry registry = new SelectorRegistry(yaml.toString());

        assertThat(registry.get("form.hostname")).isEqualTo("#hostname");
        assertThat(registry.get("form.submit")).isEqualTo("#btn-salvar");

        registry.updateInMemory("form.hostname", "#campo_host_02");
        assertThat(registry.get("form.hostname")).isEqualTo("#campo_host_02");

        registry.reload();
        assertThat(registry.get("form.hostname")).isEqualTo("#hostname");
    }

    @Test
    void shouldThrowWhenSelectorKeyDoesNotExist() throws Exception {
        Path yaml = tempDir.resolve("selectors.yml");
        Files.writeString(yaml, """
                selectors:
                  form.hostname: "#hostname"
                """);

        SelectorRegistry registry = new SelectorRegistry(yaml.toString());

        assertThatThrownBy(() -> registry.get("non.existent"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non.existent");
    }
}
