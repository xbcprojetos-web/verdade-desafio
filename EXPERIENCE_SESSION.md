# A Entidade ExperienceSession: Modelagem, Estados e Integração Sem Regressão
## Especificação Técnica de Domínio para a Engenharia Android V4

---

### 1. Visão de Arquitetura de Software (Domain Model)
Na Plataforma V4, a entidade conceitual **`ExperienceSession`** é introduzida como a raiz de agregação soberana de toda a jornada de uso imediato do aplicativo. 

Enquanto a antiga `GameSession` representava o escopo técnico de um único jogo (ex: ID do jogo, rodada atual, lista de jogadores e pontuação), a `ExperienceSession` representa a **jornada emocional completa daquela noite do casal ou do grupo**.

```
+--------------------------------------------------------------+
|                     ExperienceSession                        |
|  - id: UUID                                                  |
|  - targetObjective: ConnectionObjective                      |
|  - selectedMood: MoodType                                    |
|  - humanContext: HumanContext                                |
|  - calculatedPacingCurve: PacingCurve                        |
|  - activeParticipants: List<Participant>                     |
|  - sessionDurationMinutes: Int                               |
|  - globalConsentLevel: ConsentProfile                        |
|                                                              |
|  * List<GameSession> (Histórico e fila de jogos da sessão)   |
+--------------------------------------------------------------+
```

---

### 2. Atributos e Estrutura de Dados de `ExperienceSession`

* **`id` (UUID):** Identificador exclusivo da sessão global.
* **`targetObjective` (Enum):** Ex: `CONECTAR_PROFUNDAMENTE`, `APIMENTAR_A_RELAÇÃO`, `DIVERSÃO_E_RISO`, `QUEBRAR_O_GELO`.
* **`selectedMood` (MoodType):** O humor refinado do momento (ex: Romance, Sensual, BDSM, Relaxar, etc.).
* **`humanContext` (HumanContext):** Situação de emparelhamento (ex: Casal Presencial, Grupo Remoto, Noite de Encontro).
* **`activeParticipants` (List<Participant>):** Lista dinâmica de quem está ativo. Cada participante possui nome, ID de conta (se houver), e seu avatar configurado.
* **`globalConsentLevel` (ConsentProfile):** Perfil de segurança para blindagem de conteúdo. Modos sensuais ou desafiadores leem essa estrutura para garantir que nenhum limite de conforto pré-definido pelo casal no onboarding seja quebrado.
* **`pacingCurve` (PacingCurve):** Curva matemática de tensão/descontração emocional mapeada pelo `ExperienceDirectorAI` para ditar quando alternar entre perguntas e desafios mais fáceis/pesados.
* **`gameQueue` (Queue<GameType>):** A fila de jogos recomendados e encadeados que serão experimentados sequencialmente para atingir o objetivo da noite.

---

### 3. Integração com Motores Existentes e Compatibilidade Retroativa

A principal preocupação dos arquitetos de software é: *Como introduzir esta nova camada sem quebrar o código de gameplay estável já construído nas Sprints anteriores?*

#### A. O Padrão Adapter (Wrapper de Compatibilidade):
Para os motores de gameplay existentes (como o motor do Verdade ou Desafio), a nova `ExperienceSession` atua como um provedor inteligente de dados contextuais. Criamos um adaptador que traduz as propriedades da `ExperienceSession` nas configurações esperadas pelo jogo:

```kotlin
// Padrão de Adapter para compatibilidade sem quebrar as Sprints anteriores
class GameConfigAdapter(private val experienceSession: ExperienceSession) {
    fun toLegacyGameConfig(gameType: GameType): LegacyGameConfig {
        return LegacyGameConfig(
            player1 = experienceSession.activeParticipants.getOrNull(0)?.name ?: "Jogador 1",
            player2 = experienceSession.activeParticipants.getOrNull(1)?.name ?: "Jogador 2",
            intensityLevel = mapMoodToIntensity(experienceSession.selectedMood),
            selectedPacks = filterPacksByObjective(experienceSession.targetObjective, experienceSession.globalConsentLevel)
        )
    }
}
```

#### B. Isolamento de Estado (State Flows):
O `RelationshipViewModel` e os controladores de UI continuam lendo os mesmos fluxos de estado reativo, porém esses fluxos agora são alimentados pela `ExperienceSession` de nível superior. Se um jogo termina, o controle não volta para uma tela genérica de catálogo de jogos. O controle sobe de volta para a `ExperienceSession`, que analisa o tempo decorrido, a fadiga de atenção e decide:
1. Avançar para o próximo jogo recomendado na fila (Mapeamento do Grafo).
2. Propor o encerramento com uma reflexão emocional de consolidação.

Isso preserva as telas de jogo (Compose Composables) intactas, enquanto a máquina de estados que rege as transições de tela ganha uma inteligência de fluxo muito superior.
