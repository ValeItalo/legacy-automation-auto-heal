package com.autoheal.robo.heal;

import com.microsoft.playwright.Page;
import org.springframework.stereotype.Component;

@Component
public class PageSummaryExtractor {

    private static final String INTERACTIVE_ELEMENTS_JS = """
            () => {
              const items = [];
              const nodes = document.querySelectorAll('input, button, select, a');
              for (const el of nodes) {
                const rect = el.getBoundingClientRect();
                if (rect.width === 0 && rect.height === 0) continue;
                let labelText = '';
                if (el.id) {
                  const lbl = document.querySelector(`label[for="${CSS.escape(el.id)}"]`);
                  if (lbl) labelText = (lbl.textContent || '').trim();
                }
                const parts = [
                  el.tagName.toLowerCase(),
                  el.id ? `id="${el.id}"` : '',
                  el.getAttribute('name') ? `name="${el.getAttribute('name')}"` : '',
                  el.getAttribute('type') ? `type="${el.getAttribute('type')}"` : '',
                  labelText ? `label="${labelText}"` : '',
                  el.getAttribute('placeholder') ? `placeholder="${el.getAttribute('placeholder')}"` : '',
                  (el.innerText || '').trim() ? `text="${(el.innerText || '').trim().slice(0, 60)}"` : ''
                ].filter(Boolean);
                items.push('- ' + parts.join(' '));
              }
              return items.join('\\n');
            }
            """;

    public String extract(Page page) {
        StringBuilder sb = new StringBuilder();
        try {
            String aria = page.locator("body").ariaSnapshot();
            if (aria != null && !aria.isBlank()) {
                sb.append("ARIA Snapshot:\n")
                        .append(aria.length() > 2500 ? aria.substring(0, 2500) : aria)
                        .append("\n\n");
            }
        } catch (Exception ignored) {
            // Fallback to interactive elements list alone
        }

        try {
            Object eval = page.evaluate(INTERACTIVE_ELEMENTS_JS);
            if (eval != null && !eval.toString().isBlank()) {
                sb.append("Interactive Elements:\n").append(eval);
            }
        } catch (Exception ignored) {
            // Ignore DOM extraction error
        }
        return sb.toString().trim();
    }
}
