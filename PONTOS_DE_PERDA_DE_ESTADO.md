# SURGICAL REPORT: PONTOS DE PERDA DE ESTADO NO CÓDIGO

Este documento fornece a localização exata no código-fonte onde as variáveis de configuração do setup são destruídas, ignoradas ou substituídas por valores padrão estáticos.

---

## Ponto 1: Descarte da Intensidade e Atmosfera na Inicialização do Motor
*   **Arquivo**: `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt`
*   **Linhas**: 286 a 302
*   **Código Causador do Problema**:
    ```kotlin
    var session by remember {
        mutableStateOf<SessionState?>(
            if (gameSession != null) {
                SessionState(
                    participants = gameSession.config.players.map { p ->
                        Participant(
                            id = p.id,
                            nickname = p.nickname,
                            avatarColor = p.avatarColor,
                            genderOptional = p.gender,
                            relationshipRoleOptional = p.coupleId ?: "Jogador"
                        )
                    }
                )
            } else null
        )
    }
    ```
*   **Diagnóstico**: O construtor de `SessionState` é invocado passando **apenas** a propriedade `participants`. Os campos `baseIntensity` e `matchStyle` (que deveriam receber `gameSession.config.baseIntensity` e `gameSession.config.sessionProfile`) simplesmente não são listados no mapeamento. O compilador Kotlin preenche esses parâmetros faltantes com os valores de fallback declarados na assinatura da classe (Nível 3 e "Festa 🥂").

---

## Ponto 2: Falha na Inicialização da Intensidade Local no MechanicsEngine
*   **Arquivo**: `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt`
*   **Linha**: 278
*   **Código Causador do Problema**:
    ```kotlin
    var intensityLevel by remember { mutableIntStateOf(game.intensityLevel) }
    ```
*   **Diagnóstico**: A variável de estado Compose `intensityLevel` (que é usada internamente para calibrar as chamadas do Experience Director no início de cada rodada) é inicializada a partir de `game.intensityLevel` (um modelo estático do jogo padrão) em vez de herdar a intensidade soberana selecionada pelo usuário em `gameSession.config.baseIntensity`.

---

## Ponto 3: Falha na Inicialização do Estilo (Atmosfera) Local no MechanicsEngine
*   **Arquivo**: `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt`
*   **Linha**: 279
*   **Código Causador do Problema**:
    ```kotlin
    var selectedStyle by remember { mutableStateOf("Safado 😈") }
    ```
*   **Diagnóstico**: Embora a atmosfera possa estar configurada no setup de perguntas como Romântico ou Festa, a variável de estado que controla as regras de estilo de exibição de partida de mestre de jogo é inicializada estaticamente com a String hardcoded `"Safado 😈"`, sem nenhuma verificação se `gameSession` possui um perfil pré-definido pelo usuário.

---

## Ponto 4: Desengate Crítico de Inicialização do Experience Director
*   **Arquivo**: `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt`
*   **Linha**: 898 e 899
*   **Código Causador do Problema**:
    ```kotlin
    com.example.ui.gameengine.ContentDirectorAI.resetDirector()
    com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(intensityLevel.toFloat())
    ```
*   **Diagnóstico**: A sincronização e calibração fina das curvas de emoção e intensidade do `ExperienceDirectorAI` dependem estritamente da chamada do método `resetDirector(...)`. No fluxo do arquivo, essa chamada está restrita ao manipulador de cliques do botão de início da tela de setup interna do `MechanicsEngine`. Como o `gameSession != null` vindo de fora força a navegação imediata para a tela de jogo `"play"`, **esse bloco de inicialização nunca é alcançado**. O Experience Director roda às escuras, usando o fallback estático inicial de intensidade `3.0f` e clima de aquecimento genérico.

---

## Ponto 5: Omissão de Packs no Início da Partida (Setup Externo)
*   **Arquivo**: `/app/src/main/java/com/example/ui/screens/PerguntasScreen.kt`
*   **Linhas**: 3893 a 3910
*   **Código Causador do Problema**:
    No escopo do clique do botão de início da sessão (`sef_start_session_button`):
    ```kotlin
    val sessionConfig = GameSessionConfig(
        players = configPlayers.toList(),
        ...
        sessionProfile = selectedSessionProfile,
        baseIntensity = selectedBaseIntensity
    )
    ```
*   **Diagnóstico**: A estrutura de dados `GameSessionConfig` sequer possui um campo ou lista para conter os pacotes de conteúdo escolhidos pelo usuário (`selectedContentPacks`). Os packs ativos selecionados no setup visual simplesmente **não são passados** adiante. A informação morre no `PerguntasScreen.kt`.
