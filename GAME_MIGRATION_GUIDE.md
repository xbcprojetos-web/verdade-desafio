# GAME MIGRATION GUIDE (Guia de Migração para Jogos)

Este guia prático fornece as instruções detalhadas e passos necessários para migrar qualquer jogo legado ou código isolado para o padrão **Experience Native** exigido na Sprint 76.

---

## 1. Passo a Passo da Migração

### Passo 1: Implementar a Interface `ExperienceGame`
Substitua o antigo contrato de extensão ou interfaces personalizadas pela interface unificada `ExperienceGame` da plataforma.

```kotlin
class MeuJogoAntigoPlugin : ExperienceGame {
    private var activeBlueprint: ExperienceBlueprint? = null

    override fun initialize(blueprint: ExperienceBlueprint) {
        this.activeBlueprint = blueprint
        // Carrega recursos iniciais baseado nas restrições de IA e mood
    }
    // ... implementar demais métodos do contrato ...
}
```

### Passo 2: Eliminar Configurações Locais
Exclua todo o código que exibe telas de cadastro de nomes ou seleção de quantidade de jogadores. Em vez disso, busque os nomes diretamente da lista de participantes ativos no Blueprint:

```kotlin
// ❌ ANTES (Código Legado)
val players = remember { mutableStateListOf<String>() }
// Exibia formulário para registrar nomes dos jogadores...

// ✅ DEPOIS (Padrão Experience Native)
val players = activeBlueprint?.participants ?: listOf("Jogador 1", "Jogador 2")
```

### Passo 3: Adaptar a Paleta de Cores ao Mood
Remova as cores hexadecimais estáticas do seu jogo. Substitua por referências baseadas no `MoodType` extraído do Blueprint para garantir harmonia estética com o HUD unificado.

```kotlin
val themeColor = when (blueprint.mood) {
    MoodType.Romance -> Color(0xFFE91E63)
    MoodType.Sensual -> Color(0xFF9C27B0)
    MoodType.Connect -> Color(0xFF009688)
    else -> Color(0xFF00E5FF)
}
```

### Passo 4: Sincronizar o Encerramento
Certifique-se de que, ao vencer ou finalizar a última rodada do jogo, você chame o método `finish()` e devolva o fluxo de execução de volta para a central da plataforma, sem forçar navegações locais em seu próprio código.
