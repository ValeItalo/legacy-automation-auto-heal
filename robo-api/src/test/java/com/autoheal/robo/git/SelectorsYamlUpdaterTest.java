package com.autoheal.robo.git;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SelectorsYamlUpdaterTest {

    @TempDir
    Path tempDir;

    private final SelectorsYamlUpdater updater = new SelectorsYamlUpdater();

    @Test
    void shouldUpdateOnlyTargetSelectorKeyInSelectorsYaml() throws Exception {
        Path file = tempDir.resolve("selectors.yml");
        Files.writeString(file, """
                selectors:
                  form.hostname: "#hostname"
                  form.ip: "#ip"
                  form.submit: "#btn-salvar"
                """);

        updater.updateSelector(file, "form.hostname", "#campo_host_02");

        String updated = Files.readString(file);
        assertThat(updated).contains("form.hostname: \"#campo_host_02\"");
        assertThat(updated).contains("form.ip: \"#ip\"");
        assertThat(updated).contains("form.submit: \"#btn-salvar\"");
    }

    @Test
    void shouldRefuseModifyingAnyFileOtherThanSelectorsYml() throws Exception {
        Path otherFile = tempDir.resolve("application.yml");
        Files.writeString(otherFile, "server:\n  port: 8080\n");

        assertThatThrownBy(() -> updater.updateSelector(otherFile, "form.hostname", "#campo_host_02"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("selectors.yml");
    }
}
