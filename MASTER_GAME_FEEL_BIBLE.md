# MASTER GAME FEEL BIBLE (MGF)
## Manual Oficial de Experiência Sensorial, Animações e Materialidade Visual

Este documento define os padrões oficiais e a arquitetura técnica da camada de **Game Feel** e **Materialidade Visual** da plataforma Duo Connect. O objetivo principal do Master Game Feel Framework (MGF) é dar peso físico, toque tátil natural e feedbacks celebratórios extremamente responsivos ao usuário, criando uma experiência contínua e contagiante.

---

## 1. PRINCÍPIOS FUNDAMENTAIS DO GAME FEEL (MGF)

No Duo Connect, os elementos da tela não são apenas layouts de pixel chapados; eles se comportam como objetos físicos dotados de **massa**, **inércia**, **elasticidade** e **luminosidade**.

*   **Responsividade Física (Tactility First):** Cada toque do usuário deve receber confirmação visual instantânea e elástica através de diminuição proporcional de escala seguido por retorno de efeito mola.
*   **Materialidade Volumétrica (Volume & Depth):** Cartas de desafio e roletas possuem profundidade tridimensional expressa por sombras suaves combinadas com bordas de ouro sweep e brilhos radiais auras.
*   **Vida Contínua (Atmosphere):** A interface "respira" mesmo sem interação do usuário por meio do fluxo perpétuo de poeira cósmica (`AmbientFX`) sincronizada com o clima emocional corrente da partida.

---

## 2. PARÂMETROS OFICIAIS DE ANIMAÇÃO & MOTION DESIGN

Toda a movimentação e transição visual do Duo Connect obedece rigidamente à biblioteca de motion design MGF, padronizando a cadência temporal do jogo:

| Momento de Transição | Duração (ms) | Curva de Interpolação (Easing) | Efeito Sensorial Esperado |
| :--- | :--- | :--- | :--- |
| **Entrada de Elementos** | $350ms$ | `FastOutSlowInEasing` / `Spring` | Deslizar acelerado com frenagem natural |
| **Saída / Dissolução** | $280ms$ | `FastOutSlowInEasing` | Sumiço discreto sem reter a atenção do usuário |
| **Transição de Fade Geral** | $220ms$ | `LinearEasing` | Troca de estados suave de opacidade |
| **Destaque Cinematográfico (Zoom)** | $400ms$ | `Spring(LowTension)` | Expansão elástica de foco tridimensional |
| **Glow de Clímax Pulsante** | $1200ms$ | `RepeatMode.Reverse` | Respiração pulsante de energia mística |
| **Feedback de Recompensa (XP)** | $1200ms$ | `Spring(MediumTension)` | Expansão de preenchimento elástico celebratório |

---

## 3. SISTEMA DE MATERIALIDADE VISUAL & MICROINTERAÇÕES

As interações básicas foram redesenhadas para incorporar atrito e reações táteis realistas:

### A. Cliques Táteis (`mgfTactileClick`)
*   **Mecânica:** Reduz a escala para $94\%$ do tamanho original e a opacidade para $85\%$ em um período de $100ms$ na compressão.
*   **Retorno:** Retorna ao tamanho $100\%$ utilizando uma curva elástica `Spring.DampingRatioMediumBouncy` que simula um botão físico de silicone premium.

### B. Brilhos de Aura Mística (`mgfPulsingGlow`)
*   **Mecânica:** Projeta um gradiente radial pulsante em torno do componente que flutua suavemente entre as opacidades de $15\%$ e $45\%$ a cada $2000ms$, dando a sensação de que o botão ou carta está energizado.

### C. Cartas Volumétricas (`MgfPremiumCard`)
*   **Mecânica:** Cartas construídas com acabamento de vidro holográfico fosco (`Color(0xD90F0F12)` - 85% de opacidade) e contornadas com sweep gradient dourado místico que simula metal reluzente ao receber luz.

---

## 4. SISTEMA OFICIAL DE PARTÍCULAS EMOCIONAIS PARAMETRIZADAS

Para evocar o clima psicológico correto em cada turno, o motor de partículas é alimentado com parâmetros exclusivos baseados na tensão e caos do jogo:

```
[Clima Ativo] ──> [Física Direcionada (Gravidade/Drift)] ──> [Cores Semânticas] ──> [Renderização de Brilho]
```

### Parâmetros dos Climas Disponíveis:

1.  **ROMANTICO:**
    *   *Cores:* Tons de rosa choque (`#E91E63`) e magenta pulsante.
    *   *Física:* Partículas leves subindo lentamente em direção ao topo da tela (gravidade $-0.0006f$).
    *   *Ação:* Cria aconchego e promove revelações e momentos de intimidade.
2.  **SENSUAL (Alta Tensão):**
    *   *Cores:* Crimson intenso (`#FF1744`) e carmim profundo.
    *   *Física:* Subida bem vagarosa e densa (gravidade $-0.0004f$), com pouca flutuação horizontal.
    *   *Ação:* Acelera os batimentos e eleva o clima corporal ao máximo.
3.  **MISTERIO (Neutro/Suspense):**
    *   *Cores:* Roxos místicos (`#9C27B0`) e obsidian profundo.
    *   *Física:* Flutuação quase estática (gravidade $-0.0002f$), simulando névoa mágica.
4.  **CAOS (Evento Especial):**
    *   *Cores:* Verde tóxico (`#00E676`), violeta elétrico e azul laser.
    *   *Física:* Partículas velozes que oscilam agressivamente para os lados (drift $0.03f$).
5.  **VITORIA / CELEBRACAO:**
    *   *Cores:* Ouro reluzente (`#FFD700`) e arco-íris festivo.
    *   *Física:* Explosão radial expansiva do centro absoluto com partículas que caem de forma parabólica acelerada.

---

## 5. SISTEMA DE FOCO SELETIVO & CAMADAS (LAYER SYSTEM)

Para reforçar a narrativa visual e evitar fadiga cognitiva, o MGF impõe uma hierarquia de profundidade onde apenas o ator central do momento brilha intensamente:

*   **Foco Ativo (`mgfSelectiveFocus`):** Elementos fora de foco recebem opacidade reduzida para $35\%$ e desfoque Gaussiano de $4dp$ em tempo de transição de $220ms$.
*   **Z-Index Estrito:**
    *   *Z-100:* Confirmações de recompensa, auras de XP e explosões festivas.
    *   *Z-90:* Cartas de desafio ativos.
    *   *Z-80:* Roletas ou tabuleiros de seleção mecânica.
    *   *Z-50:* Game Master / Diálogos Narrativos.
    *   *Z-30:* HUD de pontuação persistente.
    *   *Z-20:* Partículas ativas e auras.
    *   *Z-10:* Iluminação emocional e gradientes.

---

## 6. CELEBRAÇÃO & RECOMPENSA DE FEEDBACK

A atribuição de pontos de Sintonia ou XP no Duo Connect foi re-arquitetada para parecer uma conquista gloriosa:

*   **Barra de XP Animada (`MgfXpProgressBar`):** Quando o jogador ganha XP, a barra de progresso avança usando a mola ultra responsiva `MgfMotion.SpringLowTension` que avança e dá uma pequena oscilação elástica ao atingir o novo valor, acompanhada de brilho dourado e numeração pulsante.
*   **Overlay de Celebração (`MgfCelebrationOverlay`):** Dispara uma explosão festiva instantânea de 45 confetes dourados, magenta e ciano que voam radialmente do centro da tela e caem realisticamente por força gravitacional virtual com atenuação linear de opacidade.
