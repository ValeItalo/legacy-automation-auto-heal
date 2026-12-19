# Legacy Automation Auto-Heal

> Java + Playwright automation for legacy systems, with an AI agent that auto-heals broken selectors.

---

## O problema

Empresas de telecomunicações, bancos e indústrias ainda operam **sistemas legados sem API REST** onde cadastros repetitivos precisam ser feitos em formulários web antigos. Automações RPA tradicionais funcionam bem — até que uma atualização silenciosa no HTML renomeia um `id`, muda o texto de um botão ou reordena os campos, quebrando o robô em produção e exigindo intervenção manual urgente.

O **Legacy Automation Auto-Heal** resolve esse problema combinando:
1. **Automação determinística rápida** com Java 21 + Playwright e seletores externalizados (`selectors.yml`).
2. **Agente de IA como plano B** (Gemini ou Ollama local) acionado **apenas** quando um seletor falha, lendo um contexto mínimo da página (`ariaSnapshot` + elementos interativos).
3. **Validação determinística obrigatória** antes de aplicar qualquer sugestão da IA (o seletor precisa corresponder a exatamente 1 elemento visível e atingir a confiança mínima).
4. **Correção versionada via Git** (`GitPatchService`): cria automaticamente uma branch `autoheal/<selectorKey>-<timestamp>` a partir de `dev`, altera **somente** `selectors.yml`, gera um commit semântico com o raciocínio da IA e, opcionalmente, abre um Pull Request para revisão humana.

---

## Arquitetura

```mermaid
flowchart LR
    U[Operador / Demo] --> P[Painel Angular\n:4200]
    P -->|REST + JWT| API[robo-api\nSpring Boot 3 :8080]
    P <-->|Logs ao vivo SSE| API
    API -->|Playwright Auto-Wait| LEG[legado\nSpring Boot + Thymeleaf :8081]
    API -->|Proxy /quebrar e /restaurar| LEG
    API -->|Falha de seletor| HEAL[HealService]
    HEAL -->|ariaSnapshot + elementos| LLM{LlmProvider}
    LLM -->|API REST| GEM[GeminiProvider]
    LLM -->|Local| OLL[OllamaProvider]
    HEAL -->|Valida 1 elemento visível| VAL[SelectorValidator]
    VAL -->|OK + Confiança >= 0.7| GIT[GitPatchService]
    GIT -->|Branch autoheal/... + Commit/PR| REPO[(Git Repo\nselectors.yml)]
    API --> DB[(H2 / PostgreSQL)]
```

---

## Estrutura do Monorepo

```text
/legado        # Sistema legado simulado (Spring Boot 3 + Thymeleaf + H2)
/robo-api      # Backend: Playwright RPA + REST API + JWT + SSE + Auto-Heal + GitPatchService
/painel        # Frontend Angular (standalone components, RxJS, SSE)
/docs          # Documentação e roteiro do vídeo de demonstração
docker-compose.yml
.env.example
```

---

## Como rodar

### Opção 1 — Docker Compose (recomendado)

1. Copie o template de variáveis de ambiente:
   ```bash
   cp .env.example .env
   ```
2. (Opcional) Preencha `GEMINI_API_KEY` no `.env` para usar o **Gemini** (chave gratuita no Google AI Studio), ou suba também o **Ollama** local.
3. Suba toda a stack:
   ```bash
   docker compose up --build
   ```
   Para incluir o container do **Ollama** local:
   ```bash
   docker compose --profile ollama up --build
   ```
4. Acesse:
   - **Painel Angular:** http://localhost:4200 (login: `admin` / `admin123`)
   - **Sistema Legado:** http://localhost:8081 (login: `admin` / `admin123` | admin demo: http://localhost:8081/admin)
   - **API do Robô:** http://localhost:8080

### Opção 2 — Desenvolvimento local

Requisitos: Java 21+, Maven 3.9+, Node 20+.

