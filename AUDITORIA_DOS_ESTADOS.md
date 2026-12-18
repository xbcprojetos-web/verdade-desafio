# AUDITORIA SISTEMÁTICA DOS ESTADOS DO PROJETO

Este documento apresenta a auditoria técnica de todos os objetos que gerenciam ou simulam o estado da sessão de jogo ativa no projeto **Verdade ou Desafio Extremo**.

---

## 1. Inventário de Estruturas de Dados e DTOs de Sessão

Atualmente, existem cinco estruturas de dados concorrentes e independentes que representam facetas parciais ou totais da sessão de jogo ativa:

### A. `GameSession` / `GameSessionConfig`
*   **Local de Declaração**: `/app/src/main/java/com/example/ui/gameengine/GameEngine.kt` (Linha 44 e 74)
*   **Responsabilidade**: Modelo oficial da plataforma de plugins. Transporta as escolhas primárias realizadas pelo usuário na tela de setup externa (`PerguntasScreen.kt`), incluindo jogadores, limites de rodadas/tempo, atmosfera de jogo (`sessionProfile`), modo de jogo e nível de intensidade inicial (`baseIntensity`).

### B. `SessionState`
*   **Local de Declaração**: `/app/src/main/java/com/example/ui/screens/MechanicsEngine.kt` (Linha 57)
*   **Responsabilidade**: Controla o progresso local de turnos, pontuações provisórias dos participantes, contagem de recusas de desafios, acionamento de eventos de caos e nível físico de tensão tátil da roleta durante a partida de Verdade ou Desafio.

### C. `ExperienceProfile`
*   **Local de Declaração**: `/app/src/main/java/com/example/ui/gameengine/ExperiencePackManager.kt` (Linha 98)
*   **Responsabilidade**: DTO de orquestração unificada que resume as configurações de pacotes ativos (categorias de cartas liberadas, tags de restrição, velocidade de progresso e tom narrativo) para os diretores inteligentes.

### D. `EDSState` (Experience Design System State)
*   **Local de Declaração**: `/app/src/main/java/com/example/ui/gameengine/ExperienceDesignSystem.kt` (Linha 15)
*   **Responsabilidade**: Modelo de física e balanço do EDS que rastreia os níveis de engajamento, curiosidade, risadas e saturação da mesa.

### E. `ExperienceDirector` State Variables (Observables)
*   **Local de Declaração**: `/app/src/main/java/com/example/ui/gameengine/ExperienceDirectorAI.kt` (Linhas 57-65)
*   **Responsabilidade**: Estado reativo local do Diretor contendo a intensidade flutuante, o estado emocional da rodada e o objetivo secreto.

---

## 2. Mapa Geral de Manipulação de Estado (Matriz de Fluxo)

A tabela a seguir traça a vida útil de cada parâmetro de configuração e expõe onde ocorrem desvios de dados, cópias estáticas e substituições por valores padrão (defaults):

| Estrutura de Estado | Quem Cria (Instancia) | Quem Copia | Quem Modifica | Quem Ignora | Quem Sobrescreve | Quem Usa Defaults |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **`GameSession`** | `PerguntasScreen.kt` (no clique de iniciar) | Copiado apenas para fins de navegação visual. | Modifica de leve `currentRound` e `activeTurnIndex` no loop de jogo. | O motor de execução `MechanicsEngine` ignora seus parâmetros de configuração profunda. | Nunca sobrescrito diretamente (morre isolado). | Não usa defaults (lê do slider da UI). |
| **`SessionState`** | `MechanicsEngine.kt` (ao inicializar a gameplay) | Copia a lista de participantes de `GameSession`. | Modifica a pontuação (`scores`), nível de tensão (`tensionLevel`) e turnos. | Ignora completamente as propriedades `baseIntensity` e `sessionProfile` de `GameSessionConfig`. | Sobrescreve silenciosamente a intensidade do usuário para `3` e estilo para `"Festa 🥂"`. | Usa defaults de fábrica declarados em sua própria assinatura de classe. |
| **`ExperienceProfile`** | `ExperiencePackManager.kt` (método `combineActivePacks`) | Copia metadados consolidados dos pacotes catalogados ativos na memória. | Modificado quando um novo pack é ativado/desativado de forma estática. | Ignora quaisquer preferências de packs que o usuário marcou na UI de setup. | Sobrescreve o pool de categorias limitando-as apenas ao pack clássico de romance. | Usa defaults rígidos ("Aquecimento" e categorias vazias) se nenhum pacote for ativado. |
| **`EDSState`** | `ExperienceDesignSystem.kt` (em `resetEDS`) | Inicializa as tabelas lendo a intensidade estática do jogo. | Modifica ciclicamente a cada ação registrada no jogo (`updateState`). | Ignora a intensidade dinâmica recalculada pela roleta visual. | Sobrescreve o engajamento inicial baseado em valores de fallback. | Usa defaults como `TableEnergy.MUITO_TIMIDA` e `exposureLevel = 1` se não for re-calibrado. |
| **`ExperienceDirector`** | `ExperienceDirectorAI.kt` (como objeto singleton) | Sincroniza seus observables reativos consumindo o estado atualizado do EDS. | Modifica `currentEmotionalState` e `currentDramaticMoment` a cada turno. | Ignora a atmosfera escolhida pelo usuário ("Safado", "Romântico") ao rodar a máquina de estados. | Sobrescreve o clima para `AQUECIMENTO` nos turnos iniciais de forma dura. | Usa defaults da inicialização do objeto estático (como `GERAR_RISADAS`). |

---

## 3. Conclusões e Diagnósticos Físicos

1.  **A Ruptura do `SessionState`**: A criação de uma segunda classe de representação de sessão local (`SessionState`) dentro do Composable de gameplay é o ponto central onde as informações de intensidade, packs e atmosfera são descartadas.
2.  **Mutações Paralelas**: Enquanto a gameplay incrementa a pontuação em seu estado mutável local do Compose, os diretores estáticos realizam seus próprios cálculos sem atualizar a classe soberana de sessão, gerando incoerência ao término da partida.
3.  **Falta de Conexão com o Pack Manager**: O `ExperiencePackManager` possui excelentes regras de combinação de pacotes, porém roda totalmente às cegas, isolado do setup principal, pois não existe nenhum canal ou DTO de transporte que leve a seleção de pacotes da tela de configuração inicial até ele.
