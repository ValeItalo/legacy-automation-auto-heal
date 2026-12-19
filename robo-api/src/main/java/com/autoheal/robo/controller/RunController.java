package com.autoheal.robo.controller;

import com.autoheal.robo.automation.EquipmentItem;
import com.autoheal.robo.model.HealEvent;
import com.autoheal.robo.model.Run;
import com.autoheal.robo.model.RunLog;
import com.autoheal.robo.repository.HealEventRepository;
import com.autoheal.robo.repository.RunLogRepository;
import com.autoheal.robo.repository.RunRepository;
import com.autoheal.robo.service.RunExecutionService;
import com.autoheal.robo.service.RunLogStreamService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/runs")
public class RunController {

    private final RunExecutionService executionService;
    private final RunRepository runRepository;
    private final RunLogRepository runLogRepository;
    private final HealEventRepository healEventRepository;
    private final RunLogStreamService logStreamService;

    public RunController(
            RunExecutionService executionService,
            RunRepository runRepository,
            RunLogRepository runLogRepository,
            HealEventRepository healEventRepository,
            RunLogStreamService logStreamService) {
        this.executionService = executionService;
        this.runRepository = runRepository;
        this.runLogRepository = runLogRepository;
        this.healEventRepository = healEventRepository;
        this.logStreamService = logStreamService;
    }

    public record CreateRunRequest(@NotEmpty @Valid List<EquipmentItem> equipamentos) {
    }

    @PostMapping
    public ResponseEntity<Run> createRun(@Valid @RequestBody CreateRunRequest request) {
        Run created = executionService.startRun(request.equipamentos());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<Run> listRuns() {
        return runRepository.findAllByOrderByStartedAtDesc();
    }

    @GetMapping("/{id}")
    public Map<String, Object> getRun(@PathVariable Long id) {
        Run run = runRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found: " + id));
        List<RunLog> logs = runLogRepository.findByRunIdOrderByTimestampAscIdAsc(id);
        List<HealEvent> healEvents = healEventRepository.findByRunIdOrderByCreatedAtAsc(id);
        return Map.of(
                "run", run,
                "logs", logs,
                "healEvents", healEvents
        );
    }

    @GetMapping(value = "/{id}/logs/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamLogs(@PathVariable Long id) {
        if (!runRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found: " + id);
        }
        return logStreamService.subscribe(id);
    }
}
