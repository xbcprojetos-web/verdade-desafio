# Roadmap Narrativo: Evolução Sem IA Generativa

Este roadmap estabelece o plano tático-arquitetural para elevar o **Experience Director AI** ao nível máximo de autonomia determinística. A meta é transformá-lo em um verdadeiro Mestre de Cerimônias completo, sustentado unicamente por regras de estado, heurísticas comportamentais refinadas e encadeamento lógico de conteúdo.

---

## CRONOGRAMA DE EVOLUÇÃO ARQUITETURAL

```
[ FASE 1: Conectividade Temática ] ──> [ FASE 2: Perfilagem Dinâmica ] ──> [ FASE 3: Centralização Core ]
```

---

## DETALHAMENTO DAS FASES

### FASE 1 — Conectividade Temática e Tags de Repercussão

* **Objetivo:** Acabar com as rodadas isoladas e criar um fio condutor (arco narrativo) que interliga os temas de cartas vizinhas na mesa.
* **Ações:**
  * Categorizar todas as cartas da biblioteca (`globalLibrary`) com **Tags de Resposta** (ex: `#SegredoFamiliar`, `#ToqueBraco`, `#ConfissaoAmorosa`).
  * Criar a variável `lastCardTags` no `UniversalGameDirector` para memorizar os temas jogados na rodada anterior.
  * Implementar uma regra de bônus no pipeline de pontuação (`ContentDirectorAI`): se a tag de uma carta sobrevivente estiver semanticamente ligada à tag do turno anterior, ela recebe um bônus de `+55` pontos.
* **Benefícios:** O jogo flui como se estivesse "acompanhando" a conversa dos jogadores. Uma pergunta sobre amizade será naturalmente seguida por uma dinâmica de cooperação ou toque leve entre amigos próximos, em vez de pular erraticamente para um mico bobo sem correlação psicológica.
* **Complexidade:** **Baixa** (exige apenas classificação de strings e novas constantes de peso).

---

### FASE 2 — Perfilagem Dinâmica de Jogadores (Sem IA)

* **Objetivo:** Personalizar as cartas com base no temperamento de cada participante, evitando afastar jogadores timidos e impulsionando os destemidos.
* **Ações:**
  * Implementar no `UniversalGameDirector` uma matriz de estatísticas por participante:
    * `skipRatio` (taxa de recusas).
    * `laughTriggerRatio` (frequência com que faz o grupo rir).
    * `averageAcceptIntensity` (média de intensidade das cartas que completou).
  * Criar um classificador heurístico que associa o participante a uma persona temporária (`TÍMIDO`, `CORAJOSO`, `ENGRAÇADO`, `NEUTRO`).
  * Modificar as regras de seleção de alvos do Diretor para parear temperamentos de forma complementar (ex: o mestre convoca o jogador `ENGRAÇADO` para realizar um desafio humorístico com o jogador `TÍMIDO` para integrá-lo com suavidade).
* **Benefícios:** Máxima segurança psicológica ativa. Os limites físicos dos jogadores são compreendidos implicitamente pelo jogo sem a necessidade de preencher formulários de preferências chatos antes da partida começar.
* **Complexidade:** **Média** (exige armazenamento de objetos em tempo de execução e funções de classificação condicional).

---

### FASE 3 — Centralização Total das Decisões (Pureza de Arquitetura)

* **Objetivo:** Consolidar todas as inteligências de jogo no **Universal Game Director (UGD)**, transformando o `MechanicsEngine` em uma camada puramente visual e reativa de interface Material 3.
* **Ações:**
  * Migrar a lógica de sorteio de castigos automáticos por timeout da interface de tela para o `UniversalGameDirector.kt`.
  * Encapsular o controle de cronômetro no Diretor de Experiência: o mestre dita se a rodada atual é uma "Rodada de Pânico" (cronômetro acelerado de 15 segundos para gerar adrenalina) ou uma "Rodada de Confissão" (sem limite de tempo, com trilha sonora acolhedora).
  * Unificar o controle de desbloqueio de conquistas coletivas e individuais com base nas estatísticas emocionais acumuladas do grupo.
* **Benefícios:** Código limpo e desacoplado. Telas leves, fáceis de manter e altamente otimizadas para performance de renderização no Android.
* **Complexidade:** **Alta** (requer refatoração cuidadosa de callbacks de interface e sincronização de coroutines assíncronas no ViewModel).
