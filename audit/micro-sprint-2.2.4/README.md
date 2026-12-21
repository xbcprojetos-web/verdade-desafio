# Evidências de Auditoria — Micro-Sprint 2.2.4 (Revisão Corretiva XP Legado)

Exportação fiel e integral dos artefatos da última execução completa aprovada da suíte de testes unitários e Robolectric do Micro-Sprint 2.2.4 (**Estatísticas Reais e Resumo Consistente**), incorporando a correção mínima da regra de XP em sessões legadas (`hasExplicitMetrics == false`) e seus respectivos testes de regressão.

## 1. Correção Aplicada nesta Revisão

- **`GameIdentityContract.kt` (`buildCompletedSummary`):** removida a inferência de XP a partir de `session.scores` no caminho legado (`hasExplicitMetrics == false`). O cálculo de XP utiliza exclusivamente `stats.xpEarned` ou `session.sessionXpEarned`; na ausência de XP registrado, retorna `0`.
- **`MatchStatsSummarySprint224Test.kt`:** adicionados 3 testes de regressão cobrindo sessões legadas com `scores` positivos e XP registrado igual a `0` para **Eu Nunca**, **Leilão de Desejos** e **Verdade ou Desafio**, validando tanto `CompletedMatchSummary.xpEarned` quanto `SocialShareManager.formatSessionSummaryText(summary)` (bem como o uso fiel de `sessionXpEarned` e `stats.xpEarned` quando efetivamente registrados).

## 2. Execução Registrada

- **Comando executado:** `./gradlew :app:testDebugUnitTest --rerun`
- **Data / Hora (UTC):** `2026-12-21 10:29:17` a `2026-12-21 10:30:52 UTC` (`timestamps` XML: `2026-12-21T10:29:49.197Z` a `2026-12-21T10:30:50.907Z`)
- **Resultado Gradle:** `BUILD SUCCESSFUL in 1m 34s`
- **Compilação do APK (`compile_applet`):** `Build succeeded - the applet is compiled`
- **Resumo Geral dos Testes:**
  - **Classes executadas:** `27 / 27`
  - **Testes executados:** `162` (`142` previamente homologados preservados + `20` novos do Micro-Sprint 2.2.4)
  - **Aprovados:** `162 (100%)`
  - **Falhas:** `0`
  - **Erros:** `0`
  - **Ignorados:** `0`
  - **Destaques do Micro-Sprint 2.2.4:**
    - `MatchStatsSummarySprint224Test`: `11/11 PASSED` (`0.069s`)
    - `MatchStatsEnginesUiSprint224Test`: `9/9 PASSED` (`2.956s`)

## 3. Estrutura dos Artefatos Exportados

Todos os arquivos abaixo são cópias integrais (verificadas byte a byte via SHA-256 em relação aos originais em `app/build/`, sem edição ou reconstrução):

- `test-results/` — **27 arquivos XML JUnit** copiados de `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- `html-report/` — **Relatório HTML completo (36 arquivos)** copiado integralmente de `app/build/reports/tests/testDebugUnitTest/` (`index.html`, `css/`, `js/` e arquivos individuais das 27 classes de teste).

## 4. Resumo dos Arquivos do Sprint e Hashes SHA-256

O ambiente de build da IAStudio não mantém repositório `.git` local; portanto, a integridade exata entre o código auditado e os artefatos exportados é comprovada pelos tamanhos em bytes e hashes **SHA-256** abaixo (8 arquivos de produção modificados + 2 arquivos de teste criados; 0 removidos):

| Tipo | Arquivo | Tamanho (bytes) | SHA-256 |
| :--- | :--- | ---: | :--- |
| Produção (modificado) | `app/src/main/java/com/example/ui/gameengine/GameEngine.kt` | 17015 | `65b45316d7b0991d7446a57b62b4e0ac675bc7d8138cc72a1603cec994779c94` |
| Produção (modificado*) | `app/src/main/java/com/example/domain/GameIdentityContract.kt` | 45155 | `70abee7540e3d35f13989c45551e5e75c07e9f86608706ebdbe2aefce8cdf913` |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` | 415711 | `486b499be4c6c113e405eebaf0b96639d3b5bf171f88e995e9c13d0bf657dc2d` |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/NeverHaveIEverEngine.kt` | 106257 | `b9f81837cd0e98165227edee80e5f9976260ed6fbcef5092a48c9ac8153f2cea` |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/DesireAuctionEngine.kt` | 69509 | `52c7b631a71a759d553abfc60f370c8d88dd33fc33de1dec5f1950d52f044373` |
| Produção (modificado) | `app/src/main/java/com/example/MainActivity.kt` | 35544 | `f4bb6c3c329ed9241ed9fa82a865370cb479ca59378453d6b2afc6376f5d3363` |
| Produção (modificado) | `app/src/main/java/com/example/ui/sharing/SocialShareManager.kt` | 7393 | `c1ad40fb96a0feefbb4d446340e80751c22bf172a2bd1f1732cf414f5e62d33e` |
| Produção (modificado) | `app/src/main/java/com/example/ui/screens/SessionSummaryScreen.kt` | 42069 | `a9ad6dc4746d6f5ad3747016bd03d2c220bc05ab89a3ae2ca0c1fcf6b98270be` |
| Teste (criado*) | `app/src/test/java/com/example/MatchStatsSummarySprint224Test.kt` | 28215 | `31e1844e56d2ff9558136664c97f905376603a9377848b0accc6e84b17e8f06e` |
| Teste (criado) | `app/src/test/java/com/example/MatchStatsEnginesUiSprint224Test.kt` | 31430 | `dda2d44545dda19c1a779465ee5ec77bca802159b9cb0b6003ff8b6b490299a3` |

