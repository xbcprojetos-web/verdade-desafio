# GAME COMPONENT SYSTEM (SISTEMA DE COMPONENTES DO JOGO)
## "Verdade ou Desafio Extremo" — Duo Connect Design System

Toda a interface do jogo foi unificada através de um conjunto de 16 componentes oficiais e modulares definidos em `MasterGameFeelFramework.kt`. Nenhuma tela ou layout deve desenhar elementos ad-hoc ou fora desses padrões.

---

## 1. COMPONENTES DE SUPERFÍCIE E CONTAINER

### 1.1 Container Cinematográfico (`MgfRootContainer`)
O container raiz do jogo. Preenche toda a tela, desenha o gradiente de fundo azulino-purpúreo escuro cósmico e renderiza as partículas ambientais dinâmicas de acordo com o clima emocional da partida.
*   **Parâmetros:**
    *   `climate`: O clima místico atual (ROMANTICO, SENSUAL, MISTERIO, CAOS, VITORIA, CELEBRACAO).

### 1.2 Card Principal (`MgfPrimaryCard`)
O invólucro principal do jogo para telas de menu, configurações de jogadores e fluxos de transição. Possui efeito de vidro escuro, borda dourada cintilante e aura pulsante.

### 1.3 Card Narrativo (`MgfNarrativeCard`)
Usado para textos de contextualização, introduções teatrais, reflexões pós-rodada ou explicações sensoriais. Bordas em degradê roxo cósmico, com preenchimento cinza-escuro translúcido.

### 1.4 Card de Desafio (`MgfChallengeCard`)
A carta de destaque que exibe a pergunta ou ação (Verdade/Desafio) sorteada. Possui o maior destaque tátil, borda brilhante varrida de ponta a ponta na cor correspondente (Azul Verdade ou Rosa Desafio) e sombreamento profundo.

### 1.5 Painel Glass (`MgfGlassPanel`)
Placa de vidro translúcida para agrupar pequenos itens secundários, estatísticas de jogadores ou opções rápidas de configuração sem pesar na tela.

---

## 2. COMPONENTES DE AÇÃO (BOTÕES PREMIUM)

### 2.1 Botão Primário (`MgfPrimaryButton`)
O botão de ação principal (Continuar, Sortear, Iniciar). Possui feedback tátil ao clicar (encolhimento), bordas douradas, fundo roxo-escuro e uma aura pulsante do Rosa Desafio.

### 2.2 Botão Secundário (`MgfSecondaryButton`)
Para ações alternativas ou de menor prioridade (Voltar, Ajustes). Fundo semi-transparente fosco e borda cinza fina, mantendo a tela limpa.

### 2.3 Botão de Perigo (`MgfDangerButton`)
Exclusivo para ações irreversíveis ou de punição extrema (Desistir, Reiniciar Sessão). Brilha em vermelho carmesim vibrante com aura de alta urgência.

---

## 3. INDICADORES DE JOGO (HUD)

### 3.1 Indicador de Tempo (`MgfTimerIndicator`)
Mostra a contagem regressiva circular do turno. Quando o tempo atinge menos de 15 segundos, o círculo ativa um efeito dinâmico de tremor (*shake animation*) de alta vibração, sinalizando urgência em vermelho.

### 3.2 Indicador de Clímax (`MgfClimaxIndicator`)
Substitui as barras técnicas de XP. Representa graficamente a intensidade acumulada da partida por meio de uma barra suave e fluida que transiciona do Azul Verdade ao Rosa Desafio.

### 3.3 Indicador de Rodada (`MgfRoundIndicator`)
Pequeno emblema dourado com bordas discretas, posicionado discretamente na tela para informar o andamento do jogo de maneira refinada.

---

## 4. ELEMENTOS TEATRAIS E ESTRUTURAIS

### 4.1 Painel Narrativo (`MgfNarrativePanel`)
Uma caixa de texto cinematográfica com fundo gradiente preto superior, exibindo legendas místicas em itálico e fonte de alta leitura.

### 4.2 Avatar do Jogador (`MgfPlayerAvatar`)
Círculo neon destacado com as iniciais do jogador ativo. O contorno brilha na cor dourada premium, mantendo a atmosfera lúdica.

### 4.3 Header Minimalista (`MgfHeader`)
O topo da tela de jogo. Possui apenas o botão discreto de retorno (com feedback tátil) e os títulos principais e secundários em caixa alta dourada, eliminando toda poluição visual administrativa.

### 4.4 Footer Invisível (`MgfFooter`)
Um elemento invisível inteligente que gerencia o padding das barras do sistema, garantindo que o jogo preencha a tela perfeitamente (Edge-to-Edge) sem sobrepor botões virtuais do Android.

### 4.5 Separador Premium (`MgfDivider`)
Substitui as linhas cinzas de divisão convencionais. Trata-se de uma linha fina dourada translúcida que se dissipa suavemente nas pontas através de gradientes horizontais transparentes.
