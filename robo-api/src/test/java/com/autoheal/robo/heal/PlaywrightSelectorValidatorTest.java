package com.autoheal.robo.heal;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlaywrightSelectorValidatorTest {

    @Mock
    private Page page;

    @Mock
    private Locator locator;

    private final PlaywrightSelectorValidator validator = new PlaywrightSelectorValidator();

    @Test
    void shouldAcceptSelectorMatchingExactlyOneVisibleElement() {
        when(page.locator("#campo_host_02")).thenReturn(locator);
        when(locator.count()).thenReturn(1);
        when(locator.first()).thenReturn(locator);
        when(locator.isVisible()).thenReturn(true);

        assertThat(validator.isValidUniqueVisible(page, "#campo_host_02")).isTrue();
    }

    @Test
    void shouldRejectWhenZeroMultipleHiddenOrInvalidSelector() {
        assertThat(validator.isValidUniqueVisible(page, "  ")).isFalse();

        when(page.locator(".many")).thenReturn(locator);
        when(locator.count()).thenReturn(2);
        assertThat(validator.isValidUniqueVisible(page, ".many")).isFalse();

        when(page.locator("#broken[syntax")).thenThrow(new PlaywrightException("Invalid selector"));
        assertThat(validator.isValidUniqueVisible(page, "#broken[syntax")).isFalse();
    }
}
