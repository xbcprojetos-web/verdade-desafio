# Roadmap de Evolução: Plataforma V3 (Duo Connect)
## Planejamento Estratégico de Implementação, Testes e Escalabilidade de Rede

---

### 1. Visão Geral do Rollout Tecnológico
A transição para a **Plataforma V3** representa uma reengenharia estrutural significativa. Tentar implementar todos os 5 modos de sessão simultaneamente aumentaria o risco de regressões e atrasos na entrega. 

Propomos um cronograma modular em **3 Horizontes de Entrega**, garantindo estabilidade e testes minuciosos a cada etapa.

---

### 2. Horizonte 1: Refatoração de Domínio e Modos Locais (Sprint 63 - 64)
*Foco: Romper a barreira do casal diádico no ambiente presencial, testando o suporte de múltiplos jogadores sem depender de servidores remotos.*

* **Métricas Alvo:** Zero travamentos na alternância de participantes; suporte fluido para até 12 jogadores em um celular presencial.
* **Marcos de Entrega:**
  * **Sprint 63 (Domínio de Turnos):**
    * Refatoração da classe `GameSession` para incorporar `SessionMode` e `List<Participant>`.
    * Adaptação do `Chaos Turn` do `GameMasterAI` para rotacionar turnos entre uma lista variável de jogadores.
    * Implementação da tela pré-jogo (Lobby) para cadastro rápido de nomes de participantes.
  * **Sprint 64 (Mapeamento de Conteúdo):**
    * Atualização do `ContentDirectorAI` para ler o modo ativo e aplicar o **Filtro Family-Friendly** em partidas do tipo `LOCAL_GROUP`.
    * Lançamento do modo de jogo *Quem é Mais Provável* na biblioteca, compatível com múltiplos jogadores presenciais.
    * Polimento do HUD e animações de passagem de celular.

---

### 3. Horizonte 2: Sincronização Síncrona e Casal à Distância (Sprint 65 - 66)
*Foco: Lançar a infraestrutura de rede necessária para permitir conexões em tempo real, testando o modelo de casal geograficamente separado.*

* **Métricas Alvo:** Latência de sincronização de tela inferior a 150ms; taxa de reconexão automática em quedas de internet acima de 95%.
* **Marcos de Entrega:**
  * **Sprint 65 (Infraestrutura de Tempo Real):**
    * Desenvolvimento do **State Sync Engine (SSE)** baseado em WebSockets rápidos (ou integração com Firestore Realtime Database).
    * Implementação do sistema de Lobbies Remotos por código PIN alfanumérico.
    * Criação do painel de presença em tempo real ("Quem está conectado na sala").
  * **Sprint 66 (Modo Remote Couple):**
    * Lançamento oficial do modo `REMOTE_COUPLE`.
    * Sincronização síncrona do jogo *Verdade ou Desafio* com mecânica de revelação simultânea de cartas ocultas.
    * Integração de chamada de áudio nativa no app de fundo para acompanhar a gameplay de perto.

---

### 5. Horizonte 3: Festas Virtuais, Híbrido e Monetização (Sprint 67 - 68)
*Foco: Escalar a plataforma para grupos conectados pela internet e monetizar o tráfego remoto com a assinatura premium.*

* **Métricas Alvo:** Suporte a salas virtuais com até 50 jogadores simultâneos; conversão de 3.5% de usuários remotos recorrentes em assinantes Duo Club.
* **Marcos de Entrega:**
  * **Sprint 67 (Remote Group & Hybrid):**
    * Implementação do fluxo de votação móvel simultânea para o modo `REMOTE_GROUP`.
    * Desenvolvimento da visualização híbrida de console (o celular host atua como tela compartilhada e os celulares remotos atuam como controles - estilo *Jackbox Party Pack*).
  * **Sprint 68 (Duo Premium e Lançamento Global):**
    * Ativação do paywall inteligente: modos remotos exigem que pelo menos o criador da sala (Host) possua assinatura **Duo Premium**.
    * Lançamento global de campanhas de marketing focadas na flexibilidade do aplicativo ("Conectados no sofá ou em fusos horários diferentes").
    * Consolidação de logs de usabilidade para refinar continuamente as sugestões contextuais da inteligência artificial.
