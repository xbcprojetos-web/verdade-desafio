# 02 — Protocolo Detalhado dos 12 Cenários de Homologação Física LAN

> **Como usar este protocolo:** Execute os cenários na ordem numérica (1 a 12) utilizando **três dispositivos físicos reais** conectados ao **mesmo roteador Wi-Fi**. Nenhum passo exige leitura de código. Antes de começar, conclua o checklist em `01-auditoria-snapshot-e-ambiente.md` e ative a coleta de logs descrita em `05-guia-logs-falhas-criterios-riscos.md`.
>
> **Regra de segurança:** Jamais registre tokens Bearer, `sessionToken`, `authToken` ou dados pessoais sensíveis em prints ou logs arquivados.

---

## Cenário 1 — Host Android criando sala LAN

- **Objetivo:** Validar criação explícita da sala LAN pelo Anfitrião, geração de PIN válido, descoberta de IP privado Wi-Fi e inicialização dos servidores TCP (`8888`) e HTTP (`8889`).
- **Pré-condições:** Android 1 conectado ao Wi-Fi local (sem VPN); app instalado (`versionName 2.2.1`, `versionCode 6`); nenhuma sala ativa.
- **Dispositivos envolvidos:** Android 1 (Host).
- **Procedimento:**
  1. Iniciar captura `logcat` no Android 1 e anotar horário de início.
  2. Abrir o aplicativo e entrar no Lobby de **Verdade ou Desafio**.
  3. Selecionar o formato **Cada pessoa no seu celular (Wi-Fi Local)** — confirmar visualmente que nenhuma sala foi criada ainda.
  4. Preencher o perfil próprio do Anfitrião (apelido `HostTeste`, avatar e **preferência de interação física explícita**).
  5. Tocar no botão explícito **Criar Sala** (confirmação de criação).
  6. Conferir a Sala de Espera exibida: PIN de 4 dígitos, QR Code, URL `http://<IP_HOST>:8889/?pin=<PIN>`, status `Aguardando` e lista contendo apenas o Anfitrião.
- **Resultado esperado:** Sala LAN criada apenas após confirmação explícita; PIN de 4 dígitos diferente de `1234`; IP privado real (`192.168.x.x`, `10.x.x.x` ou `172.16-31.x.x`, nunca `127.0.0.1` nem `169.254.x.x`); botões *Copiar Link* e *Compartilhar* visíveis.
- **Evidências obrigatórias:** Print da tela da Sala de Espera no Android 1 mostrando PIN, QR Code e URL; trecho do `logcat` de inicialização.
- **Logs pertinentes (`Android 1`):** `HostServer: HostServer started on port 8888 for room #<PIN>`, `WebGuestHttpServer: WebGuestHttpServer started on port 8889 for room #<PIN>`, `LocalNetworkEngine: Host Server active at <IP>:8888 (Web Guest: http://<IP>:8889/?pin=<PIN>)`.
- **Critérios de aprovação:** Todos os itens de resultado esperado confirmados + logs dos dois servidores ativos sem exceções.
- **Critérios de reprovação:** Sala criada antes de tocar em *Criar Sala*; IP `127.0.0.1` ou `169.254.x.x`; PIN `1234` ou ausente; crash ou falha ao subir portas TCP/HTTP.
- **Interrupção em caso de falha:** Interromper toda a bateria (os Cenários 2–11 dependem da sala LAN ativa), salvar `logcat` integral do Android 1 e investigar rede/permissões.

---

## Cenário 2 — Convidado Android ingressando na sala

- **Objetivo:** Validar ingresso de convidado Android via QR Code físico (leitor interno) ou link/PIN manual e sincronização TCP em tempo real.
- **Pré-condições:** Sala LAN do Cenário 1 ativa em Android 1; Android 2 no mesmo Wi-Fi com permissão de câmera ativa.
- **Dispositivos envolvidos:** Android 1 (Host) e Android 2 (Convidado Android TCP).
- **Procedimento:**
  1. Iniciar captura `logcat` no Android 2.
  2. No Android 2, abrir o app → Lobby de **Verdade ou Desafio** → tocar em **Entrar em sala**.
  3. Na aba **QR Code**, apontar a câmera do Android 2 para o QR Code na tela do Android 1 (`vd://<IP>:8888/<PIN>`). *(Alternativa se iluminação impedir foco: colar a URL `http://<IP>:8889/?pin=<PIN>` na aba manual e registrar o método utilizado.)*
  4. Preencher apelido `AndroidTeste`, avatar, gênero (ou *Não informado*) e **preferência física explícita** → tocar em **Entrar**.
  5. Conferir a Sala de Espera simultaneamente em Android 1 e Android 2.
