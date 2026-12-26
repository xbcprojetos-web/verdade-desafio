# Auditoria — Micro-Sprint 2.2.7-A-R1 (Corretivos de Cancelamento e Ciclo de Vida)

**Status de Governança:** Implementação concluída — **homologação pendente de auditoria independente** (snapshot preparado para publicação no GitHub; homologação formal NÃO declarada).

## 1. Escopo Executado

Execução exclusiva dos dois corretivos identificados na auditoria independente do Micro-Sprint 2.2.7-A (commit base `38a65b02450cb6ff3a40380325b1114c66181de9`):

### 1.1 Achado A — Propagação de Cancelamento de Corrotinas
- **`RelationshipRepository.kt` (`executeIdempotentRoomEvent`)**:
  - Captura explícita de `kotlinx.coroutines.CancellationException` antes de `Exception` com relançamento imediato (`throw e`).
  - Preserva integralmente a atomicidade da transação SQLite (`withTransaction`) e seu `ROLLBACK` automático em cancelamento, sem converter cancelamento em `RoomEventApplyResult.Failed`.
- **`RelationshipViewModel.kt` (`recordCardPlayedIdempotentConfirmed` e `advanceGameProgressIdempotentConfirmed`)**:
  - Captura e relançamento imediato de `CancellationException` antes de `Exception` em ambos os wrappers idempotentes.
  - Verificação defensiva de `isCleared` antes de acionar o repositório em `Dispatchers.IO`, lançando `CancellationException` caso o `ViewModel` já tenha sido encerrado.
  - Correção de condição de corrida descoberta durante o teste de cancelamento em voo (`onCleared()` vs `RoomDatabase.internalEndTransaction()`): em `onCleared()`, quando `viewModelScope` possui corrotinas filhas ainda em cancelamento/rollback no `Dispatchers.IO`, o fechamento do banco (`db.close()`) é adiado de forma sincronizada via `scopeJob.invokeOnCompletion { closeDb() }` (com `dbCloseLock` e `dbCloseCompletedLatch`), impedindo que `internalEndTransaction()` reabra o `SQLiteDatabase` após `db.close()`.

### 1.2 Achado B — Ciclo de Vida do ViewModel e Recursos SQLite nos Testes
- **`RoomV6MigrationAndIdempotencySprint227ATest.kt`**:
  - `test08_reconciliationWithRoomV6Proof_andCompatibilityWith226AndViewModel`: `RelationshipViewModel` passou a ser criado e gerenciado via `ViewModelProvider(store, ViewModelProvider.AndroidViewModelFactory.getInstance(app))[RelationshipViewModel::class.java]`, garantindo invocação real de `onCleared()` por `store.clear()`, fechamento comprovado do banco (`assertFalse(vm.isDbOpenForTesting())`) e remoção do arquivo `AppDatabase.DATABASE_NAME` no `tearDown()`.
  - `test09_cancellationExceptionInExecuteIdempotentRoomEvent_propagatesAndRollsBackSqliteAtomically`: valida propagação real de `CancellationException` (tanto por cancelamento externo durante suspensão com `awaitCancellation()` quanto por lançamento direto no `effectBlock`) e comprova rollback integral no SQLite real (zero registros em `applied_room_events`, `game_history` e `game_level_progress`).
  - `test10_viewModelIdempotentWrappers_propagateCancellationAndCloseResourcesOnStoreClear`: valida que os dois wrappers idempotentes de `RelationshipViewModel` nunca convertem cancelamento em `RoomEventApplyResult.Failed`, que `store.clear()` encerra `viewModelScope` e fecha o banco SQLite sem reabertura, e que chamadas após `onCleared()` não disparam `Failed` nem reabrem o banco.

## 2. Arquivos Alterados (Exclusivamente os 3 Arquivos Autorizados + Evidências)

| Arquivo | SHA-256 |
|---|---|
| `app/src/main/java/com/example/data/repository/RelationshipRepository.kt` | `816f5b835189768e65b93bcdc8e1a3509bce179dedd8a64cf76ba2a7d74af5c3` |
| `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt` | `73671a06a64d7f8bf3f0903e4a8d3ba64bf8144c008b0b400df087854abe3ef0` |
| `app/src/test/java/com/example/RoomV6MigrationAndIdempotencySprint227ATest.kt` | `3fd432c4ed791a237fc40584296e4cd7656c7289110b1342efb46dce20fdcce0` |

## 3. Preservação Integral do Escopo 2.2.7-A e Proibições Respeitadas

