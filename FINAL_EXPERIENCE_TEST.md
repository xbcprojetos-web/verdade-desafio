# FINAL EXPERIENCE & STORYTELLING TEST PLAN

This plan validates the end-to-end flow of the Experience Player, including micro-storytelling load transitions and the cinematic summary on completion.

## 1. Micro-Storytelling Loading Transition
- **Trigger**: Click "Confirmar & Começar ❤️" on the preview dialog.
- **Verification Criteria**:
  - The loading overlay appears with a glowing, rich pink background.
  - Text shifts smoothly every 1.5 seconds through conversational micro-stories:
    1. *"Preparando a experiência..."*
    2. *"Escolhendo o melhor ritmo..."*
    3. *"Criando uma noite especial..."*
    4. *"Tudo pronto ❤️"*
  - High-fidelity visual transitions guarantee zero flicker.

## 2. Cinematic Completion Screen (O Retorno)
- **Trigger**: Reach the final module of the active experience and click **[ Concluir Noite ❤️ ]**.
- **Verification Criteria**:
  - The app displays the Cinematic Final Screen.
  - Shows dynamic titles: *"Noite Concluída!"* paired with celebratory subtitles *"Vocês deram mais um passo rumo à sintonia perfeita!"*
  - Generates beautiful Polaroid previews with statistics (e.g., *"30 minutos vivenciados"*, *"+15 XP acumulados"*).
  - Displays a text input box for notes: *"Gostaria de eternizar uma nota de amor sobre hoje?"*.
  - Clicking **[ Salvar no Álbum ]** saves the session memory, increments global statistics, and closes the player smoothly to return to the updated Home.
