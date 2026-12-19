package com.autoheal.robo.automation;

public class SelectorNotFoundException extends RuntimeException {

    private final String selectorKey;
    private final String selector;
    private final String stepName;
    private final String goal;

    public SelectorNotFoundException(
            String selectorKey,
            String selector,
            String stepName,
            String goal,
            Throwable cause) {
        super(String.format(
                "Step '%s' failed: selector '%s' (key '%s') not found or timed out",
                stepName, selector, selectorKey), cause);
        this.selectorKey = selectorKey;
        this.selector = selector;
        this.stepName = stepName;
        this.goal = goal;
    }

    public String getSelectorKey() {
        return selectorKey;
    }

    public String getSelector() {
        return selector;
    }

    public String getStepName() {
        return stepName;
    }

    public String getGoal() {
        return goal;
    }
}
