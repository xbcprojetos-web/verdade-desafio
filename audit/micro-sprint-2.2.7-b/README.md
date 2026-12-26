# Auditoria Técnica — Micro-Sprint 2.2.7-B (Integridade dos Motores e Leilão de Desejos)

**Projeto:** Verdade ou Desafio  
**Ciclo:** Micro-Sprint 2.2.7-B  
**Base formalmente homologada:** Micro-Sprint 2.2.7-A / R1 / R2 (`47b64ff6bc5de71fb3a18fb69d5ebefdd9841026`)  
**Situação de governança:** Concluído no IAStudio — **AGUARDANDO AUDITORIA INDEPENDENTE** (sem auto-homologação; Micro-Sprint 2.2.7-C não iniciado).

---

## 1. Diagnóstico Comprovado da Causa Raiz (Auditoria de Callsites)

Antes de qualquer alteração de código, todos os callsites de `recordGameHistory`, `recordCardPlayed`, `recordCardPlayedConfirmed`, `advanceGameProgress`, `advanceGameLevelProgress`, `GameHistory`, `GameLevelProgress` e `CanonicalGameId` em `app/src/main/` e `app/src/test/` foram auditados:

1. **Efeito colateral implícito de `+20 XP`:** `RelationshipRepository.recordGameHistory(...)` chamava internamente `advanceGameLevelProgress(gameTitle, 20)`. Em produção, `DesireAuctionEngine.kt` era a única tela que invocava `recordCardPlayedConfirmed` / `recordCardPlayed`; `NeverHaveIEverEngine.kt`, `MechanicsEngine.kt` e `FantasyPowerEngine.kt` não chamavam `recordGameHistory`.
2. **Duplicidade e fragmentação na liquidação do Leilão (`onPayAndExecute`):**
   - O histórico era gravado com o título literal `"Leilão do Amor"`, disparando `+20 XP` implícitos na chave fragmentada `"Leilão do Amor"` em `game_level_progress`.
   - Em seguida, o mesmo lote creditava o XP da regra (`rarity.baseValuePoints * 2`) sob `game.title` (`"Leilão de Desejos"`).
   - Nenhuma das duas gravações Room utilizava a infraestrutura idempotente Room v6 (`recordCardPlayedIdempotentConfirmed` / `advanceGameProgressIdempotentConfirmed` com `applied_room_events`).
3. **Lacuna de identidade canônica:** `GameIdentityContract.normalizeGameId(...)` não reconhecia os aliases legados `"Leilão do Amor"`, `"Leilão do Desejo"` e `"leilao_desejo"`, fazendo fallback indevido para `truth_or_dare`.

---

## 2. Arquivos Modificados e Criados no Escopo Autorizado

### Código de Produção (4 arquivos)
1. `app/src/main/java/com/example/domain/GameIdentityContract.kt`
   - Adicionados `LEGACY_DESIRE_AUCTION_STORAGE_TITLES`, `isDesireAuctionIdentity(rawTitleOrId)` e `canonicalPersistenceGameTitle(rawTitleOrId)`.
   - `normalizeGameId` passou a reconhecer todos os aliases legados do Leilão (`"Leilão de Desejos"`, `"Leilão do Amor"`, `"Leilão do Desejo"`, `"Leilão"`, `"leilao_desejo"`) sob `CanonicalGameId.DESIRE_AUCTION` (`"desire_auction"`).
   - Títulos dos demais jogos (`"Verdade ou Desafio"`, `"Eu Nunca"`, modos etc.) permanecem inalterados em `canonicalPersistenceGameTitle`.
2. `app/src/main/java/com/example/data/repository/RelationshipRepository.kt`
   - Removido o efeito colateral implícito `advanceGameLevelProgress(gameTitle, 20)` de `recordGameHistory(...)`, separando estritamente registro de histórico de crédito de progresso.
   - Consolidação para `CanonicalGameId.DESIRE_AUCTION` (`"desire_auction"`) nas gravações do Leilão (`recordGameHistory`, `getOrCreateGameProgress`, `advanceGameLevelProgress`, `recordGameHistoryIdempotent`, `advanceGameLevelProgressIdempotent`), preservando intactas as chaves dos demais jogos.
   - Adicionada compatibilidade não destrutiva com registros legados: `findPrimaryLegacyDesireAuctionProgress()` (priorizando `"Leilão de Desejos"` sobre a linha legada do bug `"Leilão do Amor"` na primeira promoção para `"desire_auction"` sem apagar linhas legadas), além de `getDesireAuctionProgressDirect()` e `getDesireAuctionHistoryDirect()`.
   - Infraestrutura 2.2.7-A/R1/R2 (`executeIdempotentRoomEvent`, propagação explícita de `CancellationException`, gancho transacional de teste) integralmente preservada.
