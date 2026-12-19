package com.autoheal.robo.service;

import com.autoheal.robo.model.LogLevel;
import com.autoheal.robo.model.RunLog;
import com.autoheal.robo.model.RunStatus;
import com.autoheal.robo.repository.RunLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RunLogStreamServiceTest {

    @Mock
    private RunLogRepository runLogRepository;

    private RunLogStreamService service;

    @BeforeEach
    void setUp() {
        service = new RunLogStreamService(runLogRepository);
    }

    @Test
    void shouldPersistLogAndManageSseSubscription() {
        RunLog existing = new RunLog(1L, LogLevel.INFO, "Starting run");
        existing.setId(10L);
        existing.setTimestamp(Instant.now());
        when(runLogRepository.findByRunIdOrderByTimestampAscIdAsc(1L)).thenReturn(List.of(existing));
        when(runLogRepository.save(any(RunLog.class))).thenAnswer(inv -> {
            RunLog log = inv.getArgument(0);
            log.setId(11L);
            return log;
        });

        SseEmitter emitter = service.subscribe(1L);
        assertThat(emitter).isNotNull();

        RunLog saved = service.log(1L, LogLevel.INFO, "Step completed");
        assertThat(saved.getId()).isEqualTo(11L);
        verify(runLogRepository).save(any(RunLog.class));

        service.completeRun(1L, RunStatus.SUCCESS);
    }
}
