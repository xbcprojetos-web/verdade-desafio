# DIAGNÓSTICO DETALHADO DA FALHA DE PROPAGAÇÃO DO SETUP

Este documento apresenta o diagnóstico técnico e de design da falha de propagação das escolhas do usuário na partida. A análise detalha os mecanismos de falha sistêmica que forçam o jogo a rodar no padrão clássico ultra-restrito, independente da configuração selecionada pelo jogador.

---

## 1. Mecanismo de Falha 1: Mismatch Severo de Identificadores de Pacote (Packs)

No aplicativo existem duas bases de dados de pacotes que deveriam estar sincronizadas, mas operam de maneira totalmente isolada devido ao descompasso de seus identificadores (IDs):

### Comparação das Assinaturas de IDs na Memória:

| Pacote Visual (Setup - `ContentEngine.kt`) | Pacote de Sistema (Director - `ExperiencePackManager.kt`) | Status da Conexão |
| :--- | :--- | :--- |
| `"pack_romantic"` | `"pack_casal_romance"` | **Mismatched (Desconectado)** |
| `"pack_party"` | `"pack_festa_caotico"` | **Mismatched (Desconectado)** |
| `"pack_spicy"` | `"pack_apimentado_sensual"` | **Mismatched (Desconectado)** |
| `"pack_bdsm"` | *(Inexistente no Manager)* | **Órfão (Perda Total)** |
| `"pack_fantasy"` | *(Inexistente no Manager)* | **Órfão (Perda Total)** |

### O Mecanismo da Falha:
Quando o usuário seleciona o **Pack BDSM** (ID `"pack_bdsm"`) e clica em iniciar:
1.  O sistema gráfico do Setup retém na memória local o ID `"pack_bdsm"`.
2.  Como a lista de packs selecionados não é empacotada no `GameSessionConfig`, ela é completamente perdida no trânsito.
3.  Mesmo se o ID fosse transmitido para o `ExperiencePackManager`, ele geraria uma falha silenciosa de busca porque o gerenciador de experiência reconhece apenas os três IDs de sua tabela interna (`"pack_casal_romance"`, `"pack_festa_caotico"`, `"pack_apimentado_sensual"`).
4.  O `ExperiencePackManager` reage ativando seu plano de fallback genérico:
    ```kotlin
    if (activePacks.isEmpty()) {
        currentProfile.value = ExperienceProfile(
            ...
            climaAtivo = "Aquecimento", // Força o clima inicial fofo
            categoriasHabilitadas = emptyList() // Habilita categorias mas sem impulsão por tag
        )
    }
    ```

---

## 2. Mecanismo de Falha 2: Omissão de Mapeamento de Atributos do Setup Sobeirano

Ao criar o estado mutável reativo `SessionState` no início do `MechanicsEngine`, as propriedades de configuração soberanas são descartadas na linha de conversão:

### Fluxo de Conversão na Inicialização:

```kotlin
// Entrada: GameSessionConfig com os dados soberanos
val sessionConfig = GameSessionConfig(
    baseIntensity = 5,
    sessionProfile = "Safado"
)

// Linha de Processamento no MechanicsEngine.kt:
SessionState(
    participants = config.players.map { ... }
    // baseIntensity e matchStyle são IGNOVADOS
)
```

Como resultado, a classe `SessionState` é instanciada assumindo as declarações padrões de fábrica:

```kotlin
// Definições na Assinatura de SessionState:
data class SessionState(
    val participants: List<Participant>,
    var matchStyle: String = "Festa 🥂", // Forçado pela assinatura padrão
    var baseIntensity: Int = 3           // Forçado pela assinatura padrão
)
```

Toda chamada de sorteio de carta posterior a essa linha lê `session.baseIntensity` e `session.matchStyle` a partir dessa representação local desfigurada, ignorando a vontade real do jogador.

---

## 3. Mecanismo de Falha 3: Curva de Saturação e Sincronização do ExperienceDirectorAI

O `ExperienceDirectorAI` controla o clima emocional dinâmico da rodada em conjunto com o `ExperienceDesignSystem` (EDS). 

### O Comportamento de Fallback:
1.  Como a inicialização do `ExperienceDirectorAI.resetDirector(...)` não é acionada (porque o botão de setup interno do `MechanicsEngine` é pulado), o estado do EDS inicializa com as configurações de fallback rígidas de `resetEDS(...)` (Linhas 120-133 de `ExperienceDesignSystem.kt`):
    *   `tableEnergy = TableEnergy.MUITO_TIMIDA` (Grupo Tímido).
    *   `narrativeCurve = NarrativeCurve.INICIO` (Início / Aquecimento).
    *   `exposureLevel = 1` (Curiosidade).
2.  Quando o `ContentDirectorAI` monta a query de seleção de cartas, o sistema interroga o estado emocional ativo:
    ```kotlin
    val emotionalState = ExperienceDirectorAI.currentEmotionalState.value // Retorna AQUECIMENTO
    ```
3.  O pipeline de pesos de pontuação de cartas (`ContentDirectorAI.kt`) aplica penalidades brutais a conteúdos intensos ou sensuais se o estado atual do diretor for `AQUECIMENTO`:
    ```kotlin
    if (currentLevel <= 2 && (emotionalState == SessionEmotionalState.AQUECIMENTO || emotionalState == SessionEmotionalState.DESCOBERTA)) {
        ...
        "Ação Sensual" -> score -= 50f
        "Ação Adulta" -> score -= 70f
    }
    ```
4.  O resultado final é que o jogo fica trancado em um "Warmup Loop" infinito de baixa intensidade, focado em conexão romântica, abraço e introduções leves, mesmo que o usuário tenha selecionado a intensidade 5 no início da partida.
