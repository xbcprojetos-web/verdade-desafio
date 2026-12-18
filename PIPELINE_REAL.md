# PIPELINE DE EXECUÇÃO REAL (FLUXO ATUAL DE PERDA DE ESTADO)

Este documento ilustra o pipeline de dados real e cronológico atualmente em execução no projeto. O fluxo revela como as escolhas soberanas do usuário são desintegradas ao longo de sucessivos desengates e conversões de dados, terminando em uma seleção de cartas restritiva baseada inteiramente em padrões de fallback (defaults).

---

## 1. Diagrama de Fluxo de Dados Atual (Real)

```
┌────────────────────────────────────────────────────────┐
│ 1. SETUP DO USUÁRIO                                    │
│ [Intensidade: 5]  [Atmosfera: Safado]  [Pack: BDSM]    │
└──────────────────────────┬─────────────────────────────┘
                           │ 
                           ▼ Clicar em "Começar Partida"
┌────────────────────────────────────────────────────────┐
│ 2. TELA PRINCIPAL (PerguntasScreen.kt)                 │
│ - Monta GameSessionConfig e GameSession                │
│ ❌ Falha 1: Omissão de Packs (selectedContentPacks     │
│    não é empacotado e morre retido na tela)            │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Navegação (RenderGamePlay)
┌────────────────────────────────────────────────────────┐
│ 3. SESSÃO SOBERANA (GameSession)                       │
│ - Carrega Intensity: 5 e Profile: "Safado"             │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Delegado para o GamePlugin
┌────────────────────────────────────────────────────────┐
│ 4. MOTOR DE JOGO (MechanicsEngine.kt)                  │
│ - Instancia estado mutável local 'SessionState'         │
│ ❌ Falha 2: Construtor secundário ignora e descarta     │
│    baseIntensity (recua para default 3)                 │
│ ❌ Falha 3: Construtor secundário ignora e descarta     │
│    matchStyle (recua para default "Festa 🥂")          │
│ ❌ Falha 4: Omissão do reset do ExperienceDirectorAI    │
│    (Curva emocional não é calibrada no início)         │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Clique em Girar Garrafa / Sortear
┌────────────────────────────────────────────────────────┐
│ 5. DIRETOR DA EXPERIÊNCIA (ExperienceDirectorAI.kt)   │
│ - Roda às escuras, sem re-seed de calibragem           │
│ ❌ Falha 5: Assume defaults estáticos de fábrica       │
│    (Intensidade: 3.0f, Clima: AQUECIMENTO,             │
│     Energia: MUITO_TIMIDA / Grupo Tímido)              │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Consulta Regras de Packs
┌────────────────────────────────────────────────────────┐
│ 6. GERENCIADOR DE PACOTES (ExperiencePackManager.kt)   │
│ - Como a seleção de packs da UI morreu na tela:        │
│ ❌ Falha 6: Ativa plano de contingência (fallback)      │
│    com o único pacote ativo de fábrica:                │
│    "pack_casal_romance" (Conexão Amorosa 💖)            │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Filtra e Pondera Candidatos
┌────────────────────────────────────────────────────────┐
│ 7. DIRETOR DE CONTEÚDO (ContentDirectorAI.kt)          │
│ - Executa pipeline de scoring aplicando regras:        │
│ ❌ Falha 7: Como clima é AQUECIMENTO, penaliza         │
│    desafios sensuais (-50f) ou adultos (-70f)          │
│ ❌ Falha 8: Filtra e remove categorias ousadas        │
│    (Aceita apenas as categorias do pack romance)       │
└──────────────────────────┬─────────────────────────────┘
                           │
                           ▼ Escolha Final
┌────────────────────────────────────────────────────────┐
│ 8. CARTA DE JOGO EXIBIDA                               │
│ - Resultado: Romance, Abraço leve, Introduções fofas    │
│   (Frustração do usuário que escolheu intensidade 5)    │
└────────────────────────────────────────────────────────┘
```

---

## 2. Detalhamento Técnico das Etapas de Vazamento

### Etapa 1 para 2: O Desengate dos Pacotes (Packs)
O vetor `selectedContentPacks` na tela principal guarda os pacotes que o jogador ativou visualmente (incluindo pacotes ousados ou avançados, como BDSM ou Fantasias). No entanto, a classe de configuração `GameSessionConfig` sequer possui uma propriedade destinada a armazenar e transportar essa lista de identificadores. Assim, os pacotes escolhidos morrem sem deixar rastros antes mesmo do objeto de sessão ser instanciado.

### Etapa 2 para 4: A Mutilação do Construtor do `SessionState`
Quando o `MechanicsEngine` intercepta a sessão configurada e ativa a gameplay de Verdade ou Desafio, ele inicializa a variável reativa local `session` convertendo o objeto principal em seu `SessionState` local:
```kotlin
// MechanicsEngine.kt (Linhas 286-302)
SessionState(
    participants = gameSession.config.players.map { ... }
    // baseIntensity e matchStyle NUNCA SÃO CITADOS OU MAPEADOS!
)
```
Em Kotlin, omitir esses parâmetros na chamada força o compilador a instanciar a classe preenchendo as propriedades ausentes com seus valores padrão declarados no próprio arquivo (Intensidade 3 e Estilo "Festa 🥂"). 

### Etapa 4 para 5: O Abismo do Reset Omitido
O singleton `ExperienceDirectorAI` controla a intensidade dinâmica contínua e as curvas de tensão. Para calibrar esse cérebro de acordo com a partida, o método `resetDirector(intensity)` deve ser invocado obrigatoriamente. No entanto, no `MechanicsEngine.kt`, essa chamada de sincronização só existe atrelada ao clique do botão de início da tela de setup interna do próprio engine de perguntas. Como a sessão externa vinda da tela principal pula essa tela interna e pula direto para a gameplay `"play"`, o reset do diretor de experiência **nunca é executado**.

### Etapa 5 para 8: O Warmup Loop Infinito
Sem a sincronização de packs e calibragem do Experience Director, o sistema é trancado em uma espiral de fallbacks silenciosos:
*   O Experience Director mantém o clima como `SessionEmotionalState.AQUECIMENTO`.
*   O Experience Design System mantém a energia da mesa como `TableEnergy.MUITO_TIMIDA` (Grupo Tímido).
*   O `ExperiencePackManager` ativa apenas o `pack_casal_romance` (único `ativo = true` por padrão).
*   O `ContentDirectorAI` filtra e elimina dinâmicas ousadas e toques físicos intensos, resultando estritamente em cartas fofas e amigáveis de baixa intensidade, descartando completamente o desejo do usuário por uma partida extrema de nível 5.
