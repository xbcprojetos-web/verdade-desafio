# Game Native Audit — Verdade ou Desafio (Sprint 74)

An exhaustive, high-fidelity audit has been executed on the existing Truth or Dare (Verdade ou Desafio) gameplay to map out all instances of legacy, standalone, or non-integrated patterns that bypass the Sovereign Context.

## 1. Deprecated Logic & Old Patterns
- **Manual Player Setup Dialog**: The screen contains a 3-step setup flow (`count`, `names`, `rules`) that is completely redundant and separate when a user has already configured their mode, players, and vibe on the unified **Experience Preview Screen**.
- **Static Content Selection**: Challenges and truths are retrieved via localized `ContentDirectorAI` routines that ignore the current `MoodType` and `RelationshipState` mapped inside the global `activeBlueprint`.
- **Predefined/Independent Round Limits**: The standard round counting and timing loop operate in isolation rather than mapping to the structured, dynamic chapters of the `activeBlueprint`.
- **Mock Player Generation**: Standard game instantiations inject hardcoded placeholders (e.g., "Você" and "Parceiro") with fixed colors instead of taking active participants and roles from the `activeBlueprint`.

## 2. Legacy Parameters & Configs
- **GameSessionConfig Parameters**: Fields like `sessionProfile`, `baseIntensity`, and `activePackIds` are processed as standalone strings inside the game. Under the Experience First platform, these should be fully driven by the dynamic `MoodType`, `fatigueAnalysis`, and `allowedPacks` of the sovereign `ExperienceBlueprint`.
- **Manually Selected Intensities**: The user is asked to select a manual intensity (1 to 5) which can cause sharp, non-calibrated jumps in experience pacing. Under the new model, intensity and emotional curve progressions must flow smoothly according to the blueprint's `emotionalProgression` timeline.

## 3. Ignored Sovereign Contexts
- **Physical vs. Remote Challenges**: The legacy engine serves the exact same physical challenges regardless of whether the couple is local or in a **LongDistance (Longa Distância)** relationship, leading to frustrating and impossible prompts (e.g., "beije o parceiro" in a remote session).
- **Group Intimacy Violations**: For group play, the engine can mistakenly serve highly private, sensual, or NSFW prompts that break the safety boundary of group environments. The game must respect the `SessionPrivacy` and `HumanContext` indicators of the blueprint (e.g., `LOCAL_GROUP`, `REMOTE_GROUP`).

## 4. Non-Native Subsystems
- **GameMasterAI (Narrator)**: Currently uses random greetings and turn-calling voice prompts that do not reflect the curated `narratorStyle` or active `mood` of the session.
- **ContentDirectorAI**: Curates and formats cards sequentially based on a hardcoded pattern list, ignoring the `fatigueAnalysis` and the structured emotional stages (Ice-breaker, Connection, Climax, Relaxation) of the active plan.

---

This audit serves as our precise development roadmap for Sprint 74. All standalone configs will be replaced by direct blueprint bindings.
