# 05 — Guia de Coleta de Logs, Proposta de Instrumentação, Falhas, Critérios Finais e Riscos

---

## 1. Guia Operacional de Coleta de Logs

### 1.1 Política Obrigatória de Segurança e Privacidade nas Evidências
Antes de anexar ou compartilhar qualquer log, print ou captura HAR:
- **NUNCA** registrar nem publicar valores de `Authorization: Bearer ...`, `sessionToken`, `authToken`, `X-Guest-Token`.
- **NUNCA** expor dados pessoais reais (e-mails, telefones, nomes completos sensíveis); usar apelidos neutros de teste (ex.: `HostTeste`, `AndroidTeste`, `WebTeste`).
- Ao salvar logs ou HAR do navegador, substituir qualquer token por `<REDACTED_TOKEN>`.

### 1.2 Coleta de Logs Android via ADB (Android 1 e Android 2)
Antes de cada cenário, limpar o buffer e iniciar captura direcionada em terminais separados:

```bash
# Descobrir seriais dos dois Androids conectados via USB
adb devices

# Limpar buffer antes do cenário
adb -s <SERIAL_ANDROID_1> logcat -c
adb -s <SERIAL_ANDROID_2> logcat -c

# Capturar logs do Host (Android 1) filtrados pelas TAGs reais do aplicativo + erros fatais
adb -s <SERIAL_ANDROID_1> logcat -v time \
  LocalNetworkEngine:D HostServer:D WebGuestHttpServer:D LocalRoomSyncEngine:D RoomDiagnostics:D AndroidRuntime:E *:S \
  | tee cenario-XX/host-logcat.txt

# Capturar logs do Convidado TCP (Android 2)
adb -s <SERIAL_ANDROID_2> logcat -v time \
  LocalNetworkEngine:D GuestClient:D LocalRoomSyncEngine:D RoomDiagnostics:D AndroidRuntime:E *:S \
  | tee cenario-XX/guest-android-logcat.txt
```

**TAGs reais confirmadas no código-fonte (`180c1dfaeed939bc7171424faeb3e3e99da998f1`):**
- `LocalNetworkEngine` — loga início do servidor com IP, porta TCP e URL Web (`Host Server active at <ip>:<port> (Web Guest: http://<ip>:<webPort>/?pin=<pin>)`).
- `HostServer` — loga start/stop TCP, timeout de cliente (`Client <deviceId> timed out after 18000ms. Closing socket.`), encerramento de leitura (`ClientHandler read ended for device <deviceId>`), bloqueios de comando host-only e erros de `HELLO`.
- `WebGuestHttpServer` — loga start/stop HTTP, avisos de accept e encerramento de conexões HTTP.
- `GuestClient` — loga falhas de tentativa/reconexão (`Connection attempt failed (reconnect=..., attempt=...)`) e erros de envio.
- `LocalRoomSyncEngine` — loga avisos de segurança/cross-room e comandos bloqueados.
- `RoomDiagnostics` — loga resumo de auditoria de saúde da sala quando acionado.

### 1.3 Coleta de Logs HTTP/Web no Smartphone 3 (Fundamental para Cenários 3, 7, 9, 10 e 11)

- **Se Smartphone 3 for Android (Chrome):**
  1. Ativar Depuração USB no Smartphone 3 e conectar ao computador.
  2. Abrir `chrome://inspect/#devices` no Chrome do computador.
  3. Clicar em **Inspect** na aba aberta (`http://<IP_HOST>:8889/...`).
  4. Manter abertas as abas **Network** (marcar *Preserve log*) e **Console**.
  5. Para inspecionar `myDeviceId`, `connectionStatus` e `isReady` sem exibir o token:
     - Na aba **Network**, abrir uma resposta `200` de `GET /api/state` e conferir em **Preview/Response**: `roomState`, `devices[].id`, `devices[].connectionStatus`, `devices[].isReady`.
     - No **Cenário 9**, registrar o print da requisição `GET /api/state` (ou `POST /api/ready`) retornando status **HTTP `401`** (ocultando/borrando o header `Authorization`).
     - No **Cenário 10**, registrar o print da requisição `GET /api/state` retornando status **HTTP `410`** com `"roomState": "ENDED"` recebido dentro da janela de drenagem sincronizada (≤ 2,5 s após saída do Host), seguido de parada total do polling (sem novas requisições) e recusa de conexão ao recarregar após > 3 s.
