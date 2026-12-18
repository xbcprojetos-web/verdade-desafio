# Legacy Flow Audit

An extensive architectural audit was performed during Sprint 73 to guarantee that no secondary, direct, or legacy pathways can bypass the **Experience Blueprint Pipeline**.

## Deprecated & Removed Components
1. **Journey Configuration Dialog**: The inline popup in `ExplorarScreen` was removed. It has been replaced by the dedicated and immersive `ExperiencePreviewScreen`.
2. **Direct Mini-game Launching**: `LivingCatalog.launchGameDirectly` and direct router entries to `"PERGUNTAS"` or `"INTIMIDADE"` from catalog clicks have been completely eliminated.
3. **Legacy Lobbies & Selection Screens**: Replaced by unified selection in `ExperiencePreviewScreen`.
4. **Session Finish Redirection**: The inline final summary page in `JourneyScreen` was deprecated and replaced by the unified `"SUMMARY"` screen route, leading to a centralized memory recording experience.

## Verification Checklist
- [x] No direct navigation to `PERGUNTAS` from Catalog list clicks.
- [x] Active gameplay is loaded exclusively from the active chapter context mapped from the `ExperienceBlueprint`.
- [x] Resuming an active session from the homepage routes users cleanly through the experience loop.
