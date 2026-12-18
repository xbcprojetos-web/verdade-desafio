# Memory Pipeline Integration Specifications

This document defines how the native gameplay engine saves the final session outcomes, achievements, and milestones directly to the shared Memory Timeline.

## Memory Persistence Lifecycle

1. **Active Turn Capture**: Major decisions (e.g. completing a legendary challenge, revealing an ultimate truth) are flagged locally as historic moments.
2. **Session Summary Capture**: Upon completion of the final round, the engine aggregates the results:
   - Total XP earned.
   - Successful truths and dares ratio.
   - Most active mood (Romance, Sensual, Diversão, Conexão).
   - Relationship state at completion.
3. **Timeline Record Serialization**: The consolidated metrics are recorded directly into the timeline database or local repository (e.g. using `MemoryTimelineRepository` or printing a high-fidelity diagnostic log to be caught by the sovereign engine).

## Serialized Event Payload

When the session transitions to the final Cinematic Summary Screen, a memory item is registered:

```kotlin
data class GameSessionMemoryItem(
    val id: String,
    val title: String, // e.g. "Sintonia Revelada: Noite Romântica"
    val timestamp: Long,
    val moodAtCompletion: String,
    val relationshipState: String,
    val participants: List<String>,
    val totalXpAwarded: Int,
    val challengesCompleted: Int,
    val refusalsCount: Int
)
```

This guarantees that the match leaves a lasting trace in the unified Couple's DNA, reinforcing the "Experience First" paradigm.
