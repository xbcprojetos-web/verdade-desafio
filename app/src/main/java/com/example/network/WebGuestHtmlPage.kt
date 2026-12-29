package com.example.network

/**
 * Self-contained mobile-first HTML5/CSS/JS Web App served directly from the Android Host device
 * to iPhone (Safari), iPad, and any browser on the same local Wi-Fi network.
 * Micro-Sprint 2.3-B Security & Lifecycle Hardening:
 * - Holds Bearer sessionToken strictly in JS memory (never localStorage/sessionStorage).
 * - Sends Authorization: Bearer <token> on /api/state and all protected POST endpoints.
 * - Uses AbortController (3500ms timeout), single-flight polling guard, and max 5 consecutive failures.
 * - Detects HTTP 410/401/403, roomState === 'ENDED', and self-removal; stops polling and wipes private UI state.
 * - Lets each guest declare and update their own gender and physical interaction preference (default: unspecified / no implicit consent).
 */
object WebGuestHtmlPage {

    fun render(defaultPin: String): String {
        val safePin = defaultPin.replace(Regex("[^0-9A-Za-z]"), "").take(8)
        return """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover" />
<meta name="apple-mobile-web-app-capable" content="yes" />
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
<meta name="theme-color" content="#0A0614" />
<title>Verdade ou Desafio • Sala ao Vivo</title>
<style>
  :root {
    --bg: #0A0614;
    --bg2: #160D2B;
    --card: rgba(255, 255, 255, 0.06);
    --border: rgba(255, 255, 255, 0.14);
    --cyan: #00E5FF;
    --crimson: #FF2D55;
    --purple: #8B5CF6;
    --gold: #FFD700;
    --green: #00E676;
    --amber: #FFB300;
    --text: #FFFFFF;
    --muted: #B8B2CC;
  }
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  html, body {
    margin: 0; padding: 0; min-height: 100%;
    background: radial-gradient(circle at top right, #261147 0%, var(--bg) 55%, #07040F 100%);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, sans-serif;
    -webkit-font-smoothing: antialiased;
  }
  body {
    padding: calc(env(safe-area-inset-top, 16px) + 12px) 16px calc(env(safe-area-inset-bottom, 20px) + 20px);
    display: flex; flex-direction: column; align-items: center;
  }
  .container { width: 100%; max-width: 460px; display: flex; flex-direction: column; gap: 14px; }
  .header {
    display: flex; align-items: center; justify-content: space-between;
    padding: 10px 14px; border-radius: 16px;
    background: rgba(255,255,255,0.05); border: 1px solid var(--border);
    backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
  }
  .brand { font-weight: 900; font-size: 15px; letter-spacing: 0.4px; display: flex; align-items: center; gap: 8px; }
  .pill {
    font-size: 11px; font-weight: 800; padding: 5px 10px; border-radius: 999px;
    background: rgba(0,229,255,0.16); color: var(--cyan); border: 1px solid rgba(0,229,255,0.4);
  }
  .pill.live { background: rgba(0,230,118,0.16); color: var(--green); border-color: rgba(0,230,118,0.45); }
  .pill.warn { background: rgba(255,179,0,0.16); color: var(--amber); border-color: rgba(255,179,0,0.45); }
  .pill.closed { background: rgba(255,45,85,0.2); color: #FF6B8A; border-color: rgba(255,45,85,0.5); }
  .card {
    background: var(--card); border: 1px solid var(--border);
    border-radius: 20px; padding: 18px;
    backdrop-filter: blur(16px); -webkit-backdrop-filter: blur(16px);
  }
  .card.glow {
    border-color: rgba(0,229,255,0.55);
    box-shadow: 0 10px 30px rgba(0,229,255,0.12);
  }
  .card.turn-you {
    border-color: var(--gold);
    background: linear-gradient(135deg, rgba(255,215,0,0.18), rgba(255,45,85,0.18));
    box-shadow: 0 12px 34px rgba(255,45,85,0.25);
  }
  .card.secret {
    border: 2px solid var(--gold);
    background: linear-gradient(145deg, rgba(255,215,0,0.15), rgba(139,92,246,0.22));
    animation: pulseGlow 2s infinite;
  }
  @keyframes pulseGlow {
    0%,100% { box-shadow: 0 0 14px rgba(255,215,0,0.25); }
    50% { box-shadow: 0 0 28px rgba(255,215,0,0.55); }
  }
  h1 { margin: 0 0 6px; font-size: 22px; font-weight: 900; }
  h2 { margin: 0 0 10px; font-size: 14px; font-weight: 800; color: var(--cyan); text-transform: uppercase; letter-spacing: 0.8px; }
  p.sub { margin: 0; font-size: 13px; color: var(--muted); line-height: 1.45; }
  label { display: block; font-size: 12px; font-weight: 700; color: var(--muted); margin: 12px 0 6px; }
  input, select {
    width: 100%; padding: 13px 15px; border-radius: 14px;
    border: 1.5px solid rgba(255,255,255,0.2); background: rgba(0,0,0,0.55);
    color: #fff; font-size: 15px; font-weight: 600; outline: none;
  }
  input:focus, select:focus { border-color: var(--cyan); }
  .avatars { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; margin-top: 6px; }
  .avatar-btn {
    height: 48px; border-radius: 14px; border: 1.5px solid rgba(255,255,255,0.12);
    background: rgba(255,255,255,0.05); font-size: 22px; cursor: pointer;
    display: flex; align-items: center; justify-content: center; transition: transform .15s, border-color .15s;
  }
  .avatar-btn.selected {
    border-color: var(--cyan); background: rgba(0,229,255,0.22); transform: scale(1.06);
  }
  .btn {
    width: 100%; min-height: 52px; border: none; border-radius: 16px;
    font-size: 15px; font-weight: 900; letter-spacing: 0.4px; cursor: pointer;
    display: flex; align-items: center; justify-content: center; gap: 8px;
    transition: transform .12s, opacity .15s;
  }
  .btn:active { transform: scale(0.97); }
  .btn-primary { background: linear-gradient(135deg, var(--crimson), var(--purple)); color: #fff; box-shadow: 0 8px 22px rgba(255,45,85,0.35); }
  .btn-cyan { background: var(--cyan); color: #050814; }
  .btn-green { background: var(--green); color: #04130A; }
  .btn-ghost { background: rgba(255,255,255,0.08); color: #fff; border: 1px solid var(--border); min-height: 44px; font-size: 13px; }
  .btn-danger { background: rgba(255,45,85,0.16); color: #FF6B8A; border: 1px solid rgba(255,45,85,0.45); min-height: 44px; font-size: 13px; }
  .meta-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-top: 10px; }
  .meta-box {
    background: rgba(0,0,0,0.35); border: 1px solid rgba(255,255,255,0.08);
    border-radius: 12px; padding: 10px 12px;
  }
  .meta-label { font-size: 10px; text-transform: uppercase; letter-spacing: 0.6px; color: var(--muted); font-weight: 700; }
  .meta-val { font-size: 13px; font-weight: 800; color: #fff; margin-top: 3px; }
  .player-row {
    display: flex; align-items: center; justify-content: space-between;
    padding: 11px 12px; border-radius: 12px; background: rgba(255,255,255,0.05); margin-bottom: 8px;
  }
  .player-row:last-child { margin-bottom: 0; }
  .player-left { display: flex; align-items: center; gap: 10px; font-weight: 700; font-size: 14px; }
  .badge-ready { font-size: 11px; font-weight: 800; color: var(--green); }
  .badge-wait { font-size: 11px; font-weight: 800; color: var(--amber); }
  .badge-host { font-size: 11px; font-weight: 800; color: var(--gold); }
  .challenge-text {
    font-size: 20px; font-weight: 800; line-height: 1.42; color: #fff;
    margin: 12px 0 4px; white-space: pre-line;
  }
  .turn-banner {
    display: inline-flex; align-items: center; gap: 6px; padding: 6px 12px;
    border-radius: 999px; font-size: 12px; font-weight: 900;
    background: rgba(255,215,0,0.2); color: var(--gold); border: 1px solid rgba(255,215,0,0.45);
  }
  .reactions-bar { display: grid; grid-template-columns: repeat(7, 1fr); gap: 6px; margin-top: 8px; }
  .react-btn {
    height: 46px; border-radius: 14px; border: 1px solid rgba(255,255,255,0.14);
    background: rgba(255,255,255,0.07); font-size: 21px; cursor: pointer;
    display: flex; align-items: center; justify-content: center;
  }
  .react-btn:active { transform: scale(1.2); background: rgba(0,229,255,0.25); }
  .reaction-feed { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 10px; }
  .reaction-chip {
    font-size: 12px; font-weight: 700; padding: 5px 10px; border-radius: 999px;
    background: rgba(0,0,0,0.45); border: 1px solid rgba(255,255,255,0.12);
  }
  .vote-opt {
    width: 100%; text-align: left; padding: 13px 14px; border-radius: 14px; margin-bottom: 8px;
    border: 1.5px solid rgba(255,255,255,0.16); background: rgba(255,255,255,0.06);
    color: #fff; font-size: 14px; font-weight: 700; cursor: pointer;
    display: flex; justify-content: space-between; align-items: center;
  }
  .vote-opt.chosen { border-color: var(--cyan); background: rgba(0,229,255,0.2); }
  .toast {
    position: fixed; top: calc(env(safe-area-inset-top, 12px) + 12px); left: 50%; transform: translateX(-50%);
    background: #1B1035; color: #fff; border: 1.5px solid var(--cyan);
    padding: 12px 18px; border-radius: 14px; font-size: 13px; font-weight: 800;
    box-shadow: 0 12px 30px rgba(0,0,0,0.55); z-index: 999; max-width: 90vw; text-align: center;
    display: none;
  }
  .countdown-overlay {
    position: fixed; inset: 0; background: rgba(7,4,15,0.92); z-index: 900;
    display: none; flex-direction: column; align-items: center; justify-content: center; gap: 12px;
  }
  .countdown-num { font-size: 108px; font-weight: 900; color: var(--cyan); text-shadow: 0 0 36px rgba(0,229,255,0.7); }
  .error-box {
    margin-top: 10px; padding: 10px 12px; border-radius: 12px; font-size: 13px; font-weight: 700;
    background: rgba(255,45,85,0.2); border: 1px solid var(--crimson); color: #FFD2DC; display: none;
  }
  .hidden { display: none !important; }
</style>
</head>
<body>
<div id="toast" class="toast"></div>
<div id="countdownOverlay" class="countdown-overlay">
  <div style="font-size:15px;font-weight:800;color:#B8B2CC;letter-spacing:1.4px;">PREPAREM-SE!</div>
  <div id="countdownNum" class="countdown-num">3</div>
</div>

<div class="container">
  <div class="header">
    <div class="brand">🔥 Verdade ou Desafio</div>
    <div id="connPill" class="pill">Safari / Web</div>
  </div>

  <!-- VIEW 1: JOIN SCREEN -->
  <div id="joinView" class="card glow">
    <h1>Entrar na Sala</h1>
    <p class="sub">Jogue direto pelo navegador do seu iPhone ou celular, conectado na mesma rede Wi-Fi do Anfitrião.</p>

    <label for="pinInput">PIN da Sala (4 dígitos)</label>
    <input id="pinInput" type="text" inputmode="numeric" maxlength="6" value="$safePin" placeholder="Ex: 4821" />

    <label for="nameInput">Seu Apelido no Jogo</label>
    <input id="nameInput" type="text" maxlength="22" placeholder="Digite seu nome..." autocomplete="off" />

    <label for="genderSelect">Seu Gênero</label>
    <select id="genderSelect">
      <option value="Não informado">Prefiro não informar</option>
      <option value="Feminino">Feminino</option>
      <option value="Masculino">Masculino</option>
      <option value="Outro">Outro</option>
    </select>

    <label for="prefSelect">Preferência de Interação Física (obrigatória para ficar pronto)</label>
    <select id="prefSelect">
      <option value="">Selecione sua preferência...</option>
      <option value="⚪">⚪ Sem contato físico</option>
      <option value="🟦">🟦 Apenas mulheres</option>
      <option value="🟥">🟥 Apenas homens</option>
      <option value="🟪">🟪 Qualquer participante</option>
    </select>

    <label>Escolha seu Avatar</label>
    <div id="avatarGrid" class="avatars"></div>

    <div id="joinError" class="error-box"></div>

    <div style="margin-top:16px;">
      <button id="joinBtn" class="btn btn-primary" onclick="joinRoom()">Entrar na Sala 🚀</button>
    </div>
  </div>

  <!-- VIEW 2: CONNECTED ROOM (LOBBY + LIVE MATCH) -->
  <div id="roomView" class="hidden" style="display:flex;flex-direction:column;gap:14px;">

    <!-- SECRET CARD ALERT -->
    <div id="secretCardBox" class="card secret hidden">
      <h2 style="color:var(--gold);">🤫 Carta Secreta para Você!</h2>
      <div id="secretTitle" style="font-weight:900;font-size:16px;margin-bottom:6px;"></div>
      <div id="secretBody" style="font-size:15px;line-height:1.45;margin-bottom:14px;"></div>
      <div style="display:flex;gap:8px;">
        <button class="btn btn-green" style="min-height:44px;font-size:13px;" onclick="completeSecret()">Cumprida ✅</button>
        <button class="btn btn-ghost" style="min-height:44px;font-size:13px;" onclick="revealSecret()">Revelar 📢</button>
      </div>
    </div>

    <!-- LIVE MATCH CARD (WHEN GAME IN PROGRESS) -->
    <div id="gameCardBox" class="card glow hidden">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
        <span id="roundBadge" class="pill live">Rodada 1</span>
        <span id="turnBadge" class="turn-banner">🎯 Aguardando sorteio...</span>
      </div>
      <div id="yourTurnNotice" class="hidden" style="margin-top:10px;font-size:13px;font-weight:900;color:var(--gold);">
        ✨ É A SUA VEZ! Acompanhe o desafio abaixo:
      </div>
      <div id="liveCardText" class="challenge-text">Aguardando o Anfitrião puxar a próxima carta...</div>
    </div>

    <!-- VOTING SESSION -->
    <div id="votingBox" class="card glow hidden">
      <h2>🗳️ Votação da Galera</h2>
      <div id="voteQuestion" style="font-size:16px;font-weight:800;margin-bottom:12px;"></div>
      <div id="voteOptions"></div>
      <div id="voteResult" style="font-size:13px;font-weight:800;color:var(--gold);margin-top:6px;"></div>
    </div>

    <!-- LOBBY STATUS & READY TOGGLE -->
    <div id="lobbyBox" class="card glow">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <h2 style="margin:0;">Sala <span id="roomPinLabel">#----</span></h2>
        <span id="roomStateLabel" class="pill">Sala de Espera</span>
      </div>

      <div class="meta-grid">
        <div class="meta-box"><div class="meta-label">Pack</div><div id="metaPack" class="meta-val">🎲 Clássico</div></div>
        <div class="meta-box"><div class="meta-label">Intensidade</div><div id="metaIntensity" class="meta-val">⭐ Nível 3</div></div>
        <div class="meta-box"><div class="meta-label">Atmosfera</div><div id="metaAtmos" class="meta-val">🎉 Festa</div></div>
        <div class="meta-box"><div class="meta-label">Cronômetro</div><div id="metaTimer" class="meta-val">⏱️ 60s</div></div>
      </div>

      <div id="waitingHostNotice" class="hidden" style="margin-top:12px;padding:10px 12px;border-radius:12px;background:rgba(0,230,118,0.12);border:1px solid rgba(0,230,118,0.4);font-size:13px;font-weight:700;color:#B9FFD9;">
        ⏳ Perfil confirmado! Aguardando o Anfitrião iniciar a partida...
      </div>

      <div id="profileIncompleteWarn" class="hidden" style="margin-top:12px;padding:10px 12px;border-radius:12px;background:rgba(255,179,0,0.14);border:1px solid rgba(255,179,0,0.45);font-size:12px;font-weight:700;color:#FFE299;">
        ⚠️ Escolha sua preferência de interação abaixo antes de confirmar "Estou Pronto".
      </div>

      <div id="readyBtnWrap" style="margin-top:14px;">
        <button id="readyBtn" class="btn btn-cyan" onclick="toggleReady()">Confirmar: ESTOU PRONTO ✅</button>
      </div>
    </div>

    <!-- PERSONAL PROFILE & PREFERENCES (ONLY EDITABLE BY SELF) -->
    <div class="card">
      <h2>🛡️ Seu Perfil e Preferências (Somente Você)</h2>
      <p class="sub">Somente você altera seus dados. Editar na sala de espera exige confirmar "Pronto" novamente; em jogo, vale na próxima carta.</p>
      <label for="roomNameInput">Seu Apelido</label>
      <input id="roomNameInput" type="text" maxlength="22" placeholder="Seu nome..." autocomplete="off" />
      <label>Seu Avatar</label>
      <div id="roomAvatarGrid" class="avatars"></div>
      <label for="roomGenderSelect">Gênero</label>
      <select id="roomGenderSelect">
        <option value="Não informado">Prefiro não informar</option>
        <option value="Feminino">Feminino</option>
        <option value="Masculino">Masculino</option>
        <option value="Outro">Outro</option>
      </select>
      <label for="roomPrefSelect">Interação Física (obrigatória)</label>
      <select id="roomPrefSelect">
        <option value="">Selecione sua preferência...</option>
        <option value="⚪">⚪ Sem contato físico</option>
        <option value="🟦">🟦 Apenas mulheres</option>
        <option value="🟥">🟥 Apenas homens</option>
        <option value="🟪">🟪 Qualquer participante</option>
      </select>
      <div style="margin-top:12px;">
        <button id="saveProfileBtn" class="btn btn-ghost" onclick="updateMyProfile()">Salvar Meu Perfil</button>
      </div>
    </div>

    <!-- LIVE REACTIONS -->
    <div class="card">
      <h2>⚡ Reações ao Vivo na Tela do Jogo</h2>
      <div class="reactions-bar">
        <button class="react-btn" onclick="sendReaction('🔥')">🔥</button>
        <button class="react-btn" onclick="sendReaction('😂')">😂</button>
        <button class="react-btn" onclick="sendReaction('😱')">😱</button>
        <button class="react-btn" onclick="sendReaction('👏')">👏</button>
        <button class="react-btn" onclick="sendReaction('❤️')">❤️</button>
        <button class="react-btn" onclick="sendReaction('🍺')">🍺</button>
        <button class="react-btn" onclick="sendReaction('🤫')">🤫</button>
      </div>
      <div id="reactionFeed" class="reaction-feed"></div>
    </div>

    <!-- PLAYERS LIST -->
    <div class="card">
      <h2>👥 Participantes (<span id="playerCount">0</span>)</h2>
      <div id="playersList"></div>
    </div>

    <button class="btn btn-danger" onclick="leaveRoom()">Sair da Sala</button>
  </div>
</div>

<script>
const AVATARS = ['😎','🔥','👑','😈','💃','🕺','🥂','🎯','🦊','💖'];
const MAX_CONSECUTIVE_FAILURES = 5;
const FETCH_TIMEOUT_MS = 3500;

let selectedAvatar = AVATARS[0];
// Session credentials stay strictly in ephemeral JS memory variables only
let myDeviceId = '';
let mySessionToken = '';
let myName = '';
let myRoomPin = '';
let myGender = 'Não informado';
let myPhysicalPreference = '';

let pollTimer = null;
let isFetchingState = false;
let activeFetchController = null;
let consecutiveFailures = 0;
let lastNudgeTs = 0;
let activeSecretId = '';

let myRoomAvatar = AVATARS[0];
let myProfileComplete = false;
let roomProfileDirty = false;

function buildAvatarGrid(containerId, getSelected, onSelect) {
  const grid = document.getElementById(containerId);
  if (!grid) return;
  grid.innerHTML = '';
  AVATARS.forEach((emo) => {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'avatar-btn' + (emo === getSelected() ? ' selected' : '');
    b.textContent = emo;
    b.onclick = () => {
      onSelect(emo);
      grid.querySelectorAll('.avatar-btn').forEach(x => x.classList.remove('selected'));
      b.classList.add('selected');
    };
    grid.appendChild(b);
  });
}

function init() {
  const params = new URLSearchParams(window.location.search);
  const urlPin = params.get('pin');
  if (urlPin) document.getElementById('pinInput').value = urlPin.trim();

  buildAvatarGrid('avatarGrid', () => selectedAvatar, (emo) => { selectedAvatar = emo; });
  buildAvatarGrid('roomAvatarGrid', () => myRoomAvatar, (emo) => { myRoomAvatar = emo; roomProfileDirty = true; });
  ['roomNameInput', 'roomGenderSelect', 'roomPrefSelect'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.addEventListener('input', () => { roomProfileDirty = true; });
    if (el) el.addEventListener('change', () => { roomProfileDirty = true; });
  });
}

function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.style.display = 'block';
  clearTimeout(el._t);
  el._t = setTimeout(() => { el.style.display = 'none'; }, 3500);
}

function showJoinError(msg) {
  const el = document.getElementById('joinError');
  el.textContent = msg;
  el.style.display = 'block';
}

function authHeaders() {
  const h = { 'Content-Type': 'application/json' };
  if (mySessionToken) {
    h['Authorization'] = 'Bearer ' + mySessionToken;
  }
  return h;
}

async function apiPost(path, body, requireAuth) {
  if (requireAuth && !mySessionToken) {
    throw new Error('Sessão encerrada ou expirada.');
  }
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), FETCH_TIMEOUT_MS);
  try {
    const res = await fetch(path, {
      method: 'POST',
      headers: authHeaders(),
      body: JSON.stringify(body),
      signal: controller.signal
    });
    const data = await res.json().catch(() => ({}));
    if (res.status === 410 || data.roomState === 'ENDED') {
      terminateLocalSession('Sala encerrada pelo Anfitrião.');
      throw new Error(data.error || 'Sala encerrada.');
    }
    if (res.status === 401 && requireAuth) {
      terminateLocalSession('Sua sessão expirou ou foi desconectada.');
      throw new Error(data.error || 'Sessão expirada.');
    }
    if (!res.ok) throw new Error(data.error || ('Erro HTTP ' + res.status));
    return data;
  } finally {
    clearTimeout(timeoutId);
  }
}

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer);
    pollTimer = null;
  }
  if (activeFetchController) {
    try { activeFetchController.abort(); } catch (e) {}
    activeFetchController = null;
  }
  isFetchingState = false;
}

function wipePrivateUiState() {
  activeSecretId = '';
  document.getElementById('secretTitle').textContent = '';
  document.getElementById('secretBody').textContent = '';
  document.getElementById('secretCardBox').classList.add('hidden');
  document.getElementById('liveCardText').textContent = '';
  document.getElementById('gameCardBox').classList.add('hidden');
  document.getElementById('voteOptions').innerHTML = '';
  document.getElementById('votingBox').classList.add('hidden');
  document.getElementById('playersList').innerHTML = '';
  document.getElementById('reactionFeed').innerHTML = '';
  document.getElementById('countdownOverlay').style.display = 'none';
}

function terminateLocalSession(reason) {
  stopPolling();
  mySessionToken = '';
  myDeviceId = '';
  myRoomPin = '';
  consecutiveFailures = 0;
  wipePrivateUiState();

  const pill = document.getElementById('connPill');
  pill.textContent = 'Desconectado';
  pill.className = 'pill closed';

  document.getElementById('roomView').classList.add('hidden');
  document.getElementById('joinView').classList.remove('hidden');
  if (reason) {
    showJoinError(reason);
  }
}

async function joinRoom() {
  const pin = document.getElementById('pinInput').value.trim();
  const name = document.getElementById('nameInput').value.trim();
  const gender = document.getElementById('genderSelect').value;
  const physicalPreference = document.getElementById('prefSelect').value;
  document.getElementById('joinError').style.display = 'none';

  if (!pin || pin.length < 4) { showJoinError('Informe o PIN de 4 dígitos exibido na tela do Anfitrião.'); return; }
  if (!name) { showJoinError('Digite seu apelido para entrar na sala.'); return; }

  const btn = document.getElementById('joinBtn');
  btn.disabled = true;
  btn.textContent = 'Conectando...';

  try {
    const data = await apiPost('/api/join', {
      pin: pin,
      name: name,
      avatar: selectedAvatar,
      gender: gender,
      physicalPreference: physicalPreference
    }, false);
    myDeviceId = data.deviceId;
    mySessionToken = data.sessionToken;
    myName = name;
    myRoomAvatar = selectedAvatar;
    myRoomPin = data.roomCode || pin;
    myGender = gender;
    myPhysicalPreference = physicalPreference;
    myProfileComplete = !!physicalPreference;
    roomProfileDirty = false;
    consecutiveFailures = 0;

    document.getElementById('roomNameInput').value = myName;
    document.getElementById('roomGenderSelect').value = myGender;
    document.getElementById('roomPrefSelect').value = myPhysicalPreference;
    buildAvatarGrid('roomAvatarGrid', () => myRoomAvatar, (emo) => { myRoomAvatar = emo; roomProfileDirty = true; });

    enterRoomView();
    showToast('✅ Conectado à sala #' + myRoomPin + '!');
  } catch (e) {
    showJoinError(e.message || 'Não foi possível conectar. Verifique o PIN e o Wi-Fi.');
  } finally {
    btn.disabled = false;
    btn.textContent = 'Entrar na Sala 🚀';
  }
}

function enterRoomView() {
  document.getElementById('joinView').classList.add('hidden');
  document.getElementById('roomView').classList.remove('hidden');
  stopPolling();
  fetchState();
  pollTimer = setInterval(fetchState, 1000);
}

async function fetchState() {
  if (!mySessionToken || isFetchingState) return;
  isFetchingState = true;
  const controller = new AbortController();
  activeFetchController = controller;
  const timeoutId = setTimeout(() => controller.abort(), FETCH_TIMEOUT_MS);

  try {
    const res = await fetch('/api/state', {
      cache: 'no-store',
      headers: { 'Authorization': 'Bearer ' + mySessionToken },
      signal: controller.signal
    });

    if (res.status === 410) {
      terminateLocalSession('A sala foi encerrada pelo Anfitrião.');
      return;
    }
    if (res.status === 401 || res.status === 403) {
      terminateLocalSession('Sessão encerrada ou você foi removido da sala.');
      return;
    }
    if (!res.ok) throw new Error('HTTP ' + res.status);

    const session = await res.json();
    const recoveredFromInstability = consecutiveFailures > 0;
    consecutiveFailures = 0;

    if (!session || session.roomState === 'ENDED' || session.roomState === 'HOST_TIMEOUT') {
      terminateLocalSession('A sala foi encerrada pelo Anfitrião.');
      return;
    }

    const devices = session.devices || [];
    const me = devices.find(d => d.id === myDeviceId);
    if (!me) {
      terminateLocalSession('Você foi desconectado da sala.');
      return;
    }

    const pill = document.getElementById('connPill');
    pill.textContent = '● Conectado';
    pill.className = 'pill live';
    renderSession(session);
    if (recoveredFromInstability && session.roomState !== 'GAME_IN_PROGRESS' && !me.isReady) {
      showToast('🔄 Conexão restabelecida! Confirme "Estou Pronto" novamente.');
    }
  } catch (e) {
    if (!mySessionToken) return;
    consecutiveFailures++;
    const pill = document.getElementById('connPill');
    if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
      terminateLocalSession('Conexão perdida com o Anfitrião. A sala foi encerrada ou o sinal caiu.');
      return;
    }
    pill.textContent = 'Conexão instável (' + consecutiveFailures + '/' + MAX_CONSECUTIVE_FAILURES + ')...';
    pill.className = 'pill warn';
  } finally {
    clearTimeout(timeoutId);
    if (activeFetchController === controller) {
      activeFetchController = null;
    }
    isFetchingState = false;
  }
}

function renderSession(s) {
  if (!s || !s.roomCode) return;
  document.getElementById('roomPinLabel').textContent = '#' + s.roomCode;

  if (s.myProfile) {
    myName = s.myProfile.name || myName;
    myProfileComplete = !!s.myProfile.isProfileComplete;
    if (!roomProfileDirty) {
      document.getElementById('roomNameInput').value = s.myProfile.name || myName;
      if (s.myProfile.avatarEmoji && s.myProfile.avatarEmoji !== myRoomAvatar) {
        myRoomAvatar = s.myProfile.avatarEmoji;
        buildAvatarGrid('roomAvatarGrid', () => myRoomAvatar, (emo) => { myRoomAvatar = emo; roomProfileDirty = true; });
      }
      if (s.myProfile.gender !== undefined) {
        document.getElementById('roomGenderSelect').value = s.myProfile.gender || 'Não informado';
      }
      if (s.myProfile.physicalPreference !== undefined) {
        document.getElementById('roomPrefSelect').value = s.myProfile.physicalPreference || '';
      }
    }
  }

  const snap = s.snapshot || {};
  document.getElementById('metaPack').textContent = snap.selectedPack || '🎲 Clássico';
  document.getElementById('metaIntensity').textContent = '⭐ Nível ' + (snap.intensityLevel || 3);
  document.getElementById('metaAtmos').textContent = snap.atmosphereTheme || '🎉 Festa';
  document.getElementById('metaTimer').textContent = (snap.timeLimitSeconds > 0 ? ('⏱️ ' + snap.timeLimitSeconds + 's') : '♾️ Livre');

  const cd = snap.countdownSeconds || 0;
  const cdEl = document.getElementById('countdownOverlay');
  if (cd > 0) {
    document.getElementById('countdownNum').textContent = cd;
    cdEl.style.display = 'flex';
  } else {
    cdEl.style.display = 'none';
  }

  if (s.latestNudgeTimestamp && s.latestNudgeTimestamp > lastNudgeTs) {
    if (lastNudgeTs !== 0 && (!s.latestNudgeDeviceId || s.latestNudgeDeviceId === myDeviceId)) {
      showToast('🔔 O Anfitrião pediu para você confirmar PRONTO!');
      if (navigator.vibrate) navigator.vibrate([120, 60, 120]);
    }
    lastNudgeTs = s.latestNudgeTimestamp;
  }

  const inGame = s.roomState === 'GAME_IN_PROGRESS';
  const readyToStart = s.roomState === 'READY_TO_START';
  document.getElementById('roomStateLabel').textContent = inGame
    ? 'Partida ao Vivo 🔥'
    : (readyToStart ? 'Todos Prontos ✅' : 'Sala de Espera');
  document.getElementById('readyBtnWrap').classList.toggle('hidden', inGame);
  const gameBox = document.getElementById('gameCardBox');
  gameBox.classList.toggle('hidden', !inGame);

  if (inGame) {
    document.getElementById('roundBadge').textContent = 'Rodada ' + (snap.currentRoundNumber || 1);
    const turnName = s.currentTurnPlayerName || '';
    const isMyTurn = turnName && myName && turnName.toLowerCase() === myName.toLowerCase();
    document.getElementById('turnBadge').textContent = turnName ? ('🎯 Vez de ' + turnName) : '🎯 Aguardando sorteio...';
    document.getElementById('yourTurnNotice').classList.toggle('hidden', !isMyTurn);
    gameBox.classList.toggle('turn-you', !!isMyTurn);
    document.getElementById('liveCardText').textContent =
      (s.currentCardText && s.currentCardText.trim())
        ? s.currentCardText
        : 'Aguardando o Anfitrião sortear a próxima carta de Verdade ou Desafio...';
  }

  const devices = s.devices || [];
  document.getElementById('playerCount').textContent = devices.length;
  const listEl = document.getElementById('playersList');
  listEl.innerHTML = '';
  let amReady = false;
  devices.forEach(d => {
    if (d.id === myDeviceId) {
      amReady = !!d.isReady;
      if (d.isProfileComplete !== undefined) myProfileComplete = !!d.isProfileComplete;
    }
    const row = document.createElement('div');
    row.className = 'player-row';

    const left = document.createElement('div');
    left.className = 'player-left';
    const isMe = d.id === myDeviceId;
    left.textContent = (d.avatarEmoji || '😃') + ' ' + d.name + (isMe ? ' (Você)' : '');

    const right = document.createElement('div');
    if (d.role === 'HOST' || d.role === 'TV_DISPLAY') {
      right.className = 'badge-host';
      right.textContent = '👑 ANFITRIÃO';
    } else if (d.connectionStatus === 'RECONNECTING') {
      right.className = 'badge-wait';
      right.textContent = '🟠 RECONECTANDO';
    } else if (d.isProfileComplete === false) {
      right.className = 'badge-wait';
      right.textContent = '⚠️ PERFIL INCOMPLETO';
    } else if (d.isReady) {
      right.className = 'badge-ready';
      right.textContent = '🟢 PRONTO';
    } else {
      right.className = 'badge-wait';
      right.textContent = '🟡 AGUARDANDO';
    }
    row.appendChild(left);
    row.appendChild(right);
    listEl.appendChild(row);
  });

  document.getElementById('profileIncompleteWarn').classList.toggle('hidden', inGame || myProfileComplete);
  document.getElementById('waitingHostNotice').classList.toggle('hidden', inGame || !amReady);

  const readyBtn = document.getElementById('readyBtn');
  if (amReady) {
    readyBtn.disabled = false;
    readyBtn.className = 'btn btn-green';
    readyBtn.textContent = '🟢 ESTOU PRONTO! (Toque para cancelar)';
  } else if (!myProfileComplete) {
    readyBtn.disabled = true;
    readyBtn.className = 'btn btn-ghost';
    readyBtn.textContent = '⚠️ Complete sua preferência para confirmar';
  } else {
    readyBtn.disabled = false;
    readyBtn.className = 'btn btn-cyan';
    readyBtn.textContent = 'Confirmar: ESTOU PRONTO ✅';
  }

  const feed = document.getElementById('reactionFeed');
  feed.innerHTML = '';
  (s.activeReactions || []).slice(0, 6).forEach(r => {
    const chip = document.createElement('span');
    chip.className = 'reaction-chip';
    chip.textContent = r.senderName + ' ' + r.emoji;
    feed.appendChild(chip);
  });

  // Voting session (respects server-side hidden open votes)
  const vBox = document.getElementById('votingBox');
  const vs = s.activeVotingSession;
  if (vs && vs.question) {
    vBox.classList.remove('hidden');
    document.getElementById('voteQuestion').textContent = vs.question;
    const optsEl = document.getElementById('voteOptions');
    optsEl.innerHTML = '';
    const myVote = vs.myVote || ((vs.votes || {})[myDeviceId] || '');
    const tally = vs.isClosed ? (vs.optionTally || {}) : {};

    (vs.options || []).forEach(opt => {
      const b = document.createElement('button');
      b.className = 'vote-opt' + (myVote === opt ? ' chosen' : '');
      b.disabled = !!vs.isClosed;
      const lbl = document.createElement('span');
      lbl.textContent = opt;
      const cnt = document.createElement('span');
      cnt.textContent = vs.isClosed ? ((tally[opt] || 0) + ' voto(s)') : (myVote === opt ? 'Seu voto' : '');
      cnt.style.fontSize = '12px';
      cnt.style.color = '#00E5FF';
      b.appendChild(lbl);
      b.appendChild(cnt);
      b.onclick = () => castVote(opt);
      optsEl.appendChild(b);
    });
    document.getElementById('voteResult').textContent = vs.isClosed && vs.winningOption
      ? ('🏆 Vencedor: ' + vs.winningOption)
      : (myVote ? ('✅ Seu voto: ' + myVote + ' • ' + (vs.totalVotes || 1) + ' voto(s) no total') : 'Toque em uma opção para votar');
  } else {
    vBox.classList.add('hidden');
  }

  // Secret card: already filtered server-side for the authenticated viewer
  const secretBox = document.getElementById('secretCardBox');
  const sp = s.secretPayload;
  if (sp && !sp.isCompleted && (sp.targetPlayerId === myDeviceId || sp.isRevealed)) {
    activeSecretId = sp.cardId;
    document.getElementById('secretTitle').textContent = sp.title || 'Missão Secreta';
    document.getElementById('secretBody').textContent = sp.challengeText || '';
    secretBox.classList.remove('hidden');
  } else {
    activeSecretId = '';
    secretBox.classList.add('hidden');
  }
}

async function toggleReady() {
  try {
    await apiPost('/api/ready', {}, true);
    fetchState();
  } catch (e) { showToast(e.message || 'Erro ao atualizar status.'); }
}

async function updateMyProfile() {
  const name = (document.getElementById('roomNameInput').value || '').trim();
  const gender = document.getElementById('roomGenderSelect').value;
  const physicalPreference = document.getElementById('roomPrefSelect').value;
  if (!name) {
    showToast('Digite um apelido válido.');
    return;
  }
  try {
    await apiPost('/api/profile', {
      name: name,
      avatar: myRoomAvatar,
      gender: gender,
      physicalPreference: physicalPreference
    }, true);
    myName = name;
    myGender = gender;
    myPhysicalPreference = physicalPreference;
    myProfileComplete = !!physicalPreference;
    roomProfileDirty = false;
    showToast('🛡️ Perfil atualizado! Confirme "Estou Pronto" quando finalizar.');
    fetchState();
  } catch (e) { showToast(e.message || 'Não foi possível atualizar seu perfil.'); }
}

async function sendReaction(emoji) {
  try {
    await apiPost('/api/reaction', { emoji: emoji }, true);
    showToast('Reação enviada ' + emoji);
    fetchState();
  } catch (e) { showToast('Sem conexão com o Anfitrião.'); }
}

async function castVote(opt) {
  try {
    await apiPost('/api/vote', { chosenOption: opt }, true);
    showToast('🗳️ Voto registrado!');
    fetchState();
  } catch (e) { showToast('Erro ao votar.'); }
}

async function completeSecret() {
  if (!activeSecretId) return;
  try {
    await apiPost('/api/secret/complete', { cardId: activeSecretId }, true);
    showToast('✅ Missão secreta concluída!');
    fetchState();
  } catch (e) { showToast('Operação não autorizada.'); }
}

async function revealSecret() {
  if (!activeSecretId) return;
  try {
    await apiPost('/api/secret/reveal', { cardId: activeSecretId }, true);
    showToast('📢 Carta secreta revelada para a sala!');
    fetchState();
  } catch (e) { showToast('Operação não autorizada.'); }
}

async function leaveRoom() {
  try { await apiPost('/api/leave', {}, true); } catch (e) {}
  terminateLocalSession('');
}

init();
</script>
</body>
</html>
""".trimIndent()
    }
}
