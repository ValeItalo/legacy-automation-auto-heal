# Roteiro de Demonstração (Vídeo YouTube) — Legacy Automation Auto-Heal

Este roteiro cobre o fluxo completo para demonstrar o robô determinístico, a quebra simulada do legado, o diagnóstico + validação pela IA, o versionamento em branch `autoheal/...` e a troca dinâmica entre **Gemini** e **Ollama**.

---

## Pré-requisitos antes de gravar

1. Configurar `.env` com `GEMINI_API_KEY` válida (e, para o passo 6, ter o Ollama rodando com `ollama pull llama3.2`).
2. Subir a aplicação (`docker compose up` ou os 3 módulos localmente).
3. Abrir duas abas lado a lado no navegador:
   - **Aba 1:** Painel Angular — `http://localhost:4200` (login: `admin` / `admin123`)
   - **Aba 2:** Sistema Legado — `http://localhost:8081` (login: `admin` / `admin123`)
4. Deixar um terminal aberto na raiz do repositório para exibir `git branch` e `git log` no passo 5.

---

## Passo a passo da gravação

### 1. Caminho feliz — Legado normal (`SUCCESS`)
1. No **Dashboard** do Painel (`http://localhost:4200/dashboard`), confirme:
   - Status do legado: badge verde **`NORMAL`**
   - Provedor ativo: **`GEMINI`**
   - Auto-Heal: **`DESLIGADO`** (clique em *Desligar Auto-Heal* para mostrar primeiro a falha limpa na etapa 3)
2. Clique em **+ Nova execução** → **Preencher exemplo** → **Executar robô**.
3. Acompanhe os **logs ao vivo via SSE** na tela de detalhe do run.
4. Destaque o resultado:
   - Status **`SUCCESS`**
   - Equipamentos cadastrados no legado e tabela paginada extraída.
5. Opcional: recarregue a aba do Legado (`/equipamentos`) mostrando os novos ativos salvos.

### 2. Quebrar o layout do sistema legado
1. Volte ao **Dashboard** do Painel e clique em **Quebrar legado** (botão vermelho).
2. Mostre que o badge mudou para **`QUEBRADO`**.
3. Na aba do Legado, abra `/equipamentos/novo` e inspecione o HTML rapidamente:
   - `#hostname` virou `#campo_host_02`
   - `#btn-salvar` ("Salvar") virou `#btn-gravar` ("Gravar equipamento")
   - A ordem dos campos mudou.

### 3. Executar sem Auto-Heal — Falha clara (`FAILED`)
1. Com o Auto-Heal ainda **desligado**, clique em **+ Nova execução** → **Preencher exemplo** → **Executar robô**.
2. Observe os logs SSE mostrando o timeout no seletor `#hostname` (`form.hostname`).
3. O run termina como **`FAILED`** com a mensagem clara indicando exatamente qual seletor quebrou.
   - *Fala sugerida:* "Num RPA tradicional, aqui a operação para até alguém abrir o código, inspecionar o DOM e fazer um deploy emergencial."

### 4. Ligar o Auto-Heal — IA diagnostica, valida e corrige (`HEALED`)
1. Volte ao **Dashboard** e clique em **Ligar Auto-Heal** (badge roxo **`AUTO-HEAL ATIVO`**).
2. Dispare **+ Nova execução** → **Preencher exemplo** → **Executar robô**.
3. Acompanhe ao vivo no terminal SSE:
   - `[WARN]` Falha no seletor `#hostname`
   - `[HEAL]` Acionando Auto-Heal (provedor=`gemini`) com contexto leve (`ariaSnapshot` + elementos interativos, sem screenshot)
   - `[HEAL]` Auto-Heal VALIDADO: `form.hostname (#hostname -> #campo_host_02)`
   - Repete para os demais campos alterados e conclui o cadastro + leitura da tabela paginada!
4. Destaque o selo roxo **`HEALED`** no topo da execução.

### 5. Auditar `HealEvent` e o commit na branch `autoheal/...`
1. Clique em **Heal Events** no menu superior.
2. Mostre cada evento registrado:
   - Seletor antigo `→` seletor novo (`#hostname → #campo_host_02`, `#btn-salvar → #btn-gravar`, etc.)
   - Confiança (ex.: `95%`), provedor (`GEMINI`), resultado (`APPLIED`) e o raciocínio textual da IA
   - Hash do commit e nome da branch `autoheal/...`
3. No terminal local, execute:
   ```bash
   git branch
   git log -1 --stat autoheal/<nome-da-branch>
   git diff dev..autoheal/<nome-da-branch>
   ```
4. Enfatize a regra de segurança:
   - Apenas `selectors.yml` foi alterado.
   - Nenhum commit ou push direto na `dev` ou `main` — um humano revisa e aprova o PR.

### 6. Trocar provedor (`Gemini` ↔ `Ollama`) e repetir sem alterar código
1. No **Dashboard**:
   - Clique em **Restaurar legado** (isso restaura o HTML normal e recarrega `selectors.yml` em memória)
   - Clique em **Quebrar legado** novamente
   - Clique em **Ollama (Local)** para trocar o provedor de IA sem reiniciar ou mudar uma linha de código do robô
2. Execute **+ Nova execução** → **Preencher exemplo** → **Executar robô**.
3. Mostre o run concluindo como **`HEALED`** agora usando o modelo local via **`OLLAMA`**, visível tanto nos logs SSE quanto na tela de **Heal Events**.
