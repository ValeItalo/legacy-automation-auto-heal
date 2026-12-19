package com.autoheal.robo.automation;

import com.microsoft.playwright.Page;

import java.util.Optional;

public interface StepFailureHandler {

    /**
     * Attempts to auto-heal a failed selector on the given page.
     *
     * @return the validated new selector if healing succeeded, or empty if healing is disabled or failed.
     */
    Optional<String> tryHeal(Long runId, Page page, AutomationStep step, String failedSelector, int attempt);
}
