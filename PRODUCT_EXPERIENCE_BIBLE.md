# PRODUCT EXPERIENCE BIBLE (PEB)
## Constituição Visual e de Experiência do Usuário — Duo Connect

---

## 1. INTRODUÇÃO E FILOSOFIA OFICIAL DO PRODUTO

O **Duo Connect** não é um utilitário de produtividade, um painel administrativo ou um sistema de relatórios técnicos (ERP). Ele é uma **plataforma premium de conexão de casais**, desenhada para ser um ambiente íntimo, seguro, misterioso e divertido.

Toda decisão de design, posicionamento de botão e transição de tela deve responder à pergunta fundamental:
> *"Isso ajuda o jogador a se conectar emocionalmente e avançar, ou apenas ocupa espaço e gera ruído?"*

### Os Pilares de Sentimento (Vibes) do Produto:
*   **Elegância:** Interfaces limpas, cores profundas, tipografia impecável e uso generoso de espaço negativo.
*   **Exclusividade:** Uma sensação de pertencer a um clube privativo de conexão.
*   **Descoberta:** Elementos revelados de forma progressiva, incentivando a curiosidade.
*   **Conexão & Sincronia:** Foco na intimidade real, na empatia e no diálogo aberto.
*   **Suspense:** Uso de efeitos visuais de luz, névoa e sombras para criar expectativa sobre o próximo passo.
*   **Romance:** Ambientes de iluminação baixa, tons rosados e violetas profundos, e microtextos afetuosos.
*   **Diversão:** Desafios envolventes, placares e feedbacks gamificados sem parecer infantil.
*   **Fluidez:** Transições suaves, animações sob medida e ausência de travamentos ou telas sem saída.

---

## 2. PRINCÍPIOS OFICIAIS DE UX (PSICOLOGIA COGNITIVA)

Para evitar a fadiga de decisão e manter o usuário no estado de fluxo (*flow state*), o Duo Connect adota cinco regras invioláveis:

### 2.1. Progressive Disclosure (Revelação Progressiva)
*   **Regra:** Mostrar apenas a informação estritamente necessária no momento atual.
*   **Aplicação:** Configurações complexas são divididas em etapas lógicas (Wizard). Telemetrias técnicas e logs da engine de jogo ficam ocultos em drawers ou modais de suporte. O jogador nunca é bombardeado por sliders, checkboxes e textos simultâneos.

### 2.2. One Primary Action (Uma Ação Primária por Tela)
*   **Regra:** Cada tela ou estado do aplicativo deve guiar o olhar do usuário para exatamente **UMA** ação principal com alto contraste visual.
*   **Aplicação:** 
    *   *No Onboarding:* "Avançar" para o próximo passo.
    *   *No Dashboard:* "Começar Jogada" ou "Verificar Sintonia".
    *   *No Gameplay:* "Girar", "Aceitar", "Revelar" ou "Confirmar".
    *   *No Resumo:* "Finalizar" ou "Continuar".
*   Se duas ações competirem pelo mesmo nível de atenção, a interface deve ser limpa ou os botões devem ser redimensionados e recolocados em hierarquia secundária (estilo outline ou texto simples).

### 2.3. Hierarquia Visual Estrita
Cada tela é estruturada em quatro camadas de leitura imediata:
1.  **Elemento Principal (Herói):** O foco central (ex: a roleta, a pergunta ativa, o card do parceiro).
2.  **Elemento Secundário (Atalho):** Links contextuais ou inputs complementares.
3.  **Apoio Visual (Ambiente):** Gradients, ícones significativos e luz de fundo.
4.  **Ação Principal (CTA):** O grande botão de execução tátil.

### 2.4. Menos é Mais
*   **Regra:** HUDs (Heads-Up Displays) estáticos permanentes são proibidos se não agregarem valor imediato.
*   **Aplicação:** As barras de energia e níveis de XP aparecem integradas organicamente ao Dashboard e à Sintonia, mas diminuem ou desaparecem durante momentos intensos de gameplay para garantir foco absoluto nas perguntas e respostas dos parceiros.

