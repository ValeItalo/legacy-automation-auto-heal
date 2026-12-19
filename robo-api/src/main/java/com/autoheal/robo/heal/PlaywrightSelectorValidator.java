package com.autoheal.robo.heal;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import org.springframework.stereotype.Component;

@Component
public class PlaywrightSelectorValidator implements SelectorValidator {

    @Override
    public boolean isValidUniqueVisible(Page page, String selector) {
        if (page == null || selector == null || selector.isBlank()) {
            return false;
        }
        try {
            Locator locator = page.locator(selector.trim());
            return locator.count() == 1 && locator.first().isVisible();
        } catch (PlaywrightException ex) {
            return false;
        }
    }
}