- **Resultado esperado:** Android 2 entra na Sala de Espera exibindo seu próprio perfil e o Host; Android 1 exibe `AndroidTeste` como conectado e **aguardando prontidão** (`isReady = false`); nenhuma duplicação de participante e nenhum sobrescrevimento do Host.
- **Evidências obrigatórias:** Prints sincronizados de Android 1 e Android 2 mostrando a lista de 2 participantes.
- **Logs pertinentes:** Sem erros de `HELLO` em `HostServer` (Android 1) e sem falhas de conexão em `GuestClient` (Android 2).
- **Critérios de aprovação:** Handshake TCP concluído, 2 participantes corretos em ambos os aparelhos, perfil preservado e preferência de terceiros não vazada.
- **Critérios de reprovação:** Timeout de conexão na mesma rede; rejeição indevida com PIN válido; participante duplicado; crash no leitor de QR.
- **Interrupção em caso de falha:** Parar, conferir se *AP Isolation* está desativado no roteador e coletar `logcat` de Android 1 e Android 2 antes de tentar novamente.

---

## Cenário 3 — Convidado Web ingressando na sala

- **Objetivo:** Validar ingresso de convidado Web via navegador móvel real usando a URL exibida pelo Host e sincronização HTTP autenticada.
- **Pré-condições:** Sala LAN ativa com Android 1 e Android 2; Smartphone 3 no mesmo Wi-Fi com navegador atualizado (Safari iOS ou Chrome Android) e, preferencialmente, Inspetor Remoto conectado.
- **Dispositivos envolvidos:** Android 1 (Host), Android 2 (Convidado TCP) e Smartphone 3 (Convidado Web).
- **Procedimento:**
  1. No Android 1, tocar em **Copiar Link** ou **Compartilhar** e abrir a URL `http://<IP_HOST>:8889/?pin=<PIN>` no navegador do Smartphone 3 *(ou digitar exatamente a URL exibida na barra de endereços)*.
  2. Conferir que o PIN aparece preenchido automaticamente na página Web.
  3. Preencher apelido `WebTeste`, escolher avatar, gênero e **preferência física explícita** → tocar em **Entrar na Sala**.
  4. Observar atualização nos três dispositivos (Android 1, Android 2 e Smartphone 3).
- **Resultado esperado:** Navegador exibe `● Conectado`, sala `#<PIN>`, 3 participantes (`HostTeste`, `AndroidTeste`, `WebTeste`), sem erro de CORS ou carregamento; Android 1 e Android 2 exibem `WebTeste` conectado e aguardando prontidão.
- **Evidências obrigatórias:** Print do Smartphone 3 na Sala de Espera Web + print do Android 1 mostrando 3 participantes + print da aba Network mostrando `POST /api/join` `200` e `GET /api/state` `200` (com header `Authorization` ocultado).
- **Logs pertinentes:** Sem avisos de erro em `WebGuestHttpServer` (Android 1); no navegador Web, anotar o `deviceId` atribuído ao convidado (`WEB_...`) visível no JSON de `/api/state` (sem expor `sessionToken`).
- **Critérios de aprovação:** 3 participantes sincronizados em todas as telas; `POST /api/join` e `GET /api/state` retornando `200 OK`; zero erros de console/CORS.
- **Critérios de reprovação:** Página não carrega; erro CORS; falha ao enviar `/api/join`; participante não aparece no Host/Android 2; preferência de outro participante aparece vazada na resposta Web.
- **Interrupção em caso de falha:** Interromper e verificar conectividade HTTP na porta `8889`, console do navegador e `logcat` do `WebGuestHttpServer`.

---

## Cenário 4 — Cadastro individual de perfil e prontidão

- **Objetivo:** Validar edição individual de perfil pelos convidados (Android e Web), obrigatoriedade de preferência explícita e invalidação de `isReady` ao editar perfil após confirmar prontidão.
- **Pré-condições:** Android 1, Android 2 e Smartphone 3 na Sala de Espera (Cenário 3 concluído).
- **Dispositivos envolvidos:** Android 1, Android 2 e Smartphone 3.
- **Procedimento:**
  1. No Android 2, tocar em **Estou Pronto** e confirmar que Android 1 e Smartphone 3 passam a exibir `AndroidTeste` como `Pronto`.
  2. No Android 2, editar o próprio perfil (alterar apelido ou avatar/preferência) e salvar. Confirmar que `AndroidTeste` volta automaticamente para **Aguardando** (`isReady = false`).
  3. No Smartphone 3 (Web), tocar em **Confirmar: ESTOU PRONTO ✅** e confirmar exibição `🟢 PRONTO` nos três aparelhos.
  4. No Smartphone 3 (Web), editar seu apelido ou preferência física na seção de perfil e salvar. Confirmar o toast de atualização e que `WebTeste` volta automaticamente para **🟡 AGUARDANDO** (`isReady = false`).
  5. Confirmar que o Host não possui controle para sobrescrever a preferência física de `AndroidTeste` ou `WebTeste`.
