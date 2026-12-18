# HERO RECOMMENDATION TEST PLAN

This test plan ensures the **Hero Recommendation Card** and **Alternative Options** react seamlessly to user state and selection transitions without reloading delays.

## 1. Automated Visual Checks
- **Test Tag**: `hero_recommendation_card` must be present.
- **Title Layout**: Must show the plan's name in bold, high-contrast typography, accompanied by a pill showing the exact duration (e.g., "30 minutos").
- **Explanatory Bullets**: Must display 4 context bullets justifying the recommendation (e.g., "Vocês estão juntos", "É noite, horário ideal").
- **Click Behavior**: Clicking `hero_start_button` must launch the **Experience Preview Dialog** instantly.

## 2. Recommendation Switching Logic (Vibe Selection)
- **Step 1**: Open the app. Verify the default recommended plan is "Sintonia Profunda" (Connect / local).
- **Step 2**: Click the vibe choice card: `"🔥 Esquentar a noite"`.
- **Step 3**: Verify the Hero card instantly updates to "Noite de Desejos" or "Toque Sensual" (Sensual mood).
- **Step 4**: Verify that the alternative choices update dynamically to show lower-hierarchy plans aligned with intimacy and seduction.
