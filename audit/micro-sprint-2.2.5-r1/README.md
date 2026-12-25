# Auditoria — Micro-Sprint 2.2.5-R1

**Objetivo:** Correção exclusiva dos dois bloqueios técnicos identificados na auditoria independente do Micro-Sprint 2.2.5 (commit `ac80c97`), acrescida do isolamento do arquivo de saída de `PipelineSelectionAuditTest.kt`.

> **Declaração expressa de governança:** Este diretório reúne evidências objetivas de compilação, testes e integridade geradas no ambiente de implementação. **O Micro-Sprint 2.2.5-R1 ainda depende de auditoria independente para homologação formal.** Nenhuma etapa de Micro-Sprint 2.2.6 foi iniciada.

---

## 1. Diagnóstico e Causa Raiz dos Bloqueios Corrigidos

### Bloqueio A — Encerramento recuperável não transacional
- **Causa raiz anterior:** `SessionPersistence.beginRecoverableClosure()` alterava `session.lifecycleState = CLOSING` em memória antes de confirmar `commitDurable()`, continuava gravando o ledger mesmo quando `commitDurable()` retornava `false` e retornava um `TerminalClosureRecord` sem indicar falha. `completeRecoverableClosure()` removia `KEY_ACTIVE_MATCH_JSON` mesmo sem validar registro terminal existente/compatível. `MainActivity.finishCurrentMatch()` assumia sucesso incondicional e descartava a sessão ativa.
- **Correção aplicada:**
  - Introduzida sealed class `ClosurePersistenceResult` (`Persisted(record)` / `Failed(reason, throwable)`).
  - `serializeActiveGameSession` aceita `lifecycleStateOverride` para serializar `CLOSING` no payload sem mutar `session.lifecycleState` em memória antes do commit durável.
  - `beginRecoverableClosure()` só altera `session.lifecycleState`, `lastPersistedSequence` e o ledger após `commitDurable(editor)` retornar `true`; em falha ou exceção registra `PersistenceFailureLog` e retorna `ClosurePersistenceResult.Failed`, mantendo a sessão `ACTIVE` intacta e retomável.
  - `completeRecoverableClosure(context, matchId, expectedClosureId)` valida rigorosamente existência do registro terminal, igualdade de `matchId` e validade/igualdade de `closureId` **antes** de tocar em `KEY_ACTIVE_MATCH_JSON`. Em ausência, divergência ou falha de commit, preserva `KEY_ACTIVE_MATCH_JSON` e retorna `Failed`.
  - `MainActivity.finishCurrentMatch()` e `onCreate()` tratam explicitamente `ClosurePersistenceResult`, só limpando `SessionConstitution.activeSession` e navegando para `"SUMMARY"` após confirmação durável das etapas.

### Bloqueio B — Confirmação prematura no Ledger (Room e XP global)
- **Causa raiz anterior:** `RelationshipViewModel.recordCardPlayed()` e `advanceGameProgress()` lançavam coroutines fire-and-forget em `viewModelScope.launch`, fazendo o Ledger marcar `CONFIRMED` antes da conclusão real da gravação no Room. `PlayerProfileStorage.saveStatistics()` usava `SharedPreferences.Editor.apply()` assíncrono sem retorno booleano, fazendo `PlayerProfileManager.addXp()` mutar estado e o Ledger confirmar sem confirmação durável em disco.
- **Correção aplicada:**
  - `PlayerProfileStorage`: adicionado `saveStatisticsDurable(stats): Boolean` na interface `IPlayerProfileStorage` com contrato **fail-safe** (`fun saveStatisticsDurable(stats: PlayerStatistics): Boolean = false`, sem jamais delegar ao `saveStatistics()`/`apply()` legado nem retornar `true` sem persistência durável) e implementado em `PlayerProfileStorage` usando `Editor.commit()` (com hook interno `commitExecutorHook` para injeção determinística de falha em testes), preservando `saveStatistics` legado.
  - `PlayerProfileManager`: adicionado `addXpDurable(amount, context): Boolean` sincronizado, atualizando `_statistics` somente após `saveStatisticsDurable` retornar `true`, preservando `addXp` legado (e adicionado `internal fun setStorageForTesting(...)` exclusivo para validação contratual de implementações alternativas de `IPlayerProfileStorage`).
  - `RelationshipViewModel`: adicionados `recordCardPlayedConfirmed(...)`, `advanceGameProgressConfirmed(...)` (executando o `suspend` real de `RelationshipRepository` em `Dispatchers.IO` e emitindo `onResult(true/false)` somente após conclusão/exceção, sem alterar `RelationshipRepository` ou schema Room) e `addXpDurable(amount): Boolean`.
  - `SessionPersistence`: adicionados `executeIdempotentXpEffectDurable`, `executeIdempotentXpEffectDurableAsync`, `executeIdempotentRoomHistoryEffectAsync` e `executeIdempotentGameProgressEffectAsync`. O Ledger grava `DISPATCHED_UNCONFIRMED` antes do disparo e só promove para `CONFIRMED` mediante confirmação real do destino (`true`), marcando `INDETERMINATE` em falha/exceção/interrupção sem replay cego.
  - `MainActivity`, `MechanicsEngine`, `NeverHaveIEverEngine` e `DesireAuctionEngine`: fluxos ativos conectados às APIs confirmáveis/duráveis, preservando assinaturas padrão compatíveis com testes existentes.