- **Resultado esperado:** Edição individual sincroniza em tempo real para todos; qualquer alteração de perfil após `Pronto` invalida `isReady` nos dois canais (TCP e Web); preferências individuais continuam privadas entre convidados.
- **Evidências obrigatórias:** Prints antes e depois da edição de perfil em Android 2 e Smartphone 3 + print no Host mostrando transição `Pronto → Aguardando`.
- **Logs pertinentes:** Requisições `POST /api/ready` `200` e `POST /api/profile` `200` no Smartphone 3; ausência de erros em `LocalRoomSyncEngine`/`HostServer`.
- **Critérios de aprovação:** Invalidação de prontidão comprovada em TCP e Web; atualização de perfil preservada; zero vazamento de preferência de terceiros.
- **Critérios de reprovação:** Convidado permanece `Pronto` após alterar perfil; perfil editado se perde ou reverte; Host consegue alterar preferência de convidado.
- **Interrupção em caso de falha:** Salvar prints e logs imediatos e marcar `FALHOU`.

---

## Cenário 5 — Bloqueio de início com participantes não prontos

- **Objetivo:** Validar que o Anfitrião é estritamente bloqueado de iniciar a partida ou o countdown enquanto houver qualquer convidado não pronto.
- **Pré-condições:** Sala com 3 participantes (Cenário 4); ao menos `WebTeste` ou `AndroidTeste` em estado `Aguardando` (`isReady = false`).
- **Dispositivos envolvidos:** Android 1, Android 2 e Smartphone 3.
- **Procedimento:**
  1. Garantir que `AndroidTeste` está `Pronto` e `WebTeste` permanece `Aguardando`.
  2. No Android 1, observar o indicador de status da sala (`Aguardando`), o painel de pendências e o botão **Iniciar Partida**.
  3. Tentar tocar repetidamente no botão de iniciar no Android 1.
  4. Inverter: desmarcar `AndroidTeste` e marcar `WebTeste` como `Pronto`; tentar iniciar novamente no Android 1.
- **Resultado esperado:** Botão de início permanece bloqueado/desabilitado; painel explicita claramente que faltam convidados confirmarem prontidão; nenhum countdown é disparado e nenhum aparelho entra em partida.
- **Evidências obrigatórias:** Print do Android 1 exibindo o painel de pendências e o botão bloqueado.
- **Logs pertinentes:** Ausência de transição para `GAME_IN_PROGRESS` ou countdown nos logs.
- **Critérios de aprovação:** Início bloqueado em 100% das tentativas enquanto houver ao menos um convidado não pronto.
- **Critérios de reprovação:** Partida ou countdown inicia com convidado pendente.
- **Interrupção em caso de falha:** Falha crítica de domínio; interromper imediatamente e coletar logs completos.

---

## Cenário 6 — Início com todos os requisitos satisfeitos

- **Objetivo:** Validar liberação autoritativa de início, contagem regressiva sincronizada e entrada simultânea dos três dispositivos na partida ativa.
- **Pré-condições:** Sala com Android 1, Android 2 e Smartphone 3 conectados com perfis completos.
- **Dispositivos envolvidos:** Android 1, Android 2 e Smartphone 3.
- **Procedimento:**
  1. Confirmar **Estou Pronto** no Android 2 (`AndroidTeste`) e no Smartphone 3 (`WebTeste`).
  2. Verificar que o Android 1 muda o badge para **Pronto para iniciar** e habilita o botão **Iniciar Partida**.
  3. Tocar em **Iniciar Partida** no Android 1 e observar a contagem regressiva simultânea nos três aparelhos.
  4. Aguardar o término do countdown e conferir a 1ª rodada exibida em Android 1, Android 2 e Smartphone 3 (incluindo envio de uma reação rápida do Smartphone 3).
- **Resultado esperado:** Countdown sincronizado concluído sem travamentos; os três aparelhos transitam para a partida ao vivo (`GAME_IN_PROGRESS`), exibindo rodada/carta/vez de forma coerente.
- **Evidências obrigatórias:** Vídeo curto (ou sequência de prints com horário) dos 3 dispositivos no countdown e na 1ª rodada ao vivo.
- **Logs pertinentes:** Sem exceções em `LocalRoomSyncEngine`, `HostServer`, `GuestClient` e `WebGuestHttpServer`; `GET /api/state` retornando `"roomState": "GAME_IN_PROGRESS"`.
- **Critérios de aprovação:** Transição sincronizada nos 3 aparelhos e reação/interação funcional.
- **Critérios de reprovação:** Botão continua bloqueado com todos prontos; algum convidado fica preso na sala de espera após o Host iniciar; crash na entrada do jogo.
- **Interrupção em caso de falha:** Salvar logs dos 3 dispositivos antes de encerrar a partida.

