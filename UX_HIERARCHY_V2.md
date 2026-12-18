# Nova Hierarquia de UX (UX HIERARCHY V2)

Este documento define a nova ordem visual (Layout Hierarchy) aplicada à tela de preparação para otimizar a velocidade de ação e o engajamento emocional dos parceiros.

---

## 1. A Nova Ordem Visual da Tela

A tela de preparação foi estruturada para que as informações fluam naturalmente de cima para baixo, guiando os olhos do usuário de forma intuitiva:

1.  **Top Header (Navegação):** Botão de retorno e indicação de contexto ("Concierge Emocional").
2.  **Hero Section (O Clímax Visual):** Card amplo contendo o ícone chamativo, título expressivo e breve texto de sinopse da dinâmica recomendada.
3.  **Resumo Compacto ("Sua jornada de hoje"):** Dados resumidos e confortáveis sobre duração, objetivo e experiência sugerida.
4.  **CTA Principal ("Começar Agora ❤️"):** Botão chamativo em cor rosa vibrante, instantaneamente visível logo na metade superior do visor.
5.  **Ação Secundária ("Personalizar Experiência ▼"):** Botão de contorno discreto posicionado logo abaixo do play, direcionando usuários avançados para o BottomSheet de forma organizada.

---

## 2. Responsividade e Adaptação em Telas Diversas

Para assegurar que nenhum componente importante quebre ou fique inacessível, o layout foi submetido a regras rígidas de adaptabilidade:

*   **Telas de Baixa Resolução (Celulares Pequenos):** O resumo e o hero card diminuem suas margens internas proporcionalmente, mantendo o botão de play visível sem forçar rolagem.
*   **Telas Grandes e Tablets:** A largura do layout principal é contida de forma elegante e centralizada, evitando o estiramento de botões de borda a borda.
*   **Orientação Horizontal (Landscape):** O uso de `verticalScroll` em conjunto com uma coluna flexível assegura navegabilidade completa sem cortes de tela.
