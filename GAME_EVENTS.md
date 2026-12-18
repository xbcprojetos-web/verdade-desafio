# GAME EVENTS (Barramento Único de Eventos)

Este documento especifica o barramento de eventos unificado `GameEventBus` utilizado para canalizar dados e conquistas das rodadas ativas de qualquer jogo para o motor central da plataforma.

---

## 1. Estrutura dos Eventos Disponíveis

Os eventos que todo jogo deve emitir durante as rodadas incluem:

### 1.1 `XpEarned`
Emitido sempre que um casal executa com sucesso um desafio físico, responde uma pergunta íntima profunda ou realiza uma dinâmica proposta.
*   **Campos:** `amount: Int` (Recomenda-se valores múltiplos de 10 XP para consistência de ganho).

### 1.2 `MemoryCreated`
Disparado quando a inteligência do jogo capta ou gera um texto altamente emocionante para compor a Cápsula do Tempo ou Álbum de Fotos.
*   **Campos:** `title: String`, `content: String` (Notas de texto marcantes e afetuosas).

### 1.3 `StatRecorded`
Monitora métricas físicas ou interativas para inteligência preditiva.
*   **Campos:** `metricName: String`, `value: Double` (Ex: `"desafios_completados"`, `"perguntas_puladas"`).

### 1.4 `TimeElapsed`
Cronometra o tempo de foco ativo dedicado à atividade.
*   **Campos:** `seconds: Long`.

### 1.5 `AchievementUnlocked`
Gera conquistas permanentes com base em critérios de cumplicidade.
*   **Campos:** `id: String`, `name: String`, `description: String`.

### 1.6 `FatigueTracked`
Mede o esforço cognitivo do casal baseado na duração e peso emocional dos desafios respondidos.
*   **Campos:** `increment: Float` (Geralmente 0.05f a 0.2f por rodada picante/exaustiva).

### 1.7 `EmotionalProgressionUpdated`
Informa sobre a transição interna das fases emocionais definidas na jornada.
*   **Campos:** `phaseName: String`, `status: String` (Ex: `"Icebreaker"`, `"Concluída"`).

---

## 2. Exemplo de Uso Prático (Kotlin)

Para emitir um evento de ganho de XP e desbloqueio de conquista em jogo:

```kotlin
// Emitir ganho de +30 XP de cumplicidade
GameEventBus.emit(ExperienceGameEvent.XpEarned(30))

// Destravar uma conquista após responder 5 perguntas difíceis seguidas
GameEventBus.emit(
    ExperienceGameEvent.AchievementUnlocked(
        id = "ach_sintonia_perfeita",
        name = "Sintonia Inabalável",
        description = "Responderam todas as perguntas de conexão profunda sem pular nenhuma rodada!"
    )
)
```
