# Micro-Sprint 2.2.6 — Idempotência de Efeitos e Reconciliação de Persistência

> **Governança / Status:** Implementação e evidências concluídas no ambiente local. **NÃO HOMOLOGADO** — a homologação depende exclusivamente de auditoria independente sobre o snapshot publicado. O Micro-Sprint 2.2.7 não foi iniciado.

---

## 1. Diagnóstico Inicial e Causa Raiz

A auditoria somente leitura realizada sobre o estado imediatamente posterior ao Micro-Sprint 2.2.5-R1 (`192/192` testes em `30` classes) identificou três pontos estruturais:

1. **Janela residual entre persistência durável de XP e confirmação no Ledger (`PlayerProfileStorage` / `SessionPersistence`):**
   - No R1, `PlayerProfileStorage.saveStatisticsDurable()` gravava `KEY_XP` e `KEY_LEVEL` de forma durável (`commit()`), mas **sem persistir o conjunto de `eventId` já aplicados** no próprio destino (`player_profile_prefs`).
   - Se ocorresse interrupção do processo ou falha de `commit()` no Ledger (`SessionPersistence`) após o commit de `player_profile_prefs` e antes da gravação de `CONFIRMED` no Ledger, o registro ficava retido em `DISPATCHED_UNCONFIRMED`/`INDETERMINATE` sem prova persistente no destino — impossibilitando reconciliação determinística e expondo o destino a duplicação caso o Ledger fosse perdido ou reexecutado.
2. **Concorrência em voo nas operações assíncronas do Room (`SessionPersistence`):**
   - Em `executeIdempotentRoomHistoryEffectAsync` e `executeIdempotentGameProgressEffectAsync`, uma segunda invocação concorrente para o mesmo `eventId` enquanto a primeira operação ainda estava em voo (`DISPATCHED_UNCONFIRMED`) no **mesmo processo** sobrescrevia o estado do Ledger para `INDETERMINATE` prematuramente, mesmo antes do callback real concluir.
3. **Fronteira do schema Room congelado (`Entities.kt` / `AppDatabase.kt` v5):**
   - `GameHistory` (`@PrimaryKey(autoGenerate = true) val id: Long = 0`) não possui coluna `eventId` nem índice `UNIQUE`.
   - `GameLevelProgress` (`@PrimaryKey val gameTitle: String`) não possui tabela auxiliar de eventos aplicados.
   - Além disso, `RelationshipRepository.recordGameHistory()` dispara internamente `advanceGameLevelProgress(gameTitle, 20)`.
   - Como o schema do Room permanece **estritamente congelado** neste Micro-Sprint, nenhuma entidade, DAO, repositório ou migration foi alterada; a limitação está documentada na Seção 4 junto com proposta técnica separada para evolução futura.

---

## 2. Alterações Implementadas por Módulo

### Produção (8 arquivos modificados — schema Room intacto)

1. **`app/src/main/java/com/example/domain/profile/PlayerProfileStorage.kt`**
   - Introduzida `sealed class XpEventApplyResult` (`Applied`, `AlreadyApplied`, `Failed`).
   - Expandida `IPlayerProfileStorage` com métodos **fail-safe por padrão**: `isXpEventApplied(eventId): Boolean = false` e `applyXpForEventDurable(eventId, amount): XpEventApplyResult = XpEventApplyResult.Failed(...)`, preservando integralmente `saveStatisticsDurable() = false` do R1.
   - Implementada idempotência persistente por `eventId` em `PlayerProfileStorage`, gravando `KEY_APPLIED_XP_EVENT_IDS` (janela limitada aos últimos `500` eventos) **atomicamente no mesmo `SharedPreferences.Editor.commit()`** que atualiza `KEY_XP` e `KEY_LEVEL`, sob `durableWriteLock` e respeitando `commitExecutorHook`.

