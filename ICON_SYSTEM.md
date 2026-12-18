# Design System de Ícones (Sprint 70) — ICON_SYSTEM.md

## 1. Padronização Visual de Ícones
Nenhum ícone da plataforma é aleatório. Cada categoria e sentimento possui um símbolo correspondente do Material Design, estabelecendo um mapa mental rápido de escaneamento visual:

- ❤️ **Romance / Afeto**: `Icons.Default.Favorite` — Utilizado para sentimentos profundos, carinho e biblioteca de intimidade.
- 🔥 **Intensidade / Sensualidade**: `Icons.Default.Whatshot` / `Flame` — Utilizado para dinâmicas provocativas e momentos quentes.
- 😂 **Diversão / Leveza**: `Icons.Default.SentimentSatisfiedAlt` — Utilizado para quebra-gelo, risadas e momentos descontraídos.
- 💬 **Diálogo / Conexão**: `Icons.Default.ChatBubble` — Utilizado para perguntas profundas de compatibilidade e reflexões a dois.
- 🚀 **Futuro / Grupo / Planos**: `Icons.Default.RocketLaunch` — Utilizado para planos de vida, metas do casal e sonhos comuns.
- ⚙️ **Mais / Configurações**: `Icons.Default.MoreHoriz` / `Settings` — Utilizado para a área administrativa.
- ⭐ **Premium / Conquistas**: `Icons.Default.Star` / `Bookmark` — Utilizado para marcos do casal e destaques especiais.

## 2. Implementação no Código (Compose)
Todos os ícones herdam as cores ativas do nosso tema escuro premium (**CherryPink** para itens selecionados e **Color.White.copy(0.40f)** para itens inativos), com fundo de vidro translúcido (`SurfaceCard`) e cantos arredondados suaves para preservar a consistência visual.
