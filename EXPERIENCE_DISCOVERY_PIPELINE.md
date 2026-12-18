# SPRINT 77 — EXPERIENCE_DISCOVERY_PIPELINE.md
## Pipeline de Descoberta e Inicialização de Experiências

### 1. Arquitetura do Pipeline
O fluxo conversacional atua como o coletor de dados táticos que modela a sessão sem expor formulários ao usuário. A transformação do input humano em diversão ocorre na seguinte sequência de dados:

```
Conversational UI (Etapas 1-5)
     ↓
SessionContext (SessionMode, HumanContext, Participants, Duration, Mood)
     ↓
PlatformOrchestrator.orchestrate()
     ↓
ExperienceBlueprint (CurveType, EmotionalProgression, ExperienceSession)
     ↓
Journey Engine (Geração de Capítulos Nativos)
     ↓
Game Adapter (Inicia o Jogo correspondente invisivelmente)
```

---

### 2. Conversão Sem Perda de Contratos
Os contratos existentes de orquestração continuam totalmente operacionais. O objeto `SessionContext` gerado ao final do fluxo reúne:
- **`sessionMode`**: Mapeia se o casal joga localmente, de forma remota ou em grupo.
- **`humanContext`**: Contextualização do ambiente e participantes (e.g., casal, grupo de amigos, etc.).
- **`participants`**: Lista dinâmica de nomes editados diretamente na Etapa 1.
- **`estimatedDuration`**: Extraído do Pack ativo selecionado na Etapa 4.
- **`activeExperienceMode`**: Nome técnico do humor (MoodType) selecionado na Etapa 2.

### 3. Execução Livre de Atrito
Uma vez criado o blueprint no final da Etapa 6, o jogo inicia de forma instantânea sem necessidade de mais telas ou configurações adicionais.