2. **`app/src/main/java/com/example/domain/profile/PlayerProfileManager.kt`**
   - Adicionados `isXpEventApplied(eventId, context)` e `addXpForEventDurable(eventId, amount, context): XpEventApplyResult` sincronizados em `statsLock`.
   - `_statistics` em memória só é atualizado em `Applied`/`AlreadyApplied`, nunca em `Failed`.
   - Preservados integralmente `addXp` e `addXpDurable`.

3. **`app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt`**
   - Adicionados `isXpEventApplied(eventId)` e `addXpForEventDurable(eventId, amount): XpEventApplyResult`.
   - `playerXp` só é incrementado em `XpEventApplyResult.Applied` (nunca em `AlreadyApplied` ou `Failed`).
   - Preservados integralmente `addXp`, `addXpDurable`, `recordCardPlayedConfirmed` e `advanceGameProgressConfirmed`.

4. **`app/src/main/java/com/example/domain/SessionPersistence.kt`**
   - Adicionados `executeIdempotentXpEffectForEvent` e `executeIdempotentXpEffectForEventAsync` (executados serialmente no `persistenceExecutor` fora da Main Thread):
     - Consultam `checkDestinationApplied(eventId)` antes de disparar efeito ou bloquear por `INDETERMINATE`, reconciliando para `CONFIRMED` sem reaplicar XP quando o destino comprova persistência e o commit do Ledger confirma.
     - Recusam replay cego quando o estado já é `DISPATCHED_UNCONFIRMED`/`INDETERMINATE` sem prova persistente no destino.
     - Gravam `DISPATCHED_UNCONFIRMED` antes do commit atômico no destino e promovem a `CONFIRMED` **somente** quando ambos os commits (destino + Ledger) têm sucesso.
     - Definem `snapshotState = NOT_APPLICABLE` quando um registro exclusivo de XP é criado sem snapshot prévio, preservando `snapshotState` real quando já existe registro anterior.
   - Adicionada `reconcileInterruptedEventsWithDestination(context, matchId, checkXpEventApplied)` e delegada `reconcileInterruptedEventsOnLoad(context, session)` para reconciliar eventos `DISPATCHED_UNCONFIRMED`/`INDETERMINATE` de XP com prova real no destino — reportando `CONFIRMED` somente quando o Ledger também persiste com sucesso.
   - Adicionado controle concorrente em voo (`inFlightRoomHistoryEvents` / `inFlightGameProgressEvents` + `internal fun simulateProcessRestartForTesting()`) em `executeIdempotentRoomHistoryEffectAsync` e `executeIdempotentGameProgressEffectAsync`, impedindo tanto disparo duplicado quanto corrupção prematura para `INDETERMINATE` durante execução concorrente no mesmo processo, mantendo bloqueio conservador pós-reinício.

5. **`app/src/main/java/com/example/MainActivity.kt`**
   - Conectados os callbacks opcionais `onAddXpForEventDurable` e `onCheckXpEventApplied` nos três motores (`NeverHaveIEverGameScreen`, `DesireAuctionGameScreen`, `MechanicsEngine`).
   - Atualizado o bônus de memória (`onSaveMemory`, +150 XP) para `executeIdempotentXpEffectForEventAsync`.
   - Encerramento recuperável transacional (`beginRecoverableClosure` / `completeRecoverableClosure`) preservado sem alterações.

6. **`app/src/main/java/com/example/ui/screens/MechanicsEngine.kt`**
   - Adicionados parâmetros opcionais retrocompatíveis `onAddXpForEventDurable` e `onCheckXpEventApplied`, propagados aos motores delegados e priorizados em `creditMechanicsXp` com fallback preservado para `onAddXpDurable` (R1) e `onAddXp` (legado).

7. **`app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt`**
   - Adicionados parâmetros opcionais retrocompatíveis `onAddXpForEventDurable` e `onCheckXpEventApplied`; `creditNhieXp` consulta também `onCheckXpEventApplied` antes de acumular `matchXpEarned`/`session.recordXpEarned` e prioriza `executeIdempotentXpEffectForEventAsync`.

