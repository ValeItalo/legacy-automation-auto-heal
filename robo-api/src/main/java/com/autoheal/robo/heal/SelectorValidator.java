package com.autoheal.robo.heal;

import com.microsoft.playwright.Page;

public interface SelectorValidator {

    boolean isValidUniqueVisible(Page page, String selector);
}
