# 01 — Auditoria do Snapshot-Base, Checklist de Dispositivos e Guia de Ambiente

---

## 1. Relatório de Auditoria do Snapshot-Base

### 1.1 Verificação de Integridade do Workspace vs. GitHub
- **Repositório de referência:** `xbcprojetos-web/verdade-desafio` (branch padrão `main`, repositório público).
- **Snapshot-base exigido:** `180c1dfaeed939bc7171424faeb3e3e99da998f1` (`feat(network): add versioned transient disconnects and activity sequences`, data `2026-12-29T11:39:07Z`, parent `91fa55f9e91080a79d1517f4e253fc92d78d6258`).
- **Método de confirmação:** Leitura binária bruta dos 12 arquivos centrais no workspace local comparada byte a byte (SHA-256 completo de 64 caracteres hexadecimais) contra o endpoint raw do commit exato no GitHub (`https://raw.githubusercontent.com/xbcprojetos-web/verdade-desafio/180c1dfaeed939bc7171424faeb3e3e99da998f1/<path>`).
- **Resultado:** **`12/12` arquivos `CORRESPONDENTE` bit-a-bit** (zero diferenças entre o código auditado e o workspace atual).
- **Observação de metadados locais:** O container IAStudio não expõe `.git` local; a integridade foi garantida pela comparação binária direta com o commit remoto.

### 1.2 Identificação do APK Disponível
Extraído diretamente de `app/build.gradle.kts` e do artefato gerado em disco:

| Propriedade | Valor Verificado |
|---|---|
| Caminho do APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Variante | `debug` (`signingConfig = debugConfig`) |
| `applicationId` | `br.com.verbumhub.verdadeoudesafio` |
| `versionName` | `2.2.1` |
| `versionCode` | `6` |
| `minSdk` / `targetSdk` / `compileSdk` | `24` / `36` / `36.1` |
| Tamanho do arquivo | `26.508.598` bytes (~25,28 MB) |
| `SHA-256` completo do APK | `3033992aab9db74ad059d441d8831668c7ba95bb428638f04725290720d3d763` *(conferir antes de instalar ou recalcular ao exportar o APK pelo menu do IAStudio)* |
| Configuração Gradle crítica | `it.forkEvery = 12` (linha 85 de `app/build.gradle.kts`, intacta) |

> **Nota operacional sobre o SHA-256 do APK:** Se o usuário gerar/exportar um novo APK Debug pelo menu do IAStudio ou compilar localmente com `./gradlew :app:assembleDebug`, registrar na ficha o `SHA-256` real do arquivo `.apk` efetivamente instalado nos dois aparelhos Android (comando `sha256sum app-debug.apk` no Linux/macOS ou `Get-FileHash app-debug.apk -Algorithm SHA256` no PowerShell).

### 1.3 Fluxos TCP, Web, QR Code, URL e Temporizações Reais Confirmadas no Código
Todas as informações abaixo foram auditadas diretamente nos arquivos-fonte do snapshot `180c1dfaeed939bc7171424faeb3e3e99da998f1`:

1. **Portas LAN padrão (`RoomSyncProtocol.kt:23-24`, `LocalNetworkEngine.kt`):**
   - Servidor TCP (Convidado Android): porta padrão **`8888`** (com fallback automático em caso de porta ocupada).
   - Servidor HTTP embutido (Convidado Web): porta padrão **`8889`** (com fallback automático em caso de porta ocupada).
   - Descoberta de IP local (`LocalNetworkEngine.getLocalIpAddress()`): prioriza interfaces Wi-Fi privadas (`wlan*`, `swlan*`, `ap*`) com endereços `192.168.x.x`, `10.x.x.x` ou `172.16-31.x.x`, rejeitando loopback (`127.0.0.1`) e link-local (`169.254.x.x`).

2. **ATENÇÃO CRÍTICA — Diferença real entre o QR Code exibido e o Link Web (`LobbyWaitingRoomViews.kt:63-68, 135-165`):**
   - O **QR Code** desenhado na tela de espera do Anfitrião (`host_room_qr_code`) codifica `LocalRoomSyncEngine.getHostRoomQrPayload()`, cujo formato é **`vd://<IP>:8888/<PIN>`** (esquema nativo do aplicativo).
   - O **Link Web** exibido logo abaixo do QR Code (`host_web_guest_url`), e compartilhado pelos botões **"Copiar Link"** / **"Compartilhar"**, tem o formato **`http://<IP>:8889/?pin=<PIN>`** (acrescentando `&tcpPort=<PORTA>` se a porta TCP diferir de `8888`).
   - **Consequência prática no campo:**
     - **Android 2 (Convidado Android):** pode escanear o QR Code usando o **leitor interno do aplicativo** (que interpreta tanto `vd://` quanto `http://`) **ou** colar/digitar o endereço/link manualmente.
     - **Smartphone 3 (Convidado Web — Safari/Chrome):** **NÃO deve usar a câmera nativa do sistema no QR `vd://`** (pois navegadores móveis não abrem o esquema `vd://` diretamente); deve abrir a URL **`http://<IP>:8889/?pin=<PIN>`** diretamente no navegador (digitando ou recebendo via botão *Compartilhar* / *Copiar Link* do Host).
   - **PIN:** 4 dígitos aleatórios (`1000..9999`, nunca `1234`). Na página Web aberta com `?pin=<PIN>`, o campo de PIN já vem pré-preenchido automaticamente (`WebGuestHtmlPage.kt:396-397`).