8. **`app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt`**
   - Adicionados parâmetros opcionais retrocompatíveis `onAddXpForEventDurable` e `onCheckXpEventApplied`; liquidação do leilão prioriza `executeIdempotentXpEffectForEventAsync` mantendo fallback para R1 e legado.

### Testes (1 nova classe adicionada)

9. **`app/src/test/java/com/example/MatchPersistenceIdempotencySprint226Test.kt`**
   - 10 testes dedicados cobrindo explicitamente os 10 cenários obrigatórios da Seção 5:
     1. `scenario01_sameEventIdExecutedTwice_appliesXpOnceAtDestinationAndLedger`
     2. `scenario02_interruptionAfterEffectPersistenceBeforeLedgerConfirmation_preservesDestinationProofWithoutPrematureConfirmation`
     3. `scenario03_recoveryOfIndeterminateEvent_reconcilesWithDestinationProofAndNeverReplaysBlindly`
     4. `scenario04_repeatedInvocationAfterRecovery_neverDuplicatesOrReplaysBlindly`
     5. `scenario05_concurrentAttemptsSameEvent_xpAndAsyncRoomExecuteOnceWithoutStateCorruption`
     6. `scenario06_xpPersistenceFailure_doesNotMutateMemoryDiskOrConfirmLedger`
     7. `scenario07_ledgerConfirmationFailure_neverReportsConfirmedAndReconcilesCleanlyLater`
     8. `scenario08_unconfirmedEventsAreNeverPresentedAsConfirmed`
     9. `scenario09_alreadyConfirmedEffectsArePreservedAcrossFailuresAndReconciliation`
     10. `scenario10_legacyFlowsRemainFullyCompatibleWithDestinationIdempotentContract`

---

## 3. Preservação de Integridade e Arquivos Alterados

| Arquivo | Tamanho (bytes) | SHA-256 |
|---|---:|---|
| `app/src/main/java/com/example/domain/profile/PlayerProfileStorage.kt` | 12440 | `9621ace1b346da153656eef6ea692ff22ce991fa08bb37d96a61bde5aa37c1fa` |
| `app/src/main/java/com/example/domain/profile/PlayerProfileManager.kt` | 7981 | `309bc13fd2753f80f5a70cf9f9df10a3ba42ef34e504f8555743658a0e5b3823` |
| `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt` | 13424 | `ceb9f040dca66d4b7ed998429aa1b9c6c212e737f0cdba45046e00ceac9cda0c` |
| `app/src/main/java/com/example/domain/SessionPersistence.kt` | 139240 | `932cd1bf2e3d05ec41aff1dea73a1c9dbdf85e0b2ea6d949ad3680c6c99c198b` |
| `app/src/main/java/com/example/MainActivity.kt` | 47770 | `bab268aff266bc3a6e1333ece7febf606fb2ad9d262486d13a2b1746d47f9304` |
| `app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` | 445432 | `bc26262e318fb71a9c53f276b3e3fb7d98210c6ee333d17d942b9acbaeaefb5e` |
| `app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt` | 123352 | `4ec94e4fb45accd6409cf80606aa3479657135a457416e0a1c24416d46291b12` |
| `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt` | 93331 | `4358bfaff1a0ed46ffe2b5bf75a4f7e734ee6643c84cd81e9a2504b4b47f8490` |
| `app/src/test/java/com/example/MatchPersistenceIdempotencySprint226Test.kt` | 35739 | `7eb7891b70f8bd5691516605510267d6a70ab16a2c3eb5fa3d88c57e98acc269` |

- **Proteção contra efeito colateral de teste:** `app/PIPELINE_SELECTION_AUDIT_FINAL.md` manteve o hash SHA-256 original `ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6`.
- **Schema Room congelado:** `Entities.kt`, `AppDatabase.kt` e `RelationshipRepository.kt` permaneceram sem modificações.

---

## 4. Limitação Técnica do Schema Room Congelado e Proposta Separada

