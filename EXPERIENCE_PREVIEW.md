# Experience Preview Architecture

The **Experience Preview** acts as the mandatory gateway screen in the **Duo Connect** unified pipeline. It replaces direct game launching and ensures that no experience starts without a formal preparation and calibration step.

## Core Features
1. **Thematic Experience Card**: Showcases the icon, title, description, and metadata (tags/categories) of the selected experience.
2. **Dynamic Calibration**: Enables the couple to configure active parameters:
   - **Connection Mode**: Local (presencial) or Remote (à distância).
   - **Emotional Sintonia (Mood)**: Connect (conversational), Romance (intimate), or Sensual (spicy).
   - **Available Duration**: Quick (15m), Balanced (30m), or Deep (45m+).
3. **Orchestrator Coupling**: Generates an `ExperienceBlueprint` on-the-fly when players tap **Conectar Agora**, ensuring an immediate match with the `SessionContext`.

## Navigation Map
```
Explorar / Home V5 (Select Item)
           ↓
Experience Preview (Configure Mode, Mood, Time)
           ↓  (Taps "Conectar Agora" -> PlatformOrchestrator)
Active Experience Journey (Chapters)
```
