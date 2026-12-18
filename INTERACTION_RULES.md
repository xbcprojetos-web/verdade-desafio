# REGRAS DE INTERAÇÃO (INTERACTION RULES)
**Duo Connect — Sprint 77**

A sofisticação do Duo Connect está nos mínimos detalhes de como a interface reage ao toque físico do usuário. Toda ação deve parecer macia, imediata e gratificante.

---

## 1. TOUCH TARGETS (ACESSIBILIDADE SENSORIAL)
- **Tamanho Mínimo de Alvo de Toque:** Todo botão, ícone interativo ou elemento clicável **DEVE** possuir uma área mínima de toque de **48.dp x 48.dp**, em total conformidade com as diretrizes de acessibilidade do Material 3.
- **Espaçamento de Toque (Density):** Elementos clicáveis próximos nunca devem ser dispostos de forma espremida. Um espaçamento mínimo de **8dp a 12dp** deve separá-los para evitar cliques acidentais que quebrem a magia da experiência.

---

## 2. FEEDBACK HÁPTICO E VISUAL (THE RIPPLE FACTOR)
- **Material Ripples:** Todos os cartões interativos e botões clicáveis devem utilizar a indicação de feedback visual de ondas circulares (*Ripples*) do Material Design.
- **Micro-estados de Hover:** Em telas estendidas ou tablets com suporte a mouse/trackpad, os botões interativos devem responder com feedback sutil de elevação e transição de brilho suave ao pararem o cursor sobre eles.

---

## 3. IDENTIFICAÇÃO E REQUISITO DE AUTOMAÇÃO (TESTTAGS)
Para garantir que a plataforma permaneça robusta e testável durante o congelamento de UX, todos os elementos principais e pontos de decisão do usuário devem possuir identificadores únicos em Compose:
- **Hero Card:** `testTag("hero_recommendation_card")`
- **Botão de Início da Home:** `testTag("hero_start_button")`
- **Seção "Mais Experiências":** `testTag("more_experiences_trigger")`
- **Packs Row:** `testTag("contextual_packs_row")`
- **Cartão do Jogo em Preview:** `testTag("experience_preview_dialog")`
- **Botão de Confirmação do Preview:** `testTag("preview_confirm_button")`

---

As regras de interação garantem a fluidez que separa um software comum de uma joia interativa.
