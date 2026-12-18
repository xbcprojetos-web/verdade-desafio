# MATRIZ DE RESPONSABILIDADES (RESPONSIBILITY ASSIGNMENT MATRIX)
**Mapeamento de Funções, Contratos e Fronteiras Organizacionais entre Módulos**

---

## 1. INTRODUÇÃO

Para assegurar uma separação de responsabilidades cristalina e evitar acoplamentos indevidos entre os subsistemas, este documento define a **Matriz de Responsabilidades** da arquitetura do jogo. A matriz delimita as fronteiras de atuação de cada componente, detalhando o que pertence a cada módulo e o que é expressamente proibido para cada um deles.

---

## 2. MATRIZ DE ATRIBUIÇÕES (RACI MATRIX)

*   **R (Responsible):** Quem executa a tarefa técnica.
*   **A (Accountable):** Quem possui a autoridade final e assina o resultado.
*   **C (Consulted):** Quem fornece dados, parâmetros ou bônus lúdicos para a tarefa.
*   **I (Informed):** Quem recebe os resultados lógicos do processo.

| Subsistema / Módulo | Configuração do Setup | Cálculo da Curva Emocional | Ativação de Packs de Expansão | Pontuação das Cartas | Seleção Final da Carta | Formatação de Textos | Gravação de Histórico |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Interface / Setup UI** | **A** | I | R | I | I | I | I |
| **Game Session State** | I | I | I | I | I | I | I |
| **Experience Pack Manager** | C | I | **A** | C | I | I | I |
| **Experience Director AI** | C | **A** | I | C | I | I | C |
| **Content Director AI** | I | C | C | **R** | **A** | **A** | **A** |
| **Universal Content Library**| I | I | I | C | C | I | I |

---

## 3. SEPARAÇÃO E ISOLAMENTO DE FRONTEIRAS (CONCERNS ISOLATION)

Abaixo estão delimitadas as fronteiras operacionais dos dois cérebros mais complexos do motor, demonstrando que eles operam em domínios completamente ortogonais:

### 3.1. O Domínio do Experience Director AI (EDS-X)
O `ExperienceDirectorAI` gerencia o **ritmo narrativo subjetivo e psicológico** da sessão. Ele acompanha as reações físicas e psicológicas dos jogadores.

*   **O que ele PODE e DEVE decidir:**
    *   Determinar o estado de espírito subjetivo da mesa (`AQUECIMENTO`, `CONEXAO`, `PROVOCACAO`, `CLIMAX`).
    *   Subir ou descer o nível de tensão ao longo dos turnos (Modulador de Intensidade Adaptativa).
    *   Atribuir bônus gerais para categorias de acordo com o ritmo dramático.
    *   Gerar o Objetivo Oculto lúdico da rodada.
*   **O que ele NUNCA deve fazer:**
    *   Filtrar ou deletar fisicamente qualquer carta do pool de candidatas.
    *   Formatar placeholders textuais (nomes ou pontuações lúdicas).
    *   Armazenar IDs de cartas individuais ou gerenciar a fila recente de anti-repetição.
    *   Aplicar penalidades éticas de conformidade.

---

### 3.2. O Domínio do Content Director AI (Strategic Executor)
O `ContentDirectorAI` gerencia a **execução técnica e matemática fria** da seleção de cartas.

*   **O que ele PODE e DEVE decidir:**
    *   Fazer o parse, carregamento e filtragem de sobrevivência do banco de cartas.
    *   Calcular as pontuações e bônus das cartas baseado nas diretrizes dos assessores (Packs e Diretor de Experiência).
    *   Gerenciar o histórico de cartas jogadas recentemente e aplicar penalidades de saturação/repetição.
    *   Substituir placeholders ([PLAYER], [TARGET], [POINTS]) pelos dados dinâmicos da partida.
*   **O que ele NUNCA deve fazer:**
    *   Alimentar ou alterar diretamente o estado de espírito psicológico da mesa.
    *   Gerar metas dramáticas ocultas de longo prazo para os participantes.
    *   Gerenciar ciclos de vida da interface gráfica ou transições de tela.

---

## 4. CONTRATOS ARQUITETURAIS DE INTEGRAÇÃO (API INTERFACES)

Para manter os módulos desacoplados, a integração deve ser feita estritamente através de contratos de interfaces imutáveis (Data Transfer Objects - DTOs):

1.  **O Contrato de Sabor (Packs ➔ ContentDirector):**
    O `ExperiencePackManager` expõe um perfil unificado e imutável de preferências temáticas para a rodada atual:
    ```kotlin
    data class ExperienceProfile(
        val packIds: List<String>,
        val categoriasHabilitadas: Set<String>,
        val tagsAtivas: Set<String>,
        val bonusTags: Map<String, Float>,
        val restricoesAdicionais: Set<String>
    )
    ```

2.  **O Contrato de Ritmo (ExperienceDirector ➔ ContentDirector):**
    O `ExperienceDirectorAI` expõe um DTO imutável descrevendo o estado narrativo da sessão:
    ```kotlin
    data class NarrativeState(
        val emotionalState: SessionEmotionalState,
        val dramaticMoment: DramaticMoment,
        val currentIntensity: Float,
        val hiddenObjective: HiddenObjective
    )
    ```

Desta forma, o `ContentDirectorAI` pode recalibrar sua pontuação em cada rodada consultando estes dois contratos fechados, sem precisar conhecer a lógica interna, os estados mutáveis ou o ciclo de vida do Diretor de Experiência e do Gerenciador de Pacotes.
