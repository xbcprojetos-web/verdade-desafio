# Unified Navigation Pipeline

Duo Connect has officially evolved from an aggregate of mini-games into an intelligent experience platform. All interactions adhere to the single, centralized, non-parallel navigation pipeline defined in Sprint 73.

## Official Platform Pipeline
```
[Home V5 Screen]
       ↓
[Explorar Screen]
       ↓
[Experience Preview Screen]  <-- Setup details, mode, mood, duration
       ↓
[Experience Blueprint]       <-- Created dynamically by PlatformOrchestrator
       ↓
[Journey Screen]             <-- Managed by ExperienceJourneyEngine
       ↓  (Chapter 1, Chapter 2...)
[Game Adapter]               <-- Translates Blueprint to Legacy Mini-games
       ↓
[Active Mini-game / Play]    <-- Renders inside active chapter frame
       ↓
[Session Summary Screen]     <-- Cinematic stats, memory recording
       ↓
[Home V5 Screen]
```

## Security & State Constraints
- **Zero Parallel Entrypoints**: Old routes such as calling a mini-game directly or bypass buttons have been removed.
- **Persistent Session Protection**: Active session state is held in `SessionConstitution.activeSession` and can be resumed safely from the catalog.
- **Glassmorphic Theme**: Transitions between screen steps leverage immersive dark colors with a glassmorphic look.