---

## Cenário 7 — Desconexão transitória e reconexão Web *(CRITÉRIOS REFORÇADOS)*

- **Objetivo:** Validar que timeout de inatividade Web transiciona o convidado para `RECONNECTING` (sem remoção imediata), cancela countdown se ativo, preserva credencial na janela de 18 s, recupera o **mesmo `deviceId`** sem duplicação, mantém `isReady = false` e não sofre remoção posterior por timer residual.
- **Pré-condições:** Criar nova sala limpa (ou voltar à Sala de Espera) com Android 1 (Host), Android 2 (`Pronto`) e Smartphone 3 (`WebTeste`, `Pronto`). **Anotar o `deviceId` exato de `WebTeste` (`WEB_...`)** via Inspetor Remoto no JSON de `/api/state`.
- **Dispositivos envolvidos:** Android 1 (Host), Android 2 (opcional para validar countdown/visão de terceiros) e Smartphone 3 (Convidado Web).
- **Atenção crítica de temporização (confirmada no código):**
  - Timeout Web no servidor: **`60 s`** + ciclo de varredura até **`15 s`** → `RECONNECTING` aparece no Host entre **60 s e 75 s** de silêncio.
  - Janela de tolerância no servidor: **`18 s`** após aparecer `RECONNECTING`.
  - **Não desligar o Wi-Fi com a aba Web ativa em primeiro plano**, pois 5 falhas seguidas (~5–23 s) encerram a sessão local no JS antes dos 60 s. Use o bloqueio de tela / envio para segundo plano abaixo!
- **Procedimento:**
  1. Confirmar que `WebTeste` está `🟢 PRONTO` e que a sala exibe **Pronto para iniciar** no Android 1. Registrar horário `T0` e iniciar cronômetro.
  2. No Smartphone 3, **enviar o navegador para segundo plano e bloquear a tela** (sem fechar a aba!). *(Opcional para testar cancelamento de countdown: se desejar observar o cancelamento ao vivo, iniciar o countdown no Android 1 por volta de `T0 + 58 s` caso o countdown ainda esteja ativo no momento da detecção, ou registrar o bloqueio imediato de início.)*
  3. Observar a tela do Android 1 entre **`T0 + 60 s` e `T0 + 75 s`** até `WebTeste` mudar para **`Reconectando...`** (`RECONNECTING`), perder o selo `Pronto`, cancelar eventual countdown ativo e bloquear o botão **Iniciar Partida**. Anotar o instante exato `T1`.
  4. **Imediatamente dentro de 5–10 segundos após `T1` (ou seja, bem antes de `T1 + 18 s`):** desbloquear o Smartphone 3 e voltar para a aba do navegador.
  5. Aguardar 2–3 segundos para o próximo `GET /api/state` completar automaticamente.
  6. Conferir nos 3 aparelhos e no Inspetor Remoto: `WebTeste` voltou para `Conectado`, contagem total de participantes continua idêntica, `deviceId` é exatamente o mesmo `WEB_...`, perfil completo preservado e `isReady = false` (`🟡 AGUARDANDO`).
  7. **Teste anti-timer residual (obrigatório):** manter a aba Web ativa e conectada por mais **40 segundos (> 2× a janela de 18 s)** e confirmar que `WebTeste` **NÃO** é removido nem derrubado por nenhum timer antigo.
  8. Reconfirmar **Estou Pronto** no Smartphone 3 e confirmar que a sala volta a liberar início.
- **Resultado esperado:** Transição `CONNECTED → RECONNECTING → CONNECTED` sem remoção nem duplicação, mesmo `deviceId`, `isReady = false` após reconectar, nenhum timer residual após +40 s.
- **Evidências obrigatórias:**
  1. Print/JSON do `deviceId` (`WEB_...`) **antes** da queda.
  2. Print do Android 1 em `T1` exibindo `WebTeste` em **`Reconectando...`** e início bloqueado.
  3. Print/JSON **após** a reconexão comprovando: **mesmo `deviceId`**, `connectionStatus = CONNECTED`, `isReady = false`, contagem inalterada.
  4. Print após **`T1 + 40 s`** comprovando permanência em `CONNECTED` (sem remoção residual).
- **Logs pertinentes:** `logcat` de Android 1 + aba Network do Inspetor Remoto no Smartphone 3 (token redigido).
- **Critérios de aprovação (TODOS obrigatórios):**
  - Mesmo `deviceId` preservado.
  - Zero participantes duplicados.
  - Transição `RECONNECTING` confirmada visualmente e bloqueio de início/cancelamento de countdown validado.
  - Retorno a `CONNECTED` automático sem novo login.
  - `isReady = false` após reconexão.
  - Nenhuma remoção por timer residual após > 40 s.
