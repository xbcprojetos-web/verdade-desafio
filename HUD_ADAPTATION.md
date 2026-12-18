# HUD Adaptation — Adaptive Visual System

The user interface of the refactored Verdade ou Desafio gameplay dynamically morphs based on the active `ExperienceBlueprint`, adhering to SPRINT 74 visual polish and Material 3 design systems.

## Mood-Driven UI Schemes

| MoodType | Primary Color | Gradient Brush | Ambient Elements |
| :--- | :--- | :--- | :--- |
| **ROMANTIC** | `Color(0xFFF06292)` | Rose Pink to Crimson Gradient | Soft romantic heart particles & slow animations |
| **SENSUAL** | `Color(0xFF8E24AA)` | Violet to Deep Midnight Purple | Dark, mysterious cards with glowing magenta shadows |
| **CONNECT** | `Color(0xFF009688)` | Emerald Teal to Slate Gradient | Elegant cosmic slate layout focusing on text readability |
| **FUN** | `Color(0xFF00E5FF)` | Cyan to Electric Yellow Gradient | Vibrant, fast-paced neon flashes with flashy buttons |

## Structural HUD Variations

### 1. Remote (Distance) HUD
- Displays a prominent, glowing **Sintonia Virtual** status badge indicating that both players are synchronized.
- Adds an overlay text showing `"Aguardando resposta remota do parceiro..."` during active turns to prevent overlaps.

### 2. Group HUD
- Replaces the simple two-player header with a scrollable **Multiplayer Scoreboard** showing the XP count and level of each active participant.
- Introduces dynamic group voting buttons (`Completou`, `Mentiu`, `Arregou`) enabling the circle of friends to collectively judge and award points.
- Highlights the active player with a flashing golden border and renders a scrollable list of participants on the side for expanded screen profiles.
