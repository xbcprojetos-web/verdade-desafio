# Experience Blueprint Consumption Specifications

This document defines how the native gameplay engine consumes fields of the unified `ExperienceBlueprint` to drive all client-side mechanics, bypassing local isolated settings.

## Blueprint Binding Protocol

When the game renders, it reads `com.example.domain.ExperienceJourneyEngine.activeBlueprint` to initialize state:

```kotlin
val activeBlueprint = com.example.domain.ExperienceJourneyEngine.activeBlueprint
```

If `activeBlueprint` is non-null, the game executes the following bindings:

### 1. Mood Binding
- **Type**: `MoodType` (ROMANTIC, SENSUAL, FUN, CONNECT)
- **Aesthetic Binding**: Modifies HUD background brushes, border colors, floating particles, and card glow.
- **Narrative Binding**: Influences the title, emoji, and speaking tone of `GameMasterAI` (e.g. Mestre do Amor 💖, Mestre Ousado 🔥).
- **Pacing Binding**: Affects content filter weights inside `ContentDirectorAI`.

### 2. Context & Mode Binding
- **Type**: `SessionMode` (LOCAL, REMOTE, GROUP, HYBRID)
- **Constraint Binding**: If `REMOTE`, triggers automatic challenge translations to digital tasks. If `GROUP`, renders multi-player rosters, scoreboards, and voting elements while applying strict privacy filters.

### 3. Relationship State Binding
- **Type**: `RelationshipState` (Honeymoon, Parents, LongDistance, Stable, FirstDates)
- **Content Calibration**:
  - `Parents`: Minimizes round counts and speeds up transition animations.
  - `FirstDates`: Restricts content to light icebreaker categories with low emotional vulnerability.
  - `LongDistance`: Activates remote digital-only challenges.
  - `Honeymoon`: Maximizes romantic and sensual card filters.
  - `Stable` / `Married`: Prioritizes conversation cards focusing on nostalgic memories and plans.

### 4. Pack Binding
- **Type**: `List<String>` of active packs.
- **Integration**: Influences thematic introductions and awards special XP bonuses when completing cards corresponding to active packs.