`*` Arquivos atualizados nesta revisão corretiva (os outros 8 mantêm exatamente o mesmo conteúdo e hash SHA-256 da revisão anterior).

## 5. Detalhamento por Classe de Teste (27 XMLs)

| Classe | Testes | Falhas | Erros | Ignorados | Tempo (s) |
| :--- | ---: | ---: | ---: | ---: | ---: |
| `com.example.ContentDistributionSprint2Test` | 8 | 0 | 0 | 0 | 20.449 |
| `com.example.ContinuousMatchSprint21Test` | 8 | 0 | 0 | 0 | 2.169 |
| `com.example.EnterpriseContentGeneratorTest` | 4 | 0 | 0 | 0 | 0.188 |
| `com.example.ExampleRobolectricTest` | 3 | 0 | 0 | 0 | 1.760 |
| `com.example.ExampleUnitTest` | 1 | 0 | 0 | 0 | 0.000 |
| `com.example.ExperienceComposerTest` | 2 | 0 | 0 | 0 | 0.008 |
| `com.example.ExperienceCoreTest` | 4 | 0 | 0 | 0 | 0.007 |
| `com.example.ExperienceCurveTest` | 1 | 0 | 0 | 0 | 0.000 |
| `com.example.ExperienceDNATest` | 2 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperiencePlanTest` | 1 | 0 | 0 | 0 | 0.001 |
| `com.example.ExperiencePlayerTest` | 1 | 0 | 0 | 0 | 0.002 |
| `com.example.GameIdentityNavigationSprint22Test` | 8 | 0 | 0 | 0 | 0.786 |
| `com.example.GameIdentityNavigationUiSprint22Test` | 3 | 0 | 0 | 0 | 4.037 |
| `com.example.GameModalityAndLobbyComprehensiveTest` | 13 | 0 | 0 | 0 | 1.470 |
| `com.example.GreetingScreenshotTest` | 1 | 0 | 0 | 0 | 7.247 |
| `com.example.IntentEngineTest` | 3 | 0 | 0 | 0 | 0.002 |
| `com.example.MatchConfigContractSprint223Test` | 11 | 0 | 0 | 0 | 0.496 |
| `com.example.MatchConfigEnginesUiSprint223Test` | 13 | 0 | 0 | 0 | 3.891 |
| `com.example.MatchStatsEnginesUiSprint224Test` | 9 | 0 | 0 | 0 | 2.956 |
| `com.example.MatchStatsSummarySprint224Test` | 11 | 0 | 0 | 0 | 0.069 |
| `com.example.MomentEngineTest` | 6 | 0 | 0 | 0 | 0.003 |
| `com.example.PipelineSelectionAuditTest` | 1 | 0 | 0 | 0 | 12.864 |
| `com.example.ProductionHardeningSprint1Test` | 35 | 0 | 0 | 0 | 3.053 |
| `com.example.RecommendationEngineTest` | 2 | 0 | 0 | 0 | 0.004 |
| `com.example.SessionConstitutionTest` | 6 | 0 | 0 | 0 | 0.006 |
| `com.example.TransitionEngineTest` | 2 | 0 | 0 | 0 | 0.000 |
| `com.example.WebGuestServerAndQrTest` | 3 | 0 | 0 | 0 | 0.154 |
| **TOTAL** | **162** | **0** | **0** | **0** | — |