Verificação por SHA-256 confirmando inalteração de todos os arquivos fora de escopo:
- `app/src/main/java/com/example/data/db/AppDatabase.kt`: `a1fec64b2dcaae0b2b1fb3348f5f8948acba8c9cccf738b0ef9d02de43fca489` (inalterado — Room v6, `MIGRATION_5_6`, sem fallback destrutivo).
- `app/src/main/java/com/example/data/model/Entities.kt`: `a4c22f065ee3c07f60debebe3f5acd5efc5a7c3061b6a223f301f44183e83345` (inalterado — `AppliedRoomEvent` preservado).
- `app/src/main/java/com/example/domain/SessionPersistence.kt`: `15144943fb6ff227ab28fa8f4337493d73abdc84d10a24ce4d0871d0d3c4d4a0` (inalterado).
- `app/build.gradle.kts`: `130ec65119a77aebe15fa07330d8687b04b1a9d2aab5a80994e294f04242316d` (inalterado — `signingConfigs`, `release`, `debugConfig` e `debug.keystore` intactos).
- `app/PIPELINE_SELECTION_AUDIT_FINAL.md`: `ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6` (inalterado).
- Nenhuma alteração em motores de jogo, dívida técnica do Leilão, Firebase, Billing, ou início dos Micro-Sprints 2.2.7-B ou 2.2.7-C.

## 4. Comandos Executados e Resultados

1. **Compilação forçada limpa (`gradle-compile.log`):**
   ```bash
   ./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun --console=plain
   ```
   - Resultado: `BUILD SUCCESSFUL` (`exit code 0`).

2. **Suíte completa de testes unitários (`gradle-test.log`, `test-results/`, `html-report/`):**
   ```bash
   ./gradlew :app:testDebugUnitTest --rerun --console=plain
   ```
   - Resultado: `BUILD SUCCESSFUL` (`exit code 0`).
   - Totais consolidados dos 32 XMLs JUnit: **212 testes executados, 212 aprovados, 0 falhas, 0 erros, 0 ignorados** (`32` classes de teste).
   - `RoomV6MigrationAndIdempotencySprint227ATest`: **10/10 aprovados** (8 originais da 2.2.7-A + `test09` e `test10` da 2.2.7-A-R1).

3. **Validação isolada de `CloseGuard` em `RoomV6MigrationAndIdempotencySprint227ATest` (`gradle-test-room-v6-isolated.log` e `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.isolated.xml`):**
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.RoomV6MigrationAndIdempotencySprint227ATest" --rerun --console=plain
   ```
   - Resultado: **10/10 aprovados, 0 falhas, 0 erros, 0 alertas de `CloseGuard`** (`<system-err><![CDATA[]]></system-err>` vazio).
   - **Nota de transparência da execução na JVM compartilhada (suíte completa de 32 classes):** No arquivo `test-results/TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.xml` gerado durante a execução conjunta das 32 classes no mesmo processo JVM, constam 3 avisos de finalização tardia do GC (`CloseGuard` em `SQLiteConnection`/`SQLiteConnectionPool`) originados de classes de teste pré-existentes executadas anteriormente na mesma JVM (`GameIdentityNavigationSprint22Test`, `GameIdentityNavigationUiSprint22Test`, `MatchPersistenceHardeningSprint225R1Test`, `MatchPersistenceIdempotencySprint226Test` e `MatchResumeEnginesUiSprint225Test`) que instanciam `RelationshipViewModel(app)` diretamente e foram mantidas intocadas por restrição expressa de escopo da Seção 4. Em execução isolada da classe `RoomV6MigrationAndIdempotencySprint227ATest`, a contagem de `CloseGuard` é rigorosamente **0**.

## 5. Artefatos Exportados

- `README.md` — este relatório técnico.
- `gradle-compile.log` — log integral da compilação forçada (`--rerun`).
- `gradle-test.log` — log integral da execução completa da suíte (`212/212`).
- `gradle-test-room-v6-isolated.log` — log integral da execução isolada de `RoomV6MigrationAndIdempotencySprint227ATest` (`10/10`, `0 CloseGuard`).
- `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.isolated.xml` — XML JUnit da execução isolada comprovando `system-err` vazio (`0 CloseGuard`).
- `test-results/` — cópia íntegra dos 32 XMLs JUnit da suíte completa (paridade byte a byte confirmada via `diff -rq`).
- `html-report/` — cópia íntegra do relatório HTML Gradle da suíte completa (paridade byte a byte confirmada via `diff -rq`).
- `MANIFEST.sha256` — manifesto SHA-256 e tamanho em bytes de todos os artefatos deste diretório (exceto o próprio manifesto).
