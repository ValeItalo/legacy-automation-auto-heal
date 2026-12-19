package com.autoheal.robo.repository;

import com.autoheal.robo.model.RunLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RunLogRepository extends JpaRepository<RunLog, Long> {

    List<RunLog> findByRunIdOrderByTimestampAscIdAsc(Long runId);
}
