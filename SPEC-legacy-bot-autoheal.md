# SPEC — Legacy Automation Auto-Heal

> Cole este arquivo inteiro no Antigravity. Implemente **fase por fase**, na ordem. Ao fim de cada fase, rode os testes e confirme os critérios de aceite antes de seguir.

## 1. Objetivo

**Nome do projeto:** Legacy Automation Auto-Heal
**Repositório GitHub:** `legacy-automation-auto-heal`
**Descrição (About):** Java + Playwright automation for legacy systems, with an AI agent that auto-heals broken selectors.
**Topics:** java, spring-boot, playwright, rpa, web-automation, self-healing, llm, gemini, ollama, angular, tdd

Robô de automação de sistemas legados **sem API** (Java + Playwright) que cadastra equipamentos de rede preenchendo formulários web. Quando o layout do legado muda e o seletor quebra, um agente de IA lê a página, diagnostica a mudança, sugere o novo seletor e, na fase final, propõe a correção no código (commit em branch).

Uso: projeto de portfólio + vídeo de demonstração (YouTube). Deve ser simples de rodar (`docker compose up`) e visualmente claro.

## 2. Stack

- Java 21, Spring Boot 3, Maven
- Playwright for Java (`com.microsoft.playwright`)
- Banco: H2 em arquivo (MVP); estrutura pronta para PostgreSQL
- Legado simulado: Spring Boot + Thymeleaf (módulo separado)
- Painel: Angular (versão estável atual), RxJS, SSE para logs ao vivo
- LLM: interface `LlmProvider` com 2 implementações: **Gemini** (API gratuita) e **Ollama** (local)
- Testes: JUnit 5 + Mockito
- Docker + docker-compose

## 3. Estrutura do monorepo

```
/legado        # sistema legado simulado (Spring Boot + Thymeleaf)
/robo-api      # backend: robô Playwright + API REST + auto-heal
/painel        # frontend Angular
/docs          # README, diagramas, roteiro do vídeo
docker-compose.yml
```

## 4. Módulo `legado` (sistema antigo simulado)

Aparência de sistema antigo (HTML simples, tabelas, sem framework JS).

Telas:
1. `/login` — usuário e senha (`admin` / `admin123`)
2. `/equipamentos/novo` — formulário: hostname, endereço IP, modelo, localização, status (select), botão Salvar
3. `/equipamentos` — tabela paginada (10 por página) com os cadastrados

Regras:
- Validação de IP e hostname duplicado (mensagem de erro na tela)
- Persistência própria (H2)
- **Modo "quebrado"**: `POST /admin/quebrar` alterna um flag; `POST /admin/restaurar` volta ao normal
  - Normal: `id="hostname"`, `id="ip"`, `id="btn-salvar"`
  - Quebrado: ids e names mudam (ex.: `id="campo_host_02"`, `id="btn-gravar"`), texto do botão muda para "Gravar equipamento", ordem dos campos muda
- Página `/admin` com os botões **Quebrar layout** e **Restaurar layout** (usada na demo)

## 5. Módulo `robo-api`

### 5.1 Automação (Playwright)
- `LegadoClient`: login, abrir formulário, preencher, salvar, ler tabela paginada
- Cada passo é um **Step** com nome, ação, e `selectorKey`
- Seletores ficam **externalizados** em `selectors.yml` (ex.: `form.hostname: "#hostname"`), nunca hardcoded
- Auto-wait do Playwright; sem `Thread.sleep`
- Cada execução (`Run`) gera registros de passos e logs

### 5.2 Modelo de dados
- `Run`: id, tipo, status (RUNNING/SUCCESS/FAILED/HEALED), início, fim
- `RunLog`: runId, timestamp, nível, mensagem
- `HealEvent`: runId, selectorKey, seletorAntigo, seletorNovo, provedor, confiança, raciocínio, resultado (aplicado/rejeitado), commitHash (opcional)

### 5.3 API REST
- `POST /api/auth/login` → JWT
- `POST /api/runs` → dispara cadastro de equipamento(s) `{ equipamentos: [...] }`
- `GET /api/runs`, `GET /api/runs/{id}`
- `GET /api/runs/{id}/logs/stream` → **SSE** com logs ao vivo
- `GET /api/heal-events`
- `GET/PUT /api/config/llm` → provedor ativo (`gemini` | `ollama`)
- `POST /api/legado/quebrar` e `/restaurar` → proxy para o legado (para o painel acionar a demo)

