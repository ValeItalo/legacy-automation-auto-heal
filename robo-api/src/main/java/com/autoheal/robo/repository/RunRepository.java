package com.autoheal.robo.repository;

import com.autoheal.robo.model.Run;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RunRepository extends JpaRepository<Run, Long> {

    List<Run> findAllByOrderByStartedAtDesc();
}