- **Se Smartphone 3 for iPhone (Safari):**
  1. No iPhone: **Ajustes → Safari → Avançado → Web Inspector (ATIVAR)**.
  2. Conectar via cabo a um Mac com Safari → menu **Desenvolver → [iPhone] → [aba da sala]**.
  3. Usar a aba **Rede (Network)** com *Preservar Registro* para capturar os mesmos status `200`, `401`, `410` e o JSON de `devices` (borrando o header `Authorization` antes de salvar o print).
- **Se não houver cabo/inspetor remoto disponível no Smartphone 3:**
  - Registrar vídeo contínuo da tela mostrando horário, mudança de pill de conexão (`● Conectado` / `Conexão instável (x/5)...` / `Desconectado`), toast de reconexão (`🔄 Conexão restabelecida! Confirme "Estou Pronto" novamente.`) e mensagem de encerramento/expiração (`Sessão encerrada ou você foi removido da sala.` ou `A sala foi encerrada pelo Anfitrião.`). *(Nota: sem inspetor remoto ou instrumentação de log no Host, a comprovação de HTTP 401 no Cenário 9 ficará limitada à resposta da UI; recomenda-se fortemente usar o Inspetor Remoto!)*

---

## 2. Diagnóstico de Instrumentação e Proposta Isolada (NÃO IMPLEMENTADA)

Em conformidade com a **Seção 5** do Micro-Sprint 2.3-C-LAN, a auditoria *read-only* das declarações `Log.*` identificou uma lacuna objetiva de observabilidade via `logcat`:

### 2.1 Diagnóstico
Atualmente:
- `LocalRoomSyncEngine.kt` **não registra logs de ciclo de vida** ao conectar convidado (`handleGuestConnectedOnHost`), recuperar atividade Web (`handleGuestAuthenticatedActivityOnHost`), entrar em `RECONNECTING` / descartar callback obsoleto (`handleGuestTransientDisconnectOnHost`), remover definitivamente e revogar credencial (`handleGuestDisconnectedOnHost`) ou encerrar a sala (`leaveRoom`).
- `WebGuestHttpServer.kt` **não registra** no `logcat` a detecção de timeout em `staleGuestCleanupLoop()`, a rejeição HTTP `401` após revogação, nem o envio de HTTP `410` no encerramento.
- `GuestClient.kt` **não registra** explicitamente o recebimento de `HOST_ACK` (com `assignedDeviceId`), `JOIN_REJECTED`, `ROOM_CLOSED` ou transição para `HOST_UNSTABLE`.

### 2.2 Justificativa
- Para **Web (Cenários 7 e 9)**, o Inspetor Remoto do navegador (Seção 1.3) supre a verificação de `deviceId`, `isReady`, `connectionStatus` e HTTP `401`/`410` **sem exigir alteração de código**.
- Para **TCP Android (Cenários 8 e 9)**, o `logcat` atual mostra `ClientHandler read ended for device <deviceId>` no `HostServer`, mas **não registra explicitamente** o `JOIN_REJECTED`, o `deviceId` retornado no `HOST_ACK` de reconexão nem a revogação confirmada na `RoomAuthRegistry`.