### 5.4 Auto-Heal (Fase 2)

Fluxo quando um passo falha por seletor (timeout ou elemento não encontrado):
1. Capturar contexto **leve**: `page.ariaSnapshot()` e/ou lista textual de elementos interativos (`input, button, select, a`) com id, name, label, texto, tipo. **Não enviar screenshot nem HTML inteiro.**
2. Chamar `LlmProvider.suggestSelector(goal, failedSelector, pageSummary)`.
3. Exigir resposta em JSON: `{ "selector": "...", "confidence": 0.0-1.0, "reasoning": "..." }`.
4. **Validar antes de aplicar**: o seletor deve encontrar exatamente 1 elemento visível; se não, rejeitar e registrar.
5. Reexecutar o passo com o novo seletor.
6. Se funcionar: registrar `HealEvent`, atualizar seletor em memória e marcar a execução como `HEALED`.
7. Limite de 2 tentativas de heal por passo; depois, falha normal.

```java
public interface LlmProvider {
    HealSuggestion suggestSelector(String goal, String failedSelector, String pageSummary);
    String name();
}
```
- `GeminiProvider`: chamada REST via `java.net.http.HttpClient`; chave em variável de ambiente `GEMINI_API_KEY`
- `OllamaProvider`: `http://localhost:11434`, modelo configurável
- Troca de provedor por configuração, sem alterar o código do robô
- Testes com `LlmProvider` mockado (não depender de LLM real nos testes)

### 5.5 Correção no código via Git (Fase 3)
Depois de um heal bem-sucedido, `GitPatchService`:
1. Altera apenas `selectors.yml` (nunca outros arquivos)
2. Cria branch `autoheal/<selectorKey>-<timestamp>` a partir de `dev`
3. Faz commit com mensagem padronizada: `fix(selector): form.hostname #hostname -> #campo_host_02 (auto-heal)` com o raciocínio no corpo
4. Opcional: abre Pull Request para `dev` via GitHub API (`GITHUB_TOKEN`)
5. Modo configurável `autoheal.git.mode = off | commit | pr` (padrão: `commit`)

Regras de segurança:
- **Nunca** commitar ou dar push direto na `main` ou `dev`
- Só aplica se confiança ≥ `autoheal.min-confidence` (padrão 0.7) e a validação do passo 4 passar
- Humano revisa e faz o merge

## 6. Módulo `painel` (Angular)

Telas:
1. **Login**
2. **Dashboard**: status do legado (normal/quebrado), provedor de LLM ativo, últimos runs
3. **Nova execução**: formulário com 1 ou mais equipamentos + botão "Executar robô"
4. **Detalhe do run**: passos, logs ao vivo (SSE), selo "HEALED" quando houve autocorreção
5. **Heal events**: lista com seletor antigo → novo, confiança, raciocínio da IA, provedor, link/hash do commit
6. **Controles de demo**: botões "Quebrar legado" e "Restaurar legado"; seletor de provedor (Gemini/Ollama)

Boas práticas: componentes standalone, serviços com RxJS, tipagem estrita, tratamento de erro visível ao usuário.

## 7. Fluxo de trabalho: Git e TDD

### 7.1 Branches
- `main`: sempre estável, só recebe merge vindo de `dev` (via PR) ao fim de cada fase
- `dev`: integração; recebe as branches de feature
- `feat/<escopo>-<descricao>`: uma por funcionalidade, criada a partir de `dev` (ex.: `feat/legado-formulario`, `feat/robo-login-step`)
- `fix/<descricao>`: correções
- `autoheal/<selectorKey>-<timestamp>`: criada **pelo agente de IA** (Fase 3), a partir de `dev`; a correção entra por PR para `dev` com revisão humana
- Nunca commitar direto em `main` ou `dev`; sempre via branch + PR (squash ou merge, mantendo o histórico legível)

### 7.2 Commits semânticos (Conventional Commits)
Formato: `<tipo>(<escopo>): <descrição curta no imperativo>`

Tipos: `feat`, `fix`, `test`, `refactor`, `docs`, `chore`, `build`, `ci`, `perf`