### Correção colateral — `PipelineSelectionAuditTest.kt`
- **Causa raiz anterior:** O teste sobrescrevia `app/PIPELINE_SELECTION_AUDIT_FINAL.md` na árvore versionada durante `./gradlew :app:testDebugUnitTest`.
- **Correção aplicada:** Saída redirecionada exclusivamente para `build/reports/pipeline_selection_audit_final.md` (criando diretórios pai), sem alterar lógica/asserções e sem tocar em `app/PIPELINE_SELECTION_AUDIT_FINAL.md` (SHA-256 verificado antes e depois: `ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6`).

---

## 2. Comandos Executados

```bash
./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun --console=plain 2>&1 | tee audit/micro-sprint-2.2.5-r1/gradle-compile.log
./gradlew :app:testDebugUnitTest --rerun --console=plain 2>&1 | tee audit/micro-sprint-2.2.5-r1/gradle-test.log
```

*(Na execução acima, `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin` e `:app:assembleDebug` executaram recompilação integral com `--rerun`, sem resultado `UP-TO-DATE`.)*

---

## 3. Arquivos Adicionados, Modificados e Removidos

- **Produção modificados (8 arquivos dentro dos 10 módulos autorizados; 0 fora do escopo):**
  1. `app/src/main/java/com/example/domain/profile/PlayerProfileStorage.kt`
  2. `app/src/main/java/com/example/domain/profile/PlayerProfileManager.kt`
  3. `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt`
  4. `app/src/main/java/com/example/domain/SessionPersistence.kt`
  5. `app/src/main/java/com/example/MainActivity.kt`
  6. `app/src/main/java/com/example/ui/screens/MechanicsEngine.kt`
  7. `app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt`
  8. `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt`
- **Testes adicionados (1 arquivo):**
  1. `app/src/test/java/com/example/MatchPersistenceHardeningSprint225R1Test.kt` (13 testes cobrindo Grupos A, B, C e D, incluindo teste contratual de implementação não durável de `IPlayerProfileStorage`)
