# Evidências de Auditoria — Micro-Sprint 2.2.5 (Persistência e Retomada Operacional dos Três Jogos)

Exportação fiel e integral dos artefatos da última execução completa aprovada da suíte de testes unitários e Robolectric do **Micro-Sprint 2.2.5 — Persistência e Retomada Operacional dos Três Jogos**, cobrindo Verdade ou Desafio (`MechanicsEngine`), Eu Nunca (`NeverHaveIEverEngine`) e Leilão de Desejos (`DesireAuctionEngine`).

> **Nota de governança:** Este diretório registra exclusivamente as evidências técnicas do snapshot executado para auditoria independente. A homologação formal compete exclusivamente à etapa de auditoria independente.

---

## 1. Execução Registrada

- **Comando de testes executado:** `./gradlew :app:testDebugUnitTest --rerun --console=plain`
- **Janela de execução (UTC, timestamps XML):** `2026-12-21T12:28:55.369Z` a `2026-12-21T12:29:47.923Z`
- **Resultado Gradle:** `BUILD SUCCESSFUL in 55s`
- **Compilação do APK (`compile_applet`):** `Build succeeded - the applet is compiled`
- **Resumo Geral dos Testes:**
  - **Classes executadas:** `29 / 29`
  - **Testes executados:** `179` (`162` previamente homologados no Micro-Sprint 2.2.4 preservados integralmente + `17` novos do Micro-Sprint 2.2.5)
  - **Aprovados:** `179 (100%)`
  - **Falhas:** `0`
  - **Erros:** `0`
  - **Ignorados:** `0`
  - **Novas suítes do Micro-Sprint 2.2.5:**
    - `MatchPersistenceContractSprint225Test`: `11/11 PASSED` (`0.432s`)
    - `MatchResumeEnginesUiSprint225Test`: `6/6 PASSED` (`1.269s`)

---

## 2. Estrutura dos Artefatos Exportados

Todos os arquivos em `test-results/` e `html-report/` são cópias integrais dos artefatos produzidos em `app/build/`, conferidas byte a byte via SHA-256 (`0` divergências):

- `README.md` — Relatório de execução, manifesto principal, mapeamento de idempotência e riscos residuais.
- `MANIFEST.sha256` — Manifesto integral de integridade (SHA-256 + tamanho em bytes) dos **79 arquivos auditáveis** (7 módulos de produção + 2 novas classes de teste + 29 XMLs JUnit + 41 arquivos do relatório HTML).
- `test-results/` — **29 arquivos XML JUnit** copiados integralmente de `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- `html-report/` — **Relatório HTML completo (41 arquivos)** copiado integralmente de `app/build/reports/tests/testDebugUnitTest/` (`index.html`, `css/`, `js/`, `packages/` e páginas individuais das 29 classes).

---

## 3. Manifesto dos Arquivos do Sprint (7 Produção + 2 Testes; 0 Removidos)

O ambiente de build da IAStudio não mantém diretório `.git` local; a integridade exata entre o código testado e o snapshot publicado é comprovada pelos tamanhos em bytes e hashes **SHA-256** abaixo:

| Tipo | Arquivo | Tamanho (bytes) | SHA-256 | Escopo / Justificativa |
| :--- | :--- | ---: | :--- | :--- |
| Produção (modificado) | `app/src/main/java/com/example/ui/gameengine/GameEngine.kt` | 23566 | `35b86a78a3b2d361061a455acc1ffff5f7e0c58c148d3a294ee1527965ba9b6c` | `MatchLifecycleState`, `EffectDeliveryState`, enums e snapshots operacionais tipados dos 3 motores, `matchId`, `lifecycleState` e `closureId` em `GameSession`. |
| Produção (modificado) | `app/src/main/java/com/example/domain/SessionPersistence.kt` | 101297 | `0c738d49042db4e35da6a492cdec399318f094ed0f063337072ed4d953d36781` | `SCHEMA_VERSION = 2` (retrocompatível v1), `SessionSnapshotValidator`, worker sequencial fora da Main Thread com `checkpointSequence` monotônico sincronizado com disco e `Editor.commit()`, `PersistenceWriteResult`, `PersistenceFailureLog`, `PersistenceEventLedger`, encerramento terminal recuperável (`TerminalClosureRecord`) e persistência antirrepetição completa. |
| Produção (modificado) | `app/src/main/java/com/example/ui/gameengine/ContentDirectorAI.kt` | 73274 | `adc5f7b82362c3ee3a83ef52c60c5d9cedba2921990c1604292be28262cdf087` | `ContentDirectorHistorySnapshot`, `exportFullHistoryState()`, `restoreFullHistoryState(snapshot)` (substituição integral inclusive quando vazio) e getters de `smartList*`. |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` | 443425 | `523922f2e095a1df729d1b5873a1cfb01d44adc7e02ee9846b97612eebda3df0` | Hidratação operacional completa de Verdade ou Desafio (todas as 11 `RoundState`s, timer pausado/ativo, guarda contra NPE de `selectedPlayer`, checkpoints em transições/`DisposableEffect` e guarda idempotente de XP/desfecho/turno via ledger). |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt` | 121005 | `dc26ce7fa1cdb2710327adc1784ed1f34f3996dab9e678c4ba8d423705bebb88` | Hidratação das 3 fases (`QUESTION_ACTIVE`, `SECRET_VOTING`, `CONSEQUENCE_PENDING`), preservação da pergunta ativa sem resorteio, filtros/consequência pendente, checkpoint durável e guarda idempotente de XP/`onAdvanceGameProgress`. |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt` | 89735 | `c0b667f659e7840eb785f485026618c6692fd0ee498e2d168bbad5feddf6fc0c` | Exportação/restauração do `DesireAuctionDeck`, hidratação de moedas, poderes gastos (sem reabastecer), itens conquistados, `BLUFF_RESOLVE`, logs e liquidação/blefe protegidos pelo ledger. |
| Produção (modificado) | `app/src/main/java/com/example/MainActivity.kt` | 42831 | `08a30ca226d3af7b1a15e6cf023587e068e44bbf4aa844c6ab1323b2bb9e8e60` | Prevenção de sessão órfã (`HOME -> PREVIEW` e cancelamento em `LOADING`), reset de `ContentDirectorAI`/`DesireAuctionDeck` em nova partida/replay, salvamento durável apenas de sessão `ACTIVE`, recuperação automática de `TerminalClosureRecord` em `onCreate`, encerramento recuperável em `finishCurrentMatch()` e bônus `+150 XP` de memória idempotente. |
| Teste (criado) | `app/src/test/java/com/example/MatchPersistenceContractSprint225Test.kt` | 45301 | `9276f3e0e15ad3f9089660fa30d9d5376465f64de988d8f2ab9542ab07d6d901` | 11 testes de contrato de persistência v2, validador, ledger/reconciliação, fechamento `CLOSING`, `SkippedStale`/falha de commit, migração v1 e antirrepetição cheia/vazia. |
| Teste (criado) | `app/src/test/java/com/example/MatchResumeEnginesUiSprint225Test.kt` | 27315 | `406f7b32aa1bc445f3cd8c844fdcd05515c845c34fb16f3ff26bd21c6b32e8cc` | 6 testes de UI Compose/Robolectric de retomada cold-start e em processo para os três motores, prevenção de órfãos e bônus de memória idempotente. |

