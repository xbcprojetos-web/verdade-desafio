# Auditoria Técnica — Micro-Sprint 2.2.7-B-R1 (Consistência da Liquidação do Leilão)

**Projeto:** Verdade ou Desafio  
**Ciclo:** Micro-Sprint 2.2.7-B-R1  
**Base:** Snapshot Micro-Sprint 2.2.7-B (`2540157e3fc73c54b09fbcfc10cac2fdd478c20e`)  
**Situação de governança:** Concluído no IAStudio — **AGUARDANDO AUDITORIA INDEPENDENTE** *(sem auto-homologação; Micro-Sprint 2.2.7-C não iniciado).*

---

## 1. Objetivo e Solução Arquitetural (Transação Room Conjunta)

Para eliminar a janela de confirmação parcial entre histórico (`game_history`) e progresso (`game_level_progress`) durante a liquidação do Leilão de Desejos, foi implementada atomicidade conjunta real em **uma única transação SQLite (`database.withTransaction`)**, preservando integralmente o schema Room v6 (sem nova migração nem alterações em `AppDatabase.kt` ou `Entities.kt`).

### 1.1 Transação SQLite Conjunta (`RelationshipRepository.recordDesireAuctionSettlementAtomic`)
Dentro de um único bloco `db.withTransaction { ... }`, a operação executa:
1. Inserção idempotente (`OnConflictStrategy.IGNORE`) do marcador `(eventId, ROOM_HISTORY)` em `applied_room_events`.
2. Inserção idempotente (`OnConflictStrategy.IGNORE`) do marcador `(eventId, GAME_PROGRESS)` em `applied_room_events`.
3. Aplicação condicional dos efeitos sob a identidade canônica `CanonicalGameId.DESIRE_AUCTION` (`"desire_auction"`):
   - **Evento novo (`AppliedBoth`):** ambos os marcadores são inseridos e ambos os efeitos (`dao.insertGameHistory` + `advanceGameLevelProgress`) são gravados na mesma transação SQLite.
   - **Evento já concluído (`AlreadyAppliedBoth`):** ambos os marcadores já existiam -> nenhum efeito é reaplicado.
   - **Recuperação de estado parcial preexistente do 2.2.7-B (`RecoveredPartial`):** preserva integralmente o marcador/efeito já registrado anteriormente e aplica somente o efeito ausente + seu marcador na mesma transação.
   - **Falha em qualquer etapa (`Failed`):** qualquer exceção ou `SQLiteAbortException` (triggers em `game_history`, `game_level_progress` ou falha após criação dos marcadores) dispara **ROLLBACK integral** do SQLite — nenhum marcador novo nem efeito novo permanece gravado. Em falha durante recuperação parcial, somente a tentativa do efeito ausente sofre rollback, preservando o efeito preexistente.
   - **Cancelamento (`CancellationException`):** o SQLite executa rollback automático e `CancellationException` é imediatamente relançada sem ser convertida em sucesso ou `Failed`.

### 1.2 ViewModel, Ledger e Fluxo Único da Liquidação
- **`RelationshipViewModel.recordDesireAuctionSettlementAtomicConfirmed(...)`:** wrapper dedicado executando `recordDesireAuctionSettlementAtomic` em `Dispatchers.IO`, respeitando `isCleared`, propagando `CancellationException` (com gancho de observação para teste determinístico) e fechando o SQLite após conclusão/rollback no `onCleared()`.
- **`SessionPersistence.executeIdempotentDesireAuctionRoomSettlementAsync(...)`:** coordena os estados `roomHistoryState` e `gameProgressState` no Ledger em gravações conjuntas:
  - Se ambos já estão `CONFIRMED`, não redispara a transação.
  - Antes do disparo, marca `DISPATCHED_UNCONFIRMED` apenas nos efeitos ainda não confirmados (preservando eventual efeito já `CONFIRMED` em recuperação parcial).
  - Promove ambos para `CONFIRMED` em uma única escrita no Ledger somente após o commit efetivo da transação Room (`AppliedBoth`, `AlreadyAppliedBoth` ou `RecoveredPartial`).
  - Em `Failed` ou exceção, nunca confirma antecipadamente nenhum efeito novo (efeitos não confirmados antes ficam em `INDETERMINATE`; efeito já comprovado anteriormente é preservado).
  - Permite recuperação após perda total do Ledger e retry seguro porque o destino SQLite (`applied_room_events`) impede duplicação.
