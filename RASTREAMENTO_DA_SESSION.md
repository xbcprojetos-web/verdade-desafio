# RASTREAMENTO DA SESSION: DE PERGUNTASSCREEN PARA GAMEPLAY

Este documento detalha o rastreamento cirúrgico de código, revelando o exato momento em que o objeto `GameSession` é construído, como ele viaja pelo sistema de navegação e onde ele é desestruturado de maneira incompleta, gerando perda irreversível de parâmetros de configuração.

---

## 1. Criação do Objeto de Estado: `PerguntasScreen.kt`

No arquivo `/app/src/main/java/com/example/ui/screens/PerguntasScreen.kt` (linhas 3893-3910), o usuário clica em "Começar Partida" (`sef_start_session_button`). O seguinte bloco é executado:

```kotlin
// [PERGUNTAS_SCREEN] CRIANDO O OBJETO SOBERANO COM AS ESCOLHAS DO USUÁRIO
val sessionConfig = GameSessionConfig(
    players = configPlayers.toList(),
    playerOrder = configPlayers.map { it.id },
    whoStarts = configStartingPlayerId,
    rounds = matchRoundsLimit,
    timeLimitSeconds = matchTimeLimitSeconds,
    penaltiesEnabled = penaltiesEnabled,
    rewardsEnabled = rewardsEnabled,
    gameplayMode = selectedGameplayMode,
    sessionProfile = selectedSessionProfile, // Ex: "Safado" (Atmosfera)
    baseIntensity = selectedBaseIntensity    // Ex: 5 (Intensidade)
)
activeGameSession = GameSession(
    gameId = plugin.identity.id,
    config = sessionConfig,
    currentRound = 1,
    activeTurnIndex = configPlayers.indexOfFirst { it.id == configStartingPlayerId }.coerceAtLeast(0)
)
```

Neste momento, o estado está **100% correto** e íntegro. O objeto `activeGameSession` é guardado na tela principal.

---

## 2. A Viagem pelo Sistema de Delegação e Plugin

O `PerguntasScreen.kt` renderiza a partida delegando a execução ao plugin ativo através do método `RenderGamePlay` (linha 4457):

```kotlin
plugin.RenderGamePlay(
    session = session, // Transmitindo activeGameSession
    onAddXp = { ... },
    ...
)
```

O plugin `TruthOrDareGamePlugin` intercepta esta chamada e simplesmente encaminha o objeto `session` (que é nosso `GameSession`) para o Composable `MechanicsEngine` (em `MechanicsEngine.kt`):

```kotlin
@Composable
fun MechanicsEngine(
    game: GameModel,
    gameSession: GameSession? = null, // Recebe a sessão configurada corretamente
    ...
)
```

Até aqui, a referência física do objeto original está **preservada** e inalterada.

---

## 3. O Ponto Crítico de Ruptura (Surgical State Desintegration)

No arquivo `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` (linhas 286-302), o `MechanicsEngine` intercepta o parâmetro `gameSession` e tenta converter o estado para sua estrutura de controle local chamada `SessionState`:

```kotlin
// [MECHANICS_ENGINE] INSTANCIAÇÃO LOCAL E EXCLUSÃO DE PROPRIEDADES CHAVE
var session by remember {
    mutableStateOf<SessionState?>(
        if (gameSession != null) {
            SessionState(
                // Mapeamento exclusivo de participantes
                participants = gameSession.config.players.map { p ->
                    Participant(
                        id = p.id,
                        nickname = p.nickname,
                        avatarColor = p.avatarColor,
                        genderOptional = p.gender,
                        relationshipRoleOptional = p.coupleId ?: "Jogador"
                    )
                }
                // Onde estão "baseIntensity" e "matchStyle"?
                // NÃO SÃO MAPEADOS AQUI! O construtor secundário de SessionState ignora estes campos!
            )
        } else null
    )
}
```

### O que acontece sob o capô do compilador Kotlin:

1.  **Recriação e Descarte**: Um novo objeto `SessionState` é instanciado na memória. Como o bloco de mapeamento transfere apenas `participants`, os parâmetros `baseIntensity` e `matchStyle` do construtor de `SessionState` assumem seus **valores padrão declarados na própria classe**:
    *   `matchStyle` assume `"Festa 🥂"` (declarado por padrão na linha 58).
    *   `baseIntensity` assume `3` (declarado por padrão na linha 59).
2.  **Perda de Referência Sincronizada**: O objeto `GameSession` original continua na memória do Jetpack Compose, mas o motor de jogo passa a escutar exclusivamente as propriedades do objeto local `session` (de tipo `SessionState`).
3.  **Geração Fantasma**: Toda vez que o jogador clica para girar ou sortear um desafio, o sistema extrai as configurações de `activeSession` (o objeto mutilado):
    ```kotlin
    val calculatedIntensity = activeSession.baseIntensity // Lê o valor padrão 3, e não 5!
    val currentStyle = activeSession.matchStyle // Lê o valor padrão "Festa 🥂", e não "Safado"!
    ```

---

## 4. O Abismo de Inicialização do Experience Director

O `ExperienceDirectorAI.kt` gerencia a curva emocional global da sessão através de seu método `resetDirector(initialIntensity: Float)`:

```kotlin
fun resetDirector(initialIntensity: Float = 3.0f) {
    ExperienceDesignSystem.resetEDS(initialIntensity)
    ...
}
```

No entanto, no fluxo de execução do `MechanicsEngine.kt`:
*   `resetDirector(...)` só é chamado no botão "Começar" da tela interna de setup do `MechanicsEngine` (linha 899).
*   Como a sessão externa (`gameSession != null`) ignora e pula a tela interna de setup indo direto para a tela de jogo `"play"`, **a inicialização do ExperienceDirectorAI nunca ocorre**.
*   Consequentemente, o Experience Director inicializa estaticamente com seus parâmetros de fallback padrão (`initialIntensity = 3.0f`), independentemente do que o usuário configurou no painel principal.
