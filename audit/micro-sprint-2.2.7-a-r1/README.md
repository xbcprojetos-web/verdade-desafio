# Auditoria — Micro-Sprint 2.2.7-A-R1 / R2 (Corretivos de Cancelamento, Ciclo de Vida e Validação Determinística)

**Status de Governança:** Implementação dos corretivos R1 e R2 concluída — **homologação formal NÃO declarada** (snapshot preparado para publicação no GitHub e auditoria independente). Os Micro-Sprints **2.2.7-B** e **2.2.7-C** **não** foram iniciados.

## 1. Escopo Executado

### 1.1 Corretivos do R1 (Preservados)
- **`RelationshipRepository.kt` (`executeIdempotentRoomEvent`)**:
  - Captura explícita de `kotlinx.coroutines.CancellationException` antes de `Exception` com relançamento imediato (`throw e`), preservando integralmente a atomicidade da transação SQLite (`withTransaction`) e seu `ROLLBACK` automático em cancelamento.
- **`RelationshipViewModel.kt` (`recordCardPlayedIdempotentConfirmed`, `advanceGameProgressIdempotentConfirmed` e `onCleared`)**:
  - Captura e relançamento imediato de `CancellationException` antes de `Exception` em ambos os wrappers idempotentes, com guarda defensiva de `isCleared` antes da execução no repositório.
  - Em `onCleared()`, o fechamento do banco SQLite (`db.close()`) é sincronizado com a conclusão do `Job` de `viewModelScope` (`scopeJob.invokeOnCompletion { closeDb() }` com `dbCloseLock` e `dbCloseCompletedLatch`), impedindo que `RoomDatabase.internalEndTransaction()` reabra o banco durante o rollback de corrotinas em cancelamento.
- **`RoomV6MigrationAndIdempotencySprint227ATest.kt` (`test08` e `test09`)**:
  - `test08`: instanciação de `RelationshipViewModel` via `ViewModelProvider(store, ViewModelProvider.AndroidViewModelFactory.getInstance(app))` com comprovação de encerramento em `store.clear()` e limpeza do arquivo `AppDatabase.DATABASE_NAME` no `tearDown()`.
  - `test09`: propagação de `CancellationException` (cancelamento externo durante suspensão com `awaitCancellation()` e lançamento direto no `effectBlock`) com comprovação de rollback integral no SQLite real.

### 1.2 Ajustes do R2 (Validação Determinística e Precisão Documental)
- **Mecanismo mínimo de observação para testes (sem alteração da lógica de produção):**
  - `RelationshipRepository.kt`: propriedade `internal var onBeforeCommitInTransactionForTesting: (suspend (eventId: String, effectType: String) -> Unit)? = null` invocada somente quando não nula após `effectBlock()` dentro de `db.withTransaction` (no-op completo em produção).
  - `RelationshipViewModel.kt`: propriedade `internal var onWrapperCancellationObservedForTesting: ((eventId: String, effectType: String, cause: CancellationException) -> Unit)? = null` invocada somente quando não nula dentro de `catch (e: CancellationException)` imediatamente antes de `throw e` nos dois wrappers (no-op completo em produção).
- **Refatoração determinística de `test10_viewModelIdempotentWrappers_propagateCancellationAndCloseResourcesOnStoreClear`:**
  - Elimina dependência de chamada seguida imediatamente de `store.clear()` e não utiliza `Thread.sleep` como mecanismo principal de sincronização.
  - **Subcenário 10a (`recordCardPlayedIdempotentConfirmed`):** aguarda sinal explícito (`histTransactionStartedLatch.await(5, SECONDS)`) comprovando que a operação realmente entrou na transação SQLite real (após inserção de `AppliedRoomEvent` e `GameHistory`, suspensa em `awaitCancellation()`) com `viewModelScope` ainda ativo **antes** de chamar `store.clear()`. Após `store.clear()` e conclusão sincronizada de `onCleared()`, comprova:
    1. `histCancellationObservedLatch.await(5, SECONDS)` confirmado e causa de `CancellationException` registrada dentro do wrapper (impedindo aprovação vacua por não execução);
    2. `historyResults.isEmpty()` (nenhum `RoomEventApplyResult.Failed` nem confirmação indevida);
    3. `viewModelScope` cancelado e `historyVm.isDbOpenForTesting() == false`;
    4. Rollback integral comprovado em conexão SQLite limpa (`isRoomEventApplied == false` e ausência de `GameHistory` com `cardId == "card_vm_cancel"`).
  - **Subcenário 10b (`advanceGameProgressIdempotentConfirmed`):** aplica o mesmo protocolo determinístico com `progTransactionStartedLatch`, `progCancellationObservedLatch`, verificação de `progressResults.isEmpty()`, `progressVm.isDbOpenForTesting() == false` e comprovação de rollback integral no SQLite real (`isRoomEventApplied == false` e `getGameProgressDirect("JogoCanceladoProgresso") == null`).
  - **Subcenário 10c:** confirma que chamadas após `onCleared()` não emitem callbacks (`Failed` ou sucesso) nem reabrem o banco SQLite.
- **Correção documental de precisão sobre `CloseGuard` (Seção 4 abaixo).**

## 2. Arquivos Alterados (Exclusivamente o Escopo Autorizado)

| Arquivo | SHA-256 |
|---|---|
| `app/src/main/java/com/example/data/repository/RelationshipRepository.kt` | `225249b643392b2d87e6f4e0ad4fa057e41ab1c0036829039540a0bf0c5ad77d` |
| `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt` | `e56fa7a6c0a0b053700c31c3f62771e17cbc4772e352773061f2131375886a8d` |
| `app/src/test/java/com/example/RoomV6MigrationAndIdempotencySprint227ATest.kt` | `314bd3f21d1f933c8bce26ebcb57be1fc16a8b553be4ca94e61be04ee8b16e27` |

