package com.autoheal.robo.automation;

public record AutomationStep(
        String name,
        String goal,
        String selectorKey,
        StepAction action,
        String value
) {
}
