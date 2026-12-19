package com.autoheal.robo.heal;

public record HealSuggestion(
        String selector,
        double confidence,
        String reasoning
) {
}
