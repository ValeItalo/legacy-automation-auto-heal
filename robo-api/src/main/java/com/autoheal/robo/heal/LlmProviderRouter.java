package com.autoheal.robo.heal;

import com.autoheal.robo.service.LlmConfigService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class LlmProviderRouter {

    private final Map<String, LlmProvider> providersByName;
    private final LlmConfigService llmConfigService;

    public LlmProviderRouter(List<LlmProvider> providers, LlmConfigService llmConfigService) {
        this.providersByName = providers.stream()
                .collect(Collectors.toMap(p -> p.name().toLowerCase(), Function.identity()));
        this.llmConfigService = llmConfigService;
    }

    public LlmProvider resolveActive() {
        String active = llmConfigService.getActiveProvider().toLowerCase();
        LlmProvider provider = providersByName.get(active);
        if (provider == null) {
            throw new IllegalStateException("No LlmProvider bean registered for '" + active + "'");
        }
        return provider;
    }
}