3. **Temporizações Reais de Produção (FUNDAMENTAL para executar os Cenários 7, 8, 9 e 11 corretamente):**

| Parâmetro | Arquivo-Fonte | Valor Real em Produção | Impacto no Teste Físico |
|---|---|---|---|
| Heartbeat TCP (Host → Guest) | `HostServer.kt:47` | **`5.000 ms` (5 s)** | Host envia `PING` a cada 5 s |
| Timeout de cliente TCP no Host | `HostServer.kt:48` | **`18.000 ms` (18 s)** | Se o socket não cair imediatamente (ex.: queda silenciosa de Wi-Fi), o Host detecta em até 18 s |
| Janela de tolerância de reconexão (TCP e Web) | `LocalRoomSyncEngine.kt:48` | **`18.000 ms` (18 s)** | Tempo que o convidado permanece em `RECONNECTING` antes de expiração definitiva e revogação |
| Timeout de leitura no Cliente TCP | `GuestClient.kt:48` | **`12.000 ms` (12 s)** | Tempo até Android 2 detectar perda silenciosa do Host (`HOST_UNSTABLE`) |
| Reconexão automática no Cliente TCP | `GuestClient.kt:47,49-50` | **3 tentativas** (connect 4 s; backoff 1 s, 2 s, 4 s) | No Cenário 11, Android 2 encerra deterministicamente em **~25–35 s** (sem espera infinita) |
| Polling HTTP do Convidado Web | `WebGuestHtmlPage.kt:557` | **`1.000 ms` (1 s)** | `GET /api/state` a cada 1 s com `Authorization: Bearer <token>` |
| Timeout por requisição Web + limite de falhas | `WebGuestHtmlPage.kt:353-354` | **`3.500 ms`**, máx. **`5` falhas seguidas** | **CRÍTICO:** Se desligar o Wi-Fi com a aba ativa na tela, o JS encerra a sessão local em **~5–23 s** e limpa o token em memória! |
| Timeout de inatividade Web no Host | `WebGuestHttpServer.kt:54` | **`60.000 ms` (60 s)** | Tempo sem requisições autenticadas para o servidor marcar convidado Web como inativo |
| Ciclo de varredura de inatividade Web | `WebGuestHttpServer.kt:55` | **`15.000 ms` (15 s)** | A detecção de inatividade Web ocorre entre **60 s e 75 s**; expiração definitiva entre **78 s e 93 s** |
| Teto da janela de drenagem HTTP `410` no encerramento voluntário *(R3)* | `WebGuestHttpServer.kt` | **`2.500 ms` (2,5 s)** | Mantém `ServerSocket` em modo estritamente terminal (`410`) até todos os convidados Web ativos receberem `HTTP 410` (encerrando imediatamente após a última entrega) ou até o teto de 2,5 s para clientes offline |

> **Atenção operacional para o Cenário 7 (Reconexão Web):** Para acionar a transição `RECONNECTING` no servidor **sem** que o JavaScript da página Web apague o token após 5 falhas de rede em primeiro plano, o teste deve **enviar o navegador do Smartphone 3 para segundo plano / bloquear a tela por ~65–72 segundos** (pausando o `setInterval` do navegador) e **retornar à aba dentro dos 18 segundos seguintes**, assim que o Host exibir o status `Reconectando...`.

---

## 2. Checklist de Preparação dos Três Dispositivos

Antes de iniciar o Cenário 1, confirmar todos os itens abaixo:

### 2.1 Rede Wi-Fi Local
- [ ] Roteador Wi-Fi doméstico dedicado ou conhecido (evitar Wi-Fi corporativo, universitário, hotel ou rede de visitantes).
- [ ] Verificar nas configurações do roteador que **Isolamento de Clientes (*AP Isolation / Client Isolation*) está DESATIVADO**.
- [ ] Evitar VPN ativa em qualquer um dos três aparelhos.
- [ ] Desativar "Alternância automática para dados móveis / Wi-Fi Assist" temporariamente nos testes de queda controlada (ou desativar dados móveis nos três aparelhos durante a bateria, mantendo apenas Wi-Fi).
- [ ] Confirmar que os 3 dispositivos obtiveram IP na mesma sub-rede privada (ex.: `192.168.x.y`).

