# CATÁLOGO DE OBJETOS DUPLICADOS E ESTADOS PARALELOS

Este documento cataloga de forma exaustiva as duplicidades e paralelismos de estados e modelos existentes no projeto **Verdade ou Desafio Extremo**, indicando as ações recomendadas de eliminação ou consolidação na próxima etapa de reengenharia.

---

## 1. Conflito 1: Sessão de Jogo (`GameSession` vs. `SessionState`)

### 1.1. Objeto A: `GameSession`
*   **Origem**: `GameEngine.kt` (Linha 74)
*   **Responsabilidade**: Moeda de troca oficial entre os plugins e telas de navegação. Armazena as configurações e o estado de turnos primários.
*   **Quem escreve**: `PerguntasScreen.kt` (no início) e métodos de fluxo de navegação.
*   **Quem lê**: Os plugins de jogo.
*   **Decisão de Engenharia**: **DEVE PERMANECER E SER UNIFICADO**. É o modelo de domínio canônico do projeto.

### 1.2. Objeto B: `SessionState`
*   **Origem**: `MechanicsEngine.kt` (Linha 57)
*   **Responsabilidade**: Controlar as variáveis provisórias locais da gameplay de roleta (tensionLevel, scores individuais, recusas, acertos, chaosTriggers).
*   **Quem escreve**: `MechanicsEngine.kt` (ações de clique e resultado).
*   **Quem lê**: `MechanicsEngine.kt` (exclusivamente para renderizar o tabuleiro).
*   **Decisão de Engenharia**: **DEVE SER TOTALMENTE ELIMINADO**. Seus atributos mutáveis (como `tensionLevel`, `scores` e contadores de recusas) serão incorporados diretamente à classe unificada `GameSession` ou encapsulados em uma única `ViewModel` de gameplay sem a necessidade de uma classe DTO paralela.

---

## 2. Conflito 2: Modelagem de Jogadores (`PlayerConfig` vs. `Participant`)

### 2.1. Objeto A: `PlayerConfig`
*   **Origem**: `GameEngine.kt` (Linha 34)
*   **Responsabilidade**: Representa o cadastro formal do participante contendo ID, nome, apelido, gênero, cor e possível ID de relacionamento de casal.
*   **Quem escreve**: `PerguntasScreen.kt` (durante o setup).
*   **Quem lê**: `GameSession`.
*   **Decisão de Engenharia**: **DEVE PERMANECER E SER UNIFICADO**. É o modelo canônico de domínio.

### 2.2. Objeto B: `Participant`
*   **Origem**: `MechanicsEngine.kt` (Linha 117 / declarada implicitamente na assinatura local)
*   **Responsabilidade**: Servir de espelhamento temporário para os participantes dentro do motor de jogo.
*   **Quem escreve**: O bloco de mapeamento reativo ao criar a `session`.
*   **Quem lê**: Os elementos da roleta em `MechanicsEngine`.
*   **Decisão de Engenharia**: **DEVE SER ELIMINADO**. A UI e os cálculos de gameplay devem ler diretamente os modelos `PlayerConfig` consolidados da `GameSession`, evitando conversões de memória redundantes que geram perda de atributos.

---

## 3. Conflito 3: Configuração de Ritmo (`DynamicIntensityState` vs. `ExperienceProfile`)

### 3.1. Objeto A: `DynamicIntensityState`
*   **Origem**: `UniversalIntensitySystem.kt` (calculado dinamicamente via getter reativo em `GameSession`)
*   **Responsabilidade**: Calcular a variação contínua da intensidade, limites de segurança e clima com base em XP, nível de progressão e fase climática.
*   **Quem escreve**: `UniversalIntensitySystem.kt` (puramente funcional).
*   **Quem lê**: Métodos de verificação de HUD.
*   **Decisão de Engenharia**: **DEVE PERMANECER COMO GETTER FUNCIONAL**. Excelente ferramenta de modularização matemática.

### 3.2. Objeto B: `ExperienceProfile`
*   **Origem**: `ExperiencePackManager.kt` (Linha 98)
*   **Responsabilidade**: Fornecer um "instantâneo" unificado dos pacotes de experiência ativos (categorias permitidas, tags ativas e limites) para calibrar os diretores inteligentes.
*   **Quem escreve**: `ExperiencePackManager.kt` (método `combineActivePacks`).
*   **Quem lê**: `ContentDirectorAI` e `ExperienceDirectorAI`.
*   **Decisão de Engenharia**: **DEVE PERMANECER COMO DTO DE LEITURA (READ-ONLY VIEW MODEL)**. Serve como a interface ideal para orquestrar as decisões dos diretores inteligentes sem acoplamento forte.

---

## 4. Diretriz de Consolidação de Dados

*   **Fonte Única**: O modelo `GameSession` deve se consolidar como o receptáculo final de todo e qualquer estado de partida.
*   **ViewModel Unificada**: Em vez de múltiplos `remember { mutableStateOf(...) }` soltos na UI que se espalham de maneira confusa pelo arquivo `MechanicsEngine.kt`, uma única `GameplayViewModel` deve gerenciar e expor de forma imutável o estado reativo unificado de `GameSession`.
*   **Benefício**: Centralização total de logs de auditoria, persistência local facilitada em caso de fechamento do aplicativo e sincronização instantânea dos diretores inteligentes.
