# MAPA DE AUTORIDADE DO MOTOR (ENGINE AUTHORITY MAP)
**Mapeamento de Competências, Responsabilidades e Autores de Decisão na Arquitetura Lúdica**

---

## 1. INTRODUÇÃO E ESCOPO

Para auditar com precisão o fluxo de decisão de **Verdade ou Desafio Extremo**, é vital estabelecer o **Mapa de Autoridade**. Este documento mapeia e delimita as responsabilidades de cada componente envolvido no jogo, identificando quem é a autoridade máxima em cada tomada de decisão lúdica ou técnica.

No desenvolvimento de engines complexas, conflitos de autoridade ocorrem quando dois ou mais módulos tentam gerenciar as mesmas variáveis (ex: intensidade ou visibilidade de conteúdo) de forma concorrente ou redundante.

---

## 2. ATRIBUIÇÃO DE COMPETÊNCIAS POR SUBSISTEMA

Abaixo estão demarcadas as competências oficiais de cada módulo envolvido no pipeline:

```
                  ┌─────────────────────────────────────┐
                  │             INTERFACE               │
                  │  - Setup do Jogo (Intensidade/Estilo)│
                  │  - Nome e Gênero dos Participantes  │
                  └──────────────────┬──────────────────┘
                                     │
                  ┌──────────────────▼──────────────────┐
                  │      UNIVERSAL GAME DIRECTOR        │
                  │  - Orquestra turnos e rodadas       │
                  │  - Sorteia participante ativo/alvo  │
                  └──────────────────┬──────────────────┘
                                     │
                  ┌──────────────────▼──────────────────┐
                  │       EXPERIENCE DIRECTOR AI        │
                  │  - Controla o ritmo emocional       │
                  │  - Define Clima e Momento Dramático │
                  └──────────────────┬──────────────────┘
                                     │
                  ┌──────────────────▼──────────────────┐
                  │       EXPERIENCE PACK SYSTEM        │
                  │  - Whitelists e filtros temáticos   │
                  │  - Injeção de tags prioritárias     │
                  └──────────────────┬──────────────────┘
                                     │
                  ┌──────────────────▼──────────────────┐
                  │         CONTENT DIRECTOR AI         │
                  │  - Filtra, pontua e seleciona card  │
                  │  - Formata placeholders textuais    │
                  └─────────────────────────────────────┘
```

### 2.1. Interface (MechanicsEngine / Setup Screen)
*   **Autoridade Máxima:** Definição inicial do jogo pelo usuário. Captura as escolhas estéticas e mecânicas básicas.
*   **Decisões que Toma:**
    *   Determina a **Intensidade Soberana** (1 a 5) inicial da partida.
    *   Determina o **Estilo da Partida / Atmosfera** (Safado, Festa, Romântico, etc.).
    *   Registra os participantes, seus gêneros, orientações e avatares.
    *   Exibe o card final de forma interativa.

### 2.2. Universal Game Director (UGD) & Gameplay Framework
*   **Autoridade Máxima:** Ciclo de vida da partida e gerenciamento de turnos lúdicos.
*   **Decisões que Toma:**
    *   Orquestra as transições de tela e estados lúdicos (`WAITING_ROUND`, `SPINNING`, `PLAYER_ACTION`, `PUNISHMENT`).
    *   Executa o sorteio de quem joga (Jogador Ativo) e quem interage (Jogador Alvo).
    *   Gerencia os scores gerais da sessão, XP concedido, conquistas e títulos.

### 2.3. Experience Director AI (EDS-X)
*   **Autoridade Máxima:** Curva de ritmo emocional, dosagem de tensão e gerenciamento do clímax geral da mesa de jogo de forma invisível.
*   **Decisões que Toma:**
    *   Controla e avança a **Curva de Intensidade Adaptativa** (de 1.0f a 5.0ff) ao longo dos turnos de jogo baseado em aceitações/recusas dos desafios.
    *   Altera o **Estado Emocional da Sessão** (`AQUECIMENTO`, `DESCOBERTA`, `CONEXAO`, `CLIMAX`, etc.).
    *   Determina o **Momento Dramático** (`SUBIDA`, `PAUSA`, `DESCONTRACAO`, `CLIMAX`, etc.).
    *   Gera e atribui os **Objetivos Ocultos** da rodada (ex: aproximar casal, quebrar gelo).

### 2.4. Experience Pack System (ExperiencePackManager)
*   **Autoridade Máxima:** Filtros temáticos e restrição categórica por nichos de mercado (Romance, Festa, Sedução).
*   **Decisões que Toma:**
    *   Controla a ativação e desativação de pacotes (built-in ou pacotes externos JSON carregados no marketplace).
    *   Combina atributos de pacotes ativos em um único perfil dinâmico de restrição.
    *   Define a **Whitelist de Categorias Elegíveis** que podem ser exibidas.
    *   Define a lista de **Tags Prioritárias** para super-bônus de pontuação.

### 2.5. Content Director AI (Strategic Brain)
*   **Autoridade Máxima:** Escolha do conteúdo final lúdico e formatação do texto da partida. O árbitro estratégico supremo.
*   **Decisões que Toma:**
    *   Analisa a categoria e família de cartas requisitada (Verdade vs Desafio).
    *   Combina todas as variáveis externas (Packs ativos, Atmosfera, Estado Emocional, Intensidade Soberana) e pontua de forma linear cada carta da biblioteca universal.
    *   Aplica a **Penalidade Máxima de Anti-Repetição** (-500 pts) sobre as cartas jogadas recentemente.
    *   Adiciona o ruído orgânico de desempate ($\epsilon \in [0, 12]$).
    *   Seleciona a carta com a maior pontuação resultante.
    *   Formata e substitui placeholders no texto da carta e o retorna para exibição imediata.

---

## 3. ANÁLISE DE CONFLITOS DE AUTORIDADE (SOBREPOSIÇÕES CRÍTICAS)

A investigação arquitetural constatou duas áreas de conflito severo de autoridade que geram o sintoma de travamento de cartas leves na primeira rodada:

1.  **Quem tem autoridade sobre o Pack ativo?**
    *   *O Conflito:* A interface permite ao usuário escolher o estilo "Safado 😈" (Safadeza). Entretanto, o `ExperiencePackManager` ignora completamente essa escolha e mantém o `pack_casal_romance` ativo por padrão, atuando de forma invisível para anular a escolha da interface.
    *   *A Solução:* A interface ou o fluxo de inicialização lúdica deve assumir a autoridade para sincronizar as configurações do setup, ativando/desativando os pacotes temáticos correspondentes no `ExperiencePackManager`.

2.  **Quem dita a categoria do desafio?**
    *   *O Conflito:* A interface possui botões explícitos de `"VERDADE"` ou `"DESAFIO"`. Ao clicar em "Desafio", o usuário espera uma categoria flexível. Contudo, a whitelist do pack de romance barra categorias adultas e sensuais, e as tags priorizadas pelo pack exercem uma atração magnética tão forte sobre a carta de abraço (`DARE_0006`) que o fator de decisão final é roubado da interface e entregue a uma tag invisível.
    *   *A Solução:* Reduzir o teto de dominância das tags românticas e reengrenar o pipeline inicial para desativar pacotes incompatíveis com a atmosfera selecionada.
