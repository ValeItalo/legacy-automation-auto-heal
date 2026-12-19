package com.autoheal.robo.heal;

import com.autoheal.robo.automation.AutomationStep;
import com.autoheal.robo.automation.StepFailureHandler;
import com.autoheal.robo.model.HealEvent;
import com.autoheal.robo.model.HealOutcome;
import com.autoheal.robo.model.LogLevel;
import com.autoheal.robo.repository.HealEventRepository;
import com.autoheal.robo.service.LlmConfigService;
import com.autoheal.robo.service.RunLogStreamService;
import com.autoheal.robo.service.SelectorRegistry;
import com.microsoft.playwright.Page;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class HealService implements StepFailureHandler {

    private final LlmProviderRouter providerRouter;
    private final LlmConfigService llmConfigService;
    private final PageSummaryExtractor pageSummaryExtractor;
    private final SelectorValidator selectorValidator;
    private final SelectorRegistry selectorRegistry;
    private final HealEventRepository healEventRepository;
    private final RunLogStreamService logStreamService;
    private final ObjectProvider<SelectorPatchHook> patchHookProvider;

    public HealService(
            LlmProviderRouter providerRouter,
            LlmConfigService llmConfigService,
            PageSummaryExtractor pageSummaryExtractor,
            SelectorValidator selectorValidator,
            SelectorRegistry selectorRegistry,
            HealEventRepository healEventRepository,
            RunLogStreamService logStreamService,
            ObjectProvider<SelectorPatchHook> patchHookProvider) {
        this.providerRouter = providerRouter;
        this.llmConfigService = llmConfigService;
        this.pageSummaryExtractor = pageSummaryExtractor;
        this.selectorValidator = selectorValidator;
        this.selectorRegistry = selectorRegistry;
        this.healEventRepository = healEventRepository;
        this.logStreamService = logStreamService;
        this.patchHookProvider = patchHookProvider;
    }

    @Override
    public Optional<String> tryHeal(Long runId, Page page, AutomationStep step, String failedSelector, int attempt) {
        LlmProvider provider = providerRouter.resolveActive();
        String providerName = provider.name();

        logStreamService.log(runId, LogLevel.HEAL,
                "Acionando Auto-Heal (tentativa " + attempt + ", provedor=" + providerName
                        + ") para '" + step.selectorKey() + "'...");

        String pageSummary = pageSummaryExtractor.extract(page);
        HealSuggestion suggestion;
        try {
            suggestion = provider.suggestSelector(step.goal(), failedSelector, pageSummary);
        } catch (Exception ex) {
            String reason = "Erro ao consultar provedor " + providerName + ": " + ex.getMessage();
            logStreamService.log(runId, LogLevel.ERROR, reason);
            healEventRepository.save(new HealEvent(
                    runId, step.selectorKey(), failedSelector, "", providerName, 0.0, reason, HealOutcome.REJECTED));
            return Optional.empty();
        }

        double minConfidence = llmConfigService.getMinConfidence();
        if (suggestion.confidence() < minConfidence) {
            String reason = String.format("Confiança %.2f abaixo do mínimo %.2f. Raciocínio: %s",
                    suggestion.confidence(), minConfidence, suggestion.reasoning());
            logStreamService.log(runId, LogLevel.WARN, "Sugestão rejeitada (" + suggestion.selector() + "): " + reason);
            healEventRepository.save(new HealEvent(
                    runId, step.selectorKey(), failedSelector, suggestion.selector(),
                    providerName, suggestion.confidence(), reason, HealOutcome.REJECTED));
            return Optional.empty();
        }

        if (!selectorValidator.isValidUniqueVisible(page, suggestion.selector())) {
            String reason = "Validação DOM falhou (esperado exatamente 1 elemento visível para '"
                    + suggestion.selector() + "'). Raciocínio: " + suggestion.reasoning();
            logStreamService.log(runId, LogLevel.WARN, "Sugestão rejeitada: " + reason);
            healEventRepository.save(new HealEvent(
                    runId, step.selectorKey(), failedSelector, suggestion.selector(),
                    providerName, suggestion.confidence(), reason, HealOutcome.REJECTED));
            return Optional.empty();
        }

        selectorRegistry.updateInMemory(step.selectorKey(), suggestion.selector());

        HealEvent applied = new HealEvent(
                runId,
                step.selectorKey(),
                failedSelector,
                suggestion.selector(),
                providerName,
                suggestion.confidence(),
                suggestion.reasoning(),
                HealOutcome.APPLIED
        );

        SelectorPatchHook patchHook = patchHookProvider.getIfAvailable();
        if (patchHook != null) {
            try {
                Optional<PatchResult> patch = patchHook.applyPatch(
                        step.selectorKey(),
                        failedSelector,
                        suggestion.selector(),
                        providerName,
                        suggestion.confidence(),
                        suggestion.reasoning()
                );
                patch.ifPresent(p -> {
                    applied.setCommitHash(p.commitHash());
                    applied.setBranchName(p.branchName());
                    applied.setPrUrl(p.prUrl());
                    logStreamService.log(runId, LogLevel.HEAL,
                            "Correção versionada na branch '" + p.branchName() + "' (commit " + p.commitHash() + ").");
                });
            } catch (Exception ex) {
                logStreamService.log(runId, LogLevel.WARN,
                        "Auto-heal aplicado em memória, mas patch Git falhou: " + ex.getMessage());
            }
        }

        healEventRepository.save(applied);
        logStreamService.log(runId, LogLevel.HEAL,
                String.format("Auto-Heal VALIDADO: %s (%s -> %s, confiança=%.0f%%) — %s",
                        step.selectorKey(), failedSelector, suggestion.selector(),
                        suggestion.confidence() * 100, suggestion.reasoning()));

        return Optional.of(suggestion.selector());
    }
}
