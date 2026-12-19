package com.autoheal.robo.controller;

import com.autoheal.robo.service.LegadoProxyService;
import com.autoheal.robo.service.SelectorRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/legado")
public class LegadoProxyController {

    private final LegadoProxyService legadoProxyService;
    private final SelectorRegistry selectorRegistry;

    public LegadoProxyController(LegadoProxyService legadoProxyService, SelectorRegistry selectorRegistry) {
        this.legadoProxyService = legadoProxyService;
        this.selectorRegistry = selectorRegistry;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return legadoProxyService.getStatus();
    }

    @PostMapping("/quebrar")
    public Map<String, Object> quebrar() {
        return legadoProxyService.quebrar();
    }

    @PostMapping("/restaurar")
    public Map<String, Object> restaurar() {
        Map<String, Object> res = legadoProxyService.restaurar();
        selectorRegistry.reload();
        return res;
    }
}
