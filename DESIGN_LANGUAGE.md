# DIRETRICES DA LINGUAGEM VISUAL (DESIGN LANGUAGE)
**Duo Connect — Sprint 77**

Este guia estabelece os padrões estéticos que dão ao Duo Connect sua assinatura emocional única: um ambiente intimista, sofisticado e cósmico.

---

## 1. PALETA DE CORES (THEME SPECTRUM)
O Duo Connect utiliza uma paleta de alto contraste em um fundo extremamente escuro, simulando o aconchego de uma noite estrelada à luz de velas.

- **Fundo Base (Deep Space):** `0xFF070412` ou `0xFF0D0B18`. Um tom de roxo quase preto que elimina qualquer fadiga ocular e cria uma atmosfera noturna imediata.
- **Destaque Primário (Rich Rose / Cherry Pink):** `0xFFE11D48` e `0xFFF43F5E`. A cor da paixão e do afeto, usada em botões de ação cruciais e marcadores de progresso.
- **Acento Sofisticado (Gold Accent):** `0xFFF59E0B`. Representa o brilho da inteligência e do toque do Concierge. Usado para destacar recomendações exclusivas e conquistas.
- **Cartões de Superfície (Translucent Obsidian):** `0xFF130E26` ou `0xFF0F0924`. Tons profundos de roxo escuro, cercados por bordas finas semi-transparentes de `Color.White.copy(0.06f)`.

---

## 2. GRADIANTES CÓSMICOS (UNDERLAY GLOW EFFECTS)
O aplicativo não utiliza fundos planos. Ele deve renderizar sempre duas esferas sutis de brilho radial em camadas inferiores (Canvas):
1. **Glow de Rosa Luxuoso (Rose Ambient Glow):** Posicionado no canto superior direito (`Offset(size.width * 0.9f, size.height * 0.1f)`), simulando calor e romance.
2. **Glow de Índigo Profundo (Indigo Ambient Glow):** Posicionado no canto inferior esquerdo (`Offset(size.width * 0.1f, size.height * 0.9f)`), criando estabilidade visual e profundidade cósmica.

---

## 3. RITMO, TIPOGRAFIA E ESPAÇAMENTO
- **Hierarquia Tipográfica:**
  - **Títulos de Exibição (Display Headings):** Estilo robusto, extra bold, com espaçamento entre letras ligeiramente aumentado (`letterSpacing = 1.sp` ou `2.sp`) para dar destaque e tom cinematográfico.
  - **Corpo e Subtítulos:** Textos claros, de cor branca ou cinza claro (`Color.LightGray.copy(0.85f)`), com excelente legibilidade e altura de linha respirável (`lineHeight = 18.sp`).
- **Ritmo de Grid de 8dp:**
  - O espaçamento entre seções principais deve ser de **24dp** a **32dp** para garantir que a tela "respire".
  - O preenchimento interno (padding) de todos os botões e cartões deve respeitar as margens de **16dp** a **24dp**.
  - O espaço negativo não deve ser visto como vazio, mas sim como um elemento ativo que guia a atenção do usuário para a única decisão que ele deve tomar.

---

## 4. COMPONENTES ESTÉTICOS PADRONIZADOS (MATERIAL 3)
- **Cartões (Cards):** Cantos arredondados generosos de `24.dp` ou `28.dp`. Bordas extremamente sutis (`BorderStroke(1.dp, Brush.linearGradient(...))`) para conferir elegância física.
- **Botões (Buttons):** Cantos arredondados de `12.dp` ou `16.dp`. Feedback tátil via ripple effect em todos os elementos interativos.
- **Ícones (Symbols):** Uso abundante de ícones da biblioteca Material Symbols, priorizando o estilo preenchido (Filled) para ações calorosas de conexão (coração, estrelas, etc.).

---

Este design transporta o usuário da agitação diária para um refúgio de intimidade segura.
