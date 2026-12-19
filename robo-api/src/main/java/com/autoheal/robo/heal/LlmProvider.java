package com.autoheal.robo.heal;

public interface LlmProvider {

    HealSuggestion suggestSelector(String goal, String failedSelector, String pageSummary);

    String name();
}