- **Testes modificados (2 arquivos):**
  1. `app/src/test/java/com/example/MatchPersistenceContractSprint225Test.kt` (adaptação do Teste #7 ao retorno `ClosurePersistenceResult.Persisted`)
  2. `app/src/test/java/com/example/PipelineSelectionAuditTest.kt` (redirecionamento de saída para `build/reports/pipeline_selection_audit_final.md`)
- **Arquivos removidos:** 0.
- **Intocáveis preservados:** `RelationshipRepository.kt`, schema/migrations Room, `app/PIPELINE_SELECTION_AUDIT_FINAL.md`, Billing, 2.2.6, catálogo editorial e identidade visual.

---

## 4. Resultados da Suíte de Testes (30 classes · 192/192 aprovados)

| Classe de Teste | Testes | Aprovados | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|---:|
| `com.example.ContentDistributionSprint2Test` | 8 | 8 | 0 | 0 | 0 |
| `com.example.ContinuousMatchSprint21Test` | 8 | 8 | 0 | 0 | 0 |
| `com.example.EnterpriseContentGeneratorTest` | 4 | 4 | 0 | 0 | 0 |
| `com.example.ExampleRobolectricTest` | 3 | 3 | 0 | 0 | 0 |
| `com.example.ExampleUnitTest` | 1 | 1 | 0 | 0 | 0 |
| `com.example.ExperienceComposerTest` | 2 | 2 | 0 | 0 | 0 |
| `com.example.ExperienceCoreTest` | 4 | 4 | 0 | 0 | 0 |
| `com.example.ExperienceCurveTest` | 1 | 1 | 0 | 0 | 0 |
| `com.example.ExperienceDNATest` | 2 | 2 | 0 | 0 | 0 |
| `com.example.ExperiencePlanTest` | 1 | 1 | 0 | 0 | 0 |
| `com.example.ExperiencePlayerTest` | 1 | 1 | 0 | 0 | 0 |
| `com.example.GameIdentityNavigationSprint22Test` | 8 | 8 | 0 | 0 | 0 |
| `com.example.GameIdentityNavigationUiSprint22Test` | 3 | 3 | 0 | 0 | 0 |
| `com.example.GameModalityAndLobbyComprehensiveTest` | 13 | 13 | 0 | 0 | 0 |
| `com.example.GreetingScreenshotTest` | 1 | 1 | 0 | 0 | 0 |
| `com.example.IntentEngineTest` | 3 | 3 | 0 | 0 | 0 |
| `com.example.MatchConfigContractSprint223Test` | 11 | 11 | 0 | 0 | 0 |
| `com.example.MatchConfigEnginesUiSprint223Test` | 13 | 13 | 0 | 0 | 0 |
| `com.example.MatchPersistenceContractSprint225Test` | 11 | 11 | 0 | 0 | 0 |
| `com.example.MatchPersistenceHardeningSprint225R1Test` | 13 | 13 | 0 | 0 | 0 |
| `com.example.MatchResumeEnginesUiSprint225Test` | 6 | 6 | 0 | 0 | 0 |
| `com.example.MatchStatsEnginesUiSprint224Test` | 9 | 9 | 0 | 0 | 0 |
| `com.example.MatchStatsSummarySprint224Test` | 11 | 11 | 0 | 0 | 0 |
| `com.example.MomentEngineTest` | 6 | 6 | 0 | 0 | 0 |
| `com.example.PipelineSelectionAuditTest` | 1 | 1 | 0 | 0 | 0 |
| `com.example.ProductionHardeningSprint1Test` | 35 | 35 | 0 | 0 | 0 |
| `com.example.RecommendationEngineTest` | 2 | 2 | 0 | 0 | 0 |
| `com.example.SessionConstitutionTest` | 6 | 6 | 0 | 0 | 0 |
| `com.example.TransitionEngineTest` | 2 | 2 | 0 | 0 | 0 |
| `com.example.WebGuestServerAndQrTest` | 3 | 3 | 0 | 0 | 0 |
| **TOTAL** | **192** | **192** | **0** | **0** | **0** |

---

## 5. Registro de Testes com Falha Injetada (`MatchPersistenceHardeningSprint225R1Test` — 13/13)

- **Grupo A (Encerramento Transacional):**
  - `groupA_beginRecoverableClosureCommitFailure_keepsSessionActiveAndResumable` — injeta `SessionPersistence.commitExecutorHook = { false }`; comprova `Failed`, `session.lifecycleState == ACTIVE`, registro de falha em `PersistenceFailureLog`, ausência de `TerminalClosureRecord` e retomada íntegra da partida.
  - `groupA_completeRecoverableClosure_afterFailedBegin_preservesActiveSession` — comprova que `completeRecoverableClosure` falha e preserva `KEY_ACTIVE_MATCH_JSON` após `beginRecoverableClosure` falho.
  - `groupA_completeRecoverableClosure_rejectsMissingRecordMismatchedMatchIdAndMismatchedClosureId` — comprova preservação de `KEY_ACTIVE_MATCH_JSON` sem registro, com `matchId` divergente e com `closureId` divergente.
  - `groupA_transientFailureThenRetry_completesClosureAndRemovesActiveSession` — injeta falha transitória em `begin` e `complete` seguida de retry bem-sucedido, removendo `KEY_ACTIVE_MATCH_JSON` somente após confirmação.
- **Grupo B (Confirmação Real Room):**
  - `groupB_roomHistoryAsync_staysDispatchedUnconfirmedUntilCallbackAndPromotesOnlyOnSuccess` — comprova manutenção de `DISPATCHED_UNCONFIRMED` em voo e promoção para `CONFIRMED` somente após callback `true`.
  - `groupB_roomHistoryAndProgressAsync_callbackFailureMarksIndeterminateWithoutConfirming` — comprova `INDETERMINATE` e ausência de replay cego quando destino falha (`false`).
  - `groupB_roomAsync_processInterruptionBeforeCallback_reconcilesToIndeterminateNoBlindReplay` — simula morte do processo antes do callback e comprova reconciliação para `INDETERMINATE` sem duplicação.
  - `groupB_realRoomViewModelConfirmedApis_writeRealRowsBeforeConfirmingLedger` — valida gravação real em SQLite via `RelationshipViewModel.recordCardPlayedConfirmed` e `advanceGameProgressConfirmed` antes da confirmação no Ledger.
- **Grupo C (XP Global Durável e Contrato de `IPlayerProfileStorage`):**
  - `groupC_durableXpSuccess_runsOffMainThreadPersistsAndConfirmsLedger` — comprova execução fora da Main Thread (`Looper.getMainLooper().thread !== Thread.currentThread()`), persistência real em `player_profile_prefs`, `CONFIRMED` no Ledger e idempotência.
  - `groupC_durableXpInjectedCommitFailure_doesNotConfirmDoesNotMutateMemoryAndLogsFailure` — injeta `PlayerProfileStorage.commitExecutorHook = { false }`; comprova `INDETERMINATE` (nunca `CONFIRMED`), preservação do XP em memória/disco, log de falha e não duplicação na recuperação.
  - `groupC_noXpInferenceFromScoresCoinsOrConfessions` — confirma preservação da regra homologada no 2.2.4 (sem inferir XP de scores, moedas ou confissões).
  - `groupC_nonDurableStorageImplementation_cannotReturnSuccessOrConfirmLedger` — instancia implementação alternativa de `IPlayerProfileStorage` sem override durável; comprova retorno `false`, `0` chamadas ao `saveStatistics()` legado, preservação do XP em memória e estado `INDETERMINATE` (nunca `CONFIRMED`) no Ledger.
- **Grupo D (Compatibilidade e Isolamento de Relatório):**
  - `groupD_legacyApisRemainCompatibleWhileDurableApisWorkSideBySide` — confirma coexistência limpa das APIs legadas e duráveis.
  - Evidência externa verificada: `app/PIPELINE_SELECTION_AUDIT_FINAL.md` manteve exatamente o mesmo SHA-256 (`ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6`) antes e depois da suíte completa, enquanto `app/build/reports/pipeline_selection_audit_final.md` (3.702 bytes) foi gerado corretamente em `build/reports/`.

---

## 6. Riscos Residuais Honestos (Limitações Cross-Store e Ambiente de Teste)

1. **Janela residual entre destino externo e confirmação no Ledger (cross-store):** Como `Room` (SQLite), `player_profile_prefs` (`SharedPreferences`) e `vd_active_match_persistence_v1` (`SharedPreferences` do Ledger) são armazenamentos distintos sem transação distribuída (2PC), se o processo morrer no exato intervalo após o commit no destino (Room ou XP global) e antes do commit de `CONFIRMED` no Ledger, o evento permanecerá em `DISPATCHED_UNCONFIRMED` e será reconciliado na reabertura para `INDETERMINATE` (recusando replay cego para priorizar a não duplicação).
2. **UI de erro em falha de encerramento:** Quando `beginRecoverableClosure` ou `completeRecoverableClosure` falha em `MainActivity.finishCurrentMatch()`, a sessão ativa é preservada intacta para nova tentativa (sem perda de dados nem limpeza indevida), porém a exibição de um feedback visual dedicado (banner/toast específico de retry) pode ser refinada em etapa futura de UX.
3. **Semântica de Room sem alteração de schema:** `RelationshipRepository.recordGameHistory()` internamente também chama `advanceGameLevelProgress(gameTitle, 20)`. Como o schema Room e `RelationshipRepository.kt` permaneceram intocados por escopo, deduplicação forte no nível de tabela SQLite (ex.: constraint UNIQUE por `eventId`) permanece fora do escopo deste micro-sprint.
4. **Logs `AudioTrack.play() called on uninitialized AudioTrack` em `system-err` (pré-existente em Robolectric):** Os XMLs das suítes de UI `MatchResumeEnginesUiSprint225Test` e `MatchStatsEnginesUiSprint224Test` registram exceções capturadas em `system-err` vindas de `AudioTrack.play()` durante a execução em ambiente Robolectric (sem hardware de áudio real). Os testes permanecem aprovados e o comportamento é pré-existente ao R1 (fora do escopo de áudio deste corretivo), ficando registrado como risco técnico residual para higienização futura do subsistema de áudio em testes JVM.

---

## 7. Artefatos Publicáveis neste Diretório

- `README.md` — este relatório técnico de auditoria.
- `MANIFEST.sha256` — manifesto de integridade (tamanho em bytes e SHA-256) de todos os arquivos do sprint e artefatos de auditoria.
- `gradle-compile.log` — saída bruta real da compilação Gradle (`:app:assembleDebug :app:compileDebugUnitTestKotlin`).
- `gradle-test.log` — saída bruta real da suíte completa (`:app:testDebugUnitTest --rerun`).
- `test-results/` — 30 arquivos XML JUnit copiados byte-a-byte (`0` divergências).
- `html-report/` — relatório HTML completo do Gradle (42 arquivos copiados byte-a-byte, `0` divergências).
