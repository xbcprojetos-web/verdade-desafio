# MICROINTERACTION AUDIT (AUDITORIA DE MICROINTERAÇÕES)
## "Verdade ou Desafio Extremo" — Duo Connect Design System

Este documento audita o comportamento interativo de cada elemento tátil do jogo, assegurando consistência absoluta de feedback e reação física.

---

## 1. COMPRESSÃO AO TOQUE E RETORNO ELÁSTICO (TACTILE CLICK)

Todos os botões e áreas clicáveis foram auditados para garantir que reagem de forma idêntica à pressão física.

```kotlin
// Padrão de Compressão Auditado e Unificado
Modifier.mgfTactileClick(
    enabled = enabled,
    onClick = onClick
)
```

### Comportamento Físico Auditado:
*   **Estado Pressionado (Pointer Down):** O elemento encolhe instantaneamente para `0.94` de sua escala original, simulando a compressão física da matéria sob o peso do dedo.
*   **Estado Liberado (Pointer Up / Click):** O elemento expande de volta para `1.0` utilizando uma curva elástica com efeito mola suave (*dampingRatio = Spring.DampingRatioMediumBouncy*).
*   **Acessibilidade de Alinhamento:** O centro de compressão é mantido estritamente ancorado ao ponto médio geométrico (`TransformOrigin.Center`), evitando oscilações ou deslocamentos laterais indesejados.

---

## 2. PULSAÇÃO DA AURA NEON (AMBIENT GLOW)

Os componentes que exigem destaque visual ativo (como cartas de Desafio ou o botão primário de sorteio) possuem um sistema de glow dinâmico de fundo.

### Comportamento Auditado:
*   **Frequência:** A pulsação ocorre em uma onda senoidal contínua com duração exata de **2000 milissegundos** por ciclo completo.
*   **Intensidade Dinâmica:**
    *   *Estado Padrão:* Brilho varia entre `0.15f` e `0.35f` de opacidade.
    *   *Estado Crítico / Urgência:* Brilho acelerado variando entre `0.25f` e `0.65f` de opacidade na cor vermelha vibrante para elevar a tensão do jogador.

---

## 3. AUDITORIA INDIVIDUAL DE COMPONENTES REATIVOS

| Componente | Tipo de Microinteração | Comportamento de Feedback |
| :--- | :--- | :--- |
| **Botão Primário** | Compressão + Glow Pulsante | Escala para `0.94f` com mola, borda dourada acentuada e aura de brilho ativo do Rosa Desafio. |
| **Botão Secundário** | Compressão + Ripple | Escala para `0.94f` com mola, sem aura de glow externo para manter a discrição na hierarquia. |
| **Botão de Perigo** | Compressão + Glow Crítico | Escala para `0.94f` com mola, aura pulsante vermelha vibrante simulando alta importância da ação. |
| **Cards de Desafio** | Glow Rotativo + Pop-In | Borda iluminada em gradiente móvel, animação de entrada com redimensionamento elástico suave. |
| **Cronômetro Circular** | Shake Dinâmico | Vibração mecânica em eixos X/Y quando o contador de tempo atinge os últimos 15 segundos da rodada. |
| **Avatares de Jogadores**| Halo Luminoso | Aura dourada ao redor do círculo ativo, piscando em ritmo de respiração espiritual. |
| **Roleta de Sorteio** | Spin Progressivo | Rotação acelerada que perde velocidade progressivamente seguindo desaceleração física natural (*EaseOutQuad*). |

---

## 4. CONFORMIDADE DE CONSISTÊNCIA
Nenhum componente clicável em qualquer tela do jogo possui comportamento "seco" ou retangular plano. A consistência de feedback impede a quebra de imersão do jogador, resultando em um fluxo incrivelmente agradável e refinado.
