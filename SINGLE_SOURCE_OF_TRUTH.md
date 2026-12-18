# PARADIGMA: SINGLE SOURCE OF TRUTH (FONTE ÚNICA DA VERDADE)

Este documento define a filosofia de engenharia de software aplicada ao controle de estado reativo do projeto **Verdade ou Desafio Extremo**, orientada ao ecossistema do Jetpack Compose e Kotlin Coroutines.

---

## 1. O Problema da Fragmentação de Estado

No modelo atual do projeto, diferentes subsistemas operam com suas próprias cópias de dados. Quando um jogador aceita um desafio:
1.  O `MechanicsEngine` incrementa a pontuação em seu `SessionState` local.
2.  Mas a tela externa de `PerguntasScreen` (que gerencia o `GameSession` original) não fica sabendo desse incremento imediatamente de forma nativa.
3.  O `ExperienceDirectorAI` escuta a ação do jogador por meio do método `registerGameAction(...)`, modificando seu singleton interno `ExperienceDesignSystem`.
4.  O `ExperiencePackManager` mantém sua própria referência de perfil ativo que dita quais dinâmicas o `ContentDirectorAI` pode sortear.

Essa arquitetura fragmentada faz com que existam **cinco fontes de verdade concorrentes** durante uma única partida. O resultado inevitável é o desengate de dados e a perda de sincronia das configurações de intensidade, packs e atmosfera.

---

## 2. Separação de Responsabilidades: View State vs. Domain State

Para implementar a Fonte Única da Verdade, a arquitetura deve seguir uma separação rigorosa de camadas:

```
┌────────────────────────────────────────────────────────┐
│ CAMADA DE APRESENTAÇÃO (UI / VIEW STATE)               │
│ - Renderiza elementos visuais baseados na UI State     │
│ - Dispara intenções/eventos do usuário ao ViewModel    │
│ Ex: PerguntasScreen, MechanicsEngine UI, HUD           │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Eventos do Usuário
┌────────────────────────────────────────────────────────┐
│ CAMADA DE NEGÓCIO / ORQUESTRAÇÃO (VIEWMODEL)           │
│ - Expõe fluxos reativos seguros de dados (StateFlow)   │
│ - Coordena a lógica de negócios e as regras de jogo     │
│ Ex: GameplayViewModel, GameEngineCoordinator           │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Atualizações Reativas
┌────────────────────────────────────────────────────────┐
│ CAMADA DE DOMÍNIO (DOMAIN STATE - ENGINE SESSION)      │
│ - Uma única entidade soberana contendo as regras e     │
│   valores consolidados da sessão de jogo ativa.         │
│ Ex: EngineSession (Consolidando GameSession)           │
└────────────────────────────────────────────────────────┘
```

---

## 3. Estrutura Proposta para o Estado Unificado

Para consolidar as variáveis, a nova entidade única de controle unirá as informações estáticas e mutáveis de forma coesa:

```kotlin
// PROPOSTA DE MODELO PARA IMPLEMENTAÇÃO FUTURA
data class UnifiedEngineSession(
    val sessionId: String,
    val config: GameSessionConfig,            // Configurações soberanas do Setup
    
    // Variáveis mutáveis integradas e consolidadas
    var currentRound: Int = 1,
    var activeTurnIndex: Int = 0,
    val scores: MutableMap<String, Int> = mutableMapOf(),
    val historicalParticipation: MutableMap<String, Int> = mutableMapOf(),
    val refusalsCount: MutableMap<String, Int> = mutableMapOf(),
    val successesCount: MutableMap<String, Int> = mutableMapOf(),
    val chaosTriggers: MutableMap<String, Int> = mutableMapOf(),
    
    // Variáveis de física do motor integradas
    var tensionLevel: Float = 15f,
    var currentClimaxPhase: String = "Aquecimento"
)
```

---

## 4. Diretrizes de Acesso: Quem Lê e Quem Escreve

Para blindar o estado contra alterações concorrentes e inconsistentes, as seguintes diretrizes de escrita e leitura devem ser aplicadas:

### 4.1. Escrita Exclusiva (ViewModel & Orchestrator)
Apenas a `ViewModel` de gameplay (ex: `GameplayViewModel`) ou um orquestrador centralizadora de comandos terá autoridade para escrever e sofrer mutações no objeto de sessão.
*   **Ação de Aceitar Desafio**: O Composable de UI avisa a ViewModel: `viewModel.onChallengeSuccess(playerId)`.
*   **Processamento**: A ViewModel atualiza a sessão única de forma atômica e reavalia a tensão e a intensidade.
*   **Propagação**: A ViewModel publica o estado atualizado como um `StateFlow<UnifiedEngineSession>` somente-leitura.

### 4.2. Leitura Reativa (Motores de Conteúdo e Diretores AI)
Os motores e diretores inteligentes como `ExperienceDirectorAI`, `ContentDirectorAI` e `GameMasterAI` passam a ser **puramente funcionais e livres de estados mutáveis duplicados**.
*   Eles recebem a referência da `UnifiedEngineSession` ativa como argumento direto nas funções.
*   Eles realizam os cálculos estatísticos, ponderações de peso de cartas ou scripts de narração lendo unicamente as propriedades do objeto consolidado passado.
*   **Benefício**: Zero chances de um motor rodar com uma intensidade diferente daquela que o jogador está vendo no HUD de gameplay.
