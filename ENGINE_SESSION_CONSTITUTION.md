# CONSTITUIÇÃO DA ENGINE SESSION: DIRETRIZES SOBERANAS DE ARQUITETURA

Este documento estabelece a base constitucional de engenharia para unificar os fluxos de jogo do projeto **Verdade ou Desafio Extremo**. O objetivo primordial é eliminar estados paralelos e inconsistentes, garantindo que as escolhas do usuário no setup governem soberanamente a experiência.

---

## 1. Princípios Constitucionais

A arquitetura do motor de jogo rege-se pelos seguintes princípios invioláveis:

### 1.1. Soberania do Setup
Nenhum subsistema de jogo, motor de conteúdo, diretor de experiência ou inteligência artificial possui autoridade para desconsiderar, sobrescrever ou recalibrar silenciosamente as configurações definidas explicitamente pelo usuário na tela de setup inicial.

### 1.2. Zero Duplicação de Sessão (Single Session Instance)
É proibida a coexistência de múltiplas estruturas de dados representando a mesma sessão de jogo ativa com estados mutáveis independentes. Atualmente, a convivência de `GameSession` e `SessionState` fragmenta a verdade sistêmica.

### 1.3. Reatividade Bidirecional Limpa
Toda atualização no estado da partida (como a variação do nível de tensão, pontuação de participantes, turnos decorridos ou desistências) deve ser processada em uma única fonte reativa, e todos os motores devem consumir esse fluxo de dados em tempo real.

---

## 2. O Conceito de `EngineSession`

A reengenharia arquitetural propõe a substituição dos modelos fragmentados por um contêiner mestre unificado: a `EngineSession`.

```
                  ┌──────────────────────────────┐
                  │      SETUP DO USUÁRIO        │
                  │ (PerguntasScreen / UI State) │
                  └──────────────┬───────────────┘
                                 │
                                 ▼ Instanciação Única
                  ┌──────────────────────────────┐
                  │        ENGINE SESSION        │
                  │ (Single Source of Truth)     │
                  └──────┬────────────────┬──────┘
                         │                │
       Lê Configurações  │                │  Lê Configurações e
       e escreve Estado  ▼                ▼  atualiza Estado Emocional
            ┌─────────────────┐      ┌────────────────────────┐
            │ GAME PLAY SYSTEM│      │ EXPERIENCE DIRECTOR AI │
            │ (Pontos,Turnos) │      │ (Tensão, Climas, EDS)  │
            └─────────────────┘      └────────────────────────┘
```

A `EngineSession` será o único objeto que transitará entre as telas e motores, agindo como a unificação de:
*   **Configuração Estática do Setup**: Jogadores, ordem de turnos, intensidade de base, atmosfera do jogo, packs ativados, limites de rodadas/tempo e consentimento de punições/recompensas.
*   **Estado Mutável da Gameplay**: Rodada atual, índice do turno ativo, pontuação reativa acumulada por cada jogador, histórico de aceites e recusas por ID de participante.
*   **Indicadores de Ritmo e Emoção**: Nível de tensão tátil (atualmente disperso em `SessionState.tensionLevel`), clima ativo e estado dramaticamente adaptado.

---

## 3. Cláusulas de Exclusão de Estados Paralelos

1.  **Fim do `SessionState` local**: A classe `SessionState` declarada dentro de `MechanicsEngine.kt` deve ser totalmente depreciada e descontinuada. Seus atributos mutáveis (como `tensionLevel`, `scores` e `refusalsCount`) serão integrados diretamente à `EngineSession` ou controlados por uma única `ViewModel` de Gameplay que gerencie a `EngineSession`.
2.  **Unificação de Classes de Jogador**: A duplicidade entre `PlayerConfig` (usado em `GameSession`) e `Participant` (usado em `SessionState`) deve ser eliminada em favor de um único modelo de dados unificado de participantes.
3.  **Proibição de Fallbacks Invisíveis**: Fica expressamente vedado o uso de inicializadores padrão nos construtores internos que possam mascarar a perda de referências (por exemplo, forçar `intensity = 3` ou `style = "Festa 🥂"` se o valor original estivesse ausente). Se um valor não chegar, o sistema deve emitir um log de erro controlado ou forçar a reinicialização segura, impedindo a execução com dados fantasmas.