### 2.5. Cinematic UX (Experiência Cinematográfica)
*   **Regra:** A interface conduz as emoções através do design dinâmico.
*   **Aplicação:** Mudar a cor de fundo dinamicamente com base no humor selecionado (🌿 Verde Mentolado para Leve, 💜 Violeta Místico para Romântico, ❤️ Vermelho Paixão para Apimentado, 💙 Azul Cósmico para Caótico/Festa). As telas não trocam bruscamente, elas deslizam e se revelam com transições elegantes de fade e scale.

---

## 3. IDENTIDADE VISUAL E DESIGN SYSTEM

### 3.1. Paleta de Cores Premium (Modo Escuro Padrão)
O Duo Connect utiliza uma iluminação de "luz de vela" e "neon sofisticado" sobre um fundo espacial ultra-escuro para induzir conforto visual e clima de intimidade.

| Token de Cor | Valor Hexadecimal | Intenção de Uso |
| :--- | :--- | :--- |
| **MidnightPurple** | `#0F0F12` | O fundo principal ultra-escuro e relaxante para as telas. |
| **RichRose** | `#F43F5E` | O tom de destaque principal. Usado em ações primárias e amor ativo. |
| **CherryPink** | `#FB7185` | Tom secundário. Usado em badges ativas, títulos e realces românticos. |
| **GoldAccent** | `#FBBF24` | O tom místico dos deuses. Reservado para conquistas, troféus e o Mestre do Jogo. |
| **SurfaceCard** | `rgba(255, 255, 255, 0.05)` | Efeito glassmorphic para cartões e painéis com transparência. |
| **DividerPurple** | `rgba(255, 255, 255, 0.08)` | Bordas e linhas sutis que evitam barreiras sólidas. |
| **SoftText** | `#94A3B8` | Slate-400, garantindo legibilidade extrema e sem brilho agressivo para descrições. |

---

### 3.2. Biblioteca de Componentes Reutilizáveis (Enterprise Design System)

#### A. Botões Premium (CTAs)
*   **Botão Primário (Action):** Formato arredondado (`RoundedCornerShape(16.dp)`), preenchido com `RichRose` ou com um degradê de `RichRose` para `CherryPink`. Texto em Negrito, caixa alta opcional para momentos de pico.
*   **Botão Secundário (Outline):** Borda sutil de `rgba(255, 255, 255, 0.12)`, fundo transparente ou com opacidade leve.
*   **Botão de Texto (Flat):** Apenas o texto em cor `SoftText` ou `GoldAccent`, ideal para ações de "Voltar" ou "Pular".
*   **Feedback Tátil:** Todos os botões possuem obrigatoriamente efeito Ripple clássico do Material Design 3.

#### B. Cartões e Superfícies Glassmorphic
*   **Card Padrão:** Fundo `SurfaceCard`, borda sutil de `1.dp` em `DividerPurple`, cantos arredondados (`RoundedCornerShape(24.dp)`).
*   **Card de Destaque:** Adiciona um gradiente vertical translúcido em seu fundo e uma borda com gradiente de `RichRose.copy(0.4f)` para `GoldAccent.copy(0.1f)` para criar profundidade tridimensional.

#### C. Chips de Seleção e Badges
*   **Chips de Estado (Status):** Com cantos arredondados de `8.dp` a `12.dp`. Quando selecionados, brilham com opacidade de `20%` da cor correspondente e borda ativa.
*   **Badges de Destaque:** Pequenos círculos ou pílulas contendo ícones clássicos ou contagem de níveis de forma compacta (ex: `🔥 3 DIAS`).

#### D. Inputs de Texto (Formulários)
*   **Estilo Outlined Premium:** Bordas ultra-finas de `rgba(255, 255, 255, 0.08)`, que se iluminam em `RichRose` quando ganham foco. Canto arredondado de `12.dp`, placeholders em tom pastel cinza.

