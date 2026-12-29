# 03 — Fichas Individuais de Evidências (12 Cenários LAN)

> **Instruções de preenchimento:** Preencher uma ficha imediatamente após a execução presencial de cada cenário. Todas as fichas iniciam como **`NÃO EXECUTADO`**.
>
> **Regra obrigatória de privacidade:** **Nunca** registrar tokens Bearer, `sessionToken`, `authToken`, senhas de Wi-Fi ou dados pessoais reais nestas fichas ou nos anexos.

---

## Cabeçalho Comum da Bateria de Campo
- **Snapshot-base:** `180c1dfaeed939bc7171424faeb3e3e99da998f1`
- **Versão do APK instalado:** `versionName = 2.2.1` (`versionCode = 6`, variante `debug`)
- **SHA-256 do APK efetivamente instalado:** `________________________________________________________________`
- **Android 1 (Host):** Modelo `________________` | Android `____` | Serial/ID `________` | IP LAN `______________`
- **Android 2 (Convidado TCP):** Modelo `________________` | Android `____` | Serial/ID `________` | IP LAN `______________`
- **Smartphone 3 (Convidado Web):** Modelo `________________` | SO `____` | Navegador e versão `____________________` | IP LAN `______________`
- **Roteador / Topologia Wi-Fi:** Modelo/SSID (mascarado) `________________` | Faixa `2.4/5 GHz` | AP Isolation `Desativado`

---

