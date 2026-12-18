# Game Native Architecture — Experience First Ecosystem

This document details the high-level architecture of **Duo Connect V5**'s native game integration model. Under SPRINT 74, the active game ceases to command its own setup or rules. Instead, it acts as a highly reactive, client-side visual renderer that consumes the unified **ExperienceBlueprint**.

## Architectural Framework

```
            +---------------------------------+
            |       Platform Orchestrator     |
            +---------------------------------+
                            |
                            v (Generates)
            +---------------------------------+
            |       ExperienceBlueprint       |
            +---------------------------------+
                            |
                            v (Feeds into)
            +---------------------------------+
            |     Experience Journey Engine   |
            +---------------------------------+
                            |
                            v (Launches active chapter)
            +---------------------------------+
            |         Game Plugin API         |
            +---------------------------------+
                            |
                            v (Implements)
            +---------------------------------+
            |      Native Game (Gameplay)     |
            |       (Verdade ou Desafio)       |
            +---------------------------------+
```

## Core Modules & Interactions

### 1. Unified Setup Override
Native games do not render individual setup menus or config dialogues. Upon startup, the game checks the global `activeBlueprint` inside `ExperienceJourneyEngine`. If a blueprint exists:
- Manual setup screens are completely bypassed.
- Roster participants, connection mode, and initial round configurations are parsed directly from the blueprint.
- The game launches straight into the first chapter's active turn.

### 2. Intelligent Narrative Adapter (`GameMasterAI`)
The narrator adapts its identity (name, emoji, vocabulary, and active speaking scripts) directly to the active blueprint's `MoodType` and `relationshipState`. Rather than using generic prompts, the narrator acts as a personalized emotional coach.

### 3. Decoupled Content Delivery (`ContentDirectorAI`)
Raw cards and prompts are requested from the `UniversalContentLibrary`. `ContentDirectorAI` applies a series of dynamic filters (Mood, Context Safety, Fatigue, and Emotional Pacing) to guarantee that the selected prompt matches the psychological target of the active session chapter.