#### E. Barras de Progresso e HUD Energético
*   **Barras de Energia de Conexão:** Trilhas de progresso lineares super-finas (`height = 4.dp` ou `6.dp`), sem bordas sólidas, utilizando gradientes radiais em suas extremidades para representar o fluxo contínuo de energia de casal.

---

## 4. SISTEMA DE HIERARQUIA VISUAL DE ELEMENTOS

Para que o Duo Connect mantenha um visual limpo e de fácil leitura, classificamos os componentes em quatro categorias estritas:

```
┌───────────────────────────────────────────────────────────┐
│                 [ELEMENTOS CINEMÁTICOS]                   │
│   Grades de luz, gradientes translúcidos que reagem       │
│   à atmosfera do momento do jogo.                        │
├───────────────────────────────────────────────────────────┤
│                 [ELEMENTOS PERMANENTES]                   │
│   Apenas o necessário: Nome da Tela, Ação de Voltar       │
│   e o Botão Primário (CTA).                               │
├───────────────────────────────────────────────────────────┤
│                 [ELEMENTOS CONTEXTUAIS]                   │
│   Surgem dinamicamente: Perguntas do jogo, opções de      │
│   resposta e avisos contextuais de penalidades.           │
├───────────────────────────────────────────────────────────┤
│                 [ELEMENTOS TEMPORÁRIOS]                   │
│   Balões de fala do Mestre do Jogo AI, Toasts de XP       │
│   e indicadores de tempo correndo.                        │
└───────────────────────────────────────────────────────────┘
```

---

## 5. ARQUITETURA DE NAVEGAÇÃO COMPLETA (JORNADA CONTÍNUA)

O fluxo do usuário é contínuo e orgânico. Nenhuma tela opera de forma isolada.

1.  **Splash Screen (Iniciação):** O aplicativo carrega sob um logotipo minimalista envolto em uma névoa mística e revela as energias salvas.
2.  **Onboarding (Alinhamento de Alma):** Fluxo animado de 6 passos que capta as preferências de relacionamento, intimidade, avatar e nomes sem pressa, permitindo pular com predefinições premium.
3.  **Home / Dashboard (O Centro da Conexão):** Central de controle onde o casal acompanha seu streak (Dias Juntos), barra de XP unificada, missões secretas ativas e o console de controle da Sessão Contínua.
4.  **Biblioteca de Jogos (A Escolha):** Catálogo luxuoso de plugins ativos (Verdade ou Desafio, Leilão de Desejos, Fantasias, Eu Nunca). Cada card possui descrições narrativas e botões de início direto.
5.  **Configuração da Sessão (O Contrato):** O inovador Wizard de Onboarding da Partida liderado pelo Mestre do Jogo AI (SEF). Define formato, atmosfera, intensidade, jogadores ativos e exibe um contrato de confirmação.
6.  **Gameplay (A Vivência):** O coração da rodada. Foco na ação atual com elementos limpos, sem HUDs poluindo. O jogador gira a roleta, aceita a pergunta/desafio, realiza a ação e computa seu resultado de forma fluida.
7.  **Resumo da Sessão (Celebração):** Exibição gloriosa do veredito épico gerado pela IA do Mestre do Jogo, estatísticas de aceitação de desafios, turnos individuais e pontos de afinidade conquistados.
8.  **Progressão (Evolução):** Animação de subida de nível do casal, desbloqueio de novas insígnias de intimidade e conquistas que ficam eternizadas no perfil.
9.  **Retorno Seguro à Home:** Um botão unificado de retorno fecha a rodada com chave de ouro, reabastecendo o Dashboard com dados atualizados.

---

## 6. REVISÃO DO GAMEPLAY DE "VERDADE OU DESAFIO" (SEF)

O jogo **Verdade ou Desafio** é a nossa referência absoluta de UX e servirá como guia para futuros jogos integrados na plataforma.

