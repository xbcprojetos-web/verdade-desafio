# Dynamic XP Engine Specifications

To reward exploration, honesty, and bravery, the refactored Verdade ou Desafio gameplay introduces a mathematical, multi-faceted XP formula tied directly to the sovereign `ExperienceBlueprint`.

## XP Calculation Formula

The total XP awarded per completed turn is computed using the following equation:

$$\text{EarnedXP} = (\text{BaseXP} \times \text{IntensityMultiplier}) + \text{StreakBonus} + \text{ThematicBonus}$$

### 1. Base XP
- **Truth (Verdade)**: 10 XP
- **Dare (Desafio)**: 20 XP (due to higher physical/mental effort)
- **Special/Chaos Event**: 30 XP

### 2. Intensity Multiplier
The intensity of the challenge acts as a multiplier:

$$\text{IntensityMultiplier} = 1.0 + (\text{Level} \times 0.2)$$

For example, a level 4 Dare yields:

$$20 \times (1.0 + 0.8) = 36 \text{ XP}$$

### 3. Streak Bonus
Consequential successful answers build a streak counter. Completing 3 or more turns without skipping yields:

$$\text{StreakBonus} = \min(\text{StreakCount} \times 5, 25 \text{ XP})$$

### 4. Thematic Bonus
If the player completes a challenge belonging to their active pack or matching the session's core `MoodType`, a flat **+15 XP Thematic Bonus** is added.

## Failure Penalty
If a player skips or clicks "Prenda / Arregou", they receive **0 XP** for that turn and their streak counter is reset to 0, encouraging genuine participation.
