# Experience Runtime Architecture Specs

This document defines the runtime architecture for the **Experience First** platform, establishing the absolute, unbroken pipeline that guides a user couple from initial catalog exploration to final memory consolidation.

## 1. Core Principles of the Runtime Pipeline

The Experience Runtime enforces a strict, guided operational flow. Direct game launches or legacy lobby entry points are strictly prohibited to maintain narrative continuity and deep user engagement.

```
[Home V5 Screen]
       ↓
[Explorar (Catalog)]
       ↓
[Experience Preview Screen]
       ↓ (Orchestration & Blueprint Calibration)
[Ambientação (Preparation Ritual)]
       ↓ (Progress Indicators & Context Setup)
[Experience Journey Engine]
       ↓ (Sequential Chapters & Content Adaptation)
[Game Adapter Plugin Engine]
       ↓ (Active Game Screen / Interactive Revelations)
[Session Summary Screen (Resumo)]
       ↓ (Note Input & Memory Capsule Creation)
[XP Celebration Overlay]
       ↓ (+150 XP & Level-up Progression)
[Timeline Preview Screen (Album)]
       ↓ (Nostalgic Persistence Verification)
[Return to Home V5]
```

## 2. Integrity Enforcements

*   **No Direct Mini-Game Launches:** Users are never presented with direct play options for individual games (e.g., "Eu Nunca") in the catalog. Every game is dynamically recommended and delivered within the context of a curated experience.
*   **Persistent Backstack Controls:** Interactive back-handlers confirm exit intent and cleanly pause active sessions in the background, preventing catastrophic backstack loops or unexpected app restarts.
*   **State Alignment:** All active session profiles (couple preferences, duration constraints, physical local/remote mode) are governed by a single sovereign `SessionContext` created by the `PlatformOrchestrator`.
