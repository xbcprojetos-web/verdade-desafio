# Game Plugin Adapters & Decoupled Rendering

The platform utilizes a modern, modular plugin architecture to render individual mini-games within the active journey. This decouples gameplay logic from core progression.

## 1. The `GamePlugin` Interface

Every interactive mini-game (e.g., *Roda da Sintonia*, *Cápsula do Tempo*, *Quem Conhece Melhor*) implements the `GamePlugin` interface:

*   **`gameId`**: A unique string identifying the game.
*   **`displayName`**: Localized user-friendly title.
*   **`icon`**: A descriptive emoji or graphic symbol.
*   **`RenderGamePlay(session, modifier)`**: A Compose-based entry point. The journey screen provides a designated surface area (modifier), letting the plugin handle user interaction, inputs, and states autonomously.

## 2. Progressive Flow Control

When players meet the victory or exit conditions of a mini-game:
*   The plugin fires a generic `onComplete()` callback.
*   No game logic is aware of "what screen comes next".
*   The parent `ExperienceJourneyEngine` captures this callback, registers achievements/XP points, tracks energy adjustments, and moves the state machine to the next sequential chapter or transition buffer.
