# EXPERIENCE BLUEPRINT (V2)
> "Especificação do objeto soberano de diretrizes unificadas"

---

## 1. Visão Geral
O **Experience Blueprint** (Objeto de Experiência V2) é a única estrutura de dados que os minijogos e a gameplay arena consultam para obter contexto e diretrizes. Ao isolar a lógica de regras e conteúdos, os jogos tornam-se "cascas" puramente focadas em renderização e mecânica divertida, garantindo total portabilidade.

---

## 2. Estrutura do Objeto de Dados (Kotlin Schema)

O blueprint é modelado de forma imutável e rica em propriedades contextuais:

```kotlin
data class ExperienceBlueprint(
    val sessionId: String,                         // Identificador único da sessão
    val relationshipState: RelationshipState,       // Estado de proximidade afetiva do casal
    val relationshipImpact: RelationshipImpact,     // Parâmetros de tom de voz da IA e intensidade
    val fatigueAnalysis: FatigueAnalysis,           // Análise e mitigação de sobrecargas de temas
    val emotionalProgression: List<EmotionalStep>, // Passo-a-passo sugerido de onda de energia
    val allowedCapabilities: Map<String, Boolean>, // Capacidades autorizadas (Capability Matrix)
    val activeSessionContext: SessionContext,       // O contexto soberano derivado do Discovery Flow
    val recommendedMood: MoodType,                 // Humor adaptado e unificado
    val recommendedDurationMinutes: Int,           // Tempo de sessão recalculado pós-fadiga
    val targetObjective: String,                   // Descrição clara do objetivo da jornada
    val narratorStyle: String,                     // Tom de voz que a IA de jogo deve adotar
    val atmosphereName: String,                    // Nome literário do clima para o HUD
    val activeParticipants: List<String>,           // Lista de nomes reais dos jogadores do turno
    val allowedPacks: List<String>,                 // Pacotes temáticos de cartas recomendados
    val scheduledPacing: List<ExperienceModule>,    // Grade de módulos da jornada do Composer
    val endPrompt: String                          // Texto final de encerramento da jornada
)
```

---

## 3. Benefícios Arquiteturais do Blueprint V2
1. **Desacoplamento Absoluto**: O desenvolvedor pode criar uma nova roleta ou trivia sem saber se o jogo rodará no modo casal ou grupo local. Ele simplesmente lê `allowedCapabilities["SpicyQuestions"]` para decidir se exibe cartas picantes, e `activeParticipants` para iterar os turnos.
2. **Explicabilidade Nativa**: Contém as propriedades de justificativa prontas para renderização em componentes de tooltip ou cabeçalhos explicativos.
3. **Facilidade de Serialização**: Pronto para ser transmitido via sockets (Ktor/Retrofit) para sessões com múltiplos dispositivos sincronizados.