3. `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt`
   - Extraído `internal fun dispatchDesireAuctionSettlementRoomEffects(...)` integrando o histórico do Leilão exclusivamente a `recordCardPlayedIdempotentConfirmed()` e o progresso previsto pela regra (`rarity.baseValuePoints * 2`) a `advanceGameProgressIdempotentConfirmed()`, sob chave canônica `CanonicalGameId.DESIRE_AUCTION` (`"desire_auction"`) e identidade de evento estável (`SessionPersistence.auctionSettleEventId(matchId, round, lotSeq)`).
   - Eliminadas referências a `"Leilão do Amor"` e chamadas legadas `recordCardPlayedConfirmed` / `recordCardPlayed` na liquidação.
   - Adicionados parâmetros opcionais retrocompatíveis `onRecordHistoryIdempotentConfirmed` e `onAdvanceGameProgressIdempotentConfirmed` em `DesireAuctionGameScreen`.
   - `syncAndCheckpointAuction(durable: Boolean)` passou a retornar `Boolean` real (`saveActiveGameSessionDurable(...) !is PersistenceWriteResult.Failure`) para só marcar `snapshotState = CONFIRMED` quando o checkpoint durável efetivamente concluir.
4. `app/src/main/java/com/example/MainActivity.kt`
   - Conectados `onRecordHistoryIdempotentConfirmed` e `onAdvanceGameProgressIdempotentConfirmed` de `DesireAuctionGameScreen` diretamente a `vm.recordCardPlayedIdempotentConfirmed` e `vm.advanceGameProgressIdempotentConfirmed`.
   - Demais motores (`NeverHaveIEverGameScreen`, `MechanicsEngine`, `FantasyPowerEngine`) preservados sem alterações.

### Testes SQLite Reais (1 arquivo novo)
5. `app/src/test/java/com/example/DesireAuctionIntegritySprint227BTest.kt`
   - 7 testes em SQLite real (Room v6) cobrindo:
     - `test01`: desacoplamento `recordGameHistory` / `recordCardPlayedConfirmed` (zero `+20 XP` implícito).
     - `test02`: liquidação completa na UI (`DesireAuctionGameScreen` + `RelationshipViewModel` + Room v6) concedendo exatamente o XP da regra (`Incomum = 50 XP`) uma única vez sob `desire_auction`.
     - `test03`: replay com Ledger intacto e replay após perda/reset total do Ledger (`RoomEventApplyResult.AlreadyApplied` impede duplicidade em `game_history` e `game_level_progress`).
     - `test04`: falhas intermediárias reais via SQLite `TRIGGER` (`ABORT`) em `game_history` e `game_level_progress`, comprovando rollback atômico de `applied_room_events`, não confirmação no Ledger e recuperação limpa no retry.
     - `test05`: preservação e leitura consolidada de registros legados (`"Leilão de Desejos"`, `"Leilão do Amor"`, `"Leilão do Desejo"`, `"leilao_desejo"`) com promoção não destrutiva para `desire_auction`.
     - `test06`: regressão dos demais motores (`Verdade ou Desafio`, `Eu Nunca`) preservando chaves e regras originais.
     - `test07`: reconciliação determinística via Room v6 após interrupção entre commit SQLite e confirmação no Ledger.

---

## 3. Arquivos Críticos Preservados Sem Modificação (SHA-256)

