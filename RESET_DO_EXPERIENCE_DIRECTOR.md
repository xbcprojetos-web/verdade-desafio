# AUDITORIA DE INICIALIZAÇÃO: RESET DO EXPERIENCE DIRECTOR

Este documento analisa e orienta a correta inicialização do **ExperienceDirectorAI**, diagnosticando por que as curvas emocionais inteligentes rodam descalibradas quando a partida é iniciada a partir do painel de setup principal do aplicativo.

---

## 1. O Diagnóstico Técnico da Omissão de Inicialização

O `ExperienceDirectorAI` controla o clima emocional dinâmico da rodada em conjunto com o `ExperienceDesignSystem` (EDS) e o `ExperiencePackManager`. Para que este cérebro funcione de acordo com a partida em questão, ele deve ser inicializado por meio do método:

```kotlin
// Localizado em ExperienceDirectorAI.kt (Linhas 82-101)
fun resetDirector(initialIntensity: Float = 3.0f) {
    ExperienceDesignSystem.resetEDS(initialIntensity)
    ...
}
```

### 1.1. Onde ocorre a chamada atualmente?
No arquivo `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` (linhas 898 e 899), a chamada está restrita ao manipulador de cliques da tela de setup interna própria do `MechanicsEngine`:

```kotlin
// MechanicsEngine.kt (Linhas 898-899)
com.example.ui.gameengine.ContentDirectorAI.resetDirector()
com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(intensityLevel.toFloat())
```

### 1.2. Por que esse reset é ignorado em partidas reais?
*   Quando o usuário configura os jogadores na tela principal externa (`PerguntasScreen.kt`) e clica em "Começar Partida", o sistema monta o objeto `GameSession` e o envia como parâmetro para o plugin.
*   Ao desenhar o `MechanicsEngine`, a presença do objeto `gameSession != null` (Linha 288) faz com que a interface pule a tela de setup interno local, indo diretamente para o estado `"play"` (tela de jogo ativa).
*   Como resultado, o bloco de código que continha as chamadas `ContentDirectorAI.resetDirector()` e `ExperienceDirectorAI.resetDirector(...)` (linhas 898-899) é **completamente ignorado**.
*   **O Impacto**: O Experience Director nunca é re-calibrado para a nova intensidade ou rodada. Ele inicia às escuras usando as configurações estáticas herdadas da inicialização padrão de seu singleton virtual.

---

## 2. A Diretriz Constitucional de Correção (Como Deve Ser Sincronizado)

Para corrigir este abismo de inicialização na próxima etapa, a chamada do reset deve ser automatizada e realizada no exato instante em que a gameplay é montada na árvore de composição do Jetpack Compose.

### 2.1. Qual classe/função deve chamar o reset?
A chamada deve ocorrer de forma automática dentro do Composable principal de gameplay: **`MechanicsEngine`**.

### 2.2. Qual o momento exato de inicialização?
O momento correto de inicialização é na montagem inicial do Composable, utilizando a API `LaunchedEffect(Unit)` ou observando de forma reativa a existência do objeto `gameSession`.

### 2.3. Qual objeto deve ser enviado de parâmetro?
Deve ser enviada a intensidade estática inicial de base contida na configuração soberana da sessão: `gameSession.config.baseIntensity.toFloat()`.

### 2.4. Blueprint Proposto para Futura Implementação:
```kotlin
// Em MechanicsEngine.kt, no início da declaração do Composable de Gameplay:
@Composable
fun MechanicsEngine(
    game: GameModel,
    gameSession: GameSession? = null,
    ...
) {
    // Sincronização reativa e atômica com o Experience Director
    LaunchedEffect(gameSession) {
        if (gameSession != null) {
            val initialIntensity = gameSession.config.baseIntensity.toFloat()
            
            // 1. Limpa caches e reinicializa o Diretor de Conteúdo
            com.example.ui.gameengine.ContentDirectorAI.resetDirector()
            
            // 2. Calibra o Diretor de Experiência e o EDS com a intensidade soberana
            com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(initialIntensity)
            
            // 3. Alinha os pacotes ativos no gerenciador baseado na configuração
            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(gameSession.config.activePackIds)
        }
    }
    
    // ... resto do layout de gameplay
}
```

Esta abordagem atômica garante que toda vez que uma nova partida for carregada vinda do setup principal, os motores sejam imediatamente re-configurados e calibrados de acordo com os parâmetros reais selecionados pelo jogador, eliminando para sempre o warmup loop indesejado de fallbacks.
