# SPRINT 77 — PACK_ORCHESTRATION.md
## Orquestração de Experiências Baseada em Packs

### 1. Descoberta Focada em Experiências
Com o novo fluxo conversacional, o conceito de **Packs** deixa de ser apenas uma lista secundária em uma aba de exploração e passa a ser o coração central da criação de sessões de jogos. 

---

### 2. Fluxo de Orquestração Técnica
Quando o usuário seleciona um Pack específico na Etapa 4, o sistema repassa a identidade e duração média do Pack no `SessionContext`:

1. **Geração do Blueprint:** O `PlatformOrchestrator` analisa o Pack e calibra o `ExperienceBlueprint` correspondente.
2. **Definição de Duração:** O tempo estimado do Pack é mapeado diretamente para o parâmetro `estimatedDuration` em minutos.
3. **Mapeamento de Conteúdo:** O `Journey Engine` seleciona cartas e desafios específicos baseados no Pack selecionado para construir os capítulos.
4. **Resumo Final:** Conectividade total sem quebrar os adaptadores existentes de jogos.