| Arquivo | SHA-256 |
| --- | --- |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | `a1fec64b2dcaae0b2b1fb3348f5f8948acba8c9cccf738b0ef9d02de43fca489` |
| `app/src/main/java/com/example/data/model/Entities.kt` | `a4c22f065ee3c07f60debebe3f5acd5efc5a7c3061b6a223f301f44183e83345` |
| `app/src/main/java/com/example/domain/SessionPersistence.kt` | `15144943fb6ff227ab28fa8f4337493d73abdc84d10a24ce4d0871d0d3c4d4a0` |
| `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt` | `e56fa7a6c0a0b053700c31c3f62771e17cbc4772e352773061f2131375886a8d` |
| `app/build.gradle.kts` | `130ec65119a77aebe15fa07330d8687b04b1a9d2aab5a80994e294f04242316d` |
| `app/PIPELINE_SELECTION_AUDIT_FINAL.md` | `ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6` |

---

## 4. Evidências de Compilação e Execução de Testes

1. **Execução isolada `DesireAuctionIntegritySprint227BTest`:**
   - Comando: `./gradlew :app:testDebugUnitTest --tests "com.example.DesireAuctionIntegritySprint227BTest" --rerun --console=plain`
   - Resultado: **7/7 aprovados** (`failures=0`, `errors=0`, `skipped=0`), `<system-err><![CDATA[]]></system-err>` vazio (**0 avisos `CloseGuard`**).
   - Evidências: `gradle-test-desire-auction-isolated.log` e `TEST-com.example.DesireAuctionIntegritySprint227BTest.isolated.xml`.

2. **Execução isolada `RoomV6MigrationAndIdempotencySprint227ATest` (regressão 2.2.7-A/R1/R2):**
   - Comando: `./gradlew :app:testDebugUnitTest --tests "com.example.RoomV6MigrationAndIdempotencySprint227ATest" --rerun --console=plain`
   - Resultado: **10/10 aprovados** (`failures=0`, `errors=0`, `skipped=0`), `<system-err><![CDATA[]]></system-err>` vazio (**0 avisos `CloseGuard`**).
   - Evidências: `gradle-test-roomv6-isolated.log` e `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.isolated.xml`.

3. **Compilação forçada integral:**
   - Comando: `./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun --console=plain`
   - Resultado: `BUILD SUCCESSFUL` (`EXIT=0`).
   - Evidência: `gradle-compile.log`.

4. **Suíte completa de testes unitários e regressões (`--rerun`):**
   - Comando: `./gradlew :app:testDebugUnitTest --rerun --console=plain`
   - Resultado: **219/219 testes aprovados** em **33 classes de teste** (`failures=0`, `errors=0`, `skipped=0`).
   - Paridade `diff -rq` confirmada entre `app/build/test-results/testDebugUnitTest/` e `audit/micro-sprint-2.2.7-b/test-results/`, e entre `app/build/reports/tests/testDebugUnitTest/` e `audit/micro-sprint-2.2.7-b/html-report/`.
   - Observação factual sobre `CloseGuard` na execução conjunta da suíte completa (JVM compartilhada):
     - `DesireAuctionIntegritySprint227BTest` e `RoomV6MigrationAndIdempotencySprint227ATest` registraram **0 avisos `CloseGuard`** tanto nas execuções isoladas quanto na execução conjunta.
     - Na execução conjunta, ocorreram avisos de finalizador `CloseGuard` em XMLs de classes legadas preexistentes (`GameIdentityNavigationUiSprint22Test`, `GreetingScreenshotTest`, `MatchPersistenceIdempotencySprint226Test`, `MatchResumeEnginesUiSprint225Test`, `WebGuestServerAndQrTest`). Por se tratar de coleta assíncrona de finalizadores em JVM compartilhada entre suítes legadas, não se atribui causalidade fechada fora do escopo auditado.

---

## 5. Limitações e Pendências Conhecidas (Fora do Escopo 2.2.7-B)

- Os demais motores (`Verdade ou Desafio`, `Eu Nunca`) permanecem intencionalmente com seus fluxos e chaves originais, conforme restrição do Micro-Sprint 2.2.7-B; eventual unificação de persistência idempotente desses motores pertence a ciclos futuros autorizados.
- Registros legados anteriores em `game_history` e `game_level_progress` (`"Leilão de Desejos"`, `"Leilão do Amor"`, etc.) são preservados de forma não destrutiva; uma limpeza/consolidação retroativa de linhas legadas em banco só seria feita em migração dedicada caso autorizada.
- Componentes externos (Firebase, Billing, autenticação, assinatura de release e Micro-Sprint 2.2.7-C) não foram tocados nem iniciados.