- **Critérios de reprovação:** Remoção imediata aos 60 s sem passar por `RECONNECTING`; duplicação do convidado; novo `deviceId`; `isReady` restaurado automaticamente como `true`; remoção após reconectar por timer obsoleto.
- **Interrupção em caso de falha:** Salvar imediatamente `logcat` do Host e Network log do Smartphone 3, marcar `FALHOU` e encerrar este cenário.

---

## Cenário 8 — Desconexão transitória e reconexão TCP *(CRITÉRIOS REFORÇADOS)*

- **Objetivo:** Validar queda transitória de rede do Convidado Android (TCP), transição para `RECONNECTING`, cancelamento de countdown ativo, preservação do mesmo `deviceId` na reconexão dentro da janela de **18 s**, `isReady = false` e ausência de timer residual.
- **Pré-condições:** Sala de Espera ativa com Android 1 (Host) e Android 2 (`AndroidTeste`, `Pronto`). Captura `logcat` ativa nos dois Androids.
- **Dispositivos envolvidos:** Android 1 (Host) e Android 2 (Convidado Android TCP).
- **Procedimento:**
  1. Confirmar `AndroidTeste` como `Pronto` no Android 1 e registrar o `deviceId` de `AndroidTeste` (conferível no `logcat` do Host ou na lista de dispositivos via Web Inspector caso Smartphone 3 também esteja na sala — recomendado manter Smartphone 3 conectado como observador de JSON!).
  2. Iniciar contagem regressiva no Android 1 (se desejar validar cancelamento ao vivo) ou observar o status `Pronto para iniciar`.
  3. No Android 2, **desativar o Wi-Fi** (ou ativar Modo Avião) imediatamente e iniciar cronômetro (`T0`).
  4. Observar no Android 1 a transição de `AndroidTeste` para **`Reconectando...`** (ocorre imediatamente se o socket fechar ou em até 18 s por timeout TCP) e o **cancelamento imediato** de eventual countdown ativo. Anotar `T1`.
  5. **Dentro de 5–8 segundos após `T1` (antes de `T1 + 18 s`):** reativar o Wi-Fi no Android 2 e aguardar a reconexão TCP automática do `GuestClient` (tentativas com backoff 1 s / 2 s / 4 s).
  6. Conferir em Android 1, Android 2 (e JSON do Smartphone 3 observador): `AndroidTeste` retorna para `CONNECTED`, **mesmo `deviceId`**, sem duplicação, perfil preservado e **`isReady = false`**.
  7. **Teste anti-timer residual (obrigatório):** manter Android 2 conectado por mais **40 segundos (> 2× a janela de 18 s)** e confirmar que permanece `CONNECTED`.
- **Resultado esperado:** Simetria total com o fluxo Web: `CONNECTED → RECONNECTING → CONNECTED`, mesmo `deviceId`, zero duplicatas, `isReady = false`, zero remoção residual.
- **Evidências obrigatórias:** Print do Host em `RECONNECTING` + print pós-reconexão + JSON/log comprovando mesmo `deviceId` e `isReady = false` + print após +40 s.
- **Logs pertinentes:** `HostServer` no Android 1 (`ClientHandler read ended for device <deviceId>` ou `Client <deviceId> timed out after 18000ms`), `GuestClient` no Android 2 (`Connection attempt failed (reconnect=true, ...)`).
- **Critérios de aprovação (TODOS obrigatórios):** Preservação do mesmo `deviceId`; ausência de duplicação; transição `RECONNECTING` + cancelamento de countdown; retorno a `CONNECTED`; `isReady = false` após retorno; ausência de timer residual após +40 s.
- **Critérios de reprovação:** Remoção imediata sem `RECONNECTING`; criação de participante duplicado; `isReady` voltar como `true`; queda definitiva após reconectar por timer residual.
- **Interrupção em caso de falha:** Salvar `logcat` completo de Android 1 e Android 2 imediatamente e marcar `FALHOU`.

---

## Cenário 9 — Expiração definitiva da janela de tolerância *(CRITÉRIOS REFORÇADOS)*

