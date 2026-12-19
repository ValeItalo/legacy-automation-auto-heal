package com.autoheal.robo.service;

import com.autoheal.robo.automation.EquipmentItem;
import com.autoheal.robo.automation.LegadoAutomationClient;
import com.autoheal.robo.automation.RunExecutionResult;
import com.autoheal.robo.model.LogLevel;
import com.autoheal.robo.model.Run;
import com.autoheal.robo.model.RunStatus;
import com.autoheal.robo.repository.RunRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executor;

@Service
public class RunExecutionService {

    private final RunRepository runRepository;
    private final RunLogStreamService logStreamService;
    private final LegadoAutomationClient automationClient;
    private final Executor runExecutor;

    public RunExecutionService(
            RunRepository runRepository,
            RunLogStreamService logStreamService,
            LegadoAutomationClient automationClient,
            @Qualifier("runTaskExecutor") Executor runExecutor) {
        this.runRepository = runRepository;
        this.logStreamService = logStreamService;
        this.automationClient = automationClient;
        this.runExecutor = runExecutor;
    }

    public Run startRun(List<EquipmentItem> equipments) {
        Run run = runRepository.save(new Run("CADASTRO_EQUIPAMENTOS", equipments.size()));
        logStreamService.log(run.getId(), LogLevel.INFO,
                "Execução #" + run.getId() + " iniciada com " + equipments.size() + " equipamento(s).");

        runExecutor.execute(() -> executeAsync(run, equipments));
        return run;
    }

    private void executeAsync(Run run, List<EquipmentItem> equipments) {
        try {
            RunExecutionResult result = automationClient.executeRegistrationAndExtract(run.getId(), equipments);
            RunStatus finalStatus = result.healed() ? RunStatus.HEALED : RunStatus.SUCCESS;
            run.setStatus(finalStatus);
            run.setProcessedEquipments(result.processedEquipments());
            run.setExtractedCount(result.extractedCount());
            run.setFinishedAt(Instant.now());
            runRepository.save(run);

            logStreamService.log(run.getId(), result.healed() ? LogLevel.HEAL : LogLevel.INFO,
                    "Execução finalizada com status " + finalStatus
                            + " (cadastrados=" + result.processedEquipments()
                            + ", extraídos=" + result.extractedCount() + ").");
            logStreamService.completeRun(run.getId(), finalStatus);
        } catch (Exception ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            run.setStatus(RunStatus.FAILED);
            run.setErrorMessage(message);
            run.setFinishedAt(Instant.now());
            runRepository.save(run);

            logStreamService.log(run.getId(), LogLevel.ERROR, "Execução falhou: " + message);
            logStreamService.completeRun(run.getId(), RunStatus.FAILED);
        }
    }
}
