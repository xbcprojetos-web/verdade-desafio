# Micro-Sprint 2.2.7-A — Room v6 e Persistência Durável

> **Governança / Status:** Implementação e evidências locais concluídas. **NÃO HOMOLOGADO** — a homologação depende exclusivamente de auditoria independente sobre o snapshot publicado. Os Micro-Sprints **2.2.7-B** e **2.2.7-C** (e demais ciclos) não foram iniciados.

---

## 1. Inspeção Obrigatória Realizada (Schema Real v5)

Inspeção direta em `AppDatabase.kt`, `Entities.kt`, `RelationshipRepository.kt`, `RelationshipViewModel.kt`, `SessionPersistence.kt` e no código gerado pelo KSP (`AppDatabase_Impl.kt` v5):

- **Banco:** `"verdade_desafio_db"`, `version = 5`, `exportSchema = false`.
- **Identity Hash v5:** `faa2160aa54604227591b013543c26cd` (legacy hash `99febb6e342b8a8baabbafd85d73b6ae`).
- **4 tabelas v5 (0 foreign keys, 0 índices secundários):**
  1. `profiles` (`id` PK, `name`, `nickname`, `loveLanguage`, `personality`, `interestsText`, `hobbiesText`, `timeTogether`, `isSimulated`)
  2. `game_level_progress` (`gameTitle` PK, `currentLevel`, `xpProgress`, `totalTimesPlayed`, `lastPlayedTimestamp`)
  3. `game_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT, `gameTitle`, `category`, `cardId`, `cardText`, `intensityLevel`, `participantNames`, `playerWhoAnswered`, `targetPlayer`, `completed`, `timestamp`)
  4. `safety_filters` (`id` PK, `maxIntensityLevel`, `allowNsfw`, `excludedTagsCsv`, `hardLimitsCsv`, `softLimitsCsv`, `pinProtected`, `pinHash`, `updatedAt`)
- **Risco confirmado em `RelationshipViewModel.kt`:** inicialização utilizava `.fallbackToDestructiveMigration().build()`.

---

## 2. Schema Room v6 e Estratégia de Migração (`MIGRATION_5_6`)

- **Versão do banco:** evoluída de `5` para `6` (`AppDatabase.SCHEMA_VERSION = 6`).
- **Identity Hash v6 gerado pelo Room:** `0f9c79be0d3cf81c65b3d55256b4f50a` (legacy hash `4d06af215825a8691f969d86ad5ea56c`).
- **Nova entidade `AppliedRoomEvent` (`applied_room_events`):**
  - Chave primária composta `PRIMARY KEY(eventId, effectType)`: permite que um mesmo `eventId` lógico controle independentemente efeitos distintos (`RoomEventEffectType.ROOM_HISTORY` e `RoomEventEffectType.GAME_PROGRESS`), impedindo duplicação de cada efeito no nível do SQLite (`OnConflictStrategy.IGNORE` -> `-1L`).
  - Índice secundário `index_applied_room_events_matchId` em `matchId` para consultas/auditoria por partida.
  - DDL aplicado em `MIGRATION_5_6`:
    ```sql
    CREATE TABLE IF NOT EXISTS `applied_room_events` (
        `eventId` TEXT NOT NULL,
        `effectType` TEXT NOT NULL,
        `matchId` TEXT NOT NULL,
        `appliedAtMillis` INTEGER NOT NULL,
        PRIMARY KEY(`eventId`, `effectType`)
    );
    CREATE INDEX IF NOT EXISTS `index_applied_room_events_matchId`
        ON `applied_room_events` (`matchId`);
    ```
- **Preservação não destrutiva:** `MIGRATION_5_6` não remove nem altera nenhuma das quatro tabelas pré-existentes (`profiles`, `game_level_progress`, `game_history`, `safety_filters`).
- **Remoção do fallback destrutivo:** `AppDatabase.buildDatabase(context, dbName)` registra exclusivamente `.addMigrations(MIGRATION_5_6)` **sem** `fallbackToDestructiveMigration()`. Qualquer incompatibilidade de schema sem migração explícita falha de modo explícito (`IllegalStateException`), preservando os dados existentes em disco.

---

## 3. Alterações por Módulo (Escopo Estrito 2.2.7-A)

### Produção (5 arquivos modificados)

1. **`app/src/main/java/com/example/data/model/Entities.kt`**
   - Adicionados `RoomEventEffectType` (`ROOM_HISTORY`, `GAME_PROGRESS`) e `@Entity AppliedRoomEvent` (`applied_room_events`).
   - As quatro entidades v5 permaneceram inalteradas.
2. **`app/src/main/java/com/example/data/db/AppDatabase.kt`**
   - `AppDatabase` evoluído para `version = 6` com `AppliedRoomEvent::class`.
   - Adicionados `MIGRATION_5_6` e `AppDatabase.buildDatabase(...)` sem fallback destrutivo.
   - Adicionados métodos no `RelationshipDao`: `insertAppliedRoomEventIgnore`, `isRoomEventApplied`, `getAppliedRoomEvent`, `getAppliedRoomEventsForMatch`, `countAppliedRoomEvents`, `getAllGameHistoryDirect`, `getAllGameProgressesDirect`.
3. **`app/src/main/java/com/example/data/repository/RelationshipRepository.kt`**
   - Adicionada `sealed class RoomEventApplyResult` (`Applied`, `AlreadyApplied`, `Failed`).
   - Injeção retrocompatível de `database: AppDatabase? = null` (fail-safe quando ausente).
   - Implementado `executeIdempotentRoomEvent` dentro de `database.withTransaction { ... }` (exceções escapam de `withTransaction` para garantir `ROLLBACK` integral do SQLite antes de retornar `Failed`).
   - Implementados `isRoomEventApplied`, `getAppliedRoomEventsForMatch`, `recordGameHistoryIdempotent` e `advanceGameLevelProgressIdempotent`.
   - Métodos legados (`recordGameHistory`, `advanceGameLevelProgress`) preservados intactos (dívida do Leilão reservada exclusivamente ao 2.2.7-B).
4. **`app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt`**
   - Substituída inicialização com `.fallbackToDestructiveMigration()` por `AppDatabase.buildDatabase(application)` e injeção de `db` em `RelationshipRepository(db.dao(), db)`.
   - Expostos `isRoomEventApplied`, `recordCardPlayedIdempotentConfirmed` e `advanceGameProgressIdempotentConfirmed`.
   - Preservadas integralmente todas as APIs legadas e as proteções de XP durável do 2.2.6.
5. **`app/src/main/java/com/example/domain/SessionPersistence.kt`**
   - Adicionados parâmetros opcionais retrocompatíveis `checkRoomHistoryEventApplied` e `checkGameProgressEventApplied` em `reconcileInterruptedEventsWithDestination`, permitindo reconciliação determinística via `applied_room_events` quando fornecidos e preservando 100% do comportamento conservador 2.2.6 quando omitidos.

### Testes (1 nova classe adicionada)

6. **`app/src/test/java/com/example/RoomV6MigrationAndIdempotencySprint227ATest.kt`**
   - `test01_realSqliteV5ToV6Migration_preservesAllExistingTablesAndRows`
   - `test02_appliedRoomEventEntity_compositeKeyAndPersistenceAcrossReopen`
   - `test03_repeatedRoomEvents_applyEffectsExactlyOnceAcrossHistoryAndProgress`
   - `test04_atomicity_failureInsideTransactionRollsBackBothEventAndEffect`
   - `test05_recoveryAfterTransactionFailure_succeedsCleanlyOnRetryWithoutDuplication`
   - `test06_noDestructiveFallback_unmigratedVersionFailsExplicitlyWithoutDeletingData`
   - `test07_failSafeRepositoryWithoutDatabase_neverConfirmsIdempotentEvent`
   - `test08_reconciliationWithRoomV6Proof_andCompatibilityWith226AndViewModel`

### Restrições Confirmadas
- `app/build.gradle.kts`, `signingConfigs`, `release`, `debugConfig`, `debug.keystore`: **não modificados**.
- Motores de jogo (`DesireAuctionEngine`, `NeverHaveIEverEngine`, `MechanicsEngine`, `MainActivity`): **não modificados**.
- Firebase, Billing, Play Console e publicação: **não modificados**.
- `app/PIPELINE_SELECTION_AUDIT_FINAL.md`: preservado sem alterações (`ff8141af352aa34d6139164c8df4b7696119e9217901ea1268b9e38e9da3e9d6`).

---

## 4. Hashes SHA-256 dos Arquivos Alterados/Adicionados

| Arquivo | Tamanho (bytes) | SHA-256 |
|---|---:|---|
| `app/src/main/java/com/example/data/model/Entities.kt` | 2555 | `a4c22f065ee3c07f60debebe3f5acd5efc5a7c3061b6a223f301f44183e83345` |
| `app/src/main/java/com/example/data/db/AppDatabase.kt` | 5392 | `a1fec64b2dcaae0b2b1fb3348f5f8948acba8c9cccf738b0ef9d02de43fca489` |
| `app/src/main/java/com/example/data/repository/RelationshipRepository.kt` | 10455 | `550ebe5ebd70e54b7cfd8804493b3d6fd49071b393710f8253da808caea6b0f5` |
| `app/src/main/java/com/example/ui/viewmodel/RelationshipViewModel.kt` | 16439 | `b2943daf24743a4ef6aa5188cc62f978c61c72a99dde289575c3f25934b03e28` |
| `app/src/main/java/com/example/domain/SessionPersistence.kt` | 140434 | `15144943fb6ff227ab28fa8f4337493d73abdc84d10a24ce4d0871d0d3c4d4a0` |
| `app/src/test/java/com/example/RoomV6MigrationAndIdempotencySprint227ATest.kt` | 37568 | `11b4870ff198373f07ddcc9956623d70802299c3728e2fcab1626bcb06960b11` |

---

## 5. Evidências de Compilação e Testes

- **Compilação forçada (`--rerun`):** `./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun :app:assembleDebug --rerun --console=plain` -> **BUILD SUCCESSFUL** (`gradle-compile.log`).
- **Suíte completa (`--rerun`):** `./gradlew :app:testDebugUnitTest --rerun --console=plain` -> **210/210 testes aprovados · 32 classes · 0 falhas · 0 erros · 0 ignorados** (`gradle-test.log`).
- **Nova suíte `RoomV6MigrationAndIdempotencySprint227ATest`:** **8/8 aprovados** (`1.159s`).
- **Artefatos conferidos byte a byte:** `32` XMLs em `test-results/` (`0` divergências) e `46` arquivos em `html-report/` (`0` divergências).

---

## 6. Limitações Documentadas (Fora do Escopo 2.2.7-A)

1. **Adoção pelos motores de jogo e correção da dívida do Leilão:** conforme restrição explícita do 2.2.7-A, os motores (`DesireAuctionEngine`, `NeverHaveIEverEngine`, `MechanicsEngine`) continuam chamando as APIs legadas/R1 até o **Micro-Sprint 2.2.7-B**, que conectará os motores às operações idempotentes Room v6 e removerá o efeito colateral de `recordGameHistory()`.
2. **`exportSchema = false` mantido:** não foi alterada a configuração de plugins/KSP em `app/build.gradle.kts`; a verificação do schema v5→v6 foi realizada diretamente sobre um arquivo SQLite real v5 com o `identity_hash` oficial do Room v5 e validação integral pelo `RoomOpenDelegate.onValidateSchema` do Room v6.
3. **Bancos anteriores à v5 (`user_version < 5`):** sem fallback destrutivo e sem migrações `1..4 -> 5`, bancos anteriores à v5 falham explicitamente (`IllegalStateException`) preservando os dados em disco em vez de apagá-los silenciosamente.