## 3. Preservação Integral do Escopo 2.2.7-A e Proibições Respeitadas

Verificação por SHA-256 confirmando inalteração de todos os arquivos fora de escopo:
- `app/src/main/java/com/example/data/db/AppDatabase.kt`: `a1fec64b2dcaae0b2b1fb3348f5f8948acba8c9cccf738b0ef9d02de43fca489` (inalterado — Room v6, `MIGRATION_5_6`, sem fallback destrutivo).
- `app/src/main/java/com/example/data/model/Entities.kt`: `a4c22f065ee3c07f60debebe3f5acd5efc5a7c3061b6a223f301f44183e83345` (inalterado — `AppliedRoomEvent` preservado).
- `app/src/main/java/com/example/domain/SessionPersistence.kt`: `15144943fb6ff227ab28fa8f4337493d73abdc84d10a24ce4d0871d0d3c4d4a0` (inalterado).
- `app/build.gradle.kts`: `130ec65119a77aebe15fa07330d8687b04b1a9d2aab5a80994e294f04242316d` (inalterado — `signingConfigs`, `release`, `debugConfig` e `debug.keystore` intactos).
- `app/PIPELINE_SELECTION_AUDIT_FINAL.md`: `ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6` (inalterado).
- Nenhuma alteração em motores de jogos, dívida do Leilão, Firebase, Billing, multiplayer, infraestrutura ou banco remoto.

## 4. Comandos Executados, Resultados e Análise Fiel de `CloseGuard`

1. **Compilação forçada limpa (`gradle-compile.log`):**
   ```bash
   ./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun --console=plain
   ```
   - Resultado: `BUILD SUCCESSFUL` (`exit code 0`).

2. **Execução isolada de `RoomV6MigrationAndIdempotencySprint227ATest` (`gradle-test-room-v6-isolated.log` e `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.isolated.xml`):**
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.RoomV6MigrationAndIdempotencySprint227ATest" --rerun --console=plain
   ```
   - Resultado comprovado: **10/10 testes aprovados** (`0` falhas, `0` erros, `0` ignorados).
   - `<system-err><![CDATA[]]></system-err>` **completamente vazio** (`0` avisos de `CloseGuard`).

3. **Execução conjunta da suíte completa (`gradle-test.log`, `test-results/` e `html-report/`):**
   ```bash
   ./gradlew :app:testDebugUnitTest --rerun --console=plain
   ```
   - Resultado comprovado: **212/212 testes aprovados** em **32 classes** (`0` falhas, `0` erros, `0` ignorados).
   - **Distinção factual entre execução isolada e execução conjunta quanto a `CloseGuard`:**
     - **Fato observado na execução conjunta do snapshot R1:** o XML `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.xml` exibiu **3 avisos `CloseGuard`** (`SQLiteConnection.close` / `SQLiteConnectionPool.close`) cujos stack traces terminavam no executor de corrotinas do Room (`ThreadPoolExecutor.runWorker`), sem frames de código de teste identificando qual classe específica abriu cada conexão.
     - **Limite de comprovação (hipótese vs. evidência):** como os stack traces emitidos pelo finalizador do GC na JVM compartilhada não contêm frames identificando individualmente a classe de teste originadora, **não se afirma comprovação da autoria exata desses três avisos por classes específicas**; a correlação com finalização tardia de instâncias de `RelationshipViewModel` criadas em outros testes na mesma JVM constitui apenas **hipótese técnica plausível**, não evidência individual conclusiva.
     - **Fato observado na execução conjunta atual (R2):** todos os 32 XMLs foram preservados integralmente sem edição manual. Nessa execução conjunta, `test-results/TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.xml` registrou **0 avisos `CloseGuard`** (`<system-err>` vazio), enquanto outros XMLs da suíte conjunta registraram `24` blocos `System.logW` de `CloseGuard` distribuídos em 6 arquivos de resultado (`GameIdentityNavigationSprint22Test`, `GameIdentityNavigationUiSprint22Test`, `GameModalityAndLobbyComprehensiveTest`, `MatchPersistenceIdempotencySprint226Test`, `MatchResumeEnginesUiSprint225Test` e `WebGuestServerAndQrTest`), confirmando a existência de dívida preexistente de encerramento de recursos na suíte ampliada (fora do escopo autorizado deste micro-sprint) e o caráter não determinístico do momento de disparo do finalizador do GC em JVM compartilhada.

## 5. Artefatos Exportados (Sem Edição Artificial de XMLs)

- `README.md` — este relatório técnico atualizado no R2.
- `gradle-compile.log` — log integral da compilação forçada (`--rerun`).
- `gradle-test.log` — log integral da execução completa da suíte (`212/212`).
- `gradle-test-room-v6-isolated.log` — log integral da execução isolada de `RoomV6MigrationAndIdempotencySprint227ATest` (`10/10`, `0 CloseGuard`).
- `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.isolated.xml` — XML JUnit integral da execução isolada (`<system-err>` vazio).
- `test-results/` — cópia íntegra dos 32 XMLs JUnit da suíte completa (paridade byte a byte confirmada via `diff -rq`).
- `html-report/` — cópia íntegra do relatório HTML Gradle da suíte completa (paridade byte a byte confirmada via `diff -rq`).
- `MANIFEST.sha256` — manifesto SHA-256 e tamanho em bytes de todos os artefatos deste diretório (exceto o próprio manifesto).
