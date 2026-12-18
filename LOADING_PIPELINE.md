# Loading Pipeline — O Fluxo de Entrada Sem Fricção (Zero Friction Entry)

A **Sprint 77.6** redefiniu completamente a arquitetura de transições do **Duo Connect** para atingir a barreira do zero absoluto de atrito (Zero Friction Entry). O fluxo técnico rígido e checklists antigos foram permanentemente deletados do ecossistema do app.

---

## 1. Mapeamento dos Fluxos

### O Fluxo Antigo (Rígido, Técnico e Bloqueado)
```
[Experience Preview] 
        ↓
[Preparação da Experiência] ---> (Checklist obrigatório / Caixas de seleção)
        ↓
[Botão Iniciar] (Bloqueado até marcar todos os itens)
        ↓
[Iniciar Sessão]
        ↓
[Carregamento com Spinner Infinito]
        ↓
[Jogo Nativo]
```

### O Fluxo Cinematográfico Atualizado (Sprint 77.6 — Zero Friction Entry)
```
Home / Explorar
        ↓
[Preview da Experiência]
        ↓ (Toque: ❤️ Começar Agora)
[Experience Loading Screen] ---> (Dicas passivas / Pulsar de respiração / Micro-narrativas)
        ↓ (Pular em 500ms ou término automático em 2~3 segundos)
[Primeiro Capítulo do Jogo / Carta Ativa]
        ↓
[Journey Gameplay]
        ↓
[Resumo da Sessão]
        ↓
Home V5
```

Nenhuma tela ou diálogo poderá intermediar a transição entre o `Experience Loading Screen` e o `Primeiro Capítulo do Jogo`.

---

## 2. Orquestração Assíncrona Nivelada
Quando o usuário toca em `❤️ Começar Agora`, a transição de telas ocorre imediatamente no nível de navegação principal da `MainActivity` (`vm.navigateTo("LOADING")`).

Enquanto a tela renderiza as animações imersivas em 60 FPS:
1. O **Platform Orchestrator** recebe o contexto da sessão e sintetiza o `ExperienceBlueprint` silenciosamente.
2. O **Journey Engine** é carregado e o estado inicial da jornada (`JourneyState`) é estruturado diretamente em `JourneyPhase.ACTIVE_CHAPTER`, pulando a etapa de preparação na memória RAM.
3. Os recursos e regras dos mini-jogos são sincronizados através do `GameConfigAdapter`.
4. Os motores da Inteligência Artificial (`ExperienceDirectorAI` e `ContentDirectorAI`) realizam suas calibrações de intensidade inicial.

## 3. Desembaraço de Transição
Assim que o ciclo mínimo de animação é concluído (aproximadamente 2-3 segundos), a transição para a tela ativa de capítulos ocorre silenciosamente, sem necessidade de confirmações ou toques extras por parte do usuário. Caso o usuário queira pular, o botão "Pular preparação" surge em 500ms e avança instantaneamente para o jogo ativo sem diálogos secundários.
