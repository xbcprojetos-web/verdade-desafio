# Chapter Control & Emotional Pacing

This document outlines the strict guidelines governing chapter sequencing and structural control on the Experience First platform.

## 1. Chapter Sequence Control

The `ExperienceJourneyEngine` holds complete sovereignty over chapter progression. individual mini-games or adapters are strictly forbidden from deciding what activity or stage comes next.

*   **Sequential Delivery**: Chapters are delivered in a strict linear sequence mapped within the calibrated blueprint.
*   **Decoupled Navigation**: Games are treated as black-box rendering components. They render within a canvas provided by the journey screen, receive input state, and trigger a unified "chapter complete" callback to the parent engine when finished.
*   **Fatigue Management**: When a game terminates, the orchestrator updates connection/desire indicators, tracks physical fatigue levels, and determines if a relaxing transition screen should be displayed before launching the next interactive chapter.

## 2. Transition Mechanics

Inter-chapter transitions are designed as breathing spaces. They contain gentle text cues, breathing loops, or simple prompts (e.g., "Take a deep breath and share a quick hug") to help couples internalize the emotional focus of the chapter they just completed before entering the next phase.