- **Objetivo:** Comprovar que, após expirar a janela de **18 s** sem retorno, o participante (Web e TCP) é removido definitivamente, sua credencial é revogada na `RoomAuthRegistry` e qualquer tentativa tardia com a sessão antiga é rejeitada autoritativamente (**HTTP `401`** no Web; **`JOIN_REJECTED`** no TCP).
- **Pré-condições:** Sala de Espera ativa com Android 1 (Host), Android 2 (`AndroidTeste`) e Smartphone 3 (`WebTeste`) conectados; Inspetor Remoto ativo no Smartphone 3 e `logcat` ativo em Android 1 e Android 2.
- **Dispositivos envolvidos:** Android 1, Android 2 e Smartphone 3.
- **Procedimento — Parte A (Convidado Web):**
  1. No Smartphone 3, enviar o navegador para segundo plano e bloquear a tela (`T0`).
  2. Observar no Android 1 `WebTeste` entrar em `Reconectando...` (entre `T0 + 60 s` e `T0 + 75 s`) e aguardar **mais 25 segundos completos** (total **> 100 s** desde `T0`) até `WebTeste` ser **removido definitivamente** da lista no Android 1.
  3. Desbloquear o Smartphone 3 e retornar à aba do navegador (o polling `GET /api/state` tentará usar o token antigo que ainda estava em memória).
  4. Registrar na aba **Network** do Inspetor Remoto a resposta **HTTP `401`** do servidor e na tela a mensagem `"Sessão encerrada ou você foi removido da sala."` com retorno ao formulário de ingresso.
- **Procedimento — Parte B (Convidado Android TCP):**
  1. No Android 2, desativar o Wi-Fi (`T2`).
  2. Observar no Android 1 `AndroidTeste` entrar em `Reconectando...` e aguardar **> 25 segundos após `RECONNECTING`** (total **> 45 s** desde `T2`) até `AndroidTeste` ser removido definitivamente da lista no Android 1.
  3. Reativar o Wi-Fi no Android 2 e observar o comportamento: qualquer tentativa tardia usando o token antigo deve ser rejeitada pelo Host (`JOIN_REJECTED` / retorno à tela de ingresso sem ressuscitar o participante antigo).
- **Resultado esperado:** Remoção definitiva única de ambos; credenciais revogadas na `RoomAuthRegistry`; Web recebe **HTTP `401`** explícito; TCP recebe rejeição e não consegue ressuscitar a sessão expirada.
- **Evidências obrigatórias:**
  - **Web:** Print da aba Network mostrando **`GET /api/state → 401`** (token ocultado) + print da UI Web encerrada + print da lista do Host sem `WebTeste`.
  - **TCP:** `logcat` de Android 1 (`HostServer`) e Android 2 (`GuestClient`) + print da UI do Android 2 desconectado + print do Host sem `AndroidTeste`.
  - *(Não aceitar apenas o desaparecimento visual da linha na lista do Host como evidência suficiente!)*
- **Logs pertinentes:** `HostServer` (Android 1), `GuestClient` (Android 2) e Network log HTTP `401` (Smartphone 3).
- **Critérios de aprovação:** Remoção definitiva confirmada no Host **E** comprovação de revogação real (**HTTP `401`** no Web e rejeição de reconexão tardia no TCP sem duplicação nem ressurreição).
- **Critérios de reprovação:** Participante consegue continuar lendo `/api/state` (`200`) ou reconectando com sessão expirada; participante nunca é removido após expirar a janela; remoção duplicada/crash.
- **Interrupção em caso de falha:** Falha crítica de segurança/ciclo de vida; salvar todos os logs e marcar `FALHOU`.

---

## Cenário 10 — Saída voluntária do anfitrião *(CRITÉRIOS REFORÇADOS — CONTRATO R3 HTTP 410)*

- **Objetivo:** Validar encerramento determinístico e sincronizado da sala pelo Anfitrião, garantindo entrega efetiva de **`ROOM_CLOSED`** no TCP e **`HTTP 410 Gone`** no Web antes do desligamento do `ServerSocket` HTTP, revogação imediata das credenciais, rejeição de novas entradas e ausência de servidores ou jobs órfãos.
- **Pré-condições:** Sala de Espera ativa com Android 1 (Host), Android 2 (`AndroidTeste`) e Smartphone 3 (`WebTeste`) conectados e com a aba **Network** (*Preserve log* ativo) aberta no Inspetor Remoto do Smartphone 3.
- **Dispositivos envolvidos:** Android 1, Android 2 e Smartphone 3.
- **Procedimento:**
  1. No Android 1, acionar a saída/encerramento voluntário da sala e confirmar no diálogo de confirmação (`leaveRoom()`).
  2. Observar imediatamente Android 2 e Smartphone 3 (mantendo a aba **Network** do Smartphone 3 visível):
     - **Android 2 (TCP):** observar o encerramento imediato da sala por `ROOM_CLOSED` (sem iniciar tentativas de reconexão).
     - **Smartphone 3 (Web):** observar o próximo ciclo de polling `GET /api/state` (em até **~1 s**, coberto pela janela de drenagem sincronizada de até **`2.500 ms`** no servidor) retornar **`HTTP 410 Gone`** e encerrar a sessão imediatamente.
  3. Verificar na aba **Network** do Smartphone 3, durante 10 segundos após o `HTTP 410`, que **nenhuma nova requisição `/api/state`** volta a ser disparada (polling interrompido).
  4. Após **3 segundos** do encerramento (quando o `ServerSocket` HTTP já concluiu a drenagem e fechou a porta), tentar recarregar/acessar `http://<IP_HOST>:8889/?pin=<PIN>` no Smartphone 3 para confirmar recusa de conexão (porta fechada e servidor encerrado).
  5. No Android 1, criar rapidamente uma nova sala (ou retornar ao Lobby) para confirmar que as portas `8888`/`8889` foram liberadas sem erro de *bind* nem vazamento de sessão anterior.
