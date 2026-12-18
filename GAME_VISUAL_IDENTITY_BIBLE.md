# GAME VISUAL IDENTITY BIBLE (BIBLIA DE IDENTIDADE VISUAL DO JOGO)
## "Verdade ou Desafio Extremo" — Duo Connect Design System

Este documento estabelece as diretrizes estéticas e conceituais definitivas do jogo "Verdade ou Desafio Extremo", unificando todo o seu ambiente visual em uma atmosfera cinematográfica premium.

---

## 1. CONCEITO DE DESIGN: ATMOSFERA VELVET CÓSMICA
A experiência do jogo foi projetada para se comportar como um universo vivo, misterioso e elegante. Substitui-se qualquer visual de aplicativo convencional ou administrativo por um design de alta sofisticação com base em:
*   **Contraste Profundo:** Planos de fundo baseados em gradientes escuros simulando veludo e profundidade espacial.
*   **Transparência e Reflexos (Glassmorphism):** Componentes translúcidos com bordas finas e brilhantes, criando profundidade tridimensional.
*   **Emissão de Luz Mística (Neon Glow):** Elementos interativos ativos possuem auras e pulsações luminosas sutis.
*   **Partículas Dinâmicas:** Partículas sutis que reagem ao clima emocional da partida, flutuando ou caindo elegantemente.

---

## 2. PALETA DE CORES UNIFICADA (PALETTE OFICIAIS)
Para garantir coerência absoluta em todas as telas, todas as cores aleatórias foram eliminadas e substituídas pela seguinte paleta oficial de 7 cores:

| Nome Comercial | Valor Hex | Descrição de Uso |
| :--- | :--- | :--- |
| **Azul Verdade** | `#00E5FF` | Elementos, títulos, botões e auras vinculados à dinâmica da Verdade. |
| **Rosa Desafio** | `#E91E63` | Elementos, títulos, botões e auras vinculados à dinâmica do Desafio. |
| **Roxo Caos** | `#9C27B0` | Elementos, eventos, pontuações especiais e momentos imprevisíveis de Clímax. |
| **Ouro Premium** | `#DFBA73` | Destaques aristocráticos, bordas especiais, avatares, progresso e títulos secundários. |
| **Branco Texto** | `#FFFFFF` | Conteúdo de leitura principal para excelente acessibilidade e legibilidade. |
| **Cinza Secundário** | `#B0BEC5` | Subtítulos, descrições, textos desativados e legendas discretas de apoio. |
| **Preto Atmosfera** | `#0C061A` | O tom de fundo absoluto e a cor interna base dos painéis de vidro escuro. |

---

## 3. ESCALA TIPOGRÁFICA OFICIAL
Nenhum tamanho ou peso de fonte aleatório é permitido. Todas as telas utilizam a escala tipográfica oficial do **MgfTypography**:

1.  **Título Principal (Headline Large)**
    *   *Tamanho/Peso:* `32.sp` / `FontWeight.Black`
    *   *Espaçamento de Letras (Letter Spacing):* `1.5.sp`
    *   *Uso:* Telas de vitória final, momentos comemorativos de destaque global.
2.  **Título (Title Large)**
    *   *Tamanho/Peso:* `22.sp` / `FontWeight.ExtraBold`
    *   *Espaçamento de Letras (Letter Spacing):* `1.sp`
    *   *Uso:* Título das telas de gameplay, cabeçalhos de cartas e modais.
3.  **Subtítulo (Title Medium)**
    *   *Tamanho/Peso:* `16.sp` / `FontWeight.Bold`
    *   *Espaçamento de Letras (Letter Spacing):* `0.5.sp`
    *   *Uso:* Identificação de subseções, títulos de botões primários e categorias.
4.  **Texto (Body Large)**
    *   *Tamanho/Peso:* `15.sp` / `FontWeight.Medium`
    *   *Altura da Linha (Line Height):* `24.sp`
    *   *Uso:* Perguntas de Verdade/Desafio, conteúdo textual descritivo principal.
5.  **Legenda (Body Medium)**
    *   *Tamanho/Peso:* `14.sp` / `FontWeight.Normal`
    *   *Uso:* Descrições explicativas curtas de menor impacto e orientações gerais.
6.  **Microtexto (Label Small)**
    *   *Tamanho/Peso:* `11.sp` / `FontWeight.Bold`
    *   *Espaçamento de Letras (Letter Spacing):* `1.sp`
    *   *Uso:* Rodadas, turnos, cabeçalho sutil e tags em caixa alta.

---

## 4. SISTEMA DE MOVIMENTO E TRANSFORMAÇÕES (MOTION DESIGN)
O toque físico e as transições de estado obedecem a regras rígidas de mola (*spring*) e amortecimento:
*   **Entrada de Componentes (Pop-In):** Transição de 350ms com curva suave de amortecimento elástico para sensação tátil realística.
*   **Toque Tátil Realista (mgfTactileClick):** Ao clicar, o componente reduz de tamanho para `0.94f` com decaimento suave de mola, retornando imediatamente ao soltar.
*   **Pulsação Cósmica (mgfPulsingGlow):** Brilho de fundo com variação contínua de opacidade (`0.15f` a `maxAlpha`) e escala em um período de 2000ms.