### Ficha 01 — Cenário 1: Host Android criando sala LAN
- **Número e nome do cenário:** `01 — Host Android criando sala LAN`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________________`
- **Navegador e versão do terceiro dispositivo:** `N/A neste cenário`
- **Identificação dos dispositivos:** Host: `Android 1 (HostTeste)`
- **Resultado esperado:** Criação explícita da sala somente após confirmação; PIN de 4 dígitos (≠ `1234`); IP privado válido; `HostServer` (8888) e `WebGuestHttpServer` (8889) ativos.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-01/host-sala-ativa.png`
- **Logs pertinentes (sem tokens):** `cenario-01/host-logcat.txt`
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 02 — Cenário 2: Convidado Android ingressando na sala
- **Número e nome do cenário:** `02 — Convidado Android ingressando na sala`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `____________` | Android 2: `____________`
- **Navegador e versão do terceiro dispositivo:** `N/A neste cenário`
- **Identificação dos dispositivos:** Host: `Android 1` | Convidado TCP: `Android 2 (deviceId: ________)`
- **Resultado esperado:** Ingresso via QR interno (`vd://`) ou manual; 2 participantes sincronizados sem duplicação; `isReady = false` inicial; perfil preservado.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-02/host.png`, `cenario-02/guest-android.png`
- **Logs pertinentes (sem tokens):** `cenario-02/host-logcat.txt`, `cenario-02/guest-android-logcat.txt`
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 03 — Cenário 3: Convidado Web ingressando na sala
- **Número e nome do cenário:** `03 — Convidado Web ingressando na sala`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Host: `Android 1` | TCP: `Android 2` | Web: `Smartphone 3 (deviceId: WEB_________)`
- **Resultado esperado:** Acesso via `http://<IP>:8889/?pin=<PIN>`; `POST /api/join` `200` e `GET /api/state` `200`; 3 participantes sincronizados; zero erro CORS.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-03/web-sala.png`, `cenario-03/host-3-players.png`, `cenario-03/web-network-200.png`
- **Logs pertinentes (sem tokens):** `cenario-03/host-logcat.txt`, JSON de `/api/state` sanitizado
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 04 — Cenário 4: Cadastro individual de perfil e prontidão
- **Número e nome do cenário:** `04 — Cadastro individual de perfil e prontidão`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Host + TCP (`Android 2`) + Web (`Smartphone 3`)
- **Resultado esperado:** Prontidão sincronizada; edição individual de perfil após `Pronto` invalida `isReady` em TCP e Web; zero vazamento de preferências de terceiros.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-04/antes-edicao.png`, `cenario-04/depois-edicao-unready.png`
- **Logs pertinentes (sem tokens):** `cenario-04/host-logcat.txt`, Network `POST /api/ready` e `POST /api/profile` (`200`)
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 05 — Cenário 5: Bloqueio de início com participantes não prontos
- **Número e nome do cenário:** `05 — Bloqueio de início com participantes não prontos`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Host + TCP + Web
- **Resultado esperado:** Botão de início bloqueado no Host exibindo pendência explícita; nenhum countdown ou partida inicia com convidado não pronto.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-05/host-bloqueado.png`
- **Logs pertinentes (sem tokens):** `cenario-05/host-logcat.txt`
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 06 — Cenário 6: Início com todos os requisitos satisfeitos
- **Número e nome do cenário:** `06 — Início com todos os requisitos satisfeitos`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Host + TCP + Web
- **Resultado esperado:** Countdown sincronizado concluído; os 3 dispositivos entram em `GAME_IN_PROGRESS` com 1ª rodada e reações funcionando.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-06/countdown.mp4` ou prints dos 3 aparelhos na 1ª rodada
- **Logs pertinentes (sem tokens):** `cenario-06/host-logcat.txt`, `cenario-06/guest-android-logcat.txt`
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 07 — Cenário 7: Desconexão transitória e reconexão Web *(REFORÇADA)*
- **Número e nome do cenário:** `07 — Desconexão transitória e reconexão Web`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` (`T0` background) | `__:__:__` (`T1` RECONNECTING) | `__:__:__` (retorno) | `__:__:__` (`T1+40s` fim)
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** `deviceId` Web ANTES: `WEB___________` | `deviceId` Web DEPOIS: `WEB___________`
- **Resultado esperado:** Transição `RECONNECTING` (60–75 s), cancelamento de countdown se ativo, retorno a `CONNECTED` na janela de 18 s com **mesmo `deviceId`**, zero duplicatas, `isReady = false` e zero remoção por timer residual em +40 s.
- **Checklist reforçado:** `[ ] Mesmo deviceId` | `[ ] Sem duplicação` | `[ ] RECONNECTING ok` | `[ ] Countdown cancelado / início bloqueado` | `[ ] Retorno CONNECTED` | `[ ] isReady = false` | `[ ] Sem timer residual (+40s)`
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-07/antes-id.png`, `cenario-07/reconnecting.png`, `cenario-07/reconectado-unready.png`, `cenario-07/apos-40s.png`
- **Logs pertinentes (sem tokens):** `cenario-07/host-logcat.txt`, JSON `/api/state` antes/depois (token redigido)
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 08 — Cenário 8: Desconexão transitória e reconexão TCP *(REFORÇADA)*
- **Número e nome do cenário:** `08 — Desconexão transitória e reconexão TCP`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` (`T0` Wi-Fi off) | `__:__:__` (`T1` RECONNECTING) | `__:__:__` (retorno) | `__:__:__` (`T1+40s` fim)
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3 (observador opcional): `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** `deviceId` TCP ANTES: `____________` | `deviceId` TCP DEPOIS: `____________`
- **Resultado esperado:** Transição `RECONNECTING`, cancelamento de countdown se ativo, retorno a `CONNECTED` na janela de 18 s com **mesmo `deviceId`**, zero duplicatas, `isReady = false` e zero remoção por timer residual em +40 s.
- **Checklist reforçado:** `[ ] Mesmo deviceId` | `[ ] Sem duplicação` | `[ ] RECONNECTING ok` | `[ ] Countdown cancelado / início bloqueado` | `[ ] Retorno CONNECTED` | `[ ] isReady = false` | `[ ] Sem timer residual (+40s)`
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-08/reconnecting.png`, `cenario-08/reconectado-unready.png`, `cenario-08/apos-40s.png`
- **Logs pertinentes (sem tokens):** `cenario-08/host-logcat.txt`, `cenario-08/guest-android-logcat.txt`
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 09 — Cenário 9: Expiração definitiva da janela de tolerância *(REFORÇADA)*
- **Número e nome do cenário:** `09 — Expiração definitiva da janela de tolerância`
- **Data:** `____/____/______`
- **Horário de início e término:** Web `__:__:__`–`__:__:__` | TCP `__:__:__`–`__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Web (`WEB___________`) + TCP (`____________`)
- **Resultado esperado:** Remoção definitiva única; Web recebe **HTTP `401`** ao tentar usar sessão antiga; TCP tem reconexão tardia rejeitada (`JOIN_REJECTED`); revogação efetiva na `RoomAuthRegistry`.
- **Checklist reforçado:** `[ ] Web HTTP 401 comprovado` | `[ ] TCP rejeição tardia comprovada` | `[ ] Revogação efetiva (sessão antiga inutilizada)` | `[ ] Remoção definitiva no Host`
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-09/web-http-401.png`, `cenario-09/web-tela-expirada.png`, `cenario-09/tcp-rejeitado.png`, `cenario-09/host-sem-expirados.png`
- **Logs pertinentes (sem tokens):** `cenario-09/host-logcat.txt`, `cenario-09/guest-android-logcat.txt`, Network HTTP `401` (token redigido)
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 10 — Cenário 10: Saída voluntária do anfitrião *(REFORÇADA — CONTRATO R3 HTTP 410)*
- **Número e nome do cenário:** `10 — Saída voluntária do anfitrião`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` (`T0` Saída Host) | Web `410` recebido: `__:__:__` | TCP encerrado: `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug — pós-R3) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Host (`Android 1`) + TCP (`Android 2`) + Web (`Smartphone 3`)
- **Resultado esperado:** Credenciais revogadas imediatamente; Android 2 recebe `ROOM_CLOSED` sem reconexão e `HostServer stopped.`; Smartphone 3 recebe **`HTTP 410 Gone`** (`roomState: ENDED`) no próximo polling (≤ 1 s, janela máx. 2,5 s) **antes** do fechamento do `ServerSocket`, interrompe imediatamente o polling, limpa sessão e exibe `"A sala foi encerrada pelo Anfitrião."`; `WebGuestHttpServer stopped.` registrado no Host; porta `8889` recusando novas conexões após > 3 s; sem job/servidor órfão.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-10/guest-android-encerrado.png`, `cenario-10/web-encerrado-410.png`, `cenario-10/web-network-410-e-polling-parado.png`, `cenario-10/web-porta-fechada-apos-3s.png`
- **Logs pertinentes (sem tokens):** `cenario-10/host-logcat.txt` (`HostServer stopped.` e `WebGuestHttpServer stopped.`), `cenario-10/guest-android-logcat.txt`, Network HTTP `410` (token redigido)
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 11 — Cenário 11: Encerramento inesperado do anfitrião *(REFORÇADA)*
- **Número e nome do cenário:** `11 — Encerramento inesperado do anfitrião`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` (`T0` Force Stop) | Web encerrou: `__:__:__` | TCP encerrou: `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________` | Android 2: `________` | Smartphone 3: `________`
- **Navegador e versão do terceiro dispositivo:** `________________________`
- **Identificação dos dispositivos:** Host (Force Stop) + TCP (`Android 2`) + Web (`Smartphone 3`)
- **Resultado esperado:** Detecção de perda do Host sem espera infinita: Web encerra após 5 falhas (~5–23 s); TCP sinaliza instabilidade (~12 s), tenta 3 reconexões e encerra (~25–35 s).
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-11/video-ou-prints-timeout.mp4`
- **Logs pertinentes (sem tokens):** `cenario-11/guest-android-logcat.txt`, Network Web parado
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`