- **Código HTTP esperado (Web):** **`HTTP 410 Gone`** com corpo JSON `{"ok":false,"roomState":"ENDED","error":"Sala encerrada pelo anfitrião."}`.
- **Momento esperado de recebimento (Web):** No próximo polling `GET /api/state` (intervalo de `1.000 ms`) ou na próxima ação `/api/*`, recebido **antes** do desligamento do `ServerSocket` HTTP durante a drenagem sincronizada (encerramento imediato logo após entrega a todos os convidados Web pendentes, ou no teto determinístico de **`2.500 ms`** caso algum cliente Web esteja offline).
- **Comportamento esperado do navegador (Smartphone 3):** Recebe `HTTP 410 Gone` sem cair na contagem de 5 falhas de rede; executa `terminateLocalSession('A sala foi encerrada pelo Anfitrião.')`; interrompe imediatamente o polling (`clearInterval(pollTimer)`); limpa `mySessionToken` e o estado privado da UI; retorna à tela de ingresso exibindo `"A sala foi encerrada pelo Anfitrião."`. Novas tentativas de `/api/join` recebem `HTTP 410` durante a drenagem e falha de conexão após o fechamento do `ServerSocket`.
- **Comportamento esperado do convidado Android TCP (Android 2):** Recebe sincronamente `SYNC_SESSION (ENDED)` + `ROOM_CLOSED` antes do fechamento do `HostServer`; sai imediatamente da sala com aviso de encerramento; não entra em `HOST_UNSTABLE` nem inicia loop de reconexão.
- **Resultado esperado consolidado:** Credenciais Web e TCP revogadas imediatamente no Host; TCP notificado por `ROOM_CLOSED` e `HostServer` parado imediatamente; Web notificado por **`HTTP 410 Gone`** efetivo com polling parado e `WebGuestHttpServer` parado imediatamente após a entrega (ou no teto de `2.500 ms`); portas `8888` e `8889` liberadas sem jobs nem servidores órfãos.
- **Evidências obrigatórias para aprovação:**
  - **Web (Smartphone 3):** Print da aba **Network** mostrando **`GET /api/state → 410`** com payload `"roomState": "ENDED"` (header `Authorization` redigido) + confirmação de parada total do polling + print da tela Web exibindo `"A sala foi encerrada pelo Anfitrião."` + print da recusa de conexão ao tentar recarregar após > 3 s.
  - **TCP (Android 2):** Print da tela de saída/encerramento no Android 2 + `logcat` de Android 2 confirmando ausência de tentativas de reconexão.
  - **Host (Android 1):** `logcat` de Android 1 contendo `HostServer stopped.` e `WebGuestHttpServer stopped.` + confirmação de abertura limpa de nova sala.
  - *(Nota: HTTP 410 no Cenário 10 só pode ser marcado como comprovado em campo após captura efetiva da resposta `410` no Smartphone 3 durante a execução física — a validação automatizada R3 não substitui esta evidência.)*
- **Logs pertinentes:** `HostServer: HostServer stopped.`, `WebGuestHttpServer: WebGuestHttpServer stopped.` (Android 1); `GuestClient` sem loop de reconexão (Android 2); aba Network do Smartphone 3 com **`HTTP 410`** (`roomState: ENDED`) seguido de silêncio completo de polling.
- **Critérios de aprovação:** `ROOM_CLOSED` efetivo no Android 2 sem reconexão; **`HTTP 410 Gone`** efetivo no Smartphone 3 dentro da janela de drenagem seguido de parada imediata do polling; ambos servidores parados no `logcat` sem erro nem porta/job órfão; nova sala abre normalmente.
- **Critérios de reprovação:** Smartphone 3 recebe apenas erro de rede (`ERR_CONNECTION_REFUSED`) sem receber `HTTP 410` quando estava ativo na tela; convidado Web continua fazendo polling após `410`; convidado Android entra em loop de reconexão; servidor permanece respondendo `200 OK` ou aceitando `/api/join` após saída voluntária; porta presa impede criar nova sala.
- **Interrupção em caso de falha:** Salvar `logcat` de Android 1 e Android 2, capturar a aba Network (com tokens redigidos) do Smartphone 3 e marcar `FALHOU`.

---

## Cenário 11 — Encerramento inesperado do anfitrião *(CRITÉRIOS REFORÇADOS)*