### 2.3 Proposta Isolada (Caso o Usuário Autorize em Sprint Futuro — ZERO Código Alterado Agora)
- **Arquivos afetados (apenas inserção de `Log.i` / `Log.w` sanitizados, sem mudar nenhuma lógica):**
  1. `app/src/main/java/com/example/ui/gameengine/LocalRoomSyncEngine.kt` — logar `(roomInstanceId, deviceId, event, connectionStatus, isReady, activitySeq)` em `handleGuestConnectedOnHost`, `handleGuestAuthenticatedActivityOnHost`, `handleGuestTransientDisconnectOnHost`, `handleGuestDisconnectedOnHost` e `leaveRoom`.
  2. `app/src/main/java/com/example/network/WebGuestHttpServer.kt` — logar `(deviceId, path, httpStatus)` em respostas `401`/`410` e detecção de timeout em `staleGuestCleanupLoop` (**nunca** logar tokens).
  3. `app/src/main/java/com/example/network/GuestClient.kt` — logar `(event=HOST_ACK|JOIN_REJECTED|ROOM_CLOSED|HOST_UNSTABLE|HOST_TIMEOUT, assignedDeviceId, reason)` (**nunca** logar `sessionToken`).
- **Status desta proposta:** **AGUARDANDO DECISÃO DO USUÁRIO (NÃO IMPLEMENTADA)**. Os testes físicos podem ser iniciados imediatamente sem ela usando o Inspetor Remoto + `logcat` atual, **ou** podem receber essa instrumentação mínima antes de gerar um novo APK de campo.

---

## 3. Procedimento para Interrupção, Registro e Investigação de Falhas

### 3.1 Quando Interromper Imediatamente um Cenário
Interromper o cenário imediatamente e marcar como **`FALHOU`** se ocorrer qualquer uma das condições:
1. Crash do aplicativo (fechamento abrupto ou ANR) em Android 1 ou Android 2.
2. Duplicação de participante na lista da sala após reconexão (2 entradas para a mesma pessoa).
3. Partida iniciando mesmo com participante não pronto, perfil incompleto ou em `RECONNECTING`.
4. Convidado recuperado ter `isReady = true` restaurado automaticamente após queda transitória.
5. Convidado recuperado ser removido posteriormente por timer residual após voltar a `CONNECTED`.
6. Convidado expirado (Cenário 9) conseguir voltar a ler `/api/state` ou enviar ações com a sessão antiga sem novo ingresso.
7. Espera infinita no Cenário 11 (> 60 s sem notificação de queda/encerramento nos convidados).
8. Modalidade presencial compartilhada (Cenário 12) exibir PIN/QR ou abrir servidor LAN.

### 3.2 Protocolo de Coleta Pós-Falha (Antes de Reiniciar os Aparelhos)
1. **Não fechar o app imediatamente:** fazer captura de tela ou gravar 10 segundos de vídeo mostrando a anomalia e o relógio do aparelho.
2. **Salvar o `logcat` integral** dos dois Androids (`adb logcat -d > falha-cenario-XX.txt`) antes de reiniciar.
3. **Exportar o log de rede** do Inspetor Remoto no Smartphone 3 (se Web envolvido), redigindo tokens antes de arquivar.
4. **Preencher a Ficha Individual** (`03-fichas-individuais-evidencias.md`) com horário exato, passo onde ocorreu a divergência e comportamento observado.
5. **Reiniciar estado limpo** (encerrar sala ou forçar parada do app nos dois Androids e recarregar a aba Web) antes de prosseguir para o próximo cenário independente.

---

## 4. Critérios Objetivos para Homologação Final do Micro-Sprint 2.3-C

A decisão final pós-execução presencial deverá seguir rigorosamente esta regra:

