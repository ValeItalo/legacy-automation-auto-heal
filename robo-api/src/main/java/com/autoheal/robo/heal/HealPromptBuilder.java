package com.autoheal.robo.heal;

import org.springframework.stereotype.Component;

@Component
public class HealPromptBuilder {

    public String build(String goal, String failedSelector, String pageSummary) {
        return """
                You are an expert web automation self-healing agent using Playwright.
                A selector failed because the legacy web page layout changed.

                Goal of the automation step: %s
                Failed CSS selector: %s

                Lightweight summary of visible interactive elements and ARIA snapshot:
                %s

                Task:
                Identify the single best CSS selector on the current page that fulfills the goal.
                Prefer stable unique selectors like #id or [name="..."].
                Respond ONLY with a valid JSON object matching this exact schema (no markdown, no extra text):
                {"selector": "<css selector>", "confidence": <0.0 to 1.0>, "reasoning": "<short explanation>"}
                """.formatted(goal, failedSelector, pageSummary);
    }
}
