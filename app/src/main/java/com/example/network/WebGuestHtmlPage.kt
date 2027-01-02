package com.example.network

/**
 * Página Web embutida (HTML/CSS/JS responsivo) servida pelo Host para convidados
 * em iPhone (Safari) e Android (Chrome) na mesma rede Wi-Fi.
 *
 * Recursos:
 * - Tela de Entrada com apelido, avatar, gênero e preferência explícita de interação.
 * - Modo Sala de Espera (lobby) separado da Tela de Partida Ao Vivo.
 * - Tela dedicada de Partida Ao Vivo (oculta config do lobby e exibe carta em destaque + escolhas do turno remoto).
 * - Reações flutuantes estilo Instagram Live (sobem com efeito temporário e desaparecem).
 * - Autenticação estrita via Bearer Token + encerramento determinístico (HTTP 410 / 401).
 */
object WebGuestHtmlPage {

    fun renderManifest(defaultPin: String): String {
        val safePin = defaultPin.filter { it.isDigit() }.take(4)
        val startUrl = if (safePin.length == 4) "/?pin=$safePin" else "/"
        return """
{
  "name": "Verdade ou Desafio",
  "short_name": "Verdade ou Desafio",
  "description": "Jogue Verdade ou Desafio ao vivo no seu celular.",
  "start_url": "$startUrl",
  "display": "standalone",
  "orientation": "portrait",
  "background_color": "#080712",
  "theme_color": "#140B24",
  "icons": [
    {
      "src": "/app-icon.svg",
      "sizes": "any",
      "type": "image/svg+xml",
      "purpose": "any maskable"
    }
  ]
}
        """.trimIndent()
    }

    fun renderAppIconSvg(): String {
        return """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#221042"/>
      <stop offset="55%" stop-color="#110922"/>
      <stop offset="100%" stop-color="#070610"/>
    </linearGradient>
    <linearGradient id="ring" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#ff2e5f"/>
      <stop offset="100%" stop-color="#9d4edd"/>
    </linearGradient>
  </defs>
  <rect width="512" height="512" rx="112" fill="url(#bg)"/>
  <circle cx="256" cy="256" r="186" fill="none" stroke="url(#ring)" stroke-width="24"/>
  <text x="256" y="308" text-anchor="middle" font-size="188">🔥</text>
</svg>
        """.trimIndent()
    }

