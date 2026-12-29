# Auditoria Visual — Micro-Sprint 2.3-C (Novo Lobby e Sala de Espera)

Capturas automatizadas geradas via **Roborazzi** (`LobbyVisualAuditSprint23CScreenshotTest`) em viewport `Pixel8` (API 36), cobrindo exclusivamente os fluxos reconstruídos do **Lobby**, **modais de participante/convidado** e **Salas de Espera (Anfitrião e Convidado)**.

> **Nota de escopo:** Conforme diretriz do Micro-Sprint 2.3-C, a tela inicial (**Home**) **não** foi capturada nem alterada neste pacote visual. As 20 capturas históricas anteriores permanecem preservadas em `docs/screenshots-auditoria/`.

## Índice de Capturas

| # | Arquivo | Tela / Estado Auditado |
|---|---|---|
| 01 | `01_lobby_config_shared_device.png` | **Lobby Principal — 1 Celular Compartilhado** (Verdade ou Desafio · Modo Casal): cabeçalho limpo, seletor único de experiência, formato de participação e entrada estruturada. |
| 02 | `02_lobby_config_individual_lan.png` | **Lobby Principal — Cada Pessoa no Seu Celular (Wi-Fi Local)**: perfil próprio do Anfitrião, preferência explícita obrigatória e criação explícita de sala LAN (zero auto-criação). |
| 03 | `03_lobby_config_eu_nunca.png` | **Lobby Independente — Eu Nunca**: badge de jogo independente sem seletor de modo de Verdade ou Desafio, mantendo contrato e fluxo progressivo. |
| 04 | `04_lobby_participant_editor_dialog.png` | **Editor Estruturado de Participante**: apelido, avatar, gênero opcional (`Não informado` aceito) e preferência explícita de interação física. |
| 05 | `05_lobby_android_guest_join_modal.png` | **Modal de Entrada do Convidado Android**: abas QR/PIN sem menção enganosa a 4G/5G, perfil completo e seleção obrigatória de preferência antes de entrar. |
| 06 | `06_waiting_room_host_blocked.png` | **Sala de Espera do Anfitrião (Bloqueada)**: PIN, QR Code, lista com participante em `Perfil incompleto` e outro em `Reconectando...`, painel explícito de pendências e botão de iniciar bloqueado. |
| 07 | `07_waiting_room_host_ready.png` | **Sala de Espera do Anfitrião (Pronta)**: todos conectados, perfis completos e convidados com prontidão confirmada (`Pronto`), botão autoritativo liberado. |
| 08 | `08_waiting_room_guest_profile.png` | **Sala de Espera do Convidado Android**: resolução estrita por `myDeviceId`, cartão de perfil próprio com edição individual, badge de status dos participantes sem vazar preferências de terceiros e controle de prontidão. |
