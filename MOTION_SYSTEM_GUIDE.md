# MOTION SYSTEM GUIDE (GUIA DO SISTEMA DE MOVIMENTO)
## "Verdade ou Desafio Extremo" — Duo Connect Design System

O movimento é a alma da experiência cinematográfica de "Verdade ou Desafio Extremo". Este guia documenta as especificações exatas de velocidade, aceleração, curvas de animação e transições de tela oficiais.

---

## 1. ESPECIFICAÇÃO DE CURVAS E VELOCIDADES

Toda animação no jogo deve utilizar as constantes físicas e temporais definidas no sistema de movimento oficial:

### A. Velocidades de Transição (Durations)
*   **Ação Instantânea (Fast):** `150ms`. Usado para realce de bordas, micro-mudanças de opacidade de ícones ou ativação de foco.
*   **Transição de Estado (Normal):** `300ms`. Usado para abertura de menus, transições de abas e expansão de cards de texto.
*   **Revelação Teatral (Cinematic):** `450ms` a `600ms`. Usado para entrada triunfal de cartas de Desafio, giros de roleta, celebrações globais e fechamento de turnos.

### B. Curvas de Aceleração (Easing)
*   **Curva Orgânica (EaseInOutCubic):** Acelera suavemente no início e desacelera elegantemente no final. Ideal para movimentação de painéis laterais.
*   **Desaceleração Macia (EaseOutQuad):** Desaceleração contínua e natural, ideal para elementos que entram voando na tela ou para a desaceleração da roleta.
*   **Retorno Elástico (Spring / Bounce):** Usado para dar peso tátil e sensação física elástica aos botões e cartas de sorteio.

---

## 2. TRANSIÇÕES COERENTES ENTRE ESTADOS DA RODADA

As mudanças entre os estados do jogo utilizam padrões unificados de movimento para que a interface flua como um plano sequência contínuo:

1.  **Entrada de Carta de Pergunta (Verdade/Desafio):**
    *   *Efeito:* A carta surge em escala reduzida `0.85f`, subindo verticalmente por `40.dp` enquanto atinge opacidade máxima.
    *   *Tempo:* `400ms` usando curva elástica.
2.  **Transição de Jogador Sorteado:**
    *   *Efeito:* O avatar do jogador sorteado aumenta de tamanho, a borda dourada acende intensamente, enquanto os demais avatares diminuem suavemente de contraste.
    *   *Tempo:* `300ms` com aceleração suave.
3.  **Tempo Esgotado / Alerta Vermelho:**
    *   *Efeito:* O cronômetro treme fisicamente em eixos aleatórios (`shake animation`) com amplitude de `3.dp` e velocidade de oscilação contínua de alta frequência.
    *   *Tempo:* Loop ativo até a conclusão ou desistência do desafio.
4.  **Celebração e Vitória (Success & Victory):**
    *   *Efeito:* Partículas douradas e rosadas caem em velocidades variadas, acompanhadas de ondas circulares expansivas de luz saindo do centro do cartão premiado.

---

## 3. AMBIENTAÇÃO ATMOSFÉRICA PERMANENTE (AMBIENT MOTION)

Para garantir que o jogo pareça um ecossistema ativo mesmo quando o jogador não está interagindo, as seguintes animações de fundo rodam silenciosamente:

*   **Pulsação de Cristais e Auras:** Opacidade flutua suavemente em ciclos de `2.0s` entre `0.15` e `0.35` nas laterais da tela de gameplay.
*   **Flutuação das Partículas:** Partículas esféricas translúcidas sobem em trajetórias sinusoidais lentas, mudando de cor de acordo com a tensão atual do relacionamento.
*   **Respiração de Cards:** Os cartões principais possuem um sutil efeito de sombra interna móvel que acompanha a pulsação de luz neon.
