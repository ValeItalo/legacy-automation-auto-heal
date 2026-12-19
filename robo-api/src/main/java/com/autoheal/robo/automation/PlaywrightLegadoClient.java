package com.autoheal.robo.automation;

import com.autoheal.robo.model.LogLevel;
import com.autoheal.robo.service.LlmConfigService;
import com.autoheal.robo.service.RunLogStreamService;
import com.autoheal.robo.service.SelectorRegistry;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class PlaywrightLegadoClient implements LegadoAutomationClient {

    private final SelectorRegistry selectorRegistry;
    private final RunLogStreamService logStreamService;
    private final LlmConfigService llmConfigService;
    private final ObjectProvider<StepFailureHandler> failureHandlerProvider;
    private final String legadoBaseUrl;
    private final String legadoUsername;
    private final String legadoPassword;
    private final double stepTimeoutMs;
    private final boolean headless;
    private final String playwrightChannel;
    private final int maxHealAttempts;

    public PlaywrightLegadoClient(
            SelectorRegistry selectorRegistry,
            RunLogStreamService logStreamService,
            LlmConfigService llmConfigService,
            ObjectProvider<StepFailureHandler> failureHandlerProvider,
            @Value("${legado.base-url:http://localhost:8081}") String legadoBaseUrl,
            @Value("${legado.username:admin}") String legadoUsername,
            @Value("${legado.password:admin123}") String legadoPassword,
            @Value("${legado.step-timeout-ms:3000}") double stepTimeoutMs,
            @Value("${legado.headless:true}") boolean headless,
            @Value("${legado.playwright-channel:}") String playwrightChannel,
            @Value("${autoheal.max-attempts:2}") int maxHealAttempts) {
        this.selectorRegistry = selectorRegistry;
        this.logStreamService = logStreamService;
        this.llmConfigService = llmConfigService;
        this.failureHandlerProvider = failureHandlerProvider;
        this.legadoBaseUrl = legadoBaseUrl.endsWith("/")
                ? legadoBaseUrl.substring(0, legadoBaseUrl.length() - 1)
                : legadoBaseUrl;
        this.legadoUsername = legadoUsername;
        this.legadoPassword = legadoPassword;
        this.stepTimeoutMs = stepTimeoutMs;
        this.headless = headless;
        this.playwrightChannel = playwrightChannel != null ? playwrightChannel.trim() : "";
        this.maxHealAttempts = maxHealAttempts;
    }

    @Override
    public RunExecutionResult executeRegistrationAndExtract(Long runId, List<EquipmentItem> equipments) {
        boolean healed = false;
        int processed = 0;

        logStreamService.log(runId, LogLevel.INFO,
                "Iniciando navegador Playwright (headless=" + headless + ") contra " + legadoBaseUrl);

        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions().setHeadless(headless);
        Playwright.CreateOptions createOptions = new Playwright.CreateOptions();
        if (!playwrightChannel.isBlank()) {
            launchOptions.setChannel(playwrightChannel);
            Map<String, String> env = new HashMap<>(System.getenv());
            env.put("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1");
            createOptions.setEnv(env);
        }

        try (Playwright playwright = Playwright.create(createOptions);
             Browser browser = playwright.chromium().launch(launchOptions);
             BrowserContext context = browser.newContext();
             Page page = context.newPage()) {

            page.setDefaultTimeout(Math.max(stepTimeoutMs, 15000));
            page.setDefaultNavigationTimeout(15000);

            // 1. Login
            healed |= login(runId, page);

            // 2. Register each equipment
            for (EquipmentItem item : equipments) {
                logStreamService.log(runId, LogLevel.INFO,
                        "Abrindo formulário de cadastro para hostname '" + item.hostname() + "'");
                page.navigate(legadoBaseUrl + "/equipamentos/novo");

                List<AutomationStep> steps = List.of(
                        new AutomationStep("Preencher hostname", "Fill the network equipment hostname input field", "form.hostname", StepAction.FILL, item.hostname()),
                        new AutomationStep("Preencher IP", "Fill the IPv4 address input field", "form.ip", StepAction.FILL, item.ip()),
                        new AutomationStep("Preencher modelo", "Fill the equipment model input field", "form.modelo", StepAction.FILL, item.modelo()),
                        new AutomationStep("Preencher localização", "Fill the physical location input field", "form.localizacao", StepAction.FILL, item.localizacao()),
                        new AutomationStep("Selecionar status", "Select the operational status dropdown", "form.status", StepAction.SELECT, item.resolvedStatus()),
                        new AutomationStep("Salvar equipamento", "Click the submit button to save the equipment", "form.submit", StepAction.CLICK, null)
                );

                for (AutomationStep step : steps) {
                    healed |= executeStep(runId, page, step);
                }

                // Wait for either success navigation or inline validation error
                Locator errorAlert = page.locator("#msg-erro");
                if (errorAlert.count() > 0 && errorAlert.first().isVisible()) {
                    String errText = errorAlert.first().innerText().trim();
                    throw new IllegalStateException("Validação do legado rejeitou o equipamento '"
                            + item.hostname() + "': " + errText);
                }

                processed++;
                logStreamService.log(runId, LogLevel.INFO,
                        "Equipamento '" + item.hostname() + "' (" + item.ip() + ") cadastrado com sucesso.");
            }

            // 3. Extract all paginated equipment rows
            List<String> extracted = extractAllPaginatedEquipments(runId, page);
            logStreamService.log(runId, LogLevel.INFO,
                    "Extração paginada concluída: " + extracted.size() + " equipamento(s) lido(s) de todas as páginas.");

            return new RunExecutionResult(processed, extracted.size(), healed);
        }
    }

    private boolean login(Long runId, Page page) {
        logStreamService.log(runId, LogLevel.INFO, "Navegando para /login");
        page.navigate(legadoBaseUrl + "/login");

        boolean healed = false;
        healed |= executeStep(runId, page, new AutomationStep(
                "Preencher usuário", "Fill the login username text input", "login.username", StepAction.FILL, legadoUsername));
        healed |= executeStep(runId, page, new AutomationStep(
                "Preencher senha", "Fill the login password input", "login.password", StepAction.FILL, legadoPassword));
        healed |= executeStep(runId, page, new AutomationStep(
                "Enviar login", "Click the login submit button", "login.submit", StepAction.CLICK, null));

        page.waitForURL("**/equipamentos**");
        logStreamService.log(runId, LogLevel.INFO, "Login autenticado no sistema legado.");
        return healed;
    }

    private boolean executeStep(Long runId, Page page, AutomationStep step) {
        String selector = selectorRegistry.get(step.selectorKey());
        boolean healedInStep = false;
        int healAttempt = 0;

        while (true) {
            logStreamService.log(runId, LogLevel.INFO,
                    "Executando passo [" + step.name() + "] usando seletor '" + selector + "' (" + step.selectorKey() + ")");
            Locator locator;
            try {
                locator = page.locator(selector);
                locator.waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.VISIBLE)
                        .setTimeout(stepTimeoutMs));
            } catch (PlaywrightException ex) {
                logStreamService.log(runId, LogLevel.WARN,
                        "Falha no passo [" + step.name() + "] com seletor '" + selector + "': " + summarizePlaywrightError(ex));

                StepFailureHandler handler = failureHandlerProvider.getIfAvailable();
                if (!llmConfigService.isAutoHealEnabled() || handler == null) {
                    throw new SelectorNotFoundException(step.selectorKey(), selector, step.name(), step.goal(), ex);
                }

                healAttempt++;
                if (healAttempt > maxHealAttempts) {
                    logStreamService.log(runId, LogLevel.ERROR,
                            "Limite de " + maxHealAttempts + " tentativas de auto-heal excedido para '" + step.selectorKey() + "'.");
                    throw new SelectorNotFoundException(step.selectorKey(), selector, step.name(), step.goal(), ex);
                }

                Optional<String> healedSelector = handler.tryHeal(runId, page, step, selector, healAttempt);
                if (healedSelector.isPresent()) {
                    selector = healedSelector.get();
                    healedInStep = true;
                    logStreamService.log(runId, LogLevel.HEAL,
                            "Reexecutando passo [" + step.name() + "] com seletor corrigido: '" + selector + "'");
                } else if (healAttempt >= maxHealAttempts) {
                    throw new SelectorNotFoundException(step.selectorKey(), selector, step.name(), step.goal(), ex);
                }
                continue;
            }

            performAction(locator, step);
            return healedInStep;
        }
    }

    private void performAction(Locator locator, AutomationStep step) {
        switch (step.action()) {
            case FILL -> locator.fill(step.value());
            case SELECT -> locator.selectOption(step.value());
            case CLICK -> locator.click(new Locator.ClickOptions().setTimeout(15000));
        }
    }

    private List<String> extractAllPaginatedEquipments(Long runId, Page page) {
        List<String> hostnames = new ArrayList<>();
        page.navigate(legadoBaseUrl + "/equipamentos");

        int pageNumber = 1;
        String rowsSelector = selectorRegistry.get("table.rows");
        String nextPageSelector = selectorRegistry.get("table.nextPage");

        while (true) {
            page.locator("#tabela-equipamentos").waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(stepTimeoutMs));

            Locator rows = page.locator(rowsSelector);
            int rowCount = rows.count();
            int pageExtracted = 0;

            for (int i = 0; i < rowCount; i++) {
                Locator cells = rows.nth(i).locator("td");
                if (cells.count() >= 6) {
                    String hostname = cells.nth(1).innerText().trim();
                    String ip = cells.nth(2).innerText().trim();
                    hostnames.add(hostname + " (" + ip + ")");
                    pageExtracted++;
                }
            }

            logStreamService.log(runId, LogLevel.INFO,
                    "Página " + pageNumber + " da tabela lida: " + pageExtracted + " registro(s).");

            Locator nextBtn = page.locator(nextPageSelector);
            if (nextBtn.count() > 0 && nextBtn.first().isVisible()) {
                nextBtn.first().click();
                pageNumber++;
            } else {
                break;
            }
        }

        return hostnames;
    }

    private String summarizePlaywrightError(PlaywrightException ex) {
        String msg = ex.getMessage();
        if (msg == null) {
            return ex.getClass().getSimpleName();
        }
        int newline = msg.indexOf('\n');
        return newline > 0 ? msg.substring(0, newline) : msg;
    }
}
