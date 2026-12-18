# Session Mode Constitution: Diretrizes Arquiteturais da Plataforma V3
## Estrutura de Domínio, Modelagem de Dados e Impacto de Sistemas (Sprint 62)

---

### 1. Diagnóstico de Suporte Arquitetural Atual
**Pergunta:** *A arquitetura atual do Duo Connect suporta nativamente múltiplos modos de jogo (locais, remotos, híbridos e em grupo)?*

**Diagnóstico de Engenharia:**
Atualmente, **não totalmente**. A arquitetura do Duo Connect foi projetada sob uma forte premissa de **acoplamento local e diádico** (exclusivamente para casais presentes no mesmo espaço físico). 
* **State Management:** O estado do jogo (`GameSession`, `RoundState`, etc.) reside unicamente na memória local do dispositivo (via StateFlows no `RelationshipViewModel` e variáveis de persistência em Compose como `SessionConstitution.activeSession`).
* **Suposição de Dois Jogadores:** A lógica interna assume rigidamente dois perfis (usuário e parceiro). Funções que decidem o próximo jogador (como o `Chaos Turn` ou os seletores de participantes) tratam os jogadores como uma dupla alternada (`selectedPlayer` e `targetPlayer`).
* **Banco de Dados (Room):** O esquema de persistência assume um progresso síncrono e linear do casal, sem suporte a sessões externas em grupo ou estados efêmeros de múltiplos usuários remotos.

Para suportar os novos modos, a fundação técnica do Duo Connect precisa ser elevada para o patamar **Plataforma V3**, onde o **Session Mode** se torna o filtro de maior precedência da aplicação.

---

### 2. Classes Impactadas e Necessidade de Refatoração

Abaixo estão mapeados os componentes de software que sofrerão o maior impacto de reengenharia:

```
┌────────────────────────────────────────────────────────┐
│               SessionMode (Novo Enumerador)            │
│  - LOCAL_COUPLE  - LOCAL_GROUP  - REMOTE_COUPLE       │
│  - REMOTE_GROUP  - HYBRID                              │
└───────────────────────────┬────────────────────────────┘
                            │ (Injeta Regras de Fluxo)
                            ▼
┌────────────────────────────────────────────────────────┐
│               GameSession (Class de Domínio)           │
│  - Adiciona: sessionMode: SessionMode                  │
│  - Adiciona: participantList: List<Participant>        │
└────────────────────────────────────────────────────────┘
```

#### A. Classes de Domínio e de Configuração:
* **`GameSession`:** Deverá incorporar o campo `sessionMode: SessionMode` e expandir o objeto de configuração (`GameConfig`) para aceitar uma lista dinâmica de participantes (`List<Participant>`), abandonando a modelagem rígida de par fixo.
* **`SessionConstitution`:** A classe que rege as regras globais da sessão ativa precisará ler o modo ativo para determinar limites de tempo, intensidade padrão e tipo de cartas a injetar na partida.

#### B. Componentes do Game Engine (Motores de Decisão):
* **`GameMasterAI`:** O orquestrador geral do jogo de perguntas deve adaptar seu fluxo de turnos. Se estiver em modo `LOCAL_GROUP`, ele selecionará de forma aleatória ou circular entre *N* participantes cadastrados na sessão, em vez de chavear estaticamente entre dois perfis.
* **`ContentDirectorAI`:** Responsável por selecionar as cartas temáticas. Precisará filtrar o baralho com base no modo de jogo (ex: desativar cartas íntimas e sensuais de casal se o modo de jogo selecionado for `LOCAL_GROUP` ou `REMOTE_GROUP`).
* **`ExperienceDirectorAI` (O Diretor de Ritmo):** A curva de estresse e fadiga de atenção hoje assume uma dinâmica de dupla. Em modos de grupo, a curva de experiência precisará considerar a dispersão da atenção entre múltiplos participantes, espaçando os picos de intensidade e diversificando os alvos das ações.

---

### 3. Impacto Sistêmico Detalhado (Matriz de Engenharia)

#### A. Dashboard Principal:
* **Antes:** Exibia o botão "Jogar" que encaminhava direto para a configuração do Verdade ou Desafio.
* **Agora (V3):** Ao selecionar qualquer jogo na Biblioteca, o usuário se depara com a tela soberana: **"Como vocês vão jogar hoje?"**, oferecendo os modos de jogo. A escolha do modo de jogo pré-configura as permissões do lobby de partida.

#### B. Engine e Diretores de Conteúdo:
* O filtro do baralho é alimentado pelo modo de jogo. Cartas marcadas com metadados sensuais (`isSpicy = true`) ou confissões profundas são excluídas dinamicamente em modos de grupo, dando lugar a dinâmicas de festa (*Icebreakers*, *Engraçados*, *Provocações leves*).

#### C. Banco de Dados (Room) e Sincronização:
* As tabelas de histórico precisarão indexar partidas pelo modo correspondente. Sessões de grupo remoto exigirão persistência secundária ou efêmera, de modo a não poluir as estatísticas de sintonia profunda do casal principal.
* **Sincronização:** Os modos remotos (`REMOTE_COUPLE`, `REMOTE_GROUP` e `HYBRID`) demandarão um motor de sincronização em tempo real (ex: Firestore ou WebSockets com mensagens em formato JSON) para garantir que as cartas avançem em perfeita sincronia nos dispositivos de todos os participantes.

#### D. Biblioteca e Exposição de Conteúdo:
* A biblioteca de jogos passará a exibir tags claras de compatibilidade: `"Excelente para Festas"`, `"Exclusivo para Casal"`, `"Suporta Jogadores Remotos"`.

#### E. Monetização (Duo Club):
* Modos que demandam infraestrutura de servidores em tempo real (como os modos `REMOTE_COUPLE`, `REMOTE_GROUP` e `HYBRID`) serão os principais atrativos para a assinatura **Duo Premium**. Usuários gratuitos jogam em rede local ou de forma presencial simples; jogar à distância com salas sincronizadas passa a ser um benefício premium.
