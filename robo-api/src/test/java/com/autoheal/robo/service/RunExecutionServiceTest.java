package com.autoheal.robo.service;

import com.autoheal.robo.automation.EquipmentItem;
import com.autoheal.robo.automation.LegadoAutomationClient;
import com.autoheal.robo.automation.RunExecutionResult;
import com.autoheal.robo.automation.SelectorNotFoundException;
import com.autoheal.robo.model.Run;
import com.autoheal.robo.model.RunStatus;
import com.autoheal.robo.repository.RunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RunExecutionServiceTest {

    @Mock
    private RunRepository runRepository;

    @Mock
    private RunLogStreamService logStreamService;

    @Mock
    private LegadoAutomationClient automationClient;

    private RunExecutionService service;

    @BeforeEach
    void setUp() {
        Executor directExecutor = Runnable::run;
        service = new RunExecutionService(runRepository, logStreamService, automationClient, directExecutor);
        when(runRepository.save(any(Run.class))).thenAnswer(inv -> {
            Run r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(1L);
            }
            return r;
        });
    }

    @Test
    void shouldMarkRunAsSuccessWhenAutomationSucceeds() {
        List<EquipmentItem> items = List.of(
                new EquipmentItem("sw-core-01", "10.0.0.1", "Cisco 9300", "DC-SP", "ATIVO")
        );
        when(automationClient.executeRegistrationAndExtract(eq(1L), eq(items)))
                .thenReturn(new RunExecutionResult(1, 5, false));

        Run run = service.startRun(items);

        assertThat(run.getStatus()).isEqualTo(RunStatus.SUCCESS);
        assertThat(run.getProcessedEquipments()).isEqualTo(1);
        assertThat(run.getExtractedCount()).isEqualTo(5);
        assertThat(run.getFinishedAt()).isNotNull();
        verify(logStreamService).completeRun(1L, RunStatus.SUCCESS);
    }

    @Test
    void shouldMarkRunAsHealedWhenAutomationHealedSelector() {
        List<EquipmentItem> items = List.of(
                new EquipmentItem("sw-core-02", "10.0.0.2", "Cisco 9300", "DC-SP", "ATIVO")
        );
        when(automationClient.executeRegistrationAndExtract(eq(1L), eq(items)))
                .thenReturn(new RunExecutionResult(1, 6, true));

        Run run = service.startRun(items);

        assertThat(run.getStatus()).isEqualTo(RunStatus.HEALED);
        verify(logStreamService).completeRun(1L, RunStatus.HEALED);
    }

    @Test
    void shouldMarkRunAsFailedWithClearMessageWhenSelectorFails() {
        List<EquipmentItem> items = List.of(
                new EquipmentItem("sw-core-03", "10.0.0.3", "Cisco 9300", "DC-SP", "ATIVO")
        );
        when(automationClient.executeRegistrationAndExtract(eq(1L), eq(items)))
                .thenThrow(new SelectorNotFoundException(
                        "form.hostname", "#hostname", "Fill hostname", "Fill equipment hostname field", null));

        Run run = service.startRun(items);

        assertThat(run.getStatus()).isEqualTo(RunStatus.FAILED);
        assertThat(run.getErrorMessage()).contains("form.hostname").contains("#hostname");
        verify(logStreamService).completeRun(1L, RunStatus.FAILED);
    }
}
