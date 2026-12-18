# Fatigue Engine Integration Specifications

This document describes how the game tracks local and platform-level fatigue vectors to proactively rotate card categories, balancing romance, deep talk, humor, competition, and touch.

## Fatigue Mapping Matrix

```
   [Active Category Counts] ---> [Fatigue Threshold Check (3 cards)]
                                             |
                                             v (If Throttled)
   [Force Next Category Swap] <--- [Incorporate Opposite / Complementary Theme]
```

## Local Fatigue Control Logic

To prevent emotional fatigue (e.g. asking too many deep emotional questions in a row) or sensory fatigue (e.g. demanding too many physical challenges consecutively), the `ContentDirectorAI` and `MechanicsEngine` implement a sliding category tracker:

1. **Vulnerability Throttling**: If more than 3 consecutive "Pergunta" (Truth) prompts of High Intensity have been answered, the system flags **Emotional Fatigue** and temporarily forces a shift to a "Momento de Humor" or "Mini Evento" to lighten the atmosphere.
2. **Physical Throttling**: If more than 2 intense physical "Desafios" (Dares) are completed back-to-back, the system flags **Sensory Fatigue** and forces the next card to be a "Momento de Conversa" to let players catch their breath.
3. **Humor Balance**: If the game has been silly or funny for 4 turns, the system flags **Intellectual Satiation** and injects a deeper connection card to return to the core purpose of the app.

By continuously checking counts inside the sliding history, the game guarantees a high-fidelity progression that feels hand-crafted and fresh.