- **Objetivo:** Validar detecção determinística da perda abrupta do Anfitrião (sem aviso `ROOM_CLOSED`) nos convidados TCP e Web, garantindo ausência de espera infinita.
- **Pré-condições:** Sala de Espera ativa com Android 1 (Host), Android 2 (`AndroidTeste`) e Smartphone 3 (`WebTeste`) conectados.
- **Dispositivos envolvidos:** Android 1, Android 2 e Smartphone 3.
- **Procedimento:**
  1. Anotar horário `T0` e iniciar cronômetro.
  2. No Android 1, simular morte súbita do Host: **Forçar Parada (*Force Stop*)** do aplicativo nas Configurações do Android (ou deslizar para matar o processo + desativar Wi-Fi do Android 1 imediatamente).
  3. **Sem tocar em Android 2 nem em Smartphone 3**, cronometrar e observar ambos por até 45 segundos:
     - **Smartphone 3 (Web):** observar o pill evoluir de `● Conectado` → `Conexão instável (1/5)...` até `(5/5)` → desconexão definitiva (`"Conexão perdida com o Anfitrião. A sala foi encerrada ou o sinal caiu."`) com parada do polling (esperado em **~5 a 23 s**).
     - **Android 2 (TCP):** observar detecção de instabilidade (`HOST_UNSTABLE` após ~12 s de leitura sem `PING`), tentativas limitadas de reconexão (3 tentativas) e encerramento definitivo da sala (esperado em **~25 a 35 s**).
- **Resultado esperado:** Nenhum convidado entra em espera infinita; ambos detectam a perda do Host e encerram a sessão localmente de forma limpa dentro de ≤ 45 segundos.
- **Evidências obrigatórias:** Vídeo contínuo ou sequência cronometrada de prints em Android 2 e Smartphone 3 (mostrando `T0`, estado instável e encerramento final) + `logcat` de Android 2.
- **Logs pertinentes:** `GuestClient` em Android 2 registrando as 3 tentativas de reconexão (`attempt=1..3`) seguidas de parada definitiva; aba Network do Smartphone 3 confirmando parada das requisições após a 5ª falha.
- **Critérios de aprovação:** Detecção e encerramento determinístico em ambos os clientes (Web ≤ 30 s, TCP ≤ 45 s), sem crash nem loop infinito.
- **Critérios de reprovação:** Cliente fica congelado ou tentando reconectar indefinidamente (> 60 s); crash ao perder conexão.
- **Interrupção em caso de falha:** Se passar de 60 s em loop, gravar 10 s de vídeo + `adb logcat -d` de Android 2 e marcar `FALHOU`.

---

## Cenário 12 — Presencial compartilhado sem criação automática de sala *(CRITÉRIOS REFORÇADOS)*

- **Objetivo:** Confirmar que a modalidade presencial compartilhada (*1 celular compartilhado*) funciona integralmente offline sem criar sala LAN, sem gerar PIN/QR e sem iniciar servidores TCP/HTTP.
- **Pré-condições:** Android 1 sem sala ativa. (Recomendado ativar **Modo Avião** no Android 1 para prova cabal de operação 100% offline.)
- **Dispositivos envolvidos:** Android 1 (apenas 1 aparelho).
- **Procedimento:**
  1. Limpar `logcat` do Android 1 (`adb logcat -c`) e iniciar captura.
  2. Abrir o Lobby de **Verdade ou Desafio** → selecionar **1 Celular Compartilhado**.
  3. Cadastrar 2 participantes com apelido e preferência física explícita → tocar em **Iniciar Partida** e jogar 2 rodadas.
  4. Repetir brevemente a verificação de entrada no Lobby de **Eu Nunca** e **Leilão de Desejos** confirmando que nenhum deles cria sala LAN.
  5. Inspecionar o `logcat` capturado durante toda a execução.
- **Resultado esperado:** Partida presencial inicia diretamente sem tela de Sala de Espera, sem PIN, sem QR Code e sem abrir `HostServer` nem `WebGuestHttpServer`.
- **Evidências obrigatórias:** Prints do Lobby compartilhado e da partida em andamento (com ícone de Modo Avião se utilizado) + `logcat` comprovando ausência de `HostServer started` e `WebGuestHttpServer started`.
- **Logs pertinentes:** Ausência total de logs de inicialização de `HostServer`, `WebGuestHttpServer` e `LocalNetworkEngine.startHostServer`.
- **Critérios de aprovação:** Funcionamento completo offline nos 3 jogos sem qualquer criação automática de sala LAN.
- **Critérios de reprovação:** Exibição de PIN/QR/Sala de Espera no modo compartilhado; inicialização automática de servidor TCP ou HTTP no `logcat`; bloqueio por falta de Wi-Fi.
- **Interrupção em caso de falha:** Salvar `logcat` e print da tela e marcar `FALHOU`.
