# PLATFORM ORCHESTRATOR
> "O Cérebro Soberano da Plataforma Duo Connect V5"

---

## 1. Visão Geral
O **Platform Orchestrator** é o maestro de decisões estratégicas da plataforma Duo Connect. Antes do nascimento desta camada, as inteligências individuais (Recomendação, Mood, Moment, Intent, etc.) agiam como excelentes motores independentes, mas sem uma regência mútua. O Orchestrator resolve esse gargalo posicionando-se como o cérebro unificador que recebe as entradas humanas e emite um único objeto soberano de diretrizes de jogo: o **Experience Blueprint**.

---

## 2. Nova Cadeia de Decisão (Hierarquia da Plataforma)
Nenhum motor ou Inteligência Artificial da plataforma pode pular a cadeia estabelecida. A ordem de resolução obedece estritamente ao fluxo abaixo:

```
                      [Usuário]
                         │
                         ▼
                  [Discovery Flow]
                         │
                         ▼
                 [Session Context]
                         │
                         ▼
              [PLATFORM ORCHESTRATOR] ◄─── (Cérebro Unificador)
                         │
         ┌───────────────┼───────────────┐
         ▼               ▼               ▼
   [Relationship]    [Fatigue]      [Capability]
   [State Engine]    [Engine ]      [  Matrix  ]
         │               │               │
         └───────────────┼───────────────┘
                         ▼
               [Moment & Mood Engine]
                         │
                         ▼
             [Recommendation Engine]
                         │
                         ▼
               [Experience Composer]
                         │
                         ▼
               [Experience Blueprint] ◄─── (Objeto Unificado V2)
                         │
                         ▼
                  [Game Adapter]
                         │
                         ▼
                   [Game Engine]
                         │
                         ▼
                     [Gameplay]
```

---

## 3. Atribuições e Responsabilidades
O Orchestrator **NÃO** gera conteúdo literário, **NÃO** faz perguntas diretas ao usuário e **NÃO** gerencia cliques na tela. Suas responsabilidades são puramente estratégicas:
1. **Unificação de Contexto**: Consolida as respostas do onboarding conversacional do Discovery Flow.
2. **Ponderação de Relacionamento**: Ajusta a atmosfera, narrativa da IA e duração com base na proximidade do relacionamento.
3. **Mitigação de Fadiga Emocional**: Reduz ou eleva o romance e intensidade com base no histórico de partidas anteriores.
4. **Resolução de Capabilidades**: Filtra o que pode ou não ser feito (toques físicos, sussurros) dependendo se a sessão é presencial, remota ou em grupo.
5. **Geração do Blueprint**: Empacota toda essa inteligência em um único objeto de configuração consumível por qualquer minijogo.

---

## 4. Estrutura Técnica da Solução (Kotlin)
A implementação foi consolidada no singleton `PlatformOrchestrator` dentro do domínio do app, garantindo compatibilidade estrita:

```kotlin
object PlatformOrchestrator {
    fun orchestrate(
        sessionContext: SessionContext,
        relationshipState: RelationshipState,
        history: List<ExperienceHistory>,
        dna: CoupleExperienceDNA
    ): ExperienceBlueprint {
        // Fluxo de orquestração sequencial
        val relationshipImpact = RelationshipStateEngine.getImpact(relationshipState)
        val fatigueAnalysis = FatigueEngine.analyze(history)
        val allowedCapabilities = CapabilityMatrix.resolve(
            sessionMode = sessionContext.sessionMode,
            humanContext = sessionContext.humanContext
        )
        // ... Composição de planos e entrega do Blueprint
    }
}
```
Com isso, a plataforma atinge seu nível máximo de modularidade e desacoplamento, preparando-se para receber mais de 50 novas experiências customizáveis.
