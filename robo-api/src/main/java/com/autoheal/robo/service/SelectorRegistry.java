package com.autoheal.robo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SelectorRegistry {

    private final Path selectorsFilePath;
    private final Map<String, String> selectors = new ConcurrentHashMap<>();

    public SelectorRegistry(@Value("${autoheal.selectors-path:selectors.yml}") String selectorsPath) {
        this.selectorsFilePath = Path.of(selectorsPath);
        reload();
    }

    public String get(String key) {
        String value = selectors.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Selector key not found: " + key);
        }
        return value;
    }

    public void updateInMemory(String key, String newSelector) {
        if (key == null || key.isBlank() || newSelector == null || newSelector.isBlank()) {
            throw new IllegalArgumentException("Selector key and value must not be blank");
        }
        selectors.put(key, newSelector.trim());
    }

    public Map<String, String> getAll() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(selectors));
    }

    public Path getSelectorsFilePath() {
        return selectorsFilePath;
    }

    @SuppressWarnings("unchecked")
    public final void reload() {
        Yaml yaml = new Yaml();
        Map<String, Object> root = loadYaml(yaml);
        Object rawSelectors = root != null ? root.get("selectors") : null;
        if (!(rawSelectors instanceof Map<?, ?> map)) {
            throw new IllegalStateException("Invalid selectors.yml: missing top-level 'selectors' map");
        }
        selectors.clear();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                selectors.put(entry.getKey().toString(), entry.getValue().toString());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> loadYaml(Yaml yaml) {
        if (Files.exists(selectorsFilePath)) {
            try (InputStream is = Files.newInputStream(selectorsFilePath)) {
                return yaml.load(is);
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read selectors file: " + selectorsFilePath, ex);
            }
        }
        try (InputStream classpathStream = getClass().getClassLoader().getResourceAsStream("selectors.yml")) {
            if (classpathStream == null) {
                throw new IllegalStateException("Selectors file not found at " + selectorsFilePath + " or classpath:selectors.yml");
            }
            return yaml.load(classpathStream);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read classpath selectors.yml", ex);
        }
    }
}
