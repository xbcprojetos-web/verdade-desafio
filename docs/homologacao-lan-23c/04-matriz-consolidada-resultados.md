# 04 — Matriz Consolidada de Resultados — Homologação Física LAN (2.3-C)

- **Snapshot-base de origem:** `180c1dfaeed939bc7171424faeb3e3e99da998f1` *(atualizado pelo Micro-Sprint 2.3-C-R3 — aguarda novo snapshot sincronizado no GitHub e auditoria independente antes da geração do APK de campo)*
- **APK de referência:** `br.com.verbumhub.verdadeoudesafio` — `versionName 2.2.1` (`versionCode 6`, variante `debug`, regerar após R3)
- **Estado atual:** **R3 IMPLEMENTADO E VALIDADO AUTOMATICAMENTE — AUDITORIA INDEPENDENTE PENDENTE — HOMOLOGAÇÃO FÍSICA LAN PENDENTE**

---

## 1. Matriz dos 12 Cenários Obrigatórios

| # | Cenário | Dispositivos | Ficha | Critério Reforçado Aplicável | Horário (Início–Fim) | Evidência Visual / Log | Status Atual |
| ---: | --- | --- | --- | --- | --- | --- | --- |
| 1 | Host Android criando sala LAN | Android 1 | Ficha 01 | Criação explícita, IP privado, PIN ≠ `1234`, portas `8888`/`8889` | `—` | Pendente | **NÃO EXECUTADO** |
| 2 | Convidado Android ingressando na sala | Android 1 + Android 2 | Ficha 02 | QR interno (`vd://`) / manual, handshake TCP, sem duplicação | `—` | Pendente | **NÃO EXECUTADO** |
| 3 | Convidado Web ingressando na sala | Android 1 + Android 2 + Smartphone 3 | Ficha 03 | URL `http://<IP>:8889/?pin=<PIN>`, `200 OK`, zero CORS | `—` | Pendente | **NÃO EXECUTADO** |
| 4 | Cadastro individual de perfil e prontidão | Todos (3) | Ficha 04 | Edição pós-pronto invalida `isReady`; zero vazamento de preferências | `—` | Pendente | **NÃO EXECUTADO** |
| 5 | Bloqueio de início com participantes não prontos | Todos (3) | Ficha 05 | Botão bloqueado com pendência explícita; zero início/countdown | `—` | Pendente | **NÃO EXECUTADO** |
| 6 | Início com todos os requisitos satisfeitos | Todos (3) | Ficha 06 | Countdown sincronizado + transição para `GAME_IN_PROGRESS` | `—` | Pendente | **NÃO EXECUTADO** |
| 7 | Desconexão transitória e reconexão Web | Android 1 + Smartphone 3 (+ Android 2) | Ficha 07 | **REFORÇADO:** mesmo `deviceId`, sem duplicação, `RECONNECTING`, cancela countdown, `CONNECTED`, `isReady=false`, sem timer residual (+40 s) | `—` | Pendente | **NÃO EXECUTADO** |
| 8 | Desconexão transitória e reconexão TCP | Android 1 + Android 2 (+ Smartphone 3) | Ficha 08 | **REFORÇADO:** mesmo `deviceId`, sem duplicação, `RECONNECTING`, cancela countdown, `CONNECTED`, `isReady=false`, sem timer residual (+40 s) | `—` | Pendente | **NÃO EXECUTADO** |
| 9 | Expiração definitiva da janela de tolerância | Todos (3) | Ficha 09 | **REFORÇADO:** Web HTTP `401` real, TCP rejeição tardia (`JOIN_REJECTED`), revogação efetiva na `RoomAuthRegistry`, remoção definitiva | `—` | Pendente | **NÃO EXECUTADO** |
| 10 | Saída voluntária do anfitrião | Todos (3) | Ficha 10 | **REFORÇADO (R3):** TCP `ROOM_CLOSED` sem reconexão; Web **`HTTP 410 Gone`** (`roomState=ENDED`) efetivo antes do close do `ServerSocket` (drenagem máx. `2,5 s`), polling parado, credenciais revogadas, portas liberadas sem job/servidor órfão | `—` | Pendente | **NÃO EXECUTADO** |
| 11 | Encerramento inesperado do anfitrião | Todos (3) | Ficha 11 | **REFORÇADO:** detecção da perda do Host e encerramento determinístico sem espera infinita (Web ≤ 30 s, TCP ≤ 45 s) | `—` | Pendente | **NÃO EXECUTADO** |
| 12 | Presencial compartilhado sem sala LAN | Android 1 | Ficha 12 | **REFORÇADO:** operação offline sem criar sala LAN nem abrir `HostServer`/`WebGuestHttpServer` | `—` | Pendente | **NÃO EXECUTADO** |

---

## 2. Placar Consolidado (Atualizar Após Execução Presencial)

| Métrica | Valor Atual | Meta para Homologação |
|---|---:|---:|
| Total de cenários obrigatórios | `12` | `12` |
| **APROVADO** | `0` | `12` |
| **FALHOU** | `0` | `0` |
| **NÃO EXECUTADO** | `12` | `0` |

---

## 3. Bloco de Fechamento Pós-Execução (Preencher Após Bateria Presencial)
- **Executor:** `__________________________________`
- **Data da execução:** `____/____/______`
- **Decisão proposta após análise das evidências:**
  - `[ ] HOMOLOGAÇÃO INTEGRAL APROVADA`
  - `[ ] HOMOLOGAÇÃO PARCIAL / PENDENTE`
  - `[ ] HOMOLOGAÇÃO REPROVADA`
- **Justificativa / Próxima ação:** `____________________________________________________________`