- **`DesireAuctionEngine.kt` e `MainActivity.kt`:** o caminho normal da liquidação executa exclusivamente o despacho conjunto via `onSettleAuctionRoomAtomicConfirmed` conectado a `vm.recordDesireAuctionSettlementAtomicConfirmed`, eliminando o despacho duplo independente no fluxo normal.

---

## 2. Arquivos Alterados no Escopo do 2.2.7-B-R1

### Código de Produção (5 arquivos)
1. `app/src/main/java/com/example/data/repository/RelationshipRepository.kt` — adicionados `DesireAuctionSettlementRoomResult`, `recordDesireAuctionSettlementAtomic(...)` e gancho interno de teste `onBeforeCommitJointSettlementForTesting`.
2. `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt` — adicionado wrapper `recordDesireAuctionSettlementAtomicConfirmed(...)` com propagação explícita de `CancellationException`.
3. `app/src/main/java/com/example/domain/SessionPersistence.kt` — adicionados rastreador `inFlightDesireAuctionJointRoomEvents` e coordenador conjunto `executeIdempotentDesireAuctionRoomSettlementAsync(...)`, preservando integralmente todos os métodos anteriores (checkpoint durável, XP global idempotente, reconciliação Room v6).
4. `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt` — substituído o caminho normal de dois despachos independentes pelo despacho conjunto `onSettleAuctionRoomAtomicConfirmed` / `executeIdempotentDesireAuctionRoomSettlementAsync`, mantendo preservados `syncAndCheckpointAuction(durable = true)` e `executeIdempotentXpEffectForEventAsync`.
5. `app/src/main/java/com/example/MainActivity.kt` — conectado `onSettleAuctionRoomAtomicConfirmed` de `DesireAuctionGameScreen` a `vm.recordDesireAuctionSettlementAtomicConfirmed(...)`.

### Testes SQLite Reais (1 arquivo)
6. `app/src/test/java/com/example/DesireAuctionIntegritySprint227BTest.kt` — atualizado `test04` para rollback conjunto total, ajustada a documentação de escopo do `test06` e adicionados `test08` a `test12` (12 testes SQLite reais no total).

---

## 3. Arquivos Críticos Preservados Sem Modificação (SHA-256)

| Arquivo | SHA-256 |
| --- | --- |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | `a1fec64b2dcaae0b2b1fb3348f5f8948acba8c9cccf738b0ef9d02de43fca489` |
| `app/src/main/java/com/example/data/model/Entities.kt` | `a4c22f065ee3c07f60debebe3f5acd5efc5a7c3061b6a223f301f44183e83345` |
| `app/src/main/java/com/example/domain/GameIdentityContract.kt` | `1c6cb581648c0cb1f97ad4d997e6e68d21984c07a56daad29832bd705f345494` |
| `app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt` | `4ec94e4fb45accd6409cf80606aa3479657135a457416e0a1c24416d46291b12` |
| `app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` | `bc26262e318fb71a9c53f276b3e3fb7d98210c6ee333d17d942b9acbaeaefb5e` |
| `app/src/main/java/com/example/ui/screens/FantasyPowerEngine.kt` | `15e5c2a9b64ed9ddadf84944aa1aa7f41579a4583819eb21090cfbcf3c32b646` |
| `app/build.gradle.kts` | `130ec65119a77aebe15fa07330d8687b04b1a9d2aab5a80994e294f04242316d` |
| `app/PIPELINE_SELECTION_AUDIT_FINAL.md` | `ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6` |

*(Os arquivos históricos de `audit/micro-sprint-2.2.7-b/`, incluindo XMLs e manifesto SHA-256 anteriores, permaneceram integralmente preservados sem edição.)*

---

## 4. Ajuste Documental Obrigatório — Escopo Real do `test06`

- **`test06` (`test06_otherGamesRegression_truthOrDareAndNeverHaveIEverPreserveOriginalKeysAndBehavior`):** verifica a preservação das identidades canônicas e o comportamento de persistência do `RelationshipRepository` para os títulos `"Verdade ou Desafio"` e `"Eu Nunca"`.
- Ele **NÃO** executa os motores completos, as telas ou seus fluxos reais de gameplay/callbacks, e não representa cobertura end-to-end nem homologação funcional desses motores.

