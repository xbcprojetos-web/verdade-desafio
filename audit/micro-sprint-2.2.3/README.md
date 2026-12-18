# Evidências de Auditoria — Micro-Sprint 2.2.3

Exportação fiel e integral dos artefatos da última execução completa aprovada da suíte de testes unitários e Robolectric do Micro-Sprint 2.2.3 (incluindo a verificação corretiva de preservação de ordem dos participantes e padrão `randomOrder = false` no Lobby).

## 1. Execução Registrada

- **Comando executado:** `./gradlew :app:testDebugUnitTest --rerun`
- **Data / Hora (UTC):** `2026-12-18 22:42:10` a `2026-12-18 22:43:04 UTC`
- **Resultado Gradle:** `BUILD SUCCESSFUL in 52s`
- **Compilação do APK (`compile_applet`):** `Build succeeded - the applet is compiled`
- **Resumo Geral dos Testes:**
  - **Classes executadas:** `25 / 25`
  - **Testes executados:** `142`
  - **Aprovados:** `142 (100%)`
  - **Falhas:** `0`
  - **Erros:** `0`
  - **Ignorados:** `0`
  - **Destaques do Micro-Sprint 2.2.3:**
    - `MatchConfigContractSprint223Test`: `11/11 PASSED` (`0.372s`)
    - `MatchConfigEnginesUiSprint223Test`: `13/13 PASSED` (`3.109s`)

## 2. Estrutura dos Artefatos Exportados

Todos os arquivos abaixo são cópias integrais (verificadas byte a byte via SHA-256 em relação aos originais em `app/build/`, sem edição ou reconstrução):

- `test-results/` — **25 arquivos XML JUnit** copiados de `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- `html-report/` — **Relatório HTML completo (35 arquivos)** copiado integralmente de `app/build/reports/tests/testDebugUnitTest/` (`index.html`, `css/`, `js/` e subdiretórios individuais das 25 classes de teste).

## 3. Identificação da Versão do Código (Snapshot SHA-256)

O ambiente de build da IAStudio não mantém repositório `.git` local; portanto, a correspondência exata entre o código auditado e os artefatos exportados é identificada pelos hashes **SHA-256** dos 15 arquivos de produção e teste alterados/criados no Micro-Sprint 2.2.3 (11 de produção + 4 de teste):

| Tipo | Arquivo | SHA-256 |
| :--- | :--- | :--- |
| Produção | `app/src/main/java/com/example/MainActivity.kt` | `bdd53de8ad2173cea78adb34df1c8527b14f5461a3c4db1032d67df2644bdf30` |
| Produção | `app/src/main/java/com/example/ui/gameengine/GameEngine.kt` | `62ea4a6c4fb287aa71a5b285a1925b672628f09d8fcc847995693551d882dc9a` |
| Produção | `app/src/main/java/com/example/domain/GameIdentityContract.kt` | `08c3c574db004d5e102b3af84513bd561db307dc958b625e372544d97b438c6a` |
| Produção | `app/src/main/java/com/example/domain/SessionPersistence.kt` | `8d438de9977bc46acbf1dacadb7acfe1861390b1decd3b7dfe33f05912f1e08e` |
| Produção | `app/src/main/java/com/example/domain/GameConfigAdapter.kt` | `25ca61b5acd87e6f6a2aa7c5c262d608fa289395f1ff1c2d6148fb07ef0683a6` |
| Produção | `app/src/main/java/com/example/domain/ExperienceJourneyEngine.kt` | `2e147a0ab948c844df7170f2a5947e26ce3498fb5c12cdb2629fb9148425d555` |
| Produção | `app/src/main/java/com/example/ui/gameengine/ContentEngine.kt` | `8ae7afbe6264d9b41a4df22bbc992ffe6a485dabf607fba949df37db485924fc` |
| Produção | `app/src/main/java/com/example/ui/screens/GameLobbyScreen.kt` | `07189827cba2004eb1af9f4a21a6993cb4e683a1c4fa98b5a0ff22f7d074096b` |
| Produção | `app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` | `90b66242882cb4d5343526072fcdc81b081a5d8dac9d7c93e996a82f06555c24` |
| Produção | `app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt` | `a20e6f413a88ea1de1b7d7d43bd1cc394768811c2e9c45114cb01566dee305bd` |
| Produção | `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt` | `93e98204fe8909b4b5ad4c9666f02768915b75cdb144d4e974f18800943f7b07` |
| Teste | `app/src/test/java/com/example/ExperienceCoreTest.kt` | `e811c938c0e9c01dc11a969430955b834391c9bd4cf5ec942b8d3246980c5bae` |
| Teste | `app/src/test/java/com/example/GameIdentityNavigationSprint22Test.kt` | `1f853917c926fac7f405f282f7e5424f7e5e0506dd4cbc91125b7c315a199b86` |
| Teste | `app/src/test/java/com/example/MatchConfigContractSprint223Test.kt` | `0751d5e4731dd8cff835c2829986cea39f901f87cfd14dd8c058f5bc54d09719` |
| Teste | `app/src/test/java/com/example/MatchConfigEnginesUiSprint223Test.kt` | `bba825285e5313c211bcc30c2a98d997937b88d3f898447c6cc81246debbba27` |
