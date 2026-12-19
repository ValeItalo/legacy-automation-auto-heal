package com.autoheal.robo.repository;

import com.autoheal.robo.model.HealEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HealEventRepository extends JpaRepository<HealEvent, Long> {

    List<HealEvent> findAllByOrderByCreatedAtDesc();

    List<HealEvent> findByRunIdOrderByCreatedAtAsc(Long runId);
}
