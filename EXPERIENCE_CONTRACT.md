# Experience Blueprint Contract Specifications

The `ExperienceBlueprint` acts as the formal, self-contained domain object carrying the entire session schema. It holds the complete data structure of a curated session.

## Data Schema & Field Contracts

| Field | Type | Description |
| :--- | :--- | :--- |
| `sessionId` | `String` | Unique session tracker identifier. |
| `experienceId` | `String` | Core catalog experience reference ID. |
| `experienceTitle`| `String` | Curated title (e.g. "Noite de Conexão"). |
| `experienceIcon` | `String` | Emoji icon representation. |
| `sessionContext` | `SessionContext`| Deep ambient options (Mode, Privacy, Duration). |
| `mood` | `MoodType` | Targeted emotional vibe (Connect, Romance, Sensual). |
| `moment` | `MomentType` | Circadian context indicator. |
| `intent` | `ExperienceIntent`| Central psychological objective. |
| `journeyChapters`| `List<JourneyChapter>`| Ordered narrative modules mapping the experience chapters. |
| `compatibilityMode`| `JourneyCompatibility`| Dynamic local/remote connection setting. |
| `timeAvailableMinutes`| `Int` | Estimated duration limits. |
| `relationshipImpact`| `RelationshipImpact`| Score modifications applied to profiles. |
| `dna` | `CoupleExperienceDNA`| Base capabilities mapping. |

## Structural Guarantees
- Any session must be initialized using this complete contract.
- Domain components (`PlatformOrchestrator`, `ExperienceJourneyEngine`, and `GameConfigAdapter`) rely exclusively on these fields to drive the dynamic narrative flow.