Escopos sugeridos: `legado`, `robo`, `heal`, `painel`, `api`, `infra`

Exemplos:
- `test(robo): add failing test for hostname step`
- `feat(robo): implement hostname step with externalized selector`
- `refactor(heal): extract page summary builder`
- `fix(selector): form.hostname #hostname -> #campo_host_02 (auto-heal)`

Commits pequenos e atômicos, uma intenção por commit. Mensagens em inglês.

### 7.3 TDD (Red → Green → Refactor)
Para cada funcionalidade, nesta ordem:
1. **Red**: escrever o teste que falha, e commitar (`test(...)`)
2. **Green**: implementar o mínimo para passar, e commitar (`feat(...)` ou `fix(...)`)
3. **Refactor**: limpar mantendo os testes verdes, e commitar (`refactor(...)`)

Pirâmide de testes:
- **Unitários** (maioria): lógica do robô, `SelectorRegistry`, `HealService`, validação de seletor, parser da resposta JSON da IA, `GitPatchService`. Usar JUnit 5 + Mockito; `LlmProvider` sempre mockado
- **Integração**: robô Playwright contra o `legado` real subido nos testes (modo normal e modo quebrado); API com `@SpringBootTest` e MockMvc
- **Frontend**: testes dos serviços e componentes principais do Angular
- (Opcional) 1 teste end-to-end cobrindo o fluxo quebrar → heal → `HEALED`

Regras:
- Nenhuma funcionalidade nova sem teste escrito antes
- Cobertura mínima de 80% nos serviços do `robo-api`
- Pipeline de CI (GitHub Actions) rodando build + testes em todo PR
- Um PR só é considerado pronto com testes verdes

## 8. Fases e critérios de aceite

### Fase 1 — MVP determinístico (sem IA)
- [ ] Legado com login, formulário, tabela paginada e modo quebrado
- [ ] Robô cadastra equipamentos e extrai a tabela completa (todas as páginas)
- [ ] API REST + logs via SSE funcionando
- [ ] Painel com login, nova execução e logs ao vivo
- [ ] Com o legado quebrado e **sem** auto-heal, a execução falha com mensagem clara
- [ ] Testes unitários nos serviços principais; `docker compose up` sobe tudo

### Fase 2 — Auto-Heal com IA
- [ ] Interface `LlmProvider` + `GeminiProvider` + `OllamaProvider`
- [ ] Com o legado quebrado, o robô corrige o seletor, conclui o cadastro e marca `HEALED`
- [ ] `HealEvent` visível no painel (antigo → novo, confiança, raciocínio)
- [ ] Seletor inválido sugerido pela IA é rejeitado e registrado
- [ ] Testes com provedor mockado

### Fase 3 — Correção versionada
- [ ] `GitPatchService` altera `selectors.yml`, cria branch e commit padronizado
- [ ] Modo `pr` opcional via GitHub API
- [ ] Hash do commit aparece no `HealEvent` e no painel
- [ ] Nenhum push direto na `main`

## 9. Entregáveis de documentação (`/docs`)

- `README.md` (título: **Legacy Automation Auto-Heal**, com a descrição acima como subtítulo) com: o problema, diagrama da arquitetura (Mermaid), como rodar, variáveis de ambiente, decisões técnicas (por que Playwright, por que IA só como plano B, por que validar antes de aplicar)
- `ROTEIRO-VIDEO.md` com o passo a passo da demo:
  1. Rodar o robô com o legado normal → sucesso
  2. Clicar em **Quebrar legado**
  3. Rodar de novo → seletor falha
  4. IA lê a página, diagnostica, corrige → `HEALED`
  5. Mostrar o `HealEvent` e o commit na branch `autoheal/...`
  6. Trocar o provedor (Gemini ↔ Ollama) e repetir

## 10. Não fazer

- Não usar `Thread.sleep`
- Não enviar screenshots ou HTML completo para a LLM
- Não gravar chaves de API no código ou no repositório (`.env` + `.env.example`)
- Não aplicar correção da IA sem validar o seletor
- Não fazer push na `main` nem na `dev`
- Não implementar funcionalidade sem teste escrito antes (TDD)
- Não usar mensagens de commit fora do padrão Conventional Commits
- Não adicionar funcionalidades fora deste escopo