### 2.2 Dispositivos
- [ ] **Android 1 (Host):** Android 7.0+ (API 24+), bateria ≥ 50%, Depuração USB ativada (para coleta de `logcat`), sem otimização agressiva de bateria bloqueando o app em primeiro plano, tela configurada para não apagar automaticamente durante os testes.
- [ ] **Android 2 (Convidado TCP):** Android 7.0+ (API 24+), bateria ≥ 50%, Depuração USB ativada, permissão de Câmera concedida ao app (para teste de leitura física de QR Code).
- [ ] **Smartphone 3 (Convidado Web):** iPhone com Safari atualizado **ou** Android com Chrome atualizado (preferencialmente iPhone Safari para cobertura cross-platform real), bateria ≥ 50%.
- [ ] **Computador auxiliar (recomendado):** Cabo USB com `adb` instalado para capturar `logcat` de Android 1 e Android 2 e, se disponível, Chrome `chrome://inspect` ou Safari Web Inspector (macOS) para capturar HTTP `200`/`401`/`410` no Smartphone 3.
- [ ] **Relógio sincronizado:** Usar o horário automático da rede nos 3 aparelhos e no computador auxiliar (ou cronômetro visível) para correlação exata de timestamps entre tela e logs.

---

## 3. Guia de Instalação e Configuração do Ambiente

### 3.1 Obtenção e Instalação do APK
1. Exportar/baixar o APK Debug correspondente ao snapshot `180c1dfaeed939bc7171424faeb3e3e99da998f1` (`app-debug.apk`).
2. Registrar o identificador do APK antes de instalar:
   ```bash
   sha256sum app-debug.apk
   ```
3. Instalar o **mesmo APK** em Android 1 e Android 2 (via ADB ou instalador do sistema):
   ```bash
   adb -s <SERIAL_ANDROID_1> install -r app-debug.apk
   adb -s <SERIAL_ANDROID_2> install -r app-debug.apk
   ```
4. Confirmar versão instalada nos dois aparelhos:
   ```bash
   adb -s <SERIAL_ANDROID_1> shell dumpsys package br.com.verbumhub.verdadeoudesafio | grep -E "versionCode|versionName"
   adb -s <SERIAL_ANDROID_2> shell dumpsys package br.com.verbumhub.verdadeoudesafio | grep -E "versionCode|versionName"
   ```
   Esperado: `versionCode=6` e `versionName=2.2.1`.

### 3.2 Identificação do IP Local do Anfitrião
- Ao criar a sala no Android 1, o aplicativo exibirá diretamente o endereço Web no cartão da sala: `http://<IP_HOST>:8889/?pin=<PIN>`.
- Conferência independente do IP Wi-Fi no Android 1 (opcional):
  - **Configurações → Wi-Fi → (rede conectada) → Endereço IP**, ou via ADB:
    ```bash
    adb -s <SERIAL_ANDROID_1> shell ip -4 addr show wlan0
    ```
- Confirmar que `<IP_HOST>` **não** é `127.0.0.1` nem `169.254.x.x`.

### 3.3 Acesso dos Convidados (Fluxo Real Confirmado)
- **Convidado Android (Android 2):**
  1. Abrir o app → acessar o Lobby de **Verdade ou Desafio** → selecionar entrada em sala existente (**Entrar em sala**).
  2. Escolher a aba **QR Code** e apontar a câmera para o QR Code na tela de Android 1 (`vd://<IP>:8888/<PIN>`), **ou** usar a aba manual inserindo `http://<IP>:8889/?pin=<PIN>` ou `<IP>:8888/<PIN>`.
  3. Preencher apelido, avatar, gênero (opcional) e **preferência de interação física (obrigatória)** → tocar em **Entrar**.
- **Convidado Web (Smartphone 3):**
  1. No Android 1, tocar em **Compartilhar** ou **Copiar Link** (ex.: `http://192.168.1.15:8889/?pin=4829`) e enviar ao Smartphone 3, **ou** digitar exatamente a URL exibida no navegador (Safari/Chrome).
  2. Verificar que o PIN de 4 dígitos já aparece preenchido (ou digitar o PIN exibido no Host).
  3. Informar apelido, avatar, gênero (opcional) e preferência física → tocar em **Entrar na Sala**.

### 3.4 Organização da Pasta de Evidências do Executor
Criar no computador uma pasta por execução, por exemplo:
```text
evidencias-lan-23c-YYYYMMDD/
  00-ambiente-info.txt
  cenario-01/ (prints + logs)
  cenario-02/
  ...
  cenario-12/
```
Registrar sempre **horário de início e término (HH:MM:SS)** em cada cenário e **nunca** incluir tokens Bearer ou dados pessoais sensíveis em prints/logs compartilhados.