---

## 4. Mapeamento Honesto de Efeitos Externos e Garantias de Idempotência

| Alvo de persistência | Mecanismo real | Garantia efetiva no 2.2.5 | Janela residual de crash (documentada) |
| :--- | :--- | :--- | :--- |
| **Snapshot ativo, Ledger e `TerminalClosureRecord`** (`vd_active_match_persistence_v1` em `SessionPersistence`) | Fila single-thread fora da Main Thread + `SharedPreferences.Editor.commit()` + `checkpointSequence` monotônico | Evita sobrescrita fora de ordem (`SkippedStale`), bloqueia retomada de partida `CLOSING`/`COMPLETED` e preserva o resumo terminal recuperável até confirmação da UI (`acknowledgeTerminalSummary`). | Falha física de I/O do SO durante `commit()` preserva o snapshot anterior íntegro e registra entrada em `PersistenceFailureLog`. |
| **XP global do perfil** (`PlayerProfileStorage` via `RelationshipViewModel.addXp()`) | `SharedPreferences.apply()` assíncrono, sem tabela nativa de deduplicação por `eventId` (fora dos 7 módulos autorizados) | Deduplicação de despacho via `PersistenceEventLedger` em retomadas, reaberturas, recomposições e cliques repetidos após `CONFIRMED`. | Janela estreita entre despacho de `onAddXp()` e `commit()` de `CONFIRMED` no Ledger: na reabertura, `reconcileInterruptedEventsOnLoad` promove `DISPATCHED_UNCONFIRMED` para **`INDETERMINATE`** e recusa replay cego (eliminando duplicação, com risco residual conhecido de possível subcrédito caso o `apply()` assíncrono não tenha sido gravado antes do crash). |
| **Histórico Room `game_history`** (`RelationshipRepository.recordGameHistory()`) | Room `INSERT` com PK autogerada via `viewModelScope.launch` (também aciona `advanceGameLevelProgress(gameTitle, 20)`), sem coluna única `eventId` (schema Room congelado no 2.2.5) | Isolamento entre efeito Room e efeito XP no Ledger; impede reinserção após `CONFIRMED`. | Mesma janela estreita classificada explicitamente como **`INDETERMINATE`** na reconciliação, sem replay cego. |
| **Progresso Room `game_level_progress`** (`RelationshipRepository.advanceGameLevelProgress()`) | Room `UPSERT` por `gameTitle` via `viewModelScope.launch`, sem tabela nativa de eventos | Deduplicação de despacho via Ledger após `CONFIRMED`. | Mesma janela estreita classificada explicitamente como **`INDETERMINATE`**, sem replay cego. |