| Classificação Final | Critérios Obrigatórios |
|---|---|
| **HOMOLOGAÇÃO INTEGRAL APROVADA** | (a) Todos os **12/12 cenários** executados em hardware real e classificados como **`APROVADO`**; (b) **todos** os critérios reforçados dos Cenários 7, 8, 9, 10 (incluindo **`HTTP 410 Gone`** efetivo no Web + `ROOM_CLOSED` no TCP), 11 e 12 comprovados com evidência visual + log/inspetor (não apenas UI); (c) zero crashes, zero duplicações de participante e zero regressões de consentimento/prontidão; (d) SHA-256 do APK instalado rastreado ao snapshot final homologado (pós-R3). |
| **HOMOLOGAÇÃO PARCIAL / PENDENTE** | Algum cenário permanece **`NÃO EXECUTADO`** ou aprovado apenas visualmente sem evidência objetiva exigida nos Cenários 7, 8, 9 ou 10 (incluindo ausência de prova efetiva de `HTTP 410` no Cenário 10). |
| **HOMOLOGAÇÃO REPROVADA** | Qualquer um dos 12 cenários classificado como **`FALHOU`** (especialmente vazamento de privacidade, duplicação de identidade, bypass de prontidão, falha de revogação no Cenário 9, ausência de `HTTP 410` / servidor órfão no Cenário 10 ou espera infinita no Cenário 11). Exige abertura de correção específica antes de avançar ao Micro-Sprint 2.4-A. |

---

## 5. Limitações Conhecidas e Riscos Residuais

1. **QR Code nativo (`vd://`) vs. Link Web (`http://`):** Conforme auditado em `LobbyWaitingRoomViews.kt:66-68`, o QR Code da sala codifica `vd://<IP>:8888/<PIN>` (funcional no scanner interno do Convidado Android), enquanto o Convidado Web deve abrir a URL `http://<IP>:8889/?pin=<PIN>` exibida abaixo do QR. *(Risco de usabilidade em campo caso alguém tente escanear o QR com a câmera nativa do iPhone — documentado no protocolo para não ser confundido com falha de servidor, mas candidato natural de melhoria futura no 2.4-C.)*
2. **Agressividade de background em iOS Safari / Android Doze:** No Cenário 7, sistemas móveis podem congelar ou encerrar abas em segundo plano em tempos variáveis. Registrar sempre o modelo e a versão do SO/navegador caso o sistema operacional descarte a aba (limpando a memória JS antes dos 60 s).
3. **Janela Web longa em produção (60 s + até 15 s de ciclo + 18 s de tolerância = 78–93 s):** Os Cenários 7 e 9 exigem disciplina de cronômetro em campo; não encurtar nem modificar constantes de produção para "acelerar" o teste.
4. **Limitação de rede Wi-Fi local (HTTP/TCP sem TLS):** Em IPs privados locais (`192.168.x.x`), o servidor opera sem TLS; mitigado por tokens Bearer efêmeros em memória, CORS same-origin, rate limiting de PIN e projeção de estado por visualizador. Requer rede Wi-Fi confiável sem *AP Isolation*.
5. **Ausência de logs detalhados de `LocalRoomSyncEngine` no `logcat` atual:** Mitigada em campo pelo uso do Inspetor Remoto no navegador (Web) e logs de `HostServer`/`GuestClient` (TCP), com proposta isolada de instrumentação pronta na Seção 2.3 caso o usuário deseje maior granularidade antes da bateria.
6. **Janela limitada de drenagem HTTP 410 no encerramento voluntário (`DEFAULT_CLOSURE_DRAIN_WINDOW_MS = 2.500 ms` — R3):** Se o convidado Web estiver ativo na tela (polling a cada `1.000 ms`), recebe `HTTP 410 Gone` de forma determinística antes do fechamento do `ServerSocket`. Caso o navegador do Smartphone 3 esteja congelado em segundo plano ou sem Wi-Fi por mais de `2.500 ms` no exato momento em que o Host sair, o servidor encerrará a porta deterministicamente ao fim do teto de `2.500 ms` para não reter recursos/porta indefinidamente; nesse caso de cliente offline, o navegador encerrará pelo limite de `5` falhas consecutivas ao retornar.
