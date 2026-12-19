package com.autoheal.robo.controller;

import com.autoheal.robo.service.LlmConfigService;
import com.autoheal.robo.service.SelectorRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private final LlmConfigService llmConfigService;
    private final SelectorRegistry selectorRegistry;

    public ConfigController(LlmConfigService llmConfigService, SelectorRegistry selectorRegistry) {
        this.llmConfigService = llmConfigService;
        this.selectorRegistry = selectorRegistry;
    }

    public record UpdateLlmConfigRequest(String provider, Boolean autoHealEnabled) {
    }

    @GetMapping("/llm")
    public Map<String, Object> getLlmConfig() {
        return toPayload();
    }

    @PutMapping("/llm")
    public Map<String, Object> updateLlmConfig(@RequestBody UpdateLlmConfigRequest request) {
        if (request.provider() != null && !request.provider().isBlank()) {
            llmConfigService.setActiveProvider(request.provider());
        }
        if (request.autoHealEnabled() != null) {
            llmConfigService.setAutoHealEnabled(request.autoHealEnabled());
        }
        return toPayload();
    }

    @GetMapping("/selectors")
    public Map<String, String> getSelectors() {
        return selectorRegistry.getAll();
    }

    private Map<String, Object> toPayload() {
        return Map.of(
                "provider", llmConfigService.getActiveProvider(),
                "autoHealEnabled", llmConfigService.isAutoHealEnabled(),
                "gitMode", llmConfigService.getGitMode(),
                "minConfidence", llmConfigService.getMinConfidence()
        );
    }
}