    fun render(defaultPin: String): String {
        val safePin = defaultPin.filter { it.isDigit() }.take(4)
        return """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover" />
<meta name="theme-color" content="#140B24" />
<meta name="mobile-web-app-capable" content="yes" />
<meta name="apple-mobile-web-app-capable" content="yes" />
<meta name="apple-mobile-web-app-title" content="Verdade ou Desafio" />
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
<link rel="manifest" href="/manifest.webmanifest" />
<link rel="icon" type="image/svg+xml" href="/app-icon.svg" />
<link rel="apple-touch-icon" href="/app-icon.svg" />
<title>Verdade ou Desafio</title>
<style>
  :root {
    --bg: #080712;
    --bg-deep: #130b24;
    --card: #151426;
    --card-2: #1d1c34;
    --border: rgba(255, 255, 255, 0.11);
    --text: #f8fafc;
    --muted: #94a3b8;
    --red: #ff2e5f;
    --purple: #9d4edd;
    --cyan: #38bdf8;
    --gold: #facc15;
    --green: #22c55e;
    --orange: #f59e0b;
  }
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  html, body {
    margin: 0; padding: 0;
    background: radial-gradient(circle at top, #1f1238 0%, var(--bg) 62%);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, sans-serif;
    min-height: 100vh;
    min-height: 100dvh;
    overflow-x: hidden;
  }
  .wrap {
    max-width: 520px;
    margin: 0 auto;
    padding: calc(12px + env(safe-area-inset-top)) 14px calc(24px + env(safe-area-inset-bottom));
    min-height: 100dvh;
    display: flex;
    flex-direction: column;
  }
  .hidden { display: none !important; }
  .brand-header {
    display: flex; align-items: center; justify-content: space-between; gap: 10px;
    margin-bottom: 12px;
  }
  .brand { font-size: 17px; font-weight: 900; letter-spacing: 0.2px; }
  .pill {
    display: inline-flex; align-items: center; gap: 6px;
    padding: 5px 10px; border-radius: 999px; font-size: 11px; font-weight: 800;
    background: rgba(34, 197, 94, 0.14); color: var(--green); border: 1px solid rgba(34, 197, 94, 0.35);
    white-space: nowrap;
  }
  .pill.offline { background: rgba(255, 46, 95, 0.16); color: #ff6b8b; border-color: rgba(255, 46, 95, 0.4); }
  .pill.warn { background: rgba(245, 158, 11, 0.16); color: #fbbf24; border-color: rgba(245, 158, 11, 0.45); }
  .card {
    background: linear-gradient(165deg, rgba(255,255,255,0.04), rgba(255,255,255,0.01)), var(--card);
    border: 1px solid var(--border);
    border-radius: 20px;
    padding: 16px;
    margin-bottom: 12px;
    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.34);
  }
  .card-title { font-size: 15px; font-weight: 800; margin: 0 0 10px; display: flex; align-items: center; gap: 8px; }
  .muted { color: var(--muted); font-size: 13px; line-height: 1.45; }
  .label { display: block; font-size: 11px; font-weight: 800; color: var(--muted); margin: 10px 0 6px; text-transform: uppercase; letter-spacing: 0.6px; }
  input[type="text"], input[type="tel"], select {
    width: 100%; padding: 13px 14px; border-radius: 14px;
    border: 1px solid rgba(255,255,255,0.16);
    background: var(--card-2); color: var(--text); font-size: 16px; font-weight: 600;
    outline: none;
  }
  input:focus, select:focus { border-color: var(--cyan); }
  .avatar-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 8px; margin-top: 6px; }
  .avatar-btn {
    background: var(--card-2); border: 2px solid transparent; border-radius: 14px;
    min-height: 46px; font-size: 22px; cursor: pointer;
    display: flex; align-items: center; justify-content: center;
  }
  .avatar-btn.active { border-color: var(--cyan); background: rgba(56, 189, 248, 0.16); }
  .pref-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-top: 6px; }
  .pref-btn {
    background: var(--card-2); border: 1.5px solid rgba(255,255,255,0.14); border-radius: 14px;
    padding: 11px 10px; color: var(--text); font-size: 12px; font-weight: 800;
    text-align: left; cursor: pointer; min-height: 48px;
  }
  .pref-btn.active { border-color: var(--cyan); background: rgba(56, 189, 248, 0.18); }
  .live-table-strip {
    display: flex; gap: 8px; overflow-x: auto; padding: 2px 2px 6px;
    scrollbar-width: none; -webkit-overflow-scrolling: touch;
  }
  .live-table-strip::-webkit-scrollbar { display: none; }
  .table-chip {
    flex: 0 0 auto; display: inline-flex; align-items: center; gap: 7px;
    padding: 6px 10px; border-radius: 14px;
    background: rgba(22, 17, 41, 0.85); border: 1px solid rgba(255,255,255,0.09);
    font-size: 11px; font-weight: 800; color: var(--text);
  }
  .table-chip.turn {
    background: rgba(250, 204, 21, 0.16); border-color: rgba(250, 204, 21, 0.85);
    color: #fde047; box-shadow: 0 0 14px rgba(250, 204, 21, 0.25);
  }
  .table-chip.me { border-color: rgba(157, 78, 221, 0.7); }
  .pwa-tip {
    display: flex; align-items: center; justify-content: space-between; gap: 10px;
    padding: 10px 12px; border-radius: 14px; margin-bottom: 12px;
    background: rgba(157, 78, 221, 0.14); border: 1px solid rgba(157, 78, 221, 0.35);
    font-size: 11px; color: #e2e8f0; line-height: 1.35;
  }
  .pwa-tip button {
    background: transparent; border: none; color: #94a3b8; font-weight: 900;
    font-size: 14px; cursor: pointer; min-width: 32px; min-height: 32px;
  }
  .wheel-spin { display: inline-block; animation: spinSlow 3.6s linear infinite; }
  @keyframes spinSlow { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
  .btn {
    width: 100%; border: none; border-radius: 16px; padding: 15px 16px; min-height: 50px;
    font-size: 15px; font-weight: 900; cursor: pointer; color: #fff;
    transition: transform 0.1s ease, opacity 0.15s ease;
  }
  .btn:active { transform: scale(0.97); }
  .btn:disabled { opacity: 0.45; cursor: not-allowed; }
  .btn-primary { background: linear-gradient(135deg, var(--red), #b5179e); box-shadow: 0 8px 22px rgba(255, 46, 95, 0.32); }
  .btn-truth { background: linear-gradient(135deg, #0284c7, #2563eb); box-shadow: 0 8px 20px rgba(2, 132, 199, 0.32); }
  .btn-dare { background: linear-gradient(135deg, #ef4444, #e11d48); box-shadow: 0 8px 20px rgba(225, 29, 72, 0.32); }
  .btn-chaos { background: linear-gradient(135deg, #7c3aed, #c026d3); box-shadow: 0 8px 20px rgba(124, 58, 237, 0.32); }
  .btn-ready { background: linear-gradient(135deg, #16a34a, #22c55e); }
  .btn-wait { background: linear-gradient(135deg, #475569, #334155); }
  .btn-gold { background: linear-gradient(135deg, #f59e0b, #facc15); color: #111827; }
  .btn-danger { background: rgba(255, 46, 95, 0.14); color: #ff6b8b; border: 1px solid rgba(255, 46, 95, 0.4); }
  .btn-ghost { background: rgba(255, 255, 255, 0.08); color: var(--text); border: 1px solid rgba(255,255,255,0.14); }
  .btn-sm { padding: 10px 12px; min-height: 44px; font-size: 13px; border-radius: 12px; }
  .row { display: flex; gap: 10px; align-items: center; }
  .row-between { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
  .config-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-top: 8px; }
  .config-item { background: var(--card-2); border-radius: 12px; padding: 10px; }
  .config-k { font-size: 10px; color: var(--muted); text-transform: uppercase; font-weight: 800; }
  .config-v { font-size: 13px; font-weight: 800; margin-top: 3px; }
  .player-row {
    display: flex; align-items: center; justify-content: space-between;
    padding: 10px 12px; background: var(--card-2); border-radius: 14px; margin-bottom: 8px;
  }
  .player-left { display: flex; align-items: center; gap: 10px; }
  .player-av { font-size: 22px; }
  .player-name { font-size: 14px; font-weight: 800; }
  .player-role { font-size: 11px; color: var(--muted); }
  .badge { font-size: 11px; font-weight: 800; padding: 4px 9px; border-radius: 999px; }
  .badge-ok { background: rgba(34,197,94,0.18); color: var(--green); }
  .badge-wait { background: rgba(250,204,21,0.15); color: var(--gold); }
  .badge-warn { background: rgba(245,158,11,0.18); color: #fbbf24; }
  .countdown-banner {
    text-align: center; padding: 18px; border-radius: 18px;
    background: linear-gradient(135deg, rgba(255,46,95,0.28), rgba(157,78,221,0.34));
    border: 1px solid rgba(255,46,95,0.55); margin-bottom: 12px;
  }
  .countdown-num { font-size: 46px; font-weight: 900; color: var(--gold); line-height: 1; }
  .nudge-banner {
    background: rgba(250,204,21,0.16); border: 1px solid rgba(250,204,21,0.5);
    color: var(--gold); padding: 12px 14px; border-radius: 14px; font-size: 13px; font-weight: 800;
    margin-bottom: 12px;
  }

  /* ===== DEDICATED LIVE GAME SCREEN (HOST-STYLE UNIFIED LAYOUT) ===== */
  #liveGameModeView {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 10px;
    padding-bottom: calc(20px + env(safe-area-inset-bottom));
  }
  .live-topbar {
    display: flex; align-items: center; justify-content: space-between; gap: 6px;
    background: rgba(20, 14, 34, 0.92);
    border: 1px solid rgba(255,255,255,0.12);
    border-radius: 26px;
    padding: 8px 10px 8px 14px;
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.35);
  }
  .live-round-meta {
    display: flex; flex-direction: column; min-width: 0; flex: 1;
  }
  .live-pin-sub {
    font-size: 11px; font-weight: 700; color: var(--muted);
    white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  }
  .live-round-label {
    font-size: 14px; font-weight: 900; color: var(--text); line-height: 1.15;
    white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  }
  .live-hud-pills {
    display: flex; align-items: center; gap: 6px; flex-shrink: 0;
  }
  .live-player-pill {
    display: inline-flex; align-items: center; gap: 4px;
    padding: 5px 10px; border-radius: 999px;
    background: rgba(255, 46, 95, 0.14);
    border: 1px solid rgba(255, 46, 95, 0.45);
    color: #fff; font-size: 12px; font-weight: 800;
    max-width: 116px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  }
  .live-lvl-pill {
    display: inline-flex; align-items: center; gap: 3px;
    padding: 5px 9px; border-radius: 999px;
    background: rgba(250, 204, 21, 0.14);
    border: 1px solid rgba(250, 204, 21, 0.55);
    color: var(--gold); font-size: 11px; font-weight: 900;
    white-space: nowrap;
  }
  .live-exit-btn {
    background: rgba(255, 46, 95, 0.18);
    border: 1px solid rgba(255, 46, 95, 0.42);
    color: #ff6b8b;
    border-radius: 999px;
    min-width: 44px; min-height: 44px;
    font-size: 15px; font-weight: 900;
    cursor: pointer;
    display: inline-flex; align-items: center; justify-content: center;
  }
  .live-turn-banner {
    width: 100%;
    text-align: center;
    padding: 11px 16px;
    border-radius: 20px;
    font-size: 15px; font-weight: 900; letter-spacing: 0.2px;
    background: linear-gradient(135deg, rgba(157, 78, 221, 0.24), rgba(255, 46, 95, 0.18));
    border: 1.5px solid rgba(255, 46, 95, 0.65);
    color: #fff;
    box-shadow: 0 6px 20px rgba(255, 46, 95, 0.18);
  }
  .live-turn-banner.mine {
    background: linear-gradient(135deg, rgba(250, 204, 21, 0.22), rgba(255, 46, 95, 0.24));
    border-color: var(--gold);
    color: var(--gold);
    animation: pulseGlow 1.8s ease-in-out infinite;
  }
  .live-controls-strip {
    display: flex; align-items: center; justify-content: space-between; gap: 8px;
  }
  .ctrl-pill-btn {
    flex: 1;
    background: rgba(24, 18, 42, 0.88);
    border: 1.5px solid rgba(255,255,255,0.16);
    color: var(--text);
    border-radius: 999px;
    min-height: 44px;
    padding: 0 10px;
    font-size: 12px; font-weight: 800;
    cursor: pointer;
    display: inline-flex; align-items: center; justify-content: center; gap: 5px;
    white-space: nowrap;
  }
  .ctrl-pill-btn.active {
    background: rgba(157, 78, 221, 0.28);
    border-color: rgba(192, 132, 252, 0.85);
    color: #f5d0fe;
    box-shadow: 0 0 14px rgba(157, 78, 221, 0.35);
  }
  .ctrl-pill-btn.cyan {
    border-color: rgba(56, 189, 248, 0.55);
    color: #bae6fd;
  }
  .icon-pill-btn {
    background: rgba(255,255,255,0.08);
    border: 1px solid rgba(255,255,255,0.12);
    color: var(--text);
    border-radius: 12px;
    min-width: 44px; min-height: 44px;
    padding: 0 10px;
    font-size: 13px; font-weight: 800;
    cursor: pointer;
    display: inline-flex; align-items: center; justify-content: center; gap: 4px;
  }
  .live-hero-card {
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
    gap: 14px;
    background: radial-gradient(circle at top center, rgba(168, 30, 82, 0.26), rgba(18, 12, 30, 0.97) 68%);
    border: 1.5px solid rgba(255, 46, 95, 0.45);
    border-radius: 26px;
    padding: 18px 16px 20px;
    box-shadow: 0 18px 46px rgba(0, 0, 0, 0.5);
  }
  .live-hero-card.my-turn {
    background: radial-gradient(circle at top center, rgba(255, 46, 95, 0.32), rgba(22, 12, 34, 0.98) 70%);
    border-color: rgba(250, 204, 21, 0.78);
    box-shadow: 0 0 30px rgba(255, 46, 95, 0.26), 0 18px 46px rgba(0, 0, 0, 0.55);
  }
  .live-mode-bar {
    width: 100%;
    display: flex; align-items: center; justify-content: space-between; gap: 8px;
    background: rgba(255, 255, 255, 0.05);
    border: 1px solid rgba(255, 255, 255, 0.09);
    border-radius: 14px;
    padding: 8px 12px;
    font-size: 12px; font-weight: 800; color: #e2e8f0;
  }
  .live-dot-badge {
    display: inline-flex; align-items: center; gap: 5px;
    padding: 3px 8px; border-radius: 999px;
    background: rgba(34,197,94,0.18); color: var(--green);
    font-size: 10px; font-weight: 900; letter-spacing: 0.5px;
    flex-shrink: 0;
  }
  @keyframes pulseGlow {
    0%, 100% { transform: scale(1); box-shadow: 0 0 0 rgba(250,204,21,0); }
    50% { transform: scale(1.02); box-shadow: 0 0 16px rgba(250,204,21,0.35); }
  }
  .target-pill {
    font-size: 12px; font-weight: 800; color: var(--gold);
    background: rgba(250, 204, 21, 0.12);
    border: 1px solid rgba(250, 204, 21, 0.35);
    padding: 5px 12px; border-radius: 999px;
  }
  .choice-tag {
    font-size: 12px; font-weight: 900; letter-spacing: 1.4px; text-transform: uppercase;
    padding: 6px 14px; border-radius: 999px;
    background: rgba(56, 189, 248, 0.18); color: var(--cyan);
  }
  .choice-tag.dare { background: rgba(255, 46, 95, 0.22); color: #ff6b8b; }
  .choice-tag.chaos { background: rgba(192, 38, 211, 0.26); color: #e879f9; }
  .hero-prompt-box {
    width: 100%;
    background: rgba(0, 0, 0, 0.32);
    border: 1px solid rgba(255, 255, 255, 0.11);
    border-radius: 20px;
    padding: 20px 16px;
    font-size: 20px;
    font-weight: 900;
    line-height: 1.44;
    color: #fff;
    word-break: break-word;
  }
  .hero-subtext {
    font-size: 13px; color: var(--muted); max-width: 340px; line-height: 1.45;
  }
  .choice-actions-grid {
    width: 100%; display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 4px;
  }
  .timer-chip {
    font-size: 12px; font-weight: 800; color: #cbd5e1;
    background: rgba(255,255,255,0.08); padding: 6px 12px; border-radius: 999px;
  }

  /* ===== FLOATING TOGGLEABLE REACTION PILL (HOST-STYLE OVERLAY) ===== */
  .live-reaction-dock {
    position: fixed;
    left: 50%;
    transform: translateX(-50%);
    bottom: calc(14px + env(safe-area-inset-bottom));
    width: calc(100% - 28px);
    max-width: 440px;
    background: rgba(26, 17, 46, 0.92);
    backdrop-filter: blur(14px);
    -webkit-backdrop-filter: blur(14px);
    border: 1.5px solid rgba(157, 78, 221, 0.58);
    border-radius: 999px;
    padding: 6px 8px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 4px;
    z-index: 60;
    box-shadow: 0 12px 30px rgba(0, 0, 0, 0.52);
  }
  .react-btn {
    flex: 1;
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255,255,255,0.1);
    border-radius: 999px;
    min-width: 42px;
    min-height: 44px;
    font-size: 20px;
    cursor: pointer;
    display: flex; align-items: center; justify-content: center;
    transition: transform 0.1s ease, background 0.15s ease;
  }
  .react-btn:active { transform: scale(1.2); background: rgba(255, 46, 95, 0.28); }
  .react-close-btn {
    background: rgba(255, 255, 255, 0.12);
    border: none;
    color: #e2e8f0;
    border-radius: 999px;
    min-width: 44px; min-height: 44px;
    font-size: 14px; font-weight: 900;
    cursor: pointer;
    display: inline-flex; align-items: center; justify-content: center;
    flex-shrink: 0;
  }

  /* ===== INSTAGRAM-LIVE FLOATING REACTIONS LAYER ===== */
  #floatingReactionsLayer {
    position: fixed;
    inset: 0;
    pointer-events: none;
    overflow: hidden;
    z-index: 95;
  }
  .float-reaction {
    position: fixed;
    bottom: calc(78px + env(safe-area-inset-bottom));
    right: 18px;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 7px 12px;
    border-radius: 999px;
    background: rgba(18, 15, 34, 0.88);
    border: 1px solid rgba(255, 46, 95, 0.55);
    box-shadow: 0 8px 22px rgba(0, 0, 0, 0.45);
    color: #fff;
    font-size: 12px;
    font-weight: 800;
    will-change: transform, opacity;
    animation: liveFloatUp 4.5s linear forwards;
  }
  .float-reaction .fr-emoji { font-size: 22px; line-height: 1; }
  .float-reaction .fr-name { max-width: 110px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  @keyframes liveFloatUp {
    0% {
      opacity: 0;
      transform: translate(0px, 14px) scale(0.55);
    }
    9% {
      opacity: 1;
      transform: translate(var(--sway1, -10px), -28px) scale(1.1);
    }
    18% {
      opacity: 1;
      transform: translate(var(--sway1, -8px), -60px) scale(1.0);
    }
    50% {
      opacity: 1;
      transform: translate(var(--sway2, 14px), -175px) scale(0.98);
    }
    76% {
      opacity: 0.96;
      transform: translate(var(--sway3, -12px), -270px) scale(0.94);
    }
    100% {
      opacity: 0;
      transform: translate(var(--sway2, 10px), -360px) scale(0.86);
    }
  }

  /* ===== MODALS (PROFILE / ROOM ROSTER DURING LIVE GAME) ===== */
  .modal-backdrop {
    position: fixed; inset: 0;
    background: rgba(4, 4, 12, 0.78);
    backdrop-filter: blur(6px);
    -webkit-backdrop-filter: blur(6px);
    z-index: 120;
    display: flex; align-items: flex-end; justify-content: center;
    padding: 16px 12px calc(16px + env(safe-area-inset-bottom));
  }
  .modal-sheet {
    width: 100%; max-width: 500px; max-height: 84dvh; overflow-y: auto;
    background: var(--card); border: 1px solid rgba(255,255,255,0.14);
    border-radius: 24px; padding: 18px;
  }
  .secret-card {
    background: linear-gradient(155deg, rgba(250,204,21,0.18), rgba(255,46,95,0.18));
    border: 1.5px solid rgba(250,204,21,0.62);
  }
  .vote-opt {
    width: 100%; text-align: left; padding: 13px 14px; border-radius: 14px;
    background: var(--card-2); border: 1.5px solid rgba(255,255,255,0.12);
    color: var(--text); font-size: 14px; font-weight: 800; margin-bottom: 8px;
    cursor: pointer; display: flex; justify-content: space-between; align-items: center;
    min-height: 48px;
  }
  .vote-opt.selected { border-color: var(--cyan); background: rgba(56,189,248,0.18); }
  .toast {
    position: fixed; top: calc(14px + env(safe-area-inset-top)); left: 50%; transform: translateX(-50%);
    background: rgba(15, 23, 42, 0.96); border: 1px solid rgba(56,189,248,0.5);
    color: #fff; padding: 10px 16px; border-radius: 999px; font-size: 13px; font-weight: 800;
    z-index: 150; max-width: 92vw; text-align: center;
    box-shadow: 0 8px 24px rgba(0,0,0,0.45);
  }
  .error-msg { color: #ff6b8b; font-size: 13px; font-weight: 800; margin-top: 8px; }
</style>
</head>
<body>
<div class="wrap">
  <div id="globalHeader" class="brand-header">
    <div class="brand">🔥 Verdade ou Desafio</div>
    <div id="connPill" class="pill offline">● Desconectado</div>
  </div>

  <!-- JOIN VIEW -->
  <div id="joinView" class="card">
    <h2 class="card-title">📱 Entrar na Sala do Anfitrião</h2>
    <p class="muted" style="margin-top:0;">Conecte-se pelo navegador (iPhone ou Android) na mesma rede Wi-Fi para jogar do seu próprio celular.</p>

    <label class="label" for="pinInput">PIN da Sala (4 dígitos)</label>
    <input id="pinInput" type="tel" maxlength="4" inputmode="numeric" placeholder="Ex: 5671" value="$safePin" />

    <label class="label" for="nameInput">Seu Apelido</label>
    <input id="nameInput" type="text" maxlength="24" placeholder="Como quer aparecer no jogo?" />

    <label class="label">Escolha seu Avatar</label>
    <div id="avatarGrid" class="avatar-grid"></div>

    <label class="label" for="genderSelect">Seu Gênero</label>
    <select id="genderSelect">
      <option value="Não informado">Não informado</option>
      <option value="Feminino">Feminino</option>
      <option value="Masculino">Masculino</option>
      <option value="Outro">Outro</option>
    </select>

    <label class="label">Preferência de Interação Física (Obrigatória)</label>
    <div id="joinPrefGrid" class="pref-grid">
      <button type="button" class="pref-btn" data-pref="🟪" onclick="selectJoinPref('🟪')">🟪 Qualquer pessoa</button>
      <button type="button" class="pref-btn" data-pref="🟦" onclick="selectJoinPref('🟦')">🟦 Somente homens</button>
      <button type="button" class="pref-btn" data-pref="🟥" onclick="selectJoinPref('🟥')">🟥 Somente mulheres</button>
      <button type="button" class="pref-btn" data-pref="⚪" onclick="selectJoinPref('⚪')">⚪ Sem contato físico</button>
    </div>

    <div id="joinError" class="error-msg hidden"></div>
    <div style="margin-top:16px;">
      <button id="joinBtn" class="btn btn-primary" onclick="joinRoom()">Entrar na Sala 🚀</button>
    </div>
  </div>

  <!-- ROOM VIEW (SWITCHES CLEANLY BETWEEN LOBBY MODE AND LIVE GAME MODE) -->
  <div id="roomView" class="hidden" style="flex:1; display:flex; flex-direction:column;">
    <div id="countdownBanner" class="countdown-banner hidden">
      <div style="font-size:13px;font-weight:900;letter-spacing:1px;">PARTIDA INICIANDO EM</div>
      <div id="countdownNum" class="countdown-num">3</div>
    </div>

    <div id="nudgeBanner" class="nudge-banner hidden">
      🔔 O Anfitrião chamou você para confirmar "Estou Pronto"!
    </div>

    <div id="unstableBanner" class="nudge-banner hidden">
      ⚠️ Conexão instável com o Anfitrião. Tentando sincronizar...
    </div>

    <!-- ===================== 1. LOBBY MODE (PRE-GAME ONLY) ===================== -->
    <div id="lobbyModeView">
      <div class="card">
        <div class="row-between">
          <div>
            <div style="font-size:12px;color:var(--muted);font-weight:800;">SALA LOCAL</div>
            <div id="roomTitle" style="font-size:20px;font-weight:900;">Sala #----</div>
          </div>
          <div id="roomStateBadge" class="badge badge-wait">Aguardando</div>
        </div>
        <div class="config-grid">
          <div class="config-item"><div class="config-k">Pacote</div><div id="cfgPack" class="config-v">-</div></div>
          <div class="config-item"><div class="config-k">Intensidade</div><div id="cfgIntensity" class="config-v">-</div></div>
          <div class="config-item"><div class="config-k">Atmosfera</div><div id="cfgAtmos" class="config-v">-</div></div>
          <div class="config-item"><div class="config-k">Cronômetro</div><div id="cfgTimer" class="config-v">-</div></div>
        </div>
        <div style="margin-top:14px;">
          <button id="readyBtn" class="btn btn-ready" onclick="toggleReady()">✅ Estou Pronto!</button>
        </div>
      </div>

      <div class="card">
        <div class="row-between" style="margin-bottom:8px;">
          <h3 class="card-title" style="margin:0;">🛡️ Seu Perfil e Preferências</h3>
          <span id="profileStatusBadge" class="badge badge-ok">Completo</span>
        </div>
        <p class="muted" style="margin-top:0;font-size:12px;">Apenas você controla suas preferências pessoais.</p>
        <div class="row" style="gap:8px;margin-bottom:8px;">
          <input id="editNameInput" type="text" maxlength="24" placeholder="Seu apelido" />
          <select id="editGenderSelect" style="max-width:155px;">
            <option value="Não informado">Não informado</option>
            <option value="Feminino">Feminino</option>
            <option value="Masculino">Masculino</option>
            <option value="Outro">Outro</option>
          </select>
        </div>
        <div id="editPrefGrid" class="pref-grid">
          <button type="button" class="pref-btn" data-pref="🟪" onclick="selectEditPref('🟪')">🟪 Qualquer pessoa</button>
          <button type="button" class="pref-btn" data-pref="🟦" onclick="selectEditPref('🟦')">🟦 Somente homens</button>
          <button type="button" class="pref-btn" data-pref="🟥" onclick="selectEditPref('🟥')">🟥 Somente mulheres</button>
          <button type="button" class="pref-btn" data-pref="⚪" onclick="selectEditPref('⚪')">⚪ Sem contato físico</button>
        </div>
        <div style="margin-top:10px;">
          <button class="btn btn-wait btn-sm" onclick="saveProfile()">💾 Salvar Meu Perfil</button>
        </div>
      </div>

      <div class="card">
        <h3 class="card-title">👥 Participantes na Sala (<span id="playersCount">0</span>)</h3>
        <div id="playersList"></div>
        <button class="btn btn-danger btn-sm" style="margin-top:8px;" onclick="leaveRoom()">Sair da Sala</button>
      </div>
    </div>

    <!-- ===================== 2. DEDICATED LIVE GAME SCREEN (HOST-STYLE) ===================== -->
    <div id="liveGameModeView" class="hidden">
      <!-- COMPACT HOST-STYLE TOP HUD -->
      <div class="live-topbar">
        <div class="live-round-meta">
          <span id="livePinSubtitle" class="live-pin-sub">Verdade ou Desafio</span>
          <span id="liveRoundTitle" class="live-round-label">Rodada 1</span>
        </div>
        <div class="live-hud-pills">
          <span id="liveActivePlayerChip" class="live-player-pill">👤 Mesa</span>
          <span id="liveLevelChip" class="live-lvl-pill">⭐ Lvl 3</span>
          <button type="button" class="live-exit-btn" onclick="leaveRoom()" aria-label="Sair da Sala">↪</button>
        </div>
      </div>

      <!-- HOST-STYLE TURN BANNER -->
      <div id="liveTurnBadge" class="live-turn-banner">🎡 Girando a roleta na mesa...</div>

      <!-- SLIM HOST-STYLE ACTION STRIP -->
      <div class="live-controls-strip">
        <button id="toggleReactionsBtn" type="button" class="ctrl-pill-btn" onclick="toggleReactionDock()">💬 Reações</button>
        <button type="button" class="ctrl-pill-btn" onclick="openSheet('roster')" aria-label="Participantes">
          👥 Mesa (<span id="livePlayersBadge">0</span>)
        </button>
        <button type="button" class="ctrl-pill-btn cyan" onclick="openSheet('profile')" aria-label="Perfil">
          👤 Perfil
        </button>
      </div>

      <!-- HERO GAME TABLE SURFACE -->
      <div id="liveHeroCard" class="live-hero-card">
        <div class="live-mode-bar">
          <span id="liveModeHeader">Partida ao Vivo</span>
          <span id="liveConnDot" class="live-dot-badge">● AO VIVO</span>
        </div>
        <div id="liveTargetBadge" class="target-pill hidden">🎯 Alvo: ...</div>

        <!-- PHASE: SELECTING PLAYER -->
        <div id="phaseSelectingBox" class="hidden" style="width:100%;padding:12px 0;">
          <div style="font-size:44px;margin-bottom:10px;"><span class="wheel-spin">🎡</span></div>
          <div style="font-size:20px;font-weight:900;margin-bottom:6px;">Girando a roleta na mesa...</div>
          <div class="hero-subtext" style="margin:0 auto;">Aguarde o sorteio do próximo jogador. A rodada aparece aqui ao vivo!</div>
        </div>

        <!-- PHASE: CONTENT SELECTION (MY TURN) -->
        <div id="phaseMyChoiceBox" class="hidden" style="width:100%;">
          <div style="font-size:21px;font-weight:900;margin-bottom:6px;">Escolha no seu celular!</div>
          <div class="hero-subtext" style="margin:0 auto 14px;">Sua escolha sincroniza instantaneamente com o Anfitrião e toda a sala.</div>
          <div class="choice-actions-grid">
            <button id="chooseTruthBtn" type="button" class="btn btn-truth" onclick="sendTurnAction('SELECT_TRUTH')">💭 VERDADE</button>
            <button id="chooseDareBtn" type="button" class="btn btn-dare" onclick="sendTurnAction('SELECT_DARE')">⚡ DESAFIO</button>
          </div>
          <div style="margin-top:10px;">
            <button id="chooseChaosBtn" type="button" class="btn btn-chaos btn-sm" onclick="sendTurnAction('SELECT_CHAOS')">🌪️ MODO CAOS</button>
          </div>
        </div>

        <!-- PHASE: CONTENT SELECTION (OTHER PLAYER'S TURN) -->
        <div id="phaseWaitingChoiceBox" class="hidden" style="width:100%;padding:10px 0;">
          <div style="font-size:40px;margin-bottom:8px;">🃏</div>
          <div id="waitingChoiceText" style="font-size:18px;font-weight:900;margin-bottom:6px;">Escolhendo carta...</div>
          <div class="hero-subtext" style="margin:0 auto;">Toque em 💬 Reações acima para mandar emojis ao vivo enquanto aguarda!</div>
        </div>

        <!-- PHASE: ACTIVE CARD (PRESENTATION / PLAYER_ACTION) -->
        <div id="phaseActiveCardBox" class="hidden" style="width:100%; display:flex; flex-direction:column; align-items:center; gap:12px;">
          <div id="liveChoiceTag" class="choice-tag">🔥 CARTA DA RODADA</div>
          <div id="liveCardText" class="hero-prompt-box"></div>
          <div id="liveTimerChip" class="timer-chip hidden">⏱️ 60s</div>

          <!-- My turn: Accept card -->
          <div id="myAcceptActionBox" class="hidden" style="width:100%;">
            <button type="button" class="btn btn-primary" onclick="sendTurnAction('ACCEPT_CARD')">⚡ ACEITAR E EXECUTAR</button>
          </div>

          <!-- My turn: Complete / Forfeit -->
          <div id="myExecuteActionsBox" class="hidden choice-actions-grid">
            <button type="button" class="btn btn-ready" onclick="sendTurnAction('COMPLETE_TURN')">✅ CUMPRIDO</button>
            <button type="button" class="btn btn-danger" onclick="sendTurnAction('FORFEIT_TURN')">🚫 RECUSAR</button>
          </div>
        </div>
      </div>

      <!-- SECRET CARD (STRICTLY AUTHORIZED) -->
      <div id="secretBox" class="card secret-card hidden">
        <div style="font-size:12px;font-weight:900;color:var(--gold);letter-spacing:1px;">🤫 CARTA SECRETA PRIVADA</div>
        <div id="secretTitle" style="font-size:18px;font-weight:900;margin:6px 0;"></div>
        <div id="secretText" style="font-size:15px;line-height:1.45;margin-bottom:14px;"></div>
        <div class="row">
          <button class="btn btn-gold btn-sm" onclick="completeSecret()">✅ Cumprir Missão</button>
          <button class="btn btn-wait btn-sm" onclick="revealSecret()">🔓 Revelar à Sala</button>
        </div>
      </div>

      <!-- LIVE VOTING -->
      <div id="votingBox" class="card hidden">
        <h3 class="card-title">🗳️ Votação ao Vivo</h3>
        <div id="voteQuestion" style="font-size:15px;font-weight:800;margin-bottom:10px;"></div>
        <div id="voteOptions"></div>
        <div id="voteStatus" class="muted"></div>
      </div>

      <!-- INLINE TABLE PLAYERS STRIP (NON-FIXED, FULL NAMES) -->
      <div id="liveTableStrip" class="live-table-strip" aria-label="Participantes na mesa"></div>

      <!-- TOGGLEABLE FLOATING REACTION PILL (HIDDEN BY DEFAULT) -->
      <div id="liveReactionDock" class="live-reaction-dock hidden" role="toolbar" aria-label="Reações ao vivo">
        <button type="button" class="react-btn" onclick="sendReaction('😂')" aria-label="Risada">😂</button>
        <button type="button" class="react-btn" onclick="sendReaction('😱')" aria-label="Choque">😱</button>
        <button type="button" class="react-btn" onclick="sendReaction('👏')" aria-label="Aplausos">👏</button>
        <button type="button" class="react-btn" onclick="sendReaction('🔥')" aria-label="Fogo">🔥</button>
        <button type="button" class="react-btn" onclick="sendReaction('❤️')" aria-label="Coração">❤️</button>
        <button type="button" class="react-btn" onclick="sendReaction('🥳')" aria-label="Festa">🥳</button>
        <button type="button" class="react-close-btn" onclick="setReactionDockVisible(false)" aria-label="Fechar reações">✕</button>
      </div>
    </div>
  </div>
</div>

<!-- INSTAGRAM-LIVE FLOATING REACTIONS LAYER -->
<div id="floatingReactionsLayer" aria-hidden="true"></div>

<!-- LIVE GAME MODAL SHEET (ROSTER / PROFILE) -->
<div id="sheetBackdrop" class="modal-backdrop hidden" onclick="if(event.target===this) closeSheet()">
  <div class="modal-sheet">
    <div class="row-between" style="margin-bottom:12px;">
      <h3 id="sheetTitle" class="card-title" style="margin:0;">Sala</h3>
      <button type="button" class="icon-pill-btn" onclick="closeSheet()" aria-label="Fechar">✕</button>
    </div>
    <div id="sheetRosterBody" class="hidden">
      <div id="sheetPlayersList"></div>
      <button type="button" class="btn btn-danger btn-sm" style="margin-top:10px;" onclick="closeSheet(); leaveRoom();">Sair da Sala</button>
    </div>
    <div id="sheetProfileBody" class="hidden">
      <p class="muted" style="margin-top:0;font-size:12px;">Atualize seu apelido ou preferência pessoal.</p>
      <div class="row" style="gap:8px;margin-bottom:8px;">
        <input id="sheetNameInput" type="text" maxlength="24" placeholder="Seu apelido" />
        <select id="sheetGenderSelect" style="max-width:155px;">
          <option value="Não informado">Não informado</option>
          <option value="Feminino">Feminino</option>
          <option value="Masculino">Masculino</option>
          <option value="Outro">Outro</option>
        </select>
      </div>
      <div id="sheetPrefGrid" class="pref-grid">
        <button type="button" class="pref-btn" data-pref="🟪" onclick="selectSheetPref('🟪')">🟪 Qualquer pessoa</button>
        <button type="button" class="pref-btn" data-pref="🟦" onclick="selectSheetPref('🟦')">🟦 Somente homens</button>
        <button type="button" class="pref-btn" data-pref="🟥" onclick="selectSheetPref('🟥')">🟥 Somente mulheres</button>
        <button type="button" class="pref-btn" data-pref="⚪" onclick="selectSheetPref('⚪')">⚪ Sem contato físico</button>
      </div>
      <div style="margin-top:12px;">
        <button type="button" class="btn btn-primary btn-sm" onclick="saveProfileFromSheet()">💾 Salvar Perfil</button>
      </div>
    </div>
  </div>
</div>

<div id="toast" class="toast hidden"></div>

<script>
const AVATARS = ['😎','🔥','😈','💖','🥂','👑','🦊','🎯','💃','🕺','⚡','🌶️'];
const EXPLICIT_PREFS = ['🟪','🟦','🟥','⚪'];
const POLL_INTERVAL_MS = 850;
const REQUEST_TIMEOUT_MS = 4000;
const MAX_CONSECUTIVE_FAILURES = 8;

let selectedAvatar = AVATARS[0];
let joinPhysicalPreference = '';
let editPhysicalPreference = '';
let deviceId = '';
let mySessionToken = '';
let activeRoomPin = '';
let activeRoomInstanceId = '';
let myDisplayName = '';
let pollTimer = null;
let activePollController = null;
let lastState = null;
let currentSecretCardId = null;
let consecutiveFailures = 0;
let profileHydrated = false;
let isSendingTurnAction = false;
let isReactionDockOpen = false;

// Floating reactions deduplication state
const seenReactionIds = new Set();
let hasSeededInitialReactions = false;
let localPendingEchoes = [];

(function init() {
  const params = new URLSearchParams(window.location.search);
  const pinParam = params.get('pin');
  if (pinParam && /^\d{4}$/.test(pinParam)) {
    document.getElementById('pinInput').value = pinParam;
  }

  const grid = document.getElementById('avatarGrid');
  AVATARS.forEach((av) => {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'avatar-btn' + (av === selectedAvatar ? ' active' : '');
    b.textContent = av;
    b.onclick = () => {
      selectedAvatar = av;
      document.querySelectorAll('.avatar-btn').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
    };
    grid.appendChild(b);
  });
})();

function selectJoinPref(pref) {
  joinPhysicalPreference = pref;
  document.querySelectorAll('#joinPrefGrid .pref-btn').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.pref === pref);
  });
}

function selectEditPref(pref) {
  editPhysicalPreference = pref;
  document.querySelectorAll('#editPrefGrid .pref-btn').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.pref === pref);
  });
  document.querySelectorAll('#sheetPrefGrid .pref-btn').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.pref === pref);
  });
}

function selectSheetPref(pref) {
  selectEditPref(pref);
}

function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.classList.remove('hidden');
  clearTimeout(window.__toastTimer);
  window.__toastTimer = setTimeout(() => el.classList.add('hidden'), 2400);
}

function showJoinError(msg) {
  const el = document.getElementById('joinError');
  if (!msg) { el.classList.add('hidden'); return; }
  el.textContent = msg;
  el.classList.remove('hidden');
}

function authHeaders() {
  const h = { 'Content-Type': 'application/json' };
  if (mySessionToken) h['Authorization'] = 'Bearer ' + mySessionToken;
  return h;
}

function setConnStatus(state, text) {
  const pill = document.getElementById('connPill');
  pill.className = 'pill' + (state === 'ok' ? '' : state === 'warn' ? ' warn' : ' offline');
  pill.textContent = text;
  const liveDot = document.getElementById('liveConnDot');
  if (liveDot) {
    liveDot.textContent = state === 'ok' ? '● AO VIVO' : state === 'warn' ? '● RECONECTANDO' : '● OFFLINE';
    liveDot.style.color = state === 'ok' ? 'var(--green)' : state === 'warn' ? '#fbbf24' : '#ff6b8b';
  }
}

async function fetchWithTimeout(url, options) {
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    return await fetch(url, Object.assign({}, options, { signal: controller.signal }));
  } finally {
    clearTimeout(timeoutId);
  }
}

async function apiPost(path, payload) {
  if (!mySessionToken) {
    return { ok: false, terminal: true };
  }
  const res = await fetchWithTimeout(path, {
    method: 'POST',
    headers: authHeaders(),
    body: JSON.stringify(payload || {})
  });
  const data = await res.json().catch(() => ({}));
  if (res.status === 410 || data.roomState === 'ENDED') {
    terminateLocalSession('A sala foi encerrada pelo Anfitrião.');
    return { ok: false, terminal: true, data };
  }
  if (res.status === 401) {
    terminateLocalSession('Sua sessão expirou ou foi removida pelo Anfitrião.');
    return { ok: false, terminal: true, data };
  }
  return { ok: res.ok, data };
}

function stopPolling() {
  if (pollTimer !== null) {
    clearInterval(pollTimer);
    pollTimer = null;
  }
  if (activePollController) {
    try { activePollController.abort(); } catch (e) {}
    activePollController = null;
  }
}

function wipePrivateUiState() {
  currentSecretCardId = null;
  lastState = null;
  profileHydrated = false;
  hasSeededInitialReactions = false;
  seenReactionIds.clear();
  localPendingEchoes = [];
  setReactionDockVisible(false);
  closeSheet();
  document.getElementById('secretBox').classList.add('hidden');
  document.getElementById('secretTitle').textContent = 'Missão Secreta';
  document.getElementById('secretText').textContent = '';
  document.getElementById('votingBox').classList.add('hidden');
  document.getElementById('voteOptions').innerHTML = '';
  document.getElementById('liveCardText').textContent = '';
  document.getElementById('playersList').innerHTML = '';
  document.getElementById('sheetPlayersList').innerHTML = '';
  const layer = document.getElementById('floatingReactionsLayer');
  if (layer) layer.innerHTML = '';
  document.getElementById('countdownBanner').classList.add('hidden');
  document.getElementById('nudgeBanner').classList.add('hidden');
  document.getElementById('unstableBanner').classList.add('hidden');
}

function terminateLocalSession(reason) {
  stopPolling();
  deviceId = '';
  mySessionToken = '';
  activeRoomPin = '';
  activeRoomInstanceId = '';
  consecutiveFailures = 0;
  wipePrivateUiState();
  document.getElementById('globalHeader').classList.remove('hidden');
  document.getElementById('liveGameModeView').classList.add('hidden');
  document.getElementById('lobbyModeView').classList.remove('hidden');
  document.getElementById('roomView').classList.add('hidden');
  document.getElementById('joinView').classList.remove('hidden');
  setConnStatus('offline', '● Desconectado');
  if (reason) {
    showJoinError(reason);
    showToast(reason);
  }
}

async function joinRoom() {
  const pin = (document.getElementById('pinInput').value || '').trim();
  const name = (document.getElementById('nameInput').value || '').trim();
  const gender = document.getElementById('genderSelect').value || 'Não informado';
  if (!/^\d{4}$/.test(pin)) { showJoinError('Digite um PIN válido de 4 dígitos.'); return; }
  if (!name) { showJoinError('Digite seu apelido para entrar na sala.'); return; }
  if (!EXPLICIT_PREFS.includes(joinPhysicalPreference)) {
    showJoinError('Escolha sua preferência de interação física para continuar.');
    return;
  }

  showJoinError('');
  const btn = document.getElementById('joinBtn');
  btn.disabled = true;
  btn.textContent = 'Conectando...';

  try {
    const res = await fetchWithTimeout('/api/join', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        pin,
        name,
        avatar: selectedAvatar,
        gender,
        physicalPreference: joinPhysicalPreference
      })
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok || !data.ok) {
      showJoinError(data.error || 'Não foi possível entrar na sala.');
      return;
    }
    deviceId = data.deviceId;
    mySessionToken = data.sessionToken;
    activeRoomPin = data.roomCode || pin;
    activeRoomInstanceId = data.roomInstanceId || '';
    myDisplayName = name;
    consecutiveFailures = 0;
    profileHydrated = false;
    hasSeededInitialReactions = false;
    seenReactionIds.clear();
    enterRoomUi();
    startPolling();
    showToast('Conectado à Sala #' + activeRoomPin + '!');
  } catch (e) {
    showJoinError('Falha de rede. Confirme se está no mesmo Wi-Fi do Anfitrião.');
  } finally {
    btn.disabled = false;
    btn.textContent = 'Entrar na Sala 🚀';
  }
}

function enterRoomUi() {
  document.getElementById('joinView').classList.add('hidden');
  document.getElementById('roomView').classList.remove('hidden');
  setConnStatus('ok', '● Conectado');
}

function startPolling() {
  stopPolling();
  fetchState();
  pollTimer = setInterval(fetchState, POLL_INTERVAL_MS);
}

async function fetchState() {
  if (!mySessionToken) {
    stopPolling();
    return;
  }
  if (activePollController) {
    try { activePollController.abort(); } catch (e) {}
  }
  const controller = new AbortController();
  activePollController = controller;
  const timeoutId = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const res = await fetch('/api/state', {
      headers: authHeaders(),
      cache: 'no-store',
      signal: controller.signal
    });
    if (res.status === 410) {
      terminateLocalSession('A sala foi encerrada pelo Anfitrião.');
      return;
    }
    if (res.status === 401 || res.status === 403) {
      terminateLocalSession('Sua sessão foi desconectada ou removida pelo Anfitrião.');
      return;
    }
    if (!res.ok) throw new Error('HTTP ' + res.status);
    const session = await res.json();
    const recoveredFromInstability = consecutiveFailures >= 2;
    consecutiveFailures = 0;
    document.getElementById('unstableBanner').classList.add('hidden');
    setConnStatus('ok', '● Conectado');

    if (session.roomState === 'ENDED' || session.roomState === 'HOST_TIMEOUT') {
      terminateLocalSession('A sala foi encerrada pelo Anfitrião.');
      return;
    }
    if (activeRoomInstanceId && session.roomInstanceId && session.roomInstanceId !== activeRoomInstanceId) {
      terminateLocalSession('Esta sala foi reiniciada pelo Anfitrião.');
      return;
    }
    const me = session.myProfile || (session.devices || []).find(d => d.id === deviceId);
    if (!me) {
      terminateLocalSession('Você não está mais conectado a esta sala.');
      return;
    }
    if (recoveredFromInstability && session.roomState !== 'GAME_IN_PROGRESS' && !me.isReady) {
      showToast('Conexão restabelecida. Confirme "Estou Pronto" novamente.');
    }
    lastState = session;
    renderSession(session, me);
  } catch (e) {
    if (!mySessionToken) return;
    consecutiveFailures++;
    if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
      terminateLocalSession('Conexão perdida com o Anfitrião. Entre novamente na sala.');
      return;
    }
    if (consecutiveFailures >= 2) {
      document.getElementById('unstableBanner').classList.remove('hidden');
      setConnStatus('warn', '● Reconectando...');
    }
  } finally {
    clearTimeout(timeoutId);
    if (activePollController === controller) {
      activePollController = null;
    }
  }
}

function renderSession(s, me) {
  const snap = s.snapshot || {};
  const inGame = s.roomState === 'GAME_IN_PROGRESS';

  // Switch cleanly between Lobby Mode and Dedicated Live Game Mode
  document.getElementById('globalHeader').classList.toggle('hidden', inGame);
  document.getElementById('lobbyModeView').classList.toggle('hidden', inGame);
  document.getElementById('liveGameModeView').classList.toggle('hidden', !inGame);

  // Hydrate own profile fields once
  if (!profileHydrated) {
    document.getElementById('editNameInput').value = me.name || '';
    document.getElementById('editGenderSelect').value = me.gender || 'Não informado';
    document.getElementById('sheetNameInput').value = me.name || '';
    document.getElementById('sheetGenderSelect').value = me.gender || 'Não informado';
    selectEditPref(me.physicalPreference || '');
    profileHydrated = true;
  }

  // Countdown Banner
  const cd = snap.countdownSeconds || 0;
  const cdBanner = document.getElementById('countdownBanner');
  if (cd > 0 && !inGame) {
    cdBanner.classList.remove('hidden');
    document.getElementById('countdownNum').textContent = String(cd);
  } else {
    cdBanner.classList.add('hidden');
  }

  // Nudge Banner
  const nudgeBanner = document.getElementById('nudgeBanner');
  if (!inGame && s.latestNudgeTimestamp > 0 && (!s.latestNudgeDeviceId || s.latestNudgeDeviceId === deviceId) && !me.isReady) {
    nudgeBanner.classList.remove('hidden');
  } else {
    nudgeBanner.classList.add('hidden');
  }

  const devices = s.devices || [];
  document.getElementById('playersCount').textContent = String(devices.length);
  document.getElementById('livePlayersBadge').textContent = String(devices.length);

  if (!inGame) {
    renderLobbyMode(s, me, snap, devices);
  } else {
    renderLiveGameMode(s, me, snap, devices);
  }

  // Floating Reactions (Instagram-Live style, works in both Lobby & Live Game!)
  processIncomingReactions(s.activeReactions || []);
}

function renderLobbyMode(s, me, snap, devices) {
  document.getElementById('roomTitle').textContent = 'Sala #' + (s.roomCode || activeRoomPin);
  document.getElementById('cfgPack').textContent = snap.selectedPack || '-';
  document.getElementById('cfgIntensity').textContent = 'Nível ' + (snap.intensityLevel || 3);
  document.getElementById('cfgAtmos').textContent = snap.atmosphereTheme || '-';
  document.getElementById('cfgTimer').textContent = (snap.timeLimitSeconds || 0) > 0 ? (snap.timeLimitSeconds + 's') : 'Sem limite';

  const stateBadge = document.getElementById('roomStateBadge');
  if (s.roomState === 'READY_TO_START') {
    stateBadge.className = 'badge badge-ok';
    stateBadge.textContent = 'Todos Prontos';
  } else {
    stateBadge.className = 'badge badge-wait';
    stateBadge.textContent = 'Aguardando';
  }

  const profBadge = document.getElementById('profileStatusBadge');
  const isComplete = Boolean(me.isProfileComplete);
  profBadge.className = isComplete ? 'badge badge-ok' : 'badge badge-warn';
  profBadge.textContent = isComplete ? 'Completo' : 'Incompleto';

  const readyBtn = document.getElementById('readyBtn');
  if (me.isReady) {
    readyBtn.className = 'btn btn-wait';
    readyBtn.textContent = '🟢 Você está Pronto! (Toque para cancelar)';
    readyBtn.disabled = false;
  } else if (!isComplete) {
    readyBtn.className = 'btn btn-wait';
    readyBtn.textContent = '⚠️ Escolha sua preferência para ficar pronto';
    readyBtn.disabled = true;
  } else {
    readyBtn.className = 'btn btn-ready';
    readyBtn.textContent = '✅ Estou Pronto!';
    readyBtn.disabled = false;
  }

  renderRosterInto(document.getElementById('playersList'), devices, false);
}

function setReactionDockVisible(visible) {
  isReactionDockOpen = Boolean(visible);
  const dock = document.getElementById('liveReactionDock');
  if (dock) dock.classList.toggle('hidden', !isReactionDockOpen);
  const btn = document.getElementById('toggleReactionsBtn');
  if (btn) {
    btn.classList.toggle('active', isReactionDockOpen);
    btn.textContent = isReactionDockOpen ? '💬 Reações ON' : '💬 Reações';
  }
}

function toggleReactionDock() {
  setReactionDockVisible(!isReactionDockOpen);
}

function renderLiveGameMode(s, me, snap, devices) {
  const roundNum = snap.currentRoundNumber || 1;
  const roomPin = s.roomCode || activeRoomPin;
  const pinSub = document.getElementById('livePinSubtitle');
  if (pinSub) pinSub.textContent = 'Verdade ou Desafio · #' + roomPin;
  document.getElementById('liveRoundTitle').textContent = 'Rodada ' + roundNum;

  const phase = (s.currentTurnPhase || '').toUpperCase();
  const cardText = (s.currentCardText || '').trim();
  const turnName = (s.currentTurnPlayerName || '').trim();
  const turnDevId = (s.currentTurnDeviceId || '').trim();
  const isSpinningRoulette = phase === 'SELECTING_PLAYER' || (!turnName && !cardText);
  const isMyTurn = !isSpinningRoulette && (
    (turnDevId && turnDevId === deviceId) ||
    (!turnDevId && turnName && me.name && turnName.toLowerCase() === me.name.toLowerCase())
  );

  const playerChip = document.getElementById('liveActivePlayerChip');
  if (playerChip) playerChip.textContent = '👤 ' + (turnName || me.name || 'Mesa');
  const lvlChip = document.getElementById('liveLevelChip');
  if (lvlChip) lvlChip.textContent = '⭐ Lvl ' + (snap.intensityLevel || 3);
  const modeHeader = document.getElementById('liveModeHeader');
  if (modeHeader) {
    const packLabel = snap.selectedPack || 'Partida ao Vivo';
    const atmosLabel = snap.atmosphereTheme || '';
    modeHeader.textContent = atmosLabel ? (packLabel + ' · ' + atmosLabel) : packLabel;
  }

  // Render live table roster strip (full names, no truncation)
  const tableStrip = document.getElementById('liveTableStrip');
  if (tableStrip) {
    tableStrip.innerHTML = '';
    devices.forEach(d => {
      const chip = document.createElement('div');
      const isTurn = !isSpinningRoulette && (
        (turnDevId && d.id === turnDevId) ||
        (!turnDevId && turnName && d.name && d.name.toLowerCase() === turnName.toLowerCase())
      );
      chip.className = 'table-chip' + (isTurn ? ' turn' : '') + (d.id === deviceId ? ' me' : '');
      const av = document.createElement('span');
      av.textContent = d.avatarEmoji || '😎';
      const label = document.createElement('span');
      label.textContent = (d.name || 'Jogador') + (d.id === deviceId ? ' (Você)' : '') + (isTurn ? ' 🎯' : '');
      chip.appendChild(av);
      chip.appendChild(label);
      tableStrip.appendChild(chip);
    });
  }

  const heroCard = document.getElementById('liveHeroCard');
  heroCard.classList.toggle('my-turn', Boolean(isMyTurn));

  const turnBadge = document.getElementById('liveTurnBadge');
  turnBadge.className = isMyTurn ? 'live-turn-banner mine' : 'live-turn-banner';
  turnBadge.textContent = isSpinningRoulette
    ? '🎡 Girando a roleta na mesa...'
    : (isMyTurn ? '✨ É a sua vez!' : (turnName ? ('🎯 É a vez de ' + turnName + '!') : '🎡 Preparando rodada...'));

  const targetBadge = document.getElementById('liveTargetBadge');
  if (!isSpinningRoulette && cardText && s.currentTargetPlayerName) {
    targetBadge.textContent = '🎯 Alvo da rodada: ' + s.currentTargetPlayerName;
    targetBadge.classList.remove('hidden');
  } else {
    targetBadge.classList.add('hidden');
  }

  const choiceType = (s.currentTurnChoiceType || '').toLowerCase();

  const phaseSelecting = document.getElementById('phaseSelectingBox');
  const phaseMyChoice = document.getElementById('phaseMyChoiceBox');
  const phaseWaitingChoice = document.getElementById('phaseWaitingChoiceBox');
  const phaseActiveCard = document.getElementById('phaseActiveCardBox');

  phaseSelecting.classList.add('hidden');
  phaseMyChoice.classList.add('hidden');
  phaseWaitingChoice.classList.add('hidden');
  phaseActiveCard.classList.add('hidden');

  if (phase === 'CONTENT_SELECTION' && isMyTurn) {
    phaseMyChoice.classList.remove('hidden');
    const truthBtn = document.getElementById('chooseTruthBtn');
    const dareBtn = document.getElementById('chooseDareBtn');
    const chaosBtn = document.getElementById('chooseChaosBtn');
    truthBtn.disabled = Boolean(s.isTruthLockedForTurn) || isSendingTurnAction;
    truthBtn.textContent = s.isTruthLockedForTurn ? '🔒 Verdade' : '💭 VERDADE';
    dareBtn.disabled = Boolean(s.isDareLockedForTurn) || isSendingTurnAction;
    dareBtn.textContent = s.isDareLockedForTurn ? '🔒 Desafio' : '⚡ DESAFIO';
    const chaosRem = typeof s.chaosRemainingForTurn === 'number' ? s.chaosRemainingForTurn : 2;
    chaosBtn.classList.toggle('hidden', chaosRem <= 0);
    chaosBtn.disabled = isSendingTurnAction;
    chaosBtn.textContent = '🌪️ MODO CAOS (' + chaosRem + ' restante' + (chaosRem > 1 ? 's' : '') + ')';
  } else if (cardText) {
    phaseActiveCard.classList.remove('hidden');
    const tagEl = document.getElementById('liveChoiceTag');
    if (choiceType === 'dare') {
      tagEl.className = 'choice-tag dare';
      tagEl.textContent = '⚡ DESAFIO';
    } else if (choiceType === 'chaos') {
      tagEl.className = 'choice-tag chaos';
      tagEl.textContent = '🌪️ MODO CAOS';
    } else if (choiceType === 'truth') {
      tagEl.className = 'choice-tag';
      tagEl.textContent = '💭 VERDADE';
    } else {
      tagEl.className = 'choice-tag';
      tagEl.textContent = '🔥 CARTA DA RODADA';
    }
    document.getElementById('liveCardText').textContent = cardText;

    const timerChip = document.getElementById('liveTimerChip');
    if ((snap.timeLimitSeconds || 0) > 0) {
      timerChip.textContent = '⏱️ Tempo: ' + snap.timeLimitSeconds + 's';
      timerChip.classList.remove('hidden');
    } else {
      timerChip.classList.add('hidden');
    }

    document.getElementById('myAcceptActionBox').classList.toggle('hidden', !(isMyTurn && phase === 'CONTENT_PRESENTATION'));
    document.getElementById('myExecuteActionsBox').classList.toggle('hidden', !(isMyTurn && phase === 'PLAYER_ACTION'));
  } else if (phase === 'CONTENT_SELECTION') {
    phaseWaitingChoice.classList.remove('hidden');
    document.getElementById('waitingChoiceText').textContent = (turnName || 'O jogador') + ' está escolhendo...';
  } else {
    phaseSelecting.classList.remove('hidden');
  }

  // Secret Card (strictly authorized)
  const secret = s.secretPayload;
  const secretBox = document.getElementById('secretBox');
  if (secret && !secret.isCompleted && (secret.targetPlayerId === deviceId || secret.isRevealed)) {
    currentSecretCardId = secret.cardId;
    secretBox.classList.remove('hidden');
    document.getElementById('secretTitle').textContent = secret.title || 'Missão Secreta';
    document.getElementById('secretText').textContent = secret.challengeText || '';
  } else {
    currentSecretCardId = null;
    secretBox.classList.add('hidden');
  }

  // Live Voting
  const voting = s.activeVotingSession;
  const votingBox = document.getElementById('votingBox');
  if (voting) {
    votingBox.classList.remove('hidden');
    document.getElementById('voteQuestion').textContent = voting.question || '';
    const optsEl = document.getElementById('voteOptions');
    optsEl.innerHTML = '';
    const myVote = voting.myVote || (voting.votes && voting.votes[deviceId]) || '';
    const tally = voting.optionTally || {};
    (voting.options || []).forEach(opt => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'vote-opt' + (myVote === opt ? ' selected' : '');
      const left = document.createElement('span');
      left.textContent = opt;
      const right = document.createElement('span');
      if (voting.isClosed) {
        right.textContent = (tally[opt] || 0) + ' voto(s)';
      } else {
        right.textContent = myVote === opt ? '✓ Seu voto' : 'Votar';
      }
      btn.appendChild(left);
      btn.appendChild(right);
      if (!voting.isClosed) btn.onclick = () => castVote(opt);
      optsEl.appendChild(btn);
    });
    document.getElementById('voteStatus').textContent = voting.isClosed
      ? ('🏆 Resultado: ' + (voting.winningOption || 'Empate') + ' (' + (voting.totalVotes || 0) + ' votos)')
      : (myVote ? 'Voto registrado! Aguardando encerramento.' : 'Toque em uma opção para votar.');
  } else {
    votingBox.classList.add('hidden');
  }

  // Keep modal roster updated if open
  if (!document.getElementById('sheetRosterBody').classList.contains('hidden')) {
    renderRosterInto(document.getElementById('sheetPlayersList'), devices, true);
  }
}

function renderRosterInto(container, devices, compact) {
  container.innerHTML = '';
  devices.forEach(d => {
    const row = document.createElement('div');
    row.className = 'player-row';

    const left = document.createElement('div');
    left.className = 'player-left';
    const av = document.createElement('div');
    av.className = 'player-av';
    av.textContent = d.avatarEmoji || '👤';
    const info = document.createElement('div');
    const nameEl = document.createElement('div');
    nameEl.className = 'player-name';
    nameEl.textContent = (d.name || 'Jogador') + (d.id === deviceId ? ' (Você)' : '');
    const roleEl = document.createElement('div');
    roleEl.className = 'player-role';
    roleEl.textContent = d.role === 'HOST' ? '👑 Anfitrião' : (d.role === 'TV_DISPLAY' ? '📺 TV' : '📱 Convidado');
    info.appendChild(nameEl);
    info.appendChild(roleEl);
    left.appendChild(av);
    left.appendChild(info);

    const badge = document.createElement('div');
    if (d.connectionStatus === 'RECONNECTING') {
      badge.className = 'badge badge-warn';
      badge.textContent = '🟠 Reconectando';
    } else if (d.connectionStatus === 'DISCONNECTED') {
      badge.className = 'badge badge-warn';
      badge.textContent = '🔴 Offline';
    } else if (compact) {
      badge.className = 'badge badge-ok';
      badge.textContent = '🟢 Online';
    } else if (d.role === 'HOST' || d.isReady) {
      badge.className = 'badge badge-ok';
      badge.textContent = '🟢 Pronto';
    } else {
      badge.className = 'badge badge-wait';
      badge.textContent = '⏳ Aguardando';
    }

    row.appendChild(left);
    row.appendChild(badge);
    container.appendChild(row);
  });
}

function processIncomingReactions(reactions) {
  const now = Date.now();
  localPendingEchoes = localPendingEchoes.filter(e => now - e.ts < 4000);

  if (!hasSeededInitialReactions) {
    reactions.forEach(r => { if (r && r.id) seenReactionIds.add(String(r.id)); });
    hasSeededInitialReactions = true;
    return;
  }

  const ordered = reactions.slice().reverse();
  ordered.forEach(r => {
    if (!r || !r.id) return;
    const rid = String(r.id);
    if (seenReactionIds.has(rid)) return;
    seenReactionIds.add(rid);

    const echoIdx = localPendingEchoes.findIndex(e => e.emoji === r.emoji && (now - e.ts) < 3500);
    if (echoIdx >= 0) {
      localPendingEchoes.splice(echoIdx, 1);
      return;
    }
    spawnFloatingReaction(r.emoji || '🔥', r.senderName || 'Jogador');
  });
}

function spawnFloatingReaction(emoji, senderName) {
  const layer = document.getElementById('floatingReactionsLayer');
  if (!layer) return;

  const bubble = document.createElement('div');
  bubble.className = 'float-reaction';
  const rightOffset = 14 + Math.floor(Math.random() * 58);
  const sway1 = (Math.random() * 28 - 14).toFixed(1) + 'px';
  const sway2 = (Math.random() * 36 - 18).toFixed(1) + 'px';
  const sway3 = (Math.random() * 30 - 15).toFixed(1) + 'px';
  bubble.style.right = rightOffset + 'px';
  bubble.style.setProperty('--sway1', sway1);
  bubble.style.setProperty('--sway2', sway2);
  bubble.style.setProperty('--sway3', sway3);

  const emEl = document.createElement('span');
  emEl.className = 'fr-emoji';
  emEl.textContent = emoji;
  const nmEl = document.createElement('span');
  nmEl.className = 'fr-name';
  nmEl.textContent = senderName;

  bubble.appendChild(emEl);
  bubble.appendChild(nmEl);
  layer.appendChild(bubble);

  const cleanup = () => {
    if (bubble.parentNode) bubble.parentNode.removeChild(bubble);
  };
  bubble.addEventListener('animationend', cleanup, { once: true });
  setTimeout(cleanup, 5000);
}

function openSheet(mode) {
  const backdrop = document.getElementById('sheetBackdrop');
  const title = document.getElementById('sheetTitle');
  const roster = document.getElementById('sheetRosterBody');
  const profile = document.getElementById('sheetProfileBody');
  roster.classList.add('hidden');
  profile.classList.add('hidden');
  if (mode === 'roster') {
    title.textContent = '👥 Participantes da Sala';
    roster.classList.remove('hidden');
    if (lastState) renderRosterInto(document.getElementById('sheetPlayersList'), lastState.devices || [], true);
  } else {
    title.textContent = '🛡️ Meu Perfil';
    profile.classList.remove('hidden');
  }
  backdrop.classList.remove('hidden');
}

function closeSheet() {
  document.getElementById('sheetBackdrop').classList.add('hidden');
}

async function toggleReady() {
  const result = await apiPost('/api/ready', {});
  if (result.terminal) return;
  if (!result.ok) {
    showToast((result.data && result.data.error) || 'Complete seu perfil antes de confirmar.');
  }
  fetchState();
}

async function saveProfile() {
  const name = (document.getElementById('editNameInput').value || '').trim();
  const gender = document.getElementById('editGenderSelect').value || 'Não informado';
  if (!name) { showToast('Informe um apelido válido.'); return; }
  if (!EXPLICIT_PREFS.includes(editPhysicalPreference)) {
    showToast('Selecione sua preferência de interação física.');
    return;
  }
  const result = await apiPost('/api/profile', {
    name,
    gender,
    physicalPreference: editPhysicalPreference
  });
  if (result.terminal) return;
  if (result.ok) {
    myDisplayName = name;
    document.getElementById('sheetNameInput').value = name;
    document.getElementById('sheetGenderSelect').value = gender;
    showToast('Perfil atualizado!');
    fetchState();
  } else {
    showToast((result.data && result.data.error) || 'Erro ao atualizar perfil.');
  }
}

async function saveProfileFromSheet() {
  document.getElementById('editNameInput').value = document.getElementById('sheetNameInput').value;
  document.getElementById('editGenderSelect').value = document.getElementById('sheetGenderSelect').value;
  await saveProfile();
  closeSheet();
}

async function sendTurnAction(action) {
  if (isSendingTurnAction) return;
  isSendingTurnAction = true;
  try {
    const result = await apiPost('/api/turn-action', { action });
    if (result.terminal) return;
    if (!result.ok) {
      showToast((result.data && result.data.error) || 'Não foi possível enviar sua escolha.');
    }
    await fetchState();
  } finally {
    isSendingTurnAction = false;
  }
}

async function sendReaction(emoji) {
  const myName = (lastState && lastState.myProfile && lastState.myProfile.name)
    || myDisplayName
    || 'Você';
  localPendingEchoes.push({ emoji, ts: Date.now() });
  spawnFloatingReaction(emoji, myName);
  const result = await apiPost('/api/reaction', { emoji });
  if (result.terminal) return;
}

async function castVote(chosenOption) {
  const result = await apiPost('/api/vote', { chosenOption });
  if (result.terminal) return;
  if (result.ok) {
    showToast('Voto enviado!');
    fetchState();
  }
}

async function completeSecret() {
  if (!currentSecretCardId) return;
  const result = await apiPost('/api/secret/complete', { cardId: currentSecretCardId });
  if (result.terminal) return;
  if (result.ok) {
    showToast('Missão secreta concluída! 🤫');
    fetchState();
  }
}

async function revealSecret() {
  if (!currentSecretCardId) return;
  const result = await apiPost('/api/secret/reveal', { cardId: currentSecretCardId });
  if (result.terminal) return;
  if (result.ok) {
    showToast('Carta secreta revelada à sala!');
    fetchState();
  }
}

async function leaveRoom() {
  try { await apiPost('/api/leave', {}); } catch (e) {}
  terminateLocalSession('Você saiu da sala.');
}
</script>
</body>
</html>
        """.trimIndent()
    }
}
