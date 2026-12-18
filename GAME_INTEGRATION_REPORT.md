# Game Integration Report

Sprint 73 ensures that all games and dynamic content exist purely as "chapters" (modules) within an active experience plan, fully orchestrated by the blueprint engine.

## Integration Architecture
- **GameConfigAdapter**: Maps the modern `ExperienceBlueprint` configurations into the legacy `GameSessionConfig` objects required by existing games.
- **Dynamic Playback Frame**: The active mini-game is instantiated inside the `JourneyScreen`'s chapter gameplay frame using:
  ```kotlin
  val activePlugin = GameEngine.getPlugin(session.gameId)
  activePlugin?.RenderGamePlay(...)
  ```
- **Unified Progression tracking**: Score actions, XP awards, and unlocked milestones during gameplay are bubbled up to `ExperienceJourneyEngine.recordActivityProgress` and tracked in the global state.

## Dynamic Game Mapping
- **Perguntas / Sintonia**: Loaded when experience chapters request quiz, connection roulette, or question decks.
- **Intimidade / Desejos Ocultos**: Configured dynamically under spicy/sensual mood parameters.
- **Custom Minigames**: Bridged cleanly via the registry system.
