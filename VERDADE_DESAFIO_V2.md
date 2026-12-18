# Verdade ou Desafio V2 — Experience Native Game

The legendary **Verdade ou Desafio Extremo** (Truth or Dare) has been completely redesigned and rebuilt as a native participant of the **Duo Connect V5** Experience-First pipeline.

## Main Innovations

### 1. Zero Manual Friction
- **Before**: Couples had to manually type their names, select gender roles, pick gameplay styles, and choose how many rounds they wanted to play.
- **After**: All setup friction is removed. If launched from an active journey, the game immediately parses participants and parameters on-the-fly and starts the first round within 100ms.

### 2. Physical-to-Digital Autotranslation
- **Before**: Remote couples would get prompts asking them to kiss, hug, or massage, which was impossible to do over the phone and broke immersion.
- **After**: Physical verbs are automatically translated into creative remote actions (e.g., sending video notes, voice recordings, or text-based prompts) if the blueprint's `SessionMode` is `REMOTE` or the couple is marked as `LongDistance`.

### 3. Contextual Group Safety Filters
- **Before**: Group games could accidentally serve highly private, sensual, or spicy prompts.
- **After**: The game checks the `HumanContext` of the blueprint. If group play is active (`LOCAL_GROUP` or `REMOTE_GROUP`), all sensual/BDSM/nude elements are automatically filtered out and replaced by collaborative voting, comedic acting, and lighthearted trivia.

### 4. Adaptive HUD Themes
- **Before**: The screen had a static purple visual style.
- **After**: The gameplay HUD adapts its colors, card styles, and animations to reflect the active `MoodType` (Romance, Sensual, Diversão, Conexão), elevating visual polish and immersion.
