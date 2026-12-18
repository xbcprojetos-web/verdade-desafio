# Visual System v2 (Sprint 70) — VISUAL_SYSTEM_V2.md

## 1. Grade de Espaçamento (Padding & Margins)
A interface adere estritamente à grade de 8dp do Material Design 3, garantindo espaçamentos generosos e elegantes que transmitem calma e sofisticação:
- **Margem das Telas**: `16.dp` constantes em todas as bordas laterais.
- **Espaçamento entre Cards**: `12.dp` ou `16.dp` para dar fôlego ao conteúdo.
- **Preenchimento Interno dos Cards (Padding)**: `16.dp` ou `20.dp` dependendo do tamanho do container.
- **Espaçamento de Elementos de Texto**: `4.dp` ou `8.dp` para pareamento tipográfico estreito.

## 2. Arredondamento (Corner Radius)
Todos os cantos arredondados são configurados de acordo com sua função na hierarquia de camadas:
- **Grandes Cards Recomendados / Hero Cards**: `24.dp` ou `20.dp` de arredondamento.
- **Cards de Packs, Listas e Coleções**: `16.dp` de arredondamento.
- **Chips, Botões e Inputs**: `12.dp` ou `10.dp` de arredondamento, garantindo harmonia geométrica.

## 3. Sombras e Profundidade (Layers & Depth)
Para evitar "AI slop" de telas planas, introduzimos camadas translúcidas de profundidade:
- **Efeito Vidro Translúcido (Glassmorphism)**: Cards com fundo semi-transparente `Color(0x0DFFFFFF)` (5% de opacidade branca) e borda de vidro sutil `Color(0x14FFFFFF)` (8% de opacidade) criam o efeito de suspensão sobre os gradientes profundos de fundo do aplicativo.
- **Gradiente do Fundo**: Um pano de fundo unificado com manchas suaves de luz em tons de Rose e Índigo simulados via `Modifier.drawBehind`.
