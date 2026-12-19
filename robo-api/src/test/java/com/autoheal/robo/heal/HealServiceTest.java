package com.autoheal.robo.heal;

import com.autoheal.robo.automation.AutomationStep;
import com.autoheal.robo.automation.StepAction;
import com.autoheal.robo.model.HealEvent;
import com.autoheal.robo.model.HealOutcome;
import com.autoheal.robo.repository.HealEventRepository;
import com.autoheal.robo.service.LlmConfigService;
import com.autoheal.robo.service.RunLogStreamService;
import com.autoheal.robo.service.SelectorRegistry;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealServiceTest {

    @Mock
    private LlmProviderRouter providerRouter;

    @Mock
    private LlmProvider llmProvider;

    @Mock
    private PageSummaryExtractor pageSummaryExtractor;

    @Mock
    private SelectorValidator selectorValidator;

    @Mock
    private SelectorRegistry selectorRegistry;

    @Mock
    private HealEventRepository healEventRepository;

    @Mock
    private RunLogStreamService logStreamService;

    @Mock
    private ObjectProvider<SelectorPatchHook> patchHookProvider;

    @Mock
    private Page page;

    private LlmConfigService llmConfigService;
    private HealService healService;

    @BeforeEach
    void setUp() {
        llmConfigService = new LlmConfigService("gemini", true, "commit", 0.7);
        healService = new HealService(
                providerRouter,
                llmConfigService,
                pageSummaryExtractor,
                selectorValidator,
                selectorRegistry,
                healEventRepository,
                logStreamService,
                patchHookProvider
        );
        when(providerRouter.resolveActive()).thenReturn(llmProvider);
        when(llmProvider.name()).thenReturn("gemini");
        when(pageSummaryExtractor.extract(page)).thenReturn("input id=campo_host_02 label='Hostname do Ativo'");
        when(healEventRepository.save(any(HealEvent.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void shouldApplyValidatedHighConfidenceSuggestionAndPersistHealEvent() {
        AutomationStep step = new AutomationStep("Preencher hostname", "Fill hostname field", "form.hostname", StepAction.FILL, "sw-01");
        when(llmProvider.suggestSelector(eq("Fill hostname field"), eq("#hostname"), any()))
                .thenReturn(new HealSuggestion("#campo_host_02", 0.95, "Renamed ID for hostname field"));
        when(selectorValidator.isValidUniqueVisible(page, "#campo_host_02")).thenReturn(true);
        when(patchHookProvider.getIfAvailable()).thenReturn(null);

        Optional<String> healed = healService.tryHeal(10L, page, step, "#hostname", 1);

        assertThat(healed).contains("#campo_host_02");
        verify(selectorRegistry).updateInMemory("form.hostname", "#campo_host_02");

        ArgumentCaptor<HealEvent> captor = ArgumentCaptor.forClass(HealEvent.class);
        verify(healEventRepository).save(captor.capture());
        HealEvent event = captor.getValue();
        assertThat(event.getOutcome()).isEqualTo(HealOutcome.APPLIED);
        assertThat(event.getOldSelector()).isEqualTo("#hostname");
        assertThat(event.getNewSelector()).isEqualTo("#campo_host_02");
        assertThat(event.getConfidence()).isEqualTo(0.95);
    }

    @Test
    void shouldRejectInvalidSelectorNotMatchingSingleVisibleElement() {
        AutomationStep step = new AutomationStep("Preencher hostname", "Fill hostname field", "form.hostname", StepAction.FILL, "sw-01");
        when(llmProvider.suggestSelector(any(), any(), any()))
                .thenReturn(new HealSuggestion(".nonexistent-class", 0.92, "Guessed wrong selector"));
        when(selectorValidator.isValidUniqueVisible(page, ".nonexistent-class")).thenReturn(false);

        Optional<String> healed = healService.tryHeal(10L, page, step, "#hostname", 1);

        assertThat(healed).isEmpty();
        verify(selectorRegistry, never()).updateInMemory(any(), any());

        ArgumentCaptor<HealEvent> captor = ArgumentCaptor.forClass(HealEvent.class);
        verify(healEventRepository).save(captor.capture());
        assertThat(captor.getValue().getOutcome()).isEqualTo(HealOutcome.REJECTED);
    }

    @Test
    void shouldRejectSuggestionBelowMinConfidenceThreshold() {
        AutomationStep step = new AutomationStep("Preencher hostname", "Fill hostname field", "form.hostname", StepAction.FILL, "sw-01");
        when(llmProvider.suggestSelector(any(), any(), any()))
                .thenReturn(new HealSuggestion("#campo_host_02", 0.45, "Low confidence guess"));

        Optional<String> healed = healService.tryHeal(10L, page, step, "#hostname", 1);

        assertThat(healed).isEmpty();
        verify(selectorValidator, never()).isValidUniqueVisible(any(), any());
        verify(selectorRegistry, never()).updateInMemory(any(), any());

        ArgumentCaptor<HealEvent> captor = ArgumentCaptor.forClass(HealEvent.class);
        verify(healEventRepository).save(captor.capture());
        assertThat(captor.getValue().getOutcome()).isEqualTo(HealOutcome.REJECTED);
    }

    @Test
    void shouldStoreCommitHashAndBranchWhenGitPatchHookSucceeds() {
        AutomationStep step = new AutomationStep("Salvar", "Click save", "form.submit", StepAction.CLICK, null);
        when(llmProvider.suggestSelector(any(), any(), any()))
                .thenReturn(new HealSuggestion("#btn-gravar", 0.94, "Button changed"));
        when(selectorValidator.isValidUniqueVisible(page, "#btn-gravar")).thenReturn(true);
        SelectorPatchHook hook = (k, o, n, p, c, r) ->
                Optional.of(new PatchResult("deadbeef1234", "autoheal/form-submit-2026", "https://github.com/o/r/pull/1"));
        when(patchHookProvider.getIfAvailable()).thenReturn(hook);

        Optional<String> healed = healService.tryHeal(20L, page, step, "#btn-salvar", 1);

        assertThat(healed).contains("#btn-gravar");
        ArgumentCaptor<HealEvent> captor = ArgumentCaptor.forClass(HealEvent.class);
        verify(healEventRepository).save(captor.capture());
        assertThat(captor.getValue().getCommitHash()).isEqualTo("deadbeef1234");
        assertThat(captor.getValue().getBranchName()).isEqualTo("autoheal/form-submit-2026");
        assertThat(captor.getValue().getPrUrl()).isEqualTo("https://github.com/o/r/pull/1");
    }

    @Test
    void shouldRejectAndRecordEventWhenProviderThrows() {
        AutomationStep step = new AutomationStep("Salvar", "Click save", "form.submit", StepAction.CLICK, null);
        when(llmProvider.suggestSelector(any(), any(), any()))
                .thenThrow(new IllegalStateException("API timeout"));

        Optional<String> healed = healService.tryHeal(21L, page, step, "#btn-salvar", 1);

        assertThat(healed).isEmpty();
        ArgumentCaptor<HealEvent> captor = ArgumentCaptor.forClass(HealEvent.class);
        verify(healEventRepository).save(captor.capture());
        assertThat(captor.getValue().getOutcome()).isEqualTo(HealOutcome.REJECTED);
        assertThat(captor.getValue().getReasoning()).contains("API timeout");
    }
}
