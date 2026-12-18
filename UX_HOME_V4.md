# UX Home V4: A Nova Portal de Experiências Emocionais
## Especificação de Interface, Componentes e Hierarquia Visual do Jetpack Compose

---

### 1. Filosofia de UX da Nova Home
A Home do Duo Connect deixa de ser um catálogo frio de jogos. Ela passa a se comportar como um **Portal Ativo de Descoberta**. 

A primeira pergunta que saúda o casal ao abrir o app não é *"Qual jogo você quer?"*, mas sim:
> **"O que vocês querem viver hoje?"**

---

### 2. Layout Estrutural da Home V4 (Wireframe do Compose)

O layout é desenhado para fluidez total, integrando-se às diretrizes de margens amplas e profundidade com tonalidade elevada de Material Design 3.

```
+-------------------------------------------------------------+
|  [♥] Nosso Espaço (Atalho Perfil)       [⚙] Configurações   |
+-------------------------------------------------------------+
|                                                             |
|  SEÇÃO 1: O NOSSO RITUAL DIÁRIO (Streak: 🔥 12 dias)        |
|  +-------------------------------------------------------+  |
|  |  [Ícone de Chama Pulsante] SINTONIA DO DIA            |  |
|  |  "Seu parceiro respondeu a pergunta de hoje..."       |  |
|  |  [ Botão: Revelar Resposta ]                          |  |
|  +-------------------------------------------------------+  |
|                                                             |
|  SEÇÃO 2: RECOMENDAÇÃO HERO DA NOITE (Netflix Style)        |
|  +-------------------------------------------------------+  |
|  |  BANNER LARGO GRADIENTE (Rich Rose -> Gold Accent)     |  |
|  |  "Sexta-feira Romântica: Conectando Profundamente"    |  |
|  |  Tempo: ⏱ 15 min | Clima: 🌱 Intimidade Emocional      |  |
|  |  [ Botão: Começar Sessão de Experiência ]              |  |
|  +-------------------------------------------------------+  |
|                                                             |
|  SEÇÃO 3: SELEÇÃO RÁPIDA DE MOODS (Os 4 Pilares Ativos)      |
|  [ ❤️ Conectar ]  [ 🔥 Apimentar ]  [ 😂 Dar Risada ]  [ 🎉 Festa ] |
|                                                             |
|  SEÇÃO 4: HISTÓRICO DE MOMENTOS (Sua Linha do Tempo)        |
|  - "Lembrança de 15 dias atrás: Meta de Viagem para Itália" |
|                                                             |
+-------------------------------------------------------------+
```

---

### 3. Detalhamento dos Componentes em Jetpack Compose

#### A. Cabeçalho de Identidade (TopBar):
* **Lado Esquerdo:** Um avatar unificado do casal com suas fotos sobrepostas e uma barra de progresso em forma de arco mostrando o nível de sintonia (`Nível 8`). Ao clicar, navega para a aba "Nós" (Histórico e Conquistas).
* **Lado Direito:** Um botão discreto e elegante com ícone de engrenagem para acessar as Configurações Técnicas e de Assinatura.

#### B. Seção 1: O Ritual Diário (Daily Check-in)
* **UX de Atração:** O card possui um efeito de respiração de gradiente neon suave em suas bordas. Se o parceiro já respondeu à pergunta diária de conexão, o botão diz *"Revelar Resposta"*. Se nenhum respondeu, diz *"Responder Pergunta Rápida (15s)"*.

#### C. Seção 2: Recomendação Hero (O Recomendor Ativo)
* **UX de Descoberta:** Apresenta uma única recomendação inteligente calculada pelo `ExperienceRecommendationEngine`. Em vez de falar os jogos incluídos, foca no **resultado emocional**: *"Uma noite para rir e esquecer o estresse do dia"*.

#### D. Seção 3: Seletor de Moods (Carrossel de Botões de Pílula)
* **UX de Ação:** Botões circulares grandes com ícones vibrantes e bem destacados. Ao tocar em um Mood (ex: `🔥 Apimentar`), o aplicativo abre uma tela de configuração contextual de primeiro nível onde o casal escolhe o tempo e inicia a sessão imediatamente.
* **Microinteração:** Ao clicar em um Mood, um efeito de onda de luz com a cor característica do humor se espalha suavemente pela Home antes de carregar a transição.
