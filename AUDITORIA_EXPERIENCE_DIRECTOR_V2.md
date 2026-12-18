# AUDITORIA DE PROSPECÇÃO: EXPERIENCE DIRECTOR V2 (SEM IA GENERATIVA)

Esta auditoria aprofundada avalia os gargalos lógicos, dependências estruturais e oportunidades de centralização do **Experience Director AI (EDS-X)** e de seus motores satélites. O foco exclusivo é elevar a inteligência determinística por meio de regras de estado, heurísticas de comportamento e memórias de sessão atual, sem a necessidade de processamento de IA Generativa na nuvem.

---

## 1. RESPOSTAS ÀS QUESTÕES CHAVE DA AUDITORIA

### 1. Decisões do Gameplay que poderiam ser do Experience Director
Atualmente, o `MechanicsEngine.kt` e o `GameplayFramework.kt` tomam decisões táticas locais que enfraquecem o papel orquestrador do Diretor Narrativo:
* **Sorteio de Castigos/Punições:** O `MechanicsEngine` chama diretamente o `PunishmentSystem.drawPunishment(intensity)`. O Diretor Narrativo não tem voz sobre *quando* e *como* punir. A punição deveria ser decidida com base no nível de **Tensão Acumulada** e **Energia da Mesa** (ex: uma punição leve e cômica para aliviar a tensão extrema, ou uma punição audaciosa para elevar o clima sensual).
* **Definição de Turnos Especiais (Eventos e Mini-Games):** A ocorrência de eventos, mini-games ou cartas especiais é regida por taxas de probabilidade estáticas ou contadores fixos na UI. Quem deveria ditar a inserção de um Mini-Game é o Diretor Narrativo, injetando-o como um dispositivo de **Alívio Cômico** após um pico de tensão emocional.
* **Escolha do Jogador Alvo (Target):** O sorteio do parceiro de desafio na UI ainda é majoritariamente randômico ou circular. O Diretor deveria escolher o alvo de forma a maximizar o impacto dramático (ex: parear um jogador altamente tímido com o mais extrovertido para acelerar o entrosamento).

### 2. Fluxos Presos em Decisões "Fixas" (Determinismo Estático)
* **Ordem de Eventos:** O jogo segue uma linearidade rígida baseada em rodadas mecânicas simples (`totalSessionTurns`). Não há desvios de rota motivados por quebras de expectativa dos jogadores.
* **Distribuição de Cartas:** A alternância entre perguntas leves e desafios sensuais é determinada por pesos de categoria estáticos atrelados à Atmosfera geral, ao invés de se adaptar instantaneamente à curva de engajamento medida no último turno.
* **Mudança de Ritmo e Pausas:** O ritmo é alterado de forma linear. Pausas curtas ou momentos de diálogo livre deveriam surgir espontaneamente quando a telemetria detecta que a **Fadiga Social** está próxima do teto tolerável.

### 3. Elementos Emocionais Não Utilizados (Potencial de Entrada)
Embora os dados do EDS-X modelem teoricamente a mesa, vários sentimentos ainda não influenciam diretamente a mecânica prática do jogo:
* **Vulnerabilidade:** Não há rastreamento de quão exposto um jogador está se sentindo ao aceitar confissões de alta intensidade.
* **Domínio / Submissão:** Jogadores que comandam o ritmo das conversas ou que se submetem facilmente a micos não são classificados, perdendo a chance de equilibrar o protagonismo do jogo.
* **Expectativa e Suspense:** O tempo de transição e a revelação do texto da carta são fixos na interface, em vez de se estenderem (através de micro-delays ou avisos dramáticos do narrador) para criar antecipação.

---

## 4. CRIAÇÃO DE UMA NARRATIVA INVISÍVEL CONTÍNUA

### O que falta hoje para uma narrativa contínua?
Falta um mecanismo de **Encadeamento Semântico Baseado em Heurísticas (ESBH)**. Hoje, cada turno é uma decisão isolada. O sistema sorteia a carta $N$ sem saber detalhadamente o teor narrativo ou o envolvimento pessoal da carta $N-1$.

