package com.autoheal.robo.heal;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PageSummaryExtractorTest {

    @Mock
    private Page page;

    @Mock
    private Locator bodyLocator;

    @Test
    void shouldExtractAriaSnapshotAndInteractiveElements() {
        when(page.locator("body")).thenReturn(bodyLocator);
        when(bodyLocator.ariaSnapshot()).thenReturn("- textbox \"Hostname do Ativo\"");
        when(page.evaluate(anyString())).thenReturn("- input id=\"campo_host_02\" label=\"Hostname do Ativo\"");

        PageSummaryExtractor extractor = new PageSummaryExtractor();
        String summary = extractor.extract(page);

        assertThat(summary).contains("ARIA Snapshot:");
        assertThat(summary).contains("Hostname do Ativo");
        assertThat(summary).contains("Interactive Elements:");
        assertThat(summary).contains("campo_host_02");
    }
}
