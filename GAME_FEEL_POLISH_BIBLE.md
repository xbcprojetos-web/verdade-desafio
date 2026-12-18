# GAME FEEL POLISH BIBLE (BÍBLIA DE POLIMENTO DA SENSAÇÃO DO JOGO)
## "Verdade ou Desafio Extremo" — Duo Connect Design System

Este documento estabelece as leis universais de interação, percepção física e resposta sensorial para o jogo "Verdade ou Desafio Extremo". Ele foi projetado para que cada toque e movimento passe a sensação de manipulação de um objeto físico premium.

---

## 1. AS LEIS DA FÍSICA NO UNIVERSO DUO CONNECT

Para que o jogo se comporte como um universo vivo, todos os componentes seguem três princípios físicos fundamentais:

### A. Princípio da Inércia e Massa (Feedback Tátil)
Todo elemento interativo possui peso virtual. Ao ser pressionado, ele não muda de estado instantaneamente; em vez disso, ele deforma-se sob a pressão do dedo e retorna elasticamente à sua posição original.
*   **Implementação:** Modificador `mgfTactileClick`.
*   **Comportamento:** Escala reduz para `0.94f` com amortecimento elástico no pressionamento e expande de volta para `1.0f` com uma sutil oscilação (mola) ao soltar.

### B. Princípio da Radiação Atmosférica (Aura e Glow)
Tudo o que está ativo emite luz mística. O brilho não é estático; ele respira, reagindo ao tempo e à intensidade emocional do momento.
*   **Implementação:** Modificador `mgfPulsingGlow`.
*   **Comportamento:** Variação constante e circular da opacidade da aura neon entre `0.15f` e `maxAlpha` (ajustado de acordo com a urgência do turno) em um ciclo contínuo de 2000ms.

### C. Princípio da Fluidez Ambiental (Clima e Partículas)
O plano de fundo nunca é um fundo morto de pixels. Ele representa o ar, a eletricidade e a sintonia do casal em tempo real.
*   **Implementação:** `MgfAmbientParticles`.
*   **Comportamento:** Partículas discretas e flutuantes que mudam de velocidade, direção e brilho dependendo do nível de tensão da rodada ou do modo de jogo selecionado.

---

## 2. REGRAS DE HIERARQUIA SENSORIAL (FOCO E CONTRASTE)

Para evitar poluição cognitiva e manter a imersão nos momentos dramáticos do jogo, implementamos a regra de **Foco de Atenção Unificado**:

1.  **Elemento Ativo:** Recebe prioridade visual absoluta com auras brilhantes completas, brilho pulsante contínuo e saturação de cor máxima (ex: a carta de Desafio sorteada).
2.  **Elementos Secundários:** Entram em estado de repouso suave. Reduzem seu contraste em `50%`, opacidade para `0.4f` e diminuem movimentos de pulsação para não competir com a atenção do jogador.
3.  **Fundo Vivo:** Mantém o ritmo místico e as partículas no tempo correto, agindo como a âncora que unifica as transições de tela.

---

## 3. AS OITO REGRAS DE OURO DA SENSAÇÃO PREMIUM (MGP)

1.  **Impedir Aparições Secas:** Nada surge ou some do nada. Entradas usam expansão elástica (`scaleIn` com mola) e saídas usam desvanecimento suave (`fadeOut`).
2.  **Curvas de Mola Exclusivas:** Esqueça interpolações lineares artificiais. Usamos curvas de mola (`spring`) com coeficiente de amortecimento otimizado para feedback orgânico de alta fidelidade.
3.  **Tempo de Resposta Instantâneo:** Respostas ao clique ocorrem em menos de 100ms, dando a sensação de resposta física imediata.
4.  **Tremedeira de Urgência (Shake Timer):** Quando o tempo está acabando (menos de 15 segundos), o cronômetro circular vibra fisicamente em coordenadas aleatórias sutis, transmitindo a adrenalina do momento.
5.  **Brilho Atmosférico Coerente:** A paleta cromática de auras (Azul Verdade, Rosa Desafio e Ouro Premium) reflete estritamente o estado do jogo.
6.  **Edge-to-Edge Perfeito:** O preenchimento visual vai de canto a canto, contornando a câmera e as barras do sistema Android sem qualquer quebra de layout.
7.  **Sincronia Silenciosa:** O progresso do relacionamento e status de sincronização ocorrem de forma 100% oculta e velada, sem interromper a magia lúdica.
8.  **Ausência de Debugs e HUD Burocrático:** O jogador enxerga apenas o ritual do jogo. Sem IDs, chips técnicos ou indicadores de sistema.
