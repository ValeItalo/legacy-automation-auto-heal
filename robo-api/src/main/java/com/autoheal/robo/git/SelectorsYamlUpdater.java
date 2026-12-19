package com.autoheal.robo.git;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SelectorsYamlUpdater {

    public void updateSelector(Path selectorsFile, String selectorKey, String newSelector) {
        if (selectorsFile == null || !"selectors.yml".equals(selectorsFile.getFileName().toString())) {
            throw new IllegalArgumentException(
                    "Security guard: GitPatchService may only modify 'selectors.yml', refused: " + selectorsFile);
        }
        if (selectorKey == null || selectorKey.isBlank() || newSelector == null || newSelector.isBlank()) {
            throw new IllegalArgumentException("selectorKey and newSelector must not be blank");
        }

        try {
            List<String> lines = Files.readAllLines(selectorsFile, StandardCharsets.UTF_8);
            Pattern keyPattern = Pattern.compile("^(\\s*)" + Pattern.quote(selectorKey) + "\\s*:\\s*.*$");
            List<String> updatedLines = new ArrayList<>(lines.size());
            boolean replaced = false;

            String escapedSelector = newSelector.trim().replace("\\", "\\\\").replace("\"", "\\\"");

            for (String line : lines) {
                Matcher matcher = keyPattern.matcher(line);
                if (!replaced && matcher.matches()) {
                    String indent = matcher.group(1);
                    updatedLines.add(indent + selectorKey + ": \"" + escapedSelector + "\"");
                    replaced = true;
                } else {
                    updatedLines.add(line);
                }
            }

            if (!replaced) {
                throw new IllegalArgumentException("Selector key '" + selectorKey + "' not found in " + selectorsFile);
            }

            Files.write(selectorsFile, updatedLines, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to update " + selectorsFile + ": " + ex.getMessage(), ex);
        }
    }
}
