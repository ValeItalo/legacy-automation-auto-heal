package com.autoheal.robo.automation;

import jakarta.validation.constraints.NotBlank;

public record EquipmentItem(
        @NotBlank String hostname,
        @NotBlank String ip,
        @NotBlank String modelo,
        @NotBlank String localizacao,
        String status
) {
    public String resolvedStatus() {
        return (status == null || status.isBlank()) ? "ATIVO" : status.trim().toUpperCase();
    }
}