### Padrão de Telas do Gameplay (O Ciclo de 3 Passos):
1.  **O Giro (Foco e Expectativa):** Uma roleta limpa e de alto contraste visual é apresentada ao centro. O nome do jogador da vez é destacado em fonte Display e luz de spotlight. Apenas o botão "GIRAR" brilha.
2.  **A Escolha (Ação e Tensão):** A roleta para. O Mestre do Jogo dita o veredito. O jogador escolhe entre "VERDADE 💎" ou "DESAFIO 😈". O design oculta o restante da tela para gerar foco absoluto nas opções de escolha.
3.  **A Revelação (O Clímax):** O texto da pergunta ou desafio surge centralizado com excelente contraste de leitura (`fontSize = 20.sp` a `24.sp`). O cronômetro de turno corre de forma sutil sem causar estresse severo. As ações principais são limpas: "CONCLUIR 👍" (ganha XP completo) ou "RECUSAR 👎" (ativa o sistema de castigos/penalidades e reduz energia).

---

## 7. MOTION DESIGN GUIDELINES

Animações no Duo Connect não servem como mero adorno visual; elas direcionam o foco tátil e cognitivo.

*   **Fade (Esmaecimento):** Usado em aparições de textos secundários e dicas do Mestre do Jogo. Transições de `150ms` a `300ms` garantem suavidade.
*   **Scale (Escala Fluida):** Aplicado nos Cards de escolha ativa e botões CTAs ao serem clicados. Um leve *bounce* ou *spring* traz sensação de maciez mecânica.
*   **Glow (Brilho Pulsante):** Utilizado em elementos ativos essenciais (como o botão "GIRAR" ou a esfera mágica do Mestre do Jogo). O brilho pulsa em ciclos lentos de `2000ms`, lembrando uma respiração tranquila.
*   **Shake (Vibração Tensa):** Ativado quando o tempo de resposta está acabando ou ao recusar um desafio pesado. Serve como sinal de feedback físico rápido.
*   **Victory Celebration (Evolução):** Chuva de faíscas douradas e expansão circular de brilhos quando o casal atinge um novo nível de XP ou conquista uma insígnia épica de intimidade.

---

## 8. LINGUAGEM DO MESTRE DO JOGO (TONALIDADE DA IA)

O **Mestre do Jogo AI** é a voz unificadora da plataforma. Ele age como um psicólogo acolhedor, um diretor de cinema misterioso e um amigo que sabe guardar segredos.

*   **Tom:** Misterioso, cúmplice, prestigiado, elegante e encorajador. Ele nunca julga as escolhas dos parceiros e sempre incentiva a descoberta saudável.
*   **Microcopy de Sucesso:** *"Incrível! Vocês provaram que a sintonia vai além das palavras. +20 XP de Casal obtidos."*
*   **Microcopy de Tensão:** *"O silêncio às vezes fala mais alto. Quem terá a coragem de quebrar o gelo na próxima rodada?"*
*   **Microcopy de Erro:** *"O destino encontrou um pequeno desvio. Vamos tentar novamente sob a minha proteção."*

---

## 9. PRINCÍPIOS DE ACESSIBILIDADE E RESPONSIVIDADE (MOBILE-FIRST)

1.  **Touch Targets Generosos:** Absolutamente todos os elementos clicáveis possuem dimensões mínimas de **48dp x 48dp** (`minimumInteractiveComponentSize`).
2.  **Sem Textos Hardcoded:** Todos os textos usam unidades de tamanho escalável `sp`, permitindo que usuários com preferências de acessibilidade de fontes aumentadas pelo sistema operacional utilizem o app sem quebras de layout.
3.  **Contraste de Cores Elevado:** Textos sobre gradientes ou cartões escuros mantêm taxas de contraste superiores a `4.5:1` para facilitar a leitura sob pouca iluminação (luz de velas/noturna).
4.  **Layouts Flexíveis e Fluidos:** O aplicativo é projetado sem larguras e alturas fixas hardcoded, utilizando `fillMaxWidth` e `Modifier.weight` para se adaptar com elegância de aparelhos compactos a tablets e dobráveis.
