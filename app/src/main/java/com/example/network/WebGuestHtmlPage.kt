package com.example.network

/**
 * Self-contained mobile-first HTML5/CSS/JS Web App served directly from the Android Host device
 * to iPhone (Safari), iPad, and any browser on the same local Wi-Fi network.
 * Works 100% offline with zero external CDN dependencies.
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
  input {
    width: 100%; padding: 14px 16px; border-radius: 14px;
    border: 1.5px solid rgba(255,255,255,0.2); background: rgba(0,0,0,0.45);
    color: #fff; font-size: 16px; font-weight: 600; outline: none;
  }
  input:focus { border-color: var(--cyan); }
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
  .btn-amber { background: rgba(255,179,0,0.18); color: var(--amber); border: 1.5px solid var(--amber); }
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

      <div id="readyBtnWrap" style="margin-top:14px;">
        <button id="readyBtn" class="btn btn-cyan" onclick="toggleReady()">Confirmar: ESTOU PRONTO ✅</button>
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
let selectedAvatar = AVATARS[0];
let myDeviceId = sessionStorage.getItem('vd_device_id') || '';
let myName = sessionStorage.getItem('vd_name') || '';
let myRoomPin = sessionStorage.getItem('vd_pin') || '';
let pollTimer = null;
let lastNudgeTs = 0;
let activeSecretId = '';

function init() {
  const params = new URLSearchParams(window.location.search);
  const urlPin = params.get('pin');
  if (urlPin) document.getElementById('pinInput').value = urlPin.trim();
  if (myName) document.getElementById('nameInput').value = myName;

  const grid = document.getElementById('avatarGrid');
  AVATARS.forEach((emo, idx) => {
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'avatar-btn' + (idx === 0 ? ' selected' : '');
    b.textContent = emo;
    b.onclick = () => {
      selectedAvatar = emo;
      document.querySelectorAll('.avatar-btn').forEach(x => x.classList.remove('selected'));
      b.classList.add('selected');
    };
    grid.appendChild(b);
  });

  if (myDeviceId && myName && myRoomPin) {
    enterRoomView();
  }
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

async function apiPost(path, body) {
  const res = await fetch(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || ('Erro HTTP ' + res.status));
  return data;
}

async function joinRoom() {
  const pin = document.getElementById('pinInput').value.trim();
  const name = document.getElementById('nameInput').value.trim();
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
      deviceId: myDeviceId || undefined
    });
    myDeviceId = data.deviceId;
    myName = name;
    myRoomPin = data.roomCode || pin;
    sessionStorage.setItem('vd_device_id', myDeviceId);
    sessionStorage.setItem('vd_name', myName);
    sessionStorage.setItem('vd_pin', myRoomPin);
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
  fetchState();
  clearInterval(pollTimer);
  pollTimer = setInterval(fetchState, 1000);
}

async function fetchState() {
  try {
    const res = await fetch('/api/state?deviceId=' + encodeURIComponent(myDeviceId), { cache: 'no-store' });
    if (!res.ok) throw new Error('offline');
    const session = await res.json();
    const pill = document.getElementById('connPill');
    pill.textContent = '● Conectado';
    pill.className = 'pill live';
    renderSession(session);
  } catch (e) {
    const pill = document.getElementById('connPill');
    pill.textContent = 'Reconectando...';
    pill.className = 'pill warn';
  }
}

function renderSession(s) {
  if (!s || !s.roomCode) return;
  document.getElementById('roomPinLabel').textContent = '#' + s.roomCode;

  const snap = s.snapshot || {};
  document.getElementById('metaPack').textContent = snap.selectedPack || '🎲 Clássico';
  document.getElementById('metaIntensity').textContent = '⭐ Nível ' + (snap.intensityLevel || 3);
  document.getElementById('metaAtmos').textContent = snap.atmosphereTheme || '🎉 Festa';
  document.getElementById('metaTimer').textContent = (snap.timeLimitSeconds > 0 ? ('⏱️ ' + snap.timeLimitSeconds + 's') : '♾️ Livre');

  // Countdown overlay
  const cd = snap.countdownSeconds || 0;
  const cdEl = document.getElementById('countdownOverlay');
  if (cd > 0) {
    document.getElementById('countdownNum').textContent = cd;
    cdEl.style.display = 'flex';
  } else {
    cdEl.style.display = 'none';
  }

  // Nudge toast
  if (s.latestNudgeTimestamp && s.latestNudgeTimestamp > lastNudgeTs) {
    if (lastNudgeTs !== 0 && (!s.latestNudgeDeviceId || s.latestNudgeDeviceId === myDeviceId)) {
      showToast('🔔 O Anfitrião pediu para você confirmar PRONTO!');
      if (navigator.vibrate) navigator.vibrate([120, 60, 120]);
    }
    lastNudgeTs = s.latestNudgeTimestamp;
  }

  // Room state & Game Card
  const inGame = s.roomState === 'GAME_IN_PROGRESS';
  document.getElementById('roomStateLabel').textContent = inGame ? 'Partida ao Vivo 🔥' : 'Sala de Espera';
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

  // Players list & my ready state
  const devices = s.devices || [];
  document.getElementById('playerCount').textContent = devices.length;
  const listEl = document.getElementById('playersList');
  listEl.innerHTML = '';
  let amReady = false;
  devices.forEach(d => {
    if (d.id === myDeviceId) amReady = !!d.isReady;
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

  const readyBtn = document.getElementById('readyBtn');
  if (amReady) {
    readyBtn.className = 'btn btn-green';
    readyBtn.textContent = '🟢 ESTOU PRONTO! (Toque para cancelar)';
  } else {
    readyBtn.className = 'btn btn-cyan';
    readyBtn.textContent = 'Confirmar: ESTOU PRONTO ✅';
  }

  // Reactions feed
  const feed = document.getElementById('reactionFeed');
  feed.innerHTML = '';
  (s.activeReactions || []).slice(0, 6).forEach(r => {
    const chip = document.createElement('span');
    chip.className = 'reaction-chip';
    chip.textContent = r.senderName + ' ' + r.emoji;
    feed.appendChild(chip);
  });

  // Voting session
  const vBox = document.getElementById('votingBox');
  const vs = s.activeVotingSession;
  if (vs && vs.question) {
    vBox.classList.remove('hidden');
    document.getElementById('voteQuestion').textContent = vs.question;
    const optsEl = document.getElementById('voteOptions');
    optsEl.innerHTML = '';
    const myVote = (vs.votes || {})[myDeviceId] || '';
    const tally = {};
    Object.values(vs.votes || {}).forEach(v => { tally[v] = (tally[v] || 0) + 1; });

    (vs.options || []).forEach(opt => {
      const b = document.createElement('button');
      b.className = 'vote-opt' + (myVote === opt ? ' chosen' : '');
      b.disabled = !!vs.isClosed;
      const lbl = document.createElement('span');
      lbl.textContent = opt;
      const cnt = document.createElement('span');
      cnt.textContent = (tally[opt] || 0) + ' voto(s)';
      cnt.style.fontSize = '12px';
      cnt.style.color = '#00E5FF';
      b.appendChild(lbl);
      b.appendChild(cnt);
      b.onclick = () => castVote(opt);
      optsEl.appendChild(b);
    });
    document.getElementById('voteResult').textContent = vs.isClosed && vs.winningOption
      ? ('🏆 Vencedor: ' + vs.winningOption)
      : (myVote ? ('✅ Seu voto: ' + myVote) : 'Toque em uma opção para votar');
  } else {
    vBox.classList.add('hidden');
  }

  // Secret card targeted at me (or revealed to room)
  const secretBox = document.getElementById('secretCardBox');
  const sp = s.secretPayload;
  if (sp && !sp.isCompleted && (sp.targetPlayerId === myDeviceId || sp.targetPlayerName.toLowerCase() === myName.toLowerCase() || sp.isRevealed)) {
    activeSecretId = sp.cardId;
    document.getElementById('secretTitle').textContent = sp.title || 'Missão Secreta';
    document.getElementById('secretBody').textContent = sp.challengeText || '';
    secretBox.classList.remove('hidden');
  } else {
    secretBox.classList.add('hidden');
  }
}

async function toggleReady() {
  try {
    await apiPost('/api/ready', { deviceId: myDeviceId });
    fetchState();
  } catch (e) { showToast('Erro ao atualizar status.'); }
}

async function sendReaction(emoji) {
  try {
    await apiPost('/api/reaction', { deviceId: myDeviceId, senderName: myName, emoji: emoji });
    showToast('Reação enviada ' + emoji);
    fetchState();
  } catch (e) { showToast('Sem conexão com o Anfitrião.'); }
}

async function castVote(opt) {
  try {
    await apiPost('/api/vote', { deviceId: myDeviceId, chosenOption: opt });
    showToast('🗳️ Voto registrado!');
    fetchState();
  } catch (e) { showToast('Erro ao votar.'); }
}

async function completeSecret() {
  if (!activeSecretId) return;
  try {
    await apiPost('/api/secret/complete', { deviceId: myDeviceId, cardId: activeSecretId });
    showToast('✅ Missão secreta concluída!');
    fetchState();
  } catch (e) {}
}

async function revealSecret() {
  if (!activeSecretId) return;
  try {
    await apiPost('/api/secret/reveal', { deviceId: myDeviceId, cardId: activeSecretId });
    showToast('📢 Carta secreta revelada para a sala!');
    fetchState();
  } catch (e) {}
}

async function leaveRoom() {
  clearInterval(pollTimer);
  try { await apiPost('/api/leave', { deviceId: myDeviceId }); } catch (e) {}
  sessionStorage.removeItem('vd_device_id');
  sessionStorage.removeItem('vd_pin');
  myDeviceId = '';
  document.getElementById('roomView').classList.add('hidden');
  document.getElementById('joinView').classList.remove('hidden');
}

init();
</script>
</body>
</html>
""".trimIndent()
    }
}
