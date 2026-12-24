# Legacy Automation Auto-Heal

> Java 21 + Spring Boot + Playwright + Angular para automação de sistemas web legados sem API, com agente de IA acionado sob demanda para diagnosticar quebras de layout, validar novos seletores no DOM e propor a correção via Git.

> Você tem um processo automatizado rodando todo dia… até que, do nada, ele quebra. Ninguém avisou que a tela mudou. A automação acaba abandonada — e a empresa paga pra refazer tudo do zero. **E se a própria automação tratasse o erro, validasse a mudança e abrisse o ajuste pra revisão humana?**

---

## Demonstração

<!-- Substitua este bloco pelo vídeo curto ou GIF da demonstração real:
     Painel Angular + Sistema Legado quebrando + logs SSE ao vivo + git diff na branch autoheal/... -->
> **Em breve — vídeo de demonstração:** execução real ponta a ponta com o Painel Angular, simulação de quebra de layout no sistema legado (GECAD v1.4), logs ao vivo via SSE, validação do novo seletor e `git diff` gerado automaticamente em branch isolada.

---

## O problema

Idealmente, toda integração entre sistemas usaria uma API REST com contrato estável. Na prática, empresas tradicionais — telecomunicações, bancos, indústrias e saúde — ainda operam **sistemas legados sem API**, sem documentação, sem acesso ao código-fonte e muitas vezes mantidos por terceiros.

Nesse cenário, a automação entra como uma **ferramenta para reduzir trabalho manual — não para substituir pessoas** —, executando cadastros e rotinas repetitivas diretamente na interface web. O ponto fraco é justamente essa dependência do que está visível na tela (DOM):

- Uma mudança silenciosa no HTML sem aviso prévio — um campo renomeado (`#hostname` → `#campo_host_02`), um botão alterado (`#btn-salvar` → `#btn-gravar`), mudança de formato ou reordenação de campos — derruba o processo automatizado em produção.
- Quem implementou a automação originalmente talvez corrigisse o seletor em poucos minutos, mas na realidade das empresas essa pessoa muitas vezes já não está mais na equipe.
- Sem saber se o ajuste vai levar **10 minutos ou 10 semanas** até entender o código e debugar o fluxo inteiro, a automação acaba deixada de lado. A empresa investe em outra solução começando do zero — e o ciclo se repete na próxima alteração de tela.

## A solução — automatizar também a tratativa do erro

O **Legacy Automation Auto-Heal** trata a quebra de seletor como parte da engenharia do processo automatizado, sem abrir mão de previsibilidade e governança:

1. **IA apenas como plano B:** 99% do tempo o processo automatizado roda rápido e determinístico com **Java 21 + Playwright** e seletores externalizados em `selectors.yml`, com custo zero de tokens. A IA só entra quando um seletor falha.
2. **Contexto leve + LLM agnóstica:** em vez de enviar HTML bruto gigante ou screenshots pesados, o `HealService` extrai apenas `ariaSnapshot` + elementos interativos da página e consulta **Gemini** ou **Ollama local** (alternáveis via configuração ou painel, sem mudar código).
3. **Validação determinística obrigatória:** como LLMs podem alucinar seletores inexistentes ou ambíguos, o `PlaywrightSelectorValidator` testa a sugestão no DOM real e exige **exatamente 1 elemento visível** (`locator.count() == 1 && isVisible()`) e confiança mínima (`>= 0.7`). Sugestões inválidas são rejeitadas e auditadas em `HealEvent`.
4. **Versionamento seguro via Git:** quando a validação passa, o `GitPatchService` cria um `git worktree` isolado a partir de `dev`, abre uma branch `autoheal/<selectorKey>-<timestamp>`, altera **somente** `selectors.yml` com commit semântico + raciocínio da IA e deixa o ajuste pronto para revisão humana via Pull Request (nunca commita direto em `main` ou `dev`).
5. **Observabilidade ponta a ponta:** painel operacional em **Angular** acompanhando execuções ao vivo via **Server-Sent Events (SSE)** e histórico completo de `HealEvent` (seletor antigo, novo seletor, confiança, raciocínio, status e branch/commit).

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
/robo-api      # Backend: automação Playwright + API REST + JWT + SSE + Auto-Heal + GitPatchService
/painel        # Frontend Angular (standalone components, RxJS, SSE)
/docs          # Documentação e roteiro do vídeo de demonstração
docker-compose.yml
.env.example
```

---

## Como rodar

> **Sobre o ambiente de execução:** a forma recomendada para testar e demonstrar a aplicação é **localmente via `docker compose up`**, já que o backend (`robo-api`) executa Java 21 com Chromium headless do Playwright, manipula branches locais via `git worktree` e utiliza a chave da sua LLM (Gemini API ou Ollama local).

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
   - **API de Automação (`robo-api`):** http://localhost:8080

### Opção 2 — Desenvolvimento local

Requisitos: Java 21+, Maven 3.9+, Node 20+.

```bash
# Terminal 1 — Sistema Legado (:8081)
mvn -f legado/pom.xml spring-boot:run

# Terminal 2 — API de Automação (:8080)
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

## Decisões técnicas e trade-offs

### Por que Playwright em vez de depender de waits manuais?
- **Auto-wait nativo:** elimina `Thread.sleep` e reduz flakiness em sistemas web legados lentos.
- **`ariaSnapshot()` nativo:** entrega uma árvore semântica enxuta dos elementos acessíveis da página sem precisar trafegar HTML bruto ou imagens pesadas para a LLM.
- **Execução headless determinística** com suporte oficial para Java (`com.microsoft.playwright`).

### Por que IA apenas como plano B?
- Consultar uma LLM a cada clique tornaria o processo automatizado lento, caro e não determinístico.
- No caminho feliz (99% das execuções), a automação executa em milissegundos usando os seletores de `selectors.yml` com custo zero de tokens.
- A IA só entra quando o layout quebra — e, ao gerar um patch versionado em `selectors.yml`, a execução seguinte volta a ser 100% determinística.

### Por que validar no DOM real e nunca commitar direto na `main`/`dev`?
- LLMs podem alucinar seletores inexistentes ou ambíguos que casam com múltiplos campos. O `PlaywrightSelectorValidator` garante que `locator.count() == 1 && isVisible()` no DOM real e exige confiança `>= 0.7`; qualquer sugestão fora desse critério é bloqueada e registrada em `HealEvent` (`REJECTED`).
- Para manter governança sobre o código, o `GitPatchService` trabalha em um `git worktree` isolado a partir da `dev`, restringe a alteração exclusivamente a `selectors.yml` e abre a branch `autoheal/<selectorKey>-<timestamp>`. A revisão e o merge continuam sempre sob controle humano.