### Limitação Atual (Documentada sem Alteração de Schema)
No schema Room v5 atual:
- `game_history` usa `id: Long` autoincrementado sem coluna `eventId` nem restrição `UNIQUE`.
- `game_level_progress` usa `gameTitle: String` como chave primária sem registro persistente de eventos já contabilizados.
- Consequentemente, enquanto o schema permanecer congelado, a proteção para efeitos Room depende do Ledger + guarda de concorrência em voo (`inFlightRoomHistoryEvents` / `inFlightGameProgressEvents`): após um crash entre o `COMMIT` do SQLite e a gravação de `CONFIRMED` no Ledger, não existe prova estrutural dentro do SQLite para reconciliar o evento Room automaticamente para `CONFIRMED` — o sistema classifica de forma conservadora como `INDETERMINATE` e **bloqueia replay cego** (garantindo ausência de duplicação).

### Proposta Técnica Separada (Para Autorização Futura — Schema Room v6)
1. **Nova tabela de idempotência SQLite (`applied_room_events`):**
   - `@Entity(tableName = "applied_room_events")` com `@PrimaryKey val eventId: String`, `val effectType: String` (`ROOM_HISTORY` | `GAME_PROGRESS`), `val matchId: String`, `val appliedAtMillis: Long`.
2. **Migration determinística `MIGRATION_5_6`:**
   - `CREATE TABLE IF NOT EXISTS applied_room_events (eventId TEXT NOT NULL PRIMARY KEY, effectType TEXT NOT NULL, matchId TEXT NOT NULL, appliedAtMillis INTEGER NOT NULL)` (substituindo também o `fallbackToDestructiveMigration()` por migrations explícitas).
3. **Execução atômica via `database.withTransaction { ... }`:**
   - `insertIgnore(AppliedRoomEvent(...))` dentro da mesma transação SQLite que `insertGameHistory(...)` ou `upsertGameLevelProgress(...)`: se o `insertIgnore` retornar `-1L`, o efeito já foi aplicado (idempotência matemática no destino SQLite).
4. **Reconciliação determinística no `SessionPersistence`:**
   - `reconcileInterruptedEventsWithDestination` passaria a consultar `dao.isRoomEventApplied(eventId, effectType)` para promover eventos Room `DISPATCHED_UNCONFIRMED`/`INDETERMINATE` comprovados no SQLite para `CONFIRMED`, fechando também a janela residual do Room.

---

## 5. Evidências de Compilação e Execução de Testes

### Compilação Forçada (sem `UP-TO-DATE` nos alvos solicitados)
- Comando: `./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun --console=plain`
- Resultado: **BUILD SUCCESSFUL** (`audit/micro-sprint-2.2.6/gradle-compile.log`).

### Suíte Completa de Testes (`--rerun`)
- Comando: `./gradlew :app:testDebugUnitTest --rerun --console=plain`
- Resultado: **202/202 testes aprovados · 31 classes · 0 falhas · 0 erros · 0 ignorados** (`audit/micro-sprint-2.2.6/gradle-test.log`).
- Verificação byte a byte dos artefatos copiados: `31` XMLs em `test-results/` (`0` divergências) e `45` arquivos em `html-report/` (`0` divergências).

