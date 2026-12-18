# Consistência Arquitetural (PLATFORM CONSISTENCY)

Este documento assegura a preservação e compatibilidade total de todas as integrações de motores de IA, regras do PlatformOrchestrator e jogos nativos com o novo refinamento de UX da Sprint 76.5.

---

## 1. Preservação de Modelos e Contratos

O redesenho estético da interface **não alterou, modificou ou quebrou** nenhum tipo técnico ou assinatura de função da plataforma. O novo seletor de parâmetros continua consumindo e gerando exatamente as mesmas classes existentes na raiz da arquitetura:

-   `SessionContext`
-   `PlatformOrchestrator`
-   `ExperienceBlueprint`
-   `RelationshipState`
-   `CoupleExperienceDNA`

```kotlin
// A criação do blueprint e orquestração continuam intactas:
val sessionContext = SessionContext(
    sessionMode = selectedMode,
    humanContext = selectedHumanContext,
    participants = participantOptions,
    relationshipContext = "Estável",
    privacyLevel = privacyLevel,
    estimatedDuration = activeDuration,
    activeExperienceMode = selectedMood.name
)
```

---

## 2. Compatibilidade com Jogos Nativos e Motores de Inteligência

-   **Mood Engine:** A atmosfera de humor selecionada é repassada diretamente ao construtor do Blueprint. Ao carregar o jogo nativo (ex: *Verdade ou Desafio*), este recupera o valor correspondente do `MoodType` e adapta a paleta de cores perfeitamente.
-   **Fatigue Engine:** O cálculo de desgaste emocional de rodada se mantém alinhado ao tempo da dinâmica inserido na sessão.
-   **Recommendation Engine:** O catálogo continua agindo de forma preditiva, fornecendo a recomendação inicial perfeita que é lida e renderizada na inicialização do Concierge.