---

## 5. Detalhamento por Classe de Teste (29 XMLs — 179/179 Aprovados)

| Classe | Testes | Falhas | Erros | Ignorados | Tempo (s) |
| :--- | ---: | ---: | ---: | ---: | ---: |
| `com.example.ContentDistributionSprint2Test` | 8 | 0 | 0 | 0 | 15.481 |
| `com.example.ContinuousMatchSprint21Test` | 8 | 0 | 0 | 0 | 1.932 |
| `com.example.EnterpriseContentGeneratorTest` | 4 | 0 | 0 | 0 | 0.175 |
| `com.example.ExampleRobolectricTest` | 3 | 0 | 0 | 0 | 1.537 |
| `com.example.ExampleUnitTest` | 1 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperienceComposerTest` | 2 | 0 | 0 | 0 | 0.009 |
| `com.example.ExperienceCoreTest` | 4 | 0 | 0 | 0 | 0.006 |
| `com.example.ExperienceCurveTest` | 1 | 0 | 0 | 0 | 0.000 |
| `com.example.ExperienceDNATest` | 2 | 0 | 0 | 0 | 0.000 |
| `com.example.ExperiencePlanTest` | 1 | 0 | 0 | 0 | 0.011 |
| `com.example.ExperiencePlayerTest` | 1 | 0 | 0 | 0 | 0.002 |
| `com.example.GameIdentityNavigationSprint22Test` | 8 | 0 | 0 | 0 | 0.595 |
| `com.example.GameIdentityNavigationUiSprint22Test` | 3 | 0 | 0 | 0 | 3.290 |
| `com.example.GameModalityAndLobbyComprehensiveTest` | 13 | 0 | 0 | 0 | 1.411 |
| `com.example.GreetingScreenshotTest` | 1 | 0 | 0 | 0 | 6.669 |
| `com.example.IntentEngineTest` | 3 | 0 | 0 | 0 | 0.002 |
| `com.example.MatchConfigContractSprint223Test` | 11 | 0 | 0 | 0 | 0.443 |
| `com.example.MatchConfigEnginesUiSprint223Test` | 13 | 0 | 0 | 0 | 3.028 |
| `com.example.MatchPersistenceContractSprint225Test` | 11 | 0 | 0 | 0 | 0.432 |
| `com.example.MatchResumeEnginesUiSprint225Test` | 6 | 0 | 0 | 0 | 1.269 |
| `com.example.MatchStatsEnginesUiSprint224Test` | 9 | 0 | 0 | 0 | 2.037 |
| `com.example.MatchStatsSummarySprint224Test` | 11 | 0 | 0 | 0 | 0.053 |
| `com.example.MomentEngineTest` | 6 | 0 | 0 | 0 | 0.002 |
| `com.example.PipelineSelectionAuditTest` | 1 | 0 | 0 | 0 | 11.204 |
| `com.example.ProductionHardeningSprint1Test` | 35 | 0 | 0 | 0 | 2.730 |
| `com.example.RecommendationEngineTest` | 2 | 0 | 0 | 0 | 0.004 |
| `com.example.SessionConstitutionTest` | 6 | 0 | 0 | 0 | 0.006 |
| `com.example.TransitionEngineTest` | 2 | 0 | 0 | 0 | 0.000 |
| `com.example.WebGuestServerAndQrTest` | 3 | 0 | 0 | 0 | 0.259 |
| **TOTAL** | **179** | **0** | **0** | **0** | — |

---

## 6. Riscos Residuais e Limitações Conhecidas

1. **Armazenamentos externos fora do escopo (Room e `PlayerProfileStorage`):** Como alterações de schema Room e em `PlayerProfileStorage` estavam fora do escopo autorizado do 2.2.5, a janela residual entre o disparo assíncrono de efeitos externos e a confirmação `CONFIRMED` no Ledger é classificada explicitamente como `INDETERMINATE` (sem reexecução cega), evitando duplicação de recompensas à custa de possível não-aplicação em morte instantânea exatamente nessa janela.
2. **Validação em JVM/Robolectric:** O ambiente de execução não disponibiliza emulador Android ou `adb`; todos os testes de ciclo de vida, UI Compose e retomada foram executados localmente na JVM com Robolectric (`sdk = 36`).
3. **Sincronização GitHub via painel da IAStudio:** Como o container de build não contém diretório `.git` nem credenciais diretas de push, a publicação do commit no repositório remoto `xbcprojetos-web/verdade-desafio` é concluída pelo painel GitHub da IAStudio a partir desta árvore preparada.
