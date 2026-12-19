package com.autoheal.robo.controller;

import com.autoheal.robo.model.HealEvent;
import com.autoheal.robo.repository.HealEventRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/heal-events")
public class HealEventController {

    private final HealEventRepository healEventRepository;

    public HealEventController(HealEventRepository healEventRepository) {
        this.healEventRepository = healEventRepository;
    }

    @GetMapping
    public List<HealEvent> listAll() {
        return healEventRepository.findAllByOrderByCreatedAtDesc();
    }
}