```bash
# Terminal 1 — Sistema Legado (:8081)
mvn -f legado/pom.xml spring-boot:run

# Terminal 2 — API do Robô (:8080)
mvn -f robo-api/pom.xml spring-boot:run

# Terminal 3 — Painel Angular (:4200)
cd painel && npm install && npm start
```

### Rodando os testes

```bash
# Testes do sistema legado
mvn -f legado/pom.xml test

# Testes do robo-api + relatório de cobertura JaCoCo
mvn -f robo-api/pom.xml test

# Testes unitários do painel Angular
cd painel && npm test
```

---

## Variáveis de ambiente

Consulte `.env.example` para a lista completa:

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `APP_ADMIN_USER` | `admin` | Usuário de login da API / Painel |
| `APP_ADMIN_PASSWORD` | `admin123` | Senha de login da API / Painel |
| `JWT_SECRET` | *(dev key)* | Segredo HMAC-SHA256 (>= 32 chars) para assinatura JWT |
| `LEGADO_BASE_URL` | `http://localhost:8081` | URL base do sistema legado alvo |
| `LEGADO_USERNAME` | `admin` | Usuário do sistema legado |
| `LEGADO_PASSWORD` | `admin123` | Senha do sistema legado |
| `LLM_PROVIDER` | `gemini` | Provedor ativo (`gemini` ou `ollama`) |
| `GEMINI_API_KEY` | *(vazio)* | Chave da API Google Gemini |
| `GEMINI_MODEL` | `gemini-2.5-flash` | Modelo Gemini utilizado |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Endpoint local do Ollama |
| `OLLAMA_MODEL` | `llama3.2` | Modelo carregado no Ollama |
| `AUTOHEAL_ENABLED` | `true` | Liga/desliga o agente de autocorreção |
| `AUTOHEAL_MIN_CONFIDENCE` | `0.7` | Confiança mínima exigida para aplicar sugestão |
| `AUTOHEAL_MAX_ATTEMPTS` | `2` | Limite de tentativas de heal por passo |
| `AUTOHEAL_GIT_MODE` | `commit` | Modo de versionamento: `off`, `commit` ou `pr` |
| `AUTOHEAL_GIT_BASE_BRANCH` | `dev` | Branch base para criação da branch `autoheal/...` |
| `GITHUB_TOKEN` | *(vazio)* | Personal Access Token (necessário apenas no modo `pr`) |
| `GITHUB_REPO` | *(vazio)* | Repositório no formato `owner/repo` (modo `pr`) |

---

## Decisões técnicas

### Por que Playwright?
- **Auto-wait nativo**: elimina completamente `Thread.sleep` e reduz flakiness em sistemas web lentos.
- **`ariaSnapshot()` nativo**: fornece uma árvore semântica enxuta dos elementos acessíveis da página sem precisar enviar HTML bruto ou imagens pesadas para a LLM.
- **Execução headless rápida e determinística** com suporte oficial para Java (`com.microsoft.playwright`).

### Por que IA apenas como plano B?
- Rodar uma LLM em cada clique tornaria o robô lento, caro e não determinístico.
- No caminho feliz (99% das execuções), o robô executa em milissegundos usando os seletores de `selectors.yml` com custo zero de tokens.
- A LLM só entra em ação quando um seletor quebra — e, ao gerar um patch versionado no `selectors.yml`, a execução seguinte volta a ser 100% determinística.

### Por que validar o seletor antes de aplicar (e nunca commitar direto na `main`/`dev`)?
- LLMs podem alucinar seletores inexistentes ou ambíguos (que casam com múltiplos campos). O `PlaywrightSelectorValidator` exige **exatamente 1 elemento visível** no DOM real e confiança `>= 0.7`; sugestões inválidas são rejeitadas e registradas em `HealEvent` (`REJECTED`).
- Para segurança de código, o `GitPatchService` usa um `git worktree` isolado a partir da `dev`, só permite editar `selectors.yml` e cria uma branch `autoheal/<selectorKey>-<timestamp>`. A aprovação e o merge continuam sempre sob controle humano.