---

### Ficha 12 — Cenário 12: Presencial compartilhado sem criação automática de sala *(REFORÇADA)*
- **Número e nome do cenário:** `12 — Presencial compartilhado sem criação automática de sala`
- **Data:** `____/____/______`
- **Horário de início e término:** `__:__:__` até `__:__:__`
- **Versão do APK:** `2.2.1 (versionCode 6 / debug) — SHA-256: ____________`
- **Modelo e versão do SO dos aparelhos:** Android 1: `________________`
- **Navegador e versão do terceiro dispositivo:** `N/A neste cenário`
- **Identificação dos dispositivos:** Android 1 (Modo Avião: `[ ] Sim  [ ] Não`)
- **Resultado esperado:** Partida presencial inicia diretamente nos 3 jogos sem PIN, sem QR Code e sem iniciar `HostServer` ou `WebGuestHttpServer`.
- **Resultado observado:** `____________________________________________________________`
- **Evidência visual:** `cenario-12/lobby-compartilhado.png`, `cenario-12/partida-offline.png`
- **Logs pertinentes (sem tokens):** `cenario-12/host-logcat.txt` (zero logs de start de servidores LAN)
- **Classificação:** `[ ] APROVADO   [ ] FALHOU   [X] NÃO EXECUTADO`
- **Observações e anomalias:** `____________________________________________________________`
