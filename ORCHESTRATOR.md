# Platform Orchestrator & Blueprint Calibration

The `PlatformOrchestrator` acts as the intelligent bridge between catalog settings and the journey state machine. It is responsible for parsing raw configuration inputs (such as duration, mood, and connectivity mode) and curating a highly cohesive `ExperienceBlueprint`.

## 1. Input Processing

When a couple calibrates an experience via the `ExperiencePreviewScreen`, three main vectors are captured:

*   **Connectivity (`SessionMode`)**: Governs whether the dynamic game content should optimize for a shared screen (`LOCAL`) or remote screens (`REMOTE`).
*   **Time Allocation (`Duration`)**: Set in minutes (e.g., 15, 30, 45). The orchestrator dynamically calculates chapter length and determines the optimal number of activities (typically 2, 3, or 4 chapters).
*   **Tone Vibe (`MoodType`)**: Specifies the emotional target (e.g., reconnection, passion, lighthearted laughter, bedtime tranquility).

## 2. Blueprint Assembly

The generated `ExperienceBlueprint` comprises:
*   A localized theme profile with custom accent colors and matching icon symbols.
*   An ordered sequence of chapters mapped directly to target emotional milestones.
*   Dynamic configuration adjustments (e.g., altering a mini-game's rules to support a physical distance in remote session types).

This calibration guarantees a highly customized, high-fidelity experience tailored perfectly to the couple's immediate physical and emotional settings.
