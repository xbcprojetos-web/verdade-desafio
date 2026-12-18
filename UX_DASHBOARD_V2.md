# UX Dashboard V2: Proposta Conceitual da Nova Home do Casal
## Otimização de Retenção, Aceleração de Cliques e Redução de Ruído Cognitivo

---

### 1. A Filosofia "O que podemos fazer hoje?"
O novo Dashboard do Duo Connect deixa de ser um painel técnico de progresso para se tornar um **Hub Ativo de Recomendação Contextual**. Ele responde à principal dor de casais em diferentes estágios de relacionamento: *o tédio ou a falta de assunto no cotidiano*.

Em vez de exibir listas estáticas de jogos, o Dashboard V2 analisa o estado do casal (hora do dia, última interação, streak diário) para gerar uma única e atraente **Ação Recomendada**.

---

### 2. Arquitetura Visual do Novo Dashboard (Foco em Poucos Módulos)

A tela principal é dividida em apenas **três módulos principais organizados verticalmente**:

```
+-------------------------------------------------------------+
|  [♥] Nosso Espaço (Atalho Perfil)       [⚙] Configurações   |
+-------------------------------------------------------------+
|                                                             |
|  MÓDULO 1: O DESAFIO DIÁRIO (Conexão Rápida)                |
|  "Sintonia de Hoje: O que mais irrita o parceiro?"          |
|  [ Botão: Responder em 15s ]                                |
|                                                             |
+-------------------------------------------------------------+
|                                                             |
|  MÓDULO 2: EXPERIÊNCIA RECOMENDADA DO DIA                   |
|  "Sexta-feira à Noite: Que tal apimentar?"                   |
|  Card Hero: [ Jogo: Desejo em Leilão ]                       |
|  Estilo Netflix, arte vibrante, estimativa: 15 mins.        |
|                                                             |
+-------------------------------------------------------------+
|                                                             |
|  MÓDULO 3: WIDGET DE PROGRESSO COMPARTILHADO                |
|  "Nível de Sintonia: 74% (+4% esta semana)"                |
|  Mural de Conquistas Rápidas & Streak (Fogo de 5 dias)     |
|                                                             |
+-------------------------------------------------------------+
```

---

### 3. Detalhamento dos Módulos Principais

#### MÓDULO 1: O Desafio Diário (The Daily Connection Spark)
* **Objetivo:** Garantir abertura diária do app, mesmo quando o casal não tem tempo para jogar uma partida inteira.
* **Mecânica de UX:** Uma única pergunta provocativa ou de alinhamento emocional.
  * O app esconde a resposta do parceiro até que ambos respondam (efeito *revelação* que impulsiona o gatilho de notificação para o outro).
  * Substitui a antiga aba isolada de "Sintonia", integrando-a ao fluxo de primeiro minuto de uso.

#### MÓDULO 2: O Carrossel de Clima Contextual (Recomendador de Jogos)
* **Objetivo:** Apresentar a biblioteca de maneira extremamente segmentada e convidativa, similar ao feed inteligente da *Netflix* ou *Spotify*.
* **Inteligência Contextual:**
  * **Manhã:** Exibe jogos leves e rápidos de conversa ("Café com Perguntas" - 5 min).
  * **Noites de Fim de Semana:** Exibe experiências mais intensas, divertidas ou íntimas ("Verdade ou Desafio", "Desejo em Leilão").
  * **Dias de Semana Úteis:** Exibe jogos de planejamento futuro ou elogios cotidianos.

#### MÓDULO 3: O Coração Conectivo (Nível de Sintonia & Streak)
* **Objetivo:** Fornecer feedback visual instantâneo do valor acumulado que o casal está construindo no relacionamento.
* **Elementos de Game Design:**
  * **Streak de Conexão:** Ícone de chama com a quantidade de dias seguidos que interagiram no app (mecanismo clássico do *Snapchat* e *Duolingo* para reter o usuário).
  * **Nível do Casal:** Uma barra de progresso cintilante com animações suaves de partículas digitais.

---

### 4. Mudança de Paradigma: De Funcionalidades para "Estados de Espírito"
O Dashboard V2 não pergunta "Qual funcionalidade você quer usar?". Ele pergunta "Como vocês estão se sentindo hoje?":

* **"Queremos rir e quebrar o gelo"** -> Direciona para jogos de dinâmica de festa (*Nunca Fui*, *Quem é mais provável*).
* **"Queremos conversar profundamente"** -> Direciona para pacotes temáticos de diálogos difíceis (Finanças, Planos Futuros, Intimidade Emocional).
* **"Queremos esquentar o clima"** -> Direciona para experiências sensuais e de jogos provocantes.

---

### 5. Otimização Adaptativa (Tablet & Foldables)
No design responsive/adaptive de M3, ao rodar em telas maiores (*Expanded/Tablets*), o Dashboard divide o espaço em duas colunas:
* **Esquerda:** O Hub Ativo (Desafio Diário + Recomendação Contextual).
* **Direita:** O painel de Sintonia e História do Casal (Mural compartilhado, preferências salvas, aniversários e lembretes).
Isso evita o estiramento de cards e confere um visual digno de portais de luxo digitais.
