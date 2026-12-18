# AI PLATFORM AUDIT
> "Análise dos motores de IA e migração do paradigma Game AI para Platform AI."

---

## 1. Agentes de IA Identificados
- **GameMasterAI**: Atua na condução dos jogos em rodadas.
- **ContentDirectorAI**: Curador de conteúdo das trilhas.
- **ExperienceDirectorAI**: Gerencia transições emocionais.
- **RecommendationEngine**: Mecanismo de curadoria algorítmica.

## 2. Análise de Comportamento
- **Anteriormente**: A IA assumia que o aplicativo rodava apenas para um casal presencial de namorados.
- **Atualmente**: Os motores foram auditados para consumir prioritariamente o `SessionContext`. O prompt de sistema de todas as IAs deve incluir as variáveis:
  - `SessionMode` (Evita recomendar toques em jogo remoto)
  - `Participants` (Muda pronome de tratamento e lógica de turnos)
  - `PrivacyLevel` (Bloqueia temas impróprios em ambiente de grupo/festa)

## 3. Hardcoded IFs Removidos
A lógica de curadoria antes utilizava filtros diretos em Kotlin de forma estática. Com o refactoring da Sprint 67 e 68, os critérios passam a ser ponderados com base no DNA, Histórico e no Contexto ativo de forma adaptativa.