```
[Fluxo Isolado Atual]
Turno 1: Desafio Físico (A) -> Turno 2: Pergunta Genérica (B) -> Turno 3: Evento Aleatório (C)
(Sem conexão histórica entre os temas ou os jogadores envolvidos)

[Fluxo Contínuo Proposto]
Turno 1: Jogador A revela segredo embaraçoso (Pergunta)
  ↓ (Diretor armazena segredo sob a tag "Cumplicidade_A")
Turno 2: Jogador B (parceiro próximo) é convocado para guardar ou brincar com o segredo de A
  ↓ (Ação física de cumplicidade/tensão)
Turno 3: Mini-Game de aliança entre A e B para consolidar o arco de cumplicidade da partida
```

Para sanar isso sem IA generativa, precisamos categorizar as cartas da biblioteca (`globalLibrary`) com **Tags de Repercussão** (ex: `#Segredo`, `#ToqueMao`, `#OlharFixo`, `#MicoColetivo`). O Diretor Narrativo poderá ler a tag da carta concluída e bonificar imensamente no próximo turno cartas que pertençam ao mesmo arco temático ou que exijam uma contrapartida da pessoa afetada.

---

## 5. MEMÓRIA DE LONGO PRAZO DA SESSÃO ATUAL

O Diretor deve possuir um cadastro de perfis dinâmicos criado em tempo de execução para os jogadores. O mapeamento de comportamento coletará os seguintes dados a cada rodada:

* **Taxa de Recusa de Desafios (`dare_skip_ratio`):** Identifica se o jogador é mais tímido ou confortável em ambiente puramente verbal (Verdades).
* **Índice de Toque Físico (`physical_touch_affinity`):** Rastreia se o jogador costuma aceitar ou pular cartas que envolvem contato físico próximo, delimitando os seus limites anatômicos reais de forma implícita.
* **Grau de Cumplicidade / Rivalidade (`player_affinity_matrix`):** Uma matriz bidimensional que mede o comportamento de troca. Se o jogador A costuma brincar, rir ou escolher o jogador B com frequência, a afinidade aumenta, liberando dinâmicas especiais de cumplicidade.

---

## 6. IDENTIFICAÇÃO AUTOMÁTICA DE PADRÕES (SEM IA)

Utilizando árvores de decisão simples e matrizes estatísticas em tempo real, o motor pode diagnosticar os seguintes perfis comportamentais de forma 100% matemática:

```
[Se skip_ratio > 70% e categoria == Físico]  ──> Perfil: TÍMIDO / LIMITE ANATÔMICO ATIVO
[Se accept_ratio > 90% e intensidade >= 4]   ──> Perfil: OUDACIOSO / CATALISADOR DO CAOS
[Se laughs_made > 5 e micos_accepted > 3]    ──> Perfil: ALÍVIO CÔMICO / MVP DA DIVERSÃO
[Se skip_ratio de A aumenta apenas com B]   ──> Perfil: TENSÃO INDIVIDUAL / BLOQUEIO DE AFINIDADE
```

Estes diagnósticos servirão como modificadores de peso no motor de seleção de conteúdo, blindando jogadores tímidos contra constrangimentos severos e aproveitando os catalisadores de caos para esquentar a partida nos momentos de declínio de energia.

---

## 7. CLASSIFICAÇÃO DA MATURIDADE ARQUITETURAL DO DIRETOR

### **Nota Atual: 7.5 / 10**

#### Justificativa Técnica:
O motor possui uma excelente modelagem vetorial em tempo real através do **EDS-X** e do **UGD**, o que o coloca muito acima da média dos jogos de festa tradicionais (que raramente passam da nota 3.0 ou 4.0). Ele sabe ler a energia da mesa e regular a intensidade total da partida. 

Contudo, ele perde pontos preciosos em **conectividade histórica** e **centralização de decisões**. A interface e os fragmentos de tela (`MechanicsEngine`) ainda interferem na distribuição de cartas e na geração de eventos por meio de triggers estáticos. Além disso, a tomada de decisão do Diretor ainda não reage a padrões de comportamento consolidados de jogadores individuais, agindo como se todos na mesa tivessem a mesma personalidade e tolerância física.
