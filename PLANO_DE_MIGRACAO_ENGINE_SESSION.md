# PLANO DE MIGRAÇÃO: ENGENHARIA DA ENGINE SESSION (BLUEPRINT V2)

Este documento estabelece o plano tático estruturado em fases de engenharia para implementar a arquitetura unificada de **Fonte Única da Verdade** no projeto **Verdade ou Desafio Extremo**.

---

## Fase 1: Harmonização do Modelo Canônico (`GameSession` Consolidação)

O objetivo desta fase é expandir o modelo `GameSession` para absorver os parâmetros provisórios e mutáveis que hoje residem ilegalmente no `SessionState` local de gameplay.

### 1.1. Modificações na Estrutura do `GameSession` (A ser feito em futuras etapas)
*   **Adicionar Campo de Tensão**: `var tensionLevel: Float = 15f` (incorporado à classe de sessão).
*   **Adicionar Suporte a Pacotes Ativos**: `val activePackIds: List<String>` inserido em `GameSessionConfig`.
*   **Adicionar Registradores de Métricas de Partida**:
    *   `val historicalParticipation: MutableMap<String, Int>`
    *   `val refusalsCount: MutableMap<String, Int>`
    *   `val successesCount: MutableMap<String, Int>`
    *   `val chaosTriggers: MutableMap<String, Int>`
*   **Resultado**: O modelo `GameSession` torna-se robusto e autossuficiente para conter todo o ciclo de vida e progresso da gameplay ativa.

---

## Fase 2: Unificação e Compatibilidade de Pacotes (Packs IDs)

O objetivo desta fase é erradicar a desconexão de IDs de pacotes e garantir que a vontade do usuário de habilitar ou desabilitar dinâmicas avançadas seja obedecida pelos diretores.

### 2.1. Alinhamento de Assinaturas
*   Harmonizar os IDs em `ContentEngine.kt` e `ExperiencePackManager.kt` para usar exatamente os mesmos valores estáticos (ex: `"pack_romantic"`, `"pack_party"`, `"pack_spicy"`).
*   Registrar no `ExperiencePackManager` os `ExperiencePack` correspondentes para as categorias que estavam órfãs (`"pack_bdsm"`, `"pack_fantasy"`, etc.), garantindo que suas tags e categorias habilitadas sejam mapeadas corretamente para o scoring.

### 2.2. Interface de Transmissão
*   No manipulador de cliques da tela principal (`PerguntasScreen.kt`), extrair a lista de pacotes marcados visualmente como selecionados (`selectedContentPacks`) e injetá-la diretamente na propriedade `activePackIds` de `GameSessionConfig`.

---

## Fase 3: Sincronização Automatizada e Inicialização Unificada

O objetivo desta fase é automatizar a inicialização do `ExperienceDirectorAI` e garantir que ele seja calibrado no primeiro milissegundo de desenho da gameplay.

### 3.1. Depreciação da Tela de Setup Interna do Engine
*   Remover a tela de setup interno local duplicada do `MechanicsEngine` (a qual criava o abismo de inicialização se pulada).
*   Implementar um `LaunchedEffect(gameSession)` no Composable principal do `MechanicsEngine` para interceptar a montagem inicial da partida e acionar coordenadamente:
    ```kotlin
    LaunchedEffect(gameSession) {
        if (gameSession != null) {
            // Sincroniza o ExperienceDirectorAI com a intensidade real do setup
            com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(
                gameSession.config.baseIntensity.toFloat()
            )
            
            // Sincroniza os pacotes ativos do ExperiencePackManager
            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(
                gameSession.config.activePackIds
            )
        }
    }
    ```

---

## Fase 4: Descontinuação Completa de Classes Paralelas (Remoção Física)

A fase final do plano realiza a limpeza de heranças obsoletas do código-fonte para consolidar a pureza arquitetural.

### 4.1. Eliminação do `SessionState`
*   Deletar fisicamente a declaração da classe `SessionState` em `MechanicsEngine.kt` (Linha 57).
*   Substituir todas as referências de chamadas do tipo `session?.matchStyle` ou `session?.baseIntensity` para ler diretamente da referência segura do objeto unificado `gameSession.config.sessionProfile` e `gameSession.config.baseIntensity`.

### 4.2. Eliminação da Conversão de Jogadores
*   Substituir a classe `Participant` pelo modelo unificado de domínio `PlayerConfig`.
*   A roleta visual e os cálculos de sorteio de jogadores passam a utilizar diretamente os IDs e objetos do vetor `gameSession.config.players`.
*   **Impacto**: Redução de alocações redundantes na JVM e simplificação do código do tabuleiro em cerca de 400 linhas de conversões redundantes.