---

## 5. Cobertura Transacional do 2.2.7-B-R1 e Evidências de Testes

### Mapeamento dos 11 cenários obrigatórios (SQLite real + triggers + sincronização determinística)
1. **Liquidação nova (histórico + progresso + 2 marcadores na mesma transação):** `test02` (UI + ViewModel + Room v6) e `test04` (retry pós-rollback).
2. **Falha provocada por SQLite `TRIGGER` em `game_history` -> rollback conjunto:** `test04` (parte 4a).
3. **Falha provocada por SQLite `TRIGGER` em `game_level_progress` -> rollback conjunto:** `test04` (parte 4b).
4. **Falha após criação dos dois marcadores -> nenhum marcador novo permanece:** `test08`.
5. **Replay com Ledger intacto -> nenhum efeito duplicado:** `test03` (parte 3b).
6. **Replay após perda total do Ledger -> Room confirma ambos sem duplicação:** `test03` (parte 3c).
7. **Recuperação de estado parcial preexistente do 2.2.7-B (ambas direções + falha durante recuperação parcial):** `test09`.
8. **Cancelamento durante a transação (Repository + ViewModel) -> rollback SQLite e propagação de `CancellationException`:** `test10`.
9. **XP global idempotente (independente da transação Room, inclusive após replay e perda do Ledger):** `test11`.
10. **Falha no checkpoint durável da sessão -> `snapshotState` nunca confirmado no Ledger:** `test12`.
11. **Regressão da infraestrutura Room v6 do 2.2.7-A/R1/R2:** `RoomV6MigrationAndIdempotencySprint227ATest` (10/10).

### Resultados de Compilação e Execução
- **Compilação forçada (`:app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun`):** `BUILD SUCCESSFUL` (`gradle-compile.log`).
- **Isolado `DesireAuctionIntegritySprint227BTest`:** **12/12 aprovados** (`0` falhas, `0` erros, `0` ignorados, `<system-err>` vazio / **0 avisos `CloseGuard`**). Evidências: `gradle-test-desire-auction-isolated.log` e `TEST-com.example.DesireAuctionIntegritySprint227BTest.isolated.xml`.
- **Isolado `RoomV6MigrationAndIdempotencySprint227ATest`:** **10/10 aprovados** (`0` falhas, `0` erros, `0` ignorados, `<system-err>` vazio / **0 avisos `CloseGuard`**). Evidências: `gradle-test-roomv6-isolated.log` e `TEST-com.example.RoomV6MigrationAndIdempotencySprint227ATest.isolated.xml`.
- **Suíte completa (`:app:testDebugUnitTest --rerun`):** **224/224 testes aprovados** em **33 classes de teste** (`0` falhas, `0` erros, `0` ignorados). Paridade `diff -rq` confirmada entre `app/build/` e `audit/micro-sprint-2.2.7-b-r1/`.
- **Observação factual sobre `CloseGuard` na execução conjunta (JVM compartilhada):**
  - `DesireAuctionIntegritySprint227BTest` e `RoomV6MigrationAndIdempotencySprint227ATest` registraram **0 avisos `CloseGuard`** tanto nas execuções isoladas quanto na execução conjunta.
  - Na execução conjunta, ocorreram avisos assíncronos de finalizador `CloseGuard` em XMLs de classes legadas preexistentes (`GameIdentityNavigationUiSprint22Test`, `MatchPersistenceIdempotencySprint226Test`, `MatchResumeEnginesUiSprint225Test`, `PipelineSelectionAuditTest`, `WebGuestServerAndQrTest`), sem atribuição causal fechada por se tratar de JVM compartilhada.

---

## 6. Limitações Remanescentes (Fora do Escopo 2.2.7-B-R1)

- O XP global (`PlayerProfileManager`) e o checkpoint durável da sessão (`SharedPreferences`) permanecem propositalmente fora da transação SQLite do Room, protegidos individualmente por seus mecanismos idempotentes e pelo Ledger.
- Os demais motores (`Verdade ou Desafio`, `Eu Nunca`) não foram alterados e não possuem teste end-to-end adicionado neste ciclo (conforme descrito na seção 4).
- Infraestrutura externa (Firebase, Billing, autenticação, assinatura de release e Micro-Sprint 2.2.7-C) não foi tocada nem iniciada.
