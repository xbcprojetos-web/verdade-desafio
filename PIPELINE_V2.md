# PIPELINE DE EXECUÇÃO V2 (ARQUITETURA PROPOSTA - FONTE ÚNICA DA VERDADE)

Este documento projeta o fluxo arquitetural ideal e reestruturado sob a tutela da **Constituição da Engine Session**. O novo pipeline garante a transmissão fluida e íntegra das escolhas do usuário de ponta a ponta, sem conversões mutiladas de dados ou fallbacks ocultos.

---

## 1. Diagrama de Fluxo de Dados Proposto (V2)

```
┌────────────────────────────────────────────────────────┐
│ 1. SETUP DO USUÁRIO                                    │
│ [Intensidade: 5]  [Atmosfera: Safado]  [Pack: BDSM]    │
└──────────────────────────┬─────────────────────────────┘
                           │ 
                           ▼ Clicar em "Começar Partida"
┌────────────────────────────────────────────────────────┐
│ 2. ENGINE SESSION (Sessão Única Soberana)               │
│ - Instancia um único objeto contendo TODAS as escolhas  │
│ - Novo campo: 'activePacks' armazena IDs do Setup      │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Início da Gameplay (Injeção de Dependência)
┌────────────────────────────────────────────────────────┐
│ 3. MOTOR DE GAMEPLAY (MechanicsEngine.kt)              │
│ - Consome diretamente o objeto 'EngineSession'         │
│ - ELIMINAÇÃO COMPLETA do 'SessionState' paralelo       │
│ - Variável reativa interna lê diretamente do objeto    │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ LaunchedEffect Reativo (Sincronização Atômica)
┌────────────────────────────────────────────────────────┐
│ 4. SINCRONIZAÇÃO AUTOMÁTICA DOS SINGLETONS             │
│ - Chamadas coordenadas de reset imediato no 1º frame   │
│   ▸ ExperienceDirectorAI.resetDirector(intensity = 5)  │
│   ▸ ExperiencePackManager.activatePacks(selectedPacks) │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Sorteio de Carta
┌────────────────────────────────────────────────────────┐
│ 5. DIRETORES DE INTELIGÊNCIA (Pure Functions)          │
│ - ExperienceDirector: Roda com intensidade inicial 5   │
│ - PackManager: Carrega o perfil do pack BDSM / Safado │
│ - ContentDirector: Lê o estado reativo consolidado     │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Scoring e Seleção
┌────────────────────────────────────────────────────────┐
│ 6. CARTA DE JOGO COMPATÍVEL                            │
│ - Resultado: Seleção precisa de cartas extremas,       │
│   focadas em dinâmicas de poder e toque físico intenso │
└────────────────────────────────────────────────────────┘
```

---

## 2. Por que a Arquitetura V2 Soluciona o Problema?

### 2.1. Unificação na `EngineSession`
A `EngineSession` carrega o vetor de packs ativados (`activePacks = listOf("pack_bdsm", "pack_spicy")`), garantindo que a informação visual da tela de setup não seja esquecida ao transitar de tela.

### 2.2. Eliminação de Modelos Paralelos (`SessionState` Extinto)
Ao remover a conversão local de `SessionState` no `MechanicsEngine`, a interface visual de gameplay passa a interagir e modificar diretamente a classe principal da sessão ativa. O `tensionLevel`, as pontuações e os turnos pertencem agora ao mesmo arquivo e contexto que a intensidade e a atmosfera do setup.

### 2.3. Sincronização Atômica via `LaunchedEffect`
Ao renderizar o tabuleiro de jogo, um gatilho de ciclo de vida do Compose é executado no primeiro frame para inicializar e alinhar as curvas físicas de emoção:
```kotlin
LaunchedEffect(engineSession) {
    // Calibra a intensidade inicial no Experience Director baseado na escolha do usuário
    ExperienceDirectorAI.resetDirector(engineSession.config.baseIntensity.toFloat())
    
    // Alinha os pacotes ativos de experiência com os pacotes selecionados no setup
    ExperiencePackManager.syncActivePacks(engineSession.config.activePackIds)
}
```

### 2.4. Diretores de IA como Funções Puras (Sem Estado Mutável Paralelo)
O pipeline de scoring do `ContentDirectorAI` e as decisões de clima do `ExperienceDirectorAI` abandonam a cópia interna e passam a operar interrogando o estado unificado dinâmico. Se a tensão aumenta ou diminui na roleta, o valor é atualizado em `EngineSession.tensionLevel` e imediatamente percebido por todos os diretores no próximo frame, garantindo perfeita coesão sistêmica.
