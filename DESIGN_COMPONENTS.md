# Componentes Reutilizáveis (Sprint 70) — DESIGN_COMPONENTS.md

## 1. Biblioteca de Componentes Únicos
Para evitar repetição de UI e manter o visual estritamente consistente, a plataforma emprega padrões compartilhados:

### A — Hero Card
- **Uso**: Exibe a experiência recomendada principal ou o momento em destaque na página "Hoje".
- **Visual**: Fundo escuro imersivo, gradiente radial dinâmico sutil no canvas, e bordas finas de vidro translúcido com gradientes de rosa e ouro.

### B — Mood Chip / Category Chip
- **Uso**: Filtros e categorizadores rápidos no topo de telas.
- **Visual**: Pílula de seleção com bordas sutis de vidro quando inativo, e preenchimento total em rosa carmesim (`RichRose`) quando selecionado.

### C — Glass Card
- **Uso**: Todo e qualquer container de informação de conteúdo, perfil, ou itens de histórico.
- **Visual**: Cantos arredondados (`16.dp`), fundo de opacidade sutil (`SurfaceCard`), e divisor fino no topo ou borda (`DividerPurple`).

### D — Bottom Sheet & Dialogs
- **Uso**: Interrupções controladas (ajustes, detalhes da recomendação, confirmações de saída).
- **Visual**: Tons profundos de Midnight Purple, textos brilhantes de alta legibilidade, e botões de ação proeminentes em rosa.
