# Playbook Sprint 75 — Experience First Pipeline

This playbook serves as the deployment and verification manual for the Platform Experience First runtime pipeline.

## 1. Quick Verification Steps

To ensure the sprint objectives are 100% completed, perform the following validation walkthrough inside the app:

1.  **Explorar Screen**: Navigate to the "Explorar" tab. Ensure only cohesive curated experiences are visible, and selecting one opens the preview.
2.  **Experience Preview**: Confirm that the preview displays comprehensive details ( emotional objective, structured duration, custom chapters count, potential games lists, and connectivity mode details).
3.  **Ambientação**: Click the "Conectar Agora" button. Verify that the preparation suggestions screen appears. Toggle checkboxes and confirm that the indicator counts progress dynamically (`"3 de 5 selecionadas"` up to `"Tudo pronto para começar ❤️"`).
4.  **Sequential Gameplay**: Play through the chapters. Verify that the `ExperienceJourneyEngine` correctly moves between active chapters and the transition screen.
5.  **Mandatory Summary Flow**: Finish the session. Complete the 3-step ritual:
    *   *Step 1*: Read session stats, enter a quick journal note, and click "Imortalizar Memória 💾".
    *   *Step 2*: Enjoy the glowing +XP celebration screen and click "Ver Linha do Tempo 📸".
    *   *Step 3*: Verify the memory card inside the previewed Timeline, and click "Retornar ao Painel Principal 🏠".

## 2. Structural Sign-Off

*   [x] No raw mini-games launched outside of blueprints.
*   [x] No skip/bypass buttons on the summary page.
*   [x] Complete integration of state indicators and optional labels on preparation checkboxes.
*   [x] Standardized `testTag` IDs added to interactive elements.
