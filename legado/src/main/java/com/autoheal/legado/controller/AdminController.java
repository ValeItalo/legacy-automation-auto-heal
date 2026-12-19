package com.autoheal.legado.controller;

import com.autoheal.legado.service.LayoutStateService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class AdminController {

    private final LayoutStateService layoutStateService;

    public AdminController(LayoutStateService layoutStateService) {
        this.layoutStateService = layoutStateService;
    }

    @GetMapping("/admin")
    public String adminPage(Model model) {
        model.addAttribute("broken", layoutStateService.isBroken());
        return "admin";
    }

    @GetMapping(value = "/admin/status", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> status() {
        return Map.of(
                "broken", layoutStateService.isBroken(),
                "mode", layoutStateService.isBroken() ? "QUEBRADO" : "NORMAL"
        );
    }

    @PostMapping("/admin/quebrar")
    public Object quebrar(@RequestHeader(value = "Accept", defaultValue = "") String accept) {
        layoutStateService.quebrar();
        if (accept.contains(MediaType.APPLICATION_JSON_VALUE)) {
            return ResponseEntity.ok(Map.of("broken", true, "mode", "QUEBRADO"));
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/restaurar")
    public Object restaurar(@RequestHeader(value = "Accept", defaultValue = "") String accept) {
        layoutStateService.restaurar();
        if (accept.contains(MediaType.APPLICATION_JSON_VALUE)) {
            return ResponseEntity.ok(Map.of("broken", false, "mode", "NORMAL"));
        }
        return "redirect:/admin";
    }
}
