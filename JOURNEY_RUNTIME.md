# Journey Runtime & State Machine Engine

The `ExperienceJourneyEngine` serves as the centralized state machine governing the active session. This engine manages progression, coordinates with active game adapters, tracks player state, and ensures sequential integrity throughout the journey.

## 1. Lifecycle Phases

The journey progress operates under five main, sequential states:

1.  **`PREPARATION`**: Relates to the "Ambientação" screen. Prompts the couple with physical/environmental preparations (lowering lights, muting cell phones).
2.  **`ACTIVE_CHAPTER`**: Renders the currently scheduled experience chapter. Initiates communication with the corresponding game plugin.
3.  **`TRANSITION`**: An inter-chapter buffer stage. Delivers short bonding messages, checks physical comfort, and regulates fatigue before launching the next dynamic chapter.
4.  **`FINAL_SUMMARY`**: Triggers when all chapters are successfully completed. Collects overall ratings and guides users into the memory preservation sequence.
5.  **`COMPLETED`**: Terminates the session, persists historical metadata, and updates the couple's progress indicators.

## 2. Key Methods & State Tracking

*   **`startJourneyFromBlueprint(blueprint)`**: Instantiates a fresh journey state, resetting progress markers, and launching the preparation stage.
*   **`advanceToNextChapter()`**: Transitions from the active game/chapter back into the journey's transition logic or summary page.
*   **`finishJourney()`**: Performs clean-up operations, terminating active foreground services or persistent caches, and signaling the navigation system to safely return.
*   **`activeJourneyState`**: A sovereign, reactive state variable utilized by Compose views to immediately render the correct UI sub-stage.
