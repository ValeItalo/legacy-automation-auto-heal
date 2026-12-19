package com.autoheal.robo.service;

import com.autoheal.robo.model.LogLevel;
import com.autoheal.robo.model.RunLog;
import com.autoheal.robo.model.RunStatus;
import com.autoheal.robo.repository.RunLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class RunLogStreamService {

    private static final long SSE_TIMEOUT_MS = 300_000L;

    private final RunLogRepository runLogRepository;
    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emittersByRun = new ConcurrentHashMap<>();

    public RunLogStreamService(RunLogRepository runLogRepository) {
        this.runLogRepository = runLogRepository;
    }

    public RunLog log(Long runId, LogLevel level, String message) {
        RunLog saved = runLogRepository.save(new RunLog(runId, level, message));
        broadcast(runId, "log", saved);
        return saved;
    }

    public SseEmitter subscribe(Long runId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        CopyOnWriteArrayList<SseEmitter> emitters =
                emittersByRun.computeIfAbsent(runId, ignored -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);

        Runnable cleanup = () -> removeEmitter(runId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());

        // Replay existing logs so clients connecting slightly after start never miss messages
        List<RunLog> history = runLogRepository.findByRunIdOrderByTimestampAscIdAsc(runId);
        for (RunLog log : history) {
            if (!sendSafe(emitter, "log", log)) {
                removeEmitter(runId, emitter);
                break;
            }
        }
        return emitter;
    }

    public void completeRun(Long runId, RunStatus finalStatus) {
        broadcast(runId, "status", Map.of("runId", runId, "status", finalStatus.name()));
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRun.remove(runId);
        if (emitters != null) {
            for (SseEmitter emitter : emitters) {
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                    // Client may have already disconnected
                }
            }
        }
    }

    private void broadcast(Long runId, String eventName, Object payload) {
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRun.get(runId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            if (!sendSafe(emitter, eventName, payload)) {
                removeEmitter(runId, emitter);
            }
        }
    }

    private boolean sendSafe(SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload));
            return true;
        } catch (IOException | IllegalStateException ex) {
            return false;
        }
    }

    private void removeEmitter(Long runId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByRun.get(runId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) {
                emittersByRun.remove(runId);
            }
        }
    }
}