| Classe de Teste | Testes | Falhas | Erros | Ignorados | Tempo (s) |
|---|---:|---:|---:|---:|---:|
| `com.example.ContentDistributionSprint2Test` | 8 | 0 | 0 | 0 | 16.842 |
| `com.example.ContinuousMatchSprint21Test` | 8 | 0 | 0 | 0 | 2.049 |
| `com.example.EnterpriseContentGeneratorTest` | 4 | 0 | 0 | 0 | 0.148 |
| `com.example.ExampleRobolectricTest` | 3 | 0 | 0 | 0 | 1.579 |
| `com.example.ExampleUnitTest` | 1 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperienceComposerTest` | 2 | 0 | 0 | 0 | 0.008 |
| `com.example.ExperienceCoreTest` | 4 | 0 | 0 | 0 | 0.006 |
| `com.example.ExperienceCurveTest` | 1 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperienceDNATest` | 2 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperiencePlanTest` | 1 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperiencePlayerTest` | 1 | 0 | 0 | 0 | 0.003 |
| `com.example.GameIdentityNavigationSprint22Test` | 8 | 0 | 0 | 0 | 0.609 |
| `com.example.GameIdentityNavigationUiSprint22Test` | 3 | 0 | 0 | 0 | 3.471 |
| `com.example.GameModalityAndLobbyComprehensiveTest` | 13 | 0 | 0 | 0 | 1.449 |
| `com.example.GreetingScreenshotTest` | 1 | 0 | 0 | 0 | 6.720 |
| `com.example.IntentEngineTest` | 3 | 0 | 0 | 0 | 0.002 |
| `com.example.MatchConfigContractSprint223Test` | 11 | 0 | 0 | 0 | 0.498 |
| `com.example.MatchConfigEnginesUiSprint223Test` | 13 | 0 | 0 | 0 | 3.195 |
| `com.example.MatchPersistenceContractSprint225Test` | 11 | 0 | 0 | 0 | 0.469 |
| `com.example.MatchPersistenceHardeningSprint225R1Test` | 13 | 0 | 0 | 0 | 0.665 |
| `com.example.MatchPersistenceIdempotencySprint226Test` | 10 | 0 | 0 | 0 | 0.361 |
| `com.example.MatchResumeEnginesUiSprint225Test` | 6 | 0 | 0 | 0 | 1.373 |
| `com.example.MatchStatsEnginesUiSprint224Test` | 9 | 0 | 0 | 0 | 1.983 |
| `com.example.MatchStatsSummarySprint224Test` | 11 | 0 | 0 | 0 | 0.085 |
| `com.example.MomentEngineTest` | 6 | 0 | 0 | 0 | 0.002 |
| `com.example.PipelineSelectionAuditTest` | 1 | 0 | 0 | 0 | 12.286 |
| `com.example.ProductionHardeningSprint1Test` | 35 | 0 | 0 | 0 | 2.945 |
| `com.example.RecommendationEngineTest` | 2 | 0 | 0 | 0 | 0.005 |
| `com.example.SessionConstitutionTest` | 6 | 0 | 0 | 0 | 0.006 |
| `com.example.TransitionEngineTest` | 2 | 0 | 0 | 0 | 0.001 |
| `com.example.WebGuestServerAndQrTest` | 3 | 0 | 0 | 0 | 0.263 |
| **TOTAL** | **202** | **0** | **0** | **0** | — |

---

## 6. Riscos Residuais Conhecidos

1. **Janela residual do Room sob schema congelado:** Sem tabela/coluna de `eventId` no SQLite (schema v5 congelado), um crash exatamente entre o `COMMIT` do Room e o `commit()` de `CONFIRMED` no Ledger mantém o efeito Room em `INDETERMINATE` sem replay cego (sem duplicação, mas sem promoção automática para `CONFIRMED`). Endereçado pela proposta Room v6 na Seção 4.
2. **Janela limitada do histórico persistido de `eventId` de XP (`MAX_STORED_XP_EVENTS = 500`):** `PlayerProfileStorage` mantém os 500 `eventId` de XP mais recentes para evitar crescimento ilimitado de `SharedPreferences`. Eventos muito antigos fora dessa janela não têm prova no destino caso o Ledger também seja descartado simultaneamente (cenário impraticável dentro da vida útil de partidas recentes, mas documentado por transparência).
3. **Ruído pré-existente de ambiente Robolectric:** Mensagens em `stderr` de `AudioTrack.play()` em testes UI Robolectric e `AWT-EventQueue-0` do plugin KSP em modo headless são ruídos conhecidos da toolchain e não afetam execução em dispositivos Android nem resultados dos testes (`0` falhas).
