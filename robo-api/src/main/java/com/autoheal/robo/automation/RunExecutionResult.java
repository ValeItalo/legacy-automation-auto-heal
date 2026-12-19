package com.autoheal.robo.automation;

public record RunExecutionResult(
        int processedEquipments,
        int extractedCount,
        boolean healed
) {
}
