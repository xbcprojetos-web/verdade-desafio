# SPRINT 77 — UX_CONVERSATIONAL_GUIDE.md
## Manual de Design e Tom Conversacional V3

### 1. Diretrizes de Tom e Copy
O Duo Connect adota um tom que atua como um **Sommelier de Conexões** e um **Concierge Atencioso**. O linguajar deve ser:
- **Acolhedor e Sofisticado:** Usar termos como "viver essa experiência", "sintonizar", "itinerário emocional".
- **Sem Jargões Técnicos:** Substituir "SessionMode", "Intensity Slider" por "Quem vai viver" e "Até onde querem ir hoje".
- **Foco Emocional:** A cópia deve evocar romance, amizade e risos.

---

### 2. Padrões Visuais Jetpack Compose (M3)
A interface conversacional herda os padrões premium do Material Design 3 e da identidade "Deep Space Slate":

- **Espaçamento Generoso:** Margens amplas (`16.dp`) e distâncias confortáveis entre cartões (`12.dp`) para facilitar a visualização em celulares de qualquer tamanho.
- **Micro-interações:** Cards reativos com bordas suaves e cores translucentes acentuadas. Quando selecionado, a borda do cartão herda dinamicamente a cor correspondente ao humor da noite.
- **Progressão Fluida:** Indicador de 6 passos no cabeçalho mantendo o usuário ancorado em relação ao progresso de calibração.
- **Auto-Avanço:** Etapas de escolha simples (como Clima e Intensidade) avançam de forma automática ao toque, gerando velocidade e sensação de inteligência do sistema.
