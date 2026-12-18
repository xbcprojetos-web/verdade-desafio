# Game Refactor Audit — Verdade ou Desafio (Sprint 74)

This document is the refactor audit complement of the Verdade ou Desafio (Truth or Dare) gameplay mechanics, focusing on code-level parameters, dependency tracing, and the transition path toward a fully Experience-First compliant codebase.

## 1. Traced Code Components still using Standalone Logic
- **`MechanicsEngine.kt` Initializer**: Checks `gameSession` to decide whether to open `"setup"` or `"play"`. If `activeBlueprint` is globally available, we must automatically default to `"play"`, parse the blueprint's parameters, and seed the players from `activeBlueprint.participants` to enforce Sovereign Context.
- **`ContentDirectorAI.kt` Pool Selection**: Does not crosscheck against `activeBlueprint.mood` or `activeBlueprint.fatigueAnalysis` to see what types of cards are appropriate. Instead, it relies on legacy, hardcoded profile strings.
- **`GameMasterAI.kt` Personality Mapping**: Does not bind its name, emoji, vocabulary, and active speech templates to the blueprint's curated `mood` or `relationshipState`.

## 2. Parameter Replacement Map

| Legacy Parameter / Field | Source of Truth in SPRINT 74 Blueprint | Action taken |
| :--- | :--- | :--- |
| `sessionProfile` | `activeBlueprint.mood` / `activeBlueprint.relationshipState` | Mapped to thematic colors and voice. |
| `baseIntensity` | `activeBlueprint.intensity` | Controlled by emotional progression curves. |
| `activePackIds` | `activeBlueprint.allowedPacks` | Synchronized automatically. |
| `gameplayMode` | `activeBlueprint.sessionContext.sessionMode` | Transformed dynamically for physical/remote safety. |

## 3. Targeted Refactoring Paths
- **HUD Theme Hook**: Define reactive, dynamic color tokens based on the blueprint's mood.
- **Narrative Subsystem**: Inject blueprint parameters into `GameMasterAI` to modify narrator tone, vocabulary, and introductions.
- **Pacing & Fatigue Filters**: Integrate a filter that checks past card counts and alters current card selections to avoid mental or emotional fatigue.
- **Challenge Remote Translator**: Create a utility to translate physical actions to creative remote/digital tasks dynamically when `SessionMode.REMOTE` is active.
