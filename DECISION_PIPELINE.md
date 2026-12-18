# DECISION PIPELINE
> "Mapeamento lógico de precedência e fluxo de dados síncrono"

---

## 1. Visão Geral
Para garantir que a plataforma Duo Connect seja eficiente e livre de colisões de estado, a pipeline de decisão foi redesenhada de forma linear. Este documento especifica o fluxo síncrono de dados que ocorre desde a resposta do usuário no Discovery Flow até o início do minijogo.

---

## 2. A Sequência de Processamento Síncrono

```
Etapa | Motor Responsável         | Dados Consumidos             | Dados Produzidos              | Dependência Direta
──────┼───────────────────────────┼──────────────────────────────┼───────────────────────────────┼────────────────────
1     | Discovery Flow (UI)       | Toques na tela               | SessionContext inicial        | Nenhuma (Início)
2     | RelationshipStateEngine   | Tipo de relacionamento       | RelationshipImpact (Ajustes)  | Etapa 1
3     | FatigueEngine             | Histórico de sessões (Room)  | FatigueAnalysis (Overloads)   | Etapa 1
4     | CapabilityMatrix          | SessionMode e HumanContext   | allowedCapabilities (Map)     | Etapa 1
5     | PlatformOrchestrator      | Contexto + Impactos          | adaptedMood e adaptedDuration | Etapa 2, 3, 4
6     | EmotionalProgression      | adaptedMood (CurveType)      | List<EmotionalStep> (Arcos)   | Etapa 5
7     | RecommendationEngine      | Contexto + DNA + Histórico   | List<RecommendationScore>     | Etapa 5
8     | ExperienceComposer        | Session + DNA + Arcos        | ExperiencePlan                | Etapa 6, 7
9     | ExperienceBlueprint (V2)  | Consolidação de todas etapas  | ExperienceBlueprint (Objeto)  | Etapa 8
10    | GameAdapter (V2)          | ExperienceBlueprint (V2)     | GameConfig adaptado           | Etapa 9
```

---

## 3. Eliminação de Decisões Duplicadas
Antes desta unificação, ocorriam os seguintes conflitos de estados (duplicações):
- **O Recomendador de Jogos** tentava adivinhar o humor atual ao mesmo tempo em que a Home V5 calculava o carrossel de Vibes.
- **A Gameplay Arena** calculava localmente se toques físicos eram autorizados ou se os jogadores eram virtuais.

Com o novo **Decision Pipeline**:
1. Toda lógica de permissão e contextualização foi removida dos sub-motores.
2. O **Platform Orchestrator** calcula tudo em uma única passagem síncrona na inicialização da sessão.
3. Os minijogos passam a ler apenas as propriedades limpas e pré-resolvidas presentes no `ExperienceBlueprint` unificado entregue pelo `GameAdapter`.
