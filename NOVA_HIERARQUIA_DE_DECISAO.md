# NOVA HIERARQUIA DE DECISÃO (NEW DECISION HIERARCHY)
**Redefinição das Cadeias de Comando e Orquestração de Estados Lúdicos**

---

## 1. INTRODUÇÃO

Este documento estabelece a cadeia de comando oficial da nova arquitetura de **Verdade ou Desafio Extremo**. A hierarquia proposta redefine como as escolhas soberanas do usuário, as restrições dos pacotes de experiência e o ritmo emocional ditado pela inteligência artificial de direção se articulam de forma ordenada para evitar conflitos concorrentes ou decisões redundantes.

---

## 2. A HIERARQUIA DE DECISÃO V1 (ATUAL) VS V2 (PROPOSTA)

No modelo atual, há um emaranhado horizontal onde múltiplos componentes tentam controlar simultaneamente os mesmos parâmetros de visibilidade e score de conteúdo, conforme ilustrado abaixo:

### Fluxograma do Modelo Atual (Concorrente / Conflituoso)
```
       [ SETUP ] ──(Modo/Intensidade)──┐
                                       ├──► [ CONTENT DIRECTOR ] ──► [ SELEÇÃO ]
   [ EXP PACKS ] ──(Whitelist/Tags)────┤
                                       │
[ EXP DIRECTOR ] ──(Ritmo/Clima)───────┘
```
*Neste formato, se o Setup exigir intensidade máxima, mas o Experience Director estiver preso em Aquecimento e o Experience Pack em Romance, cada módulo puxa as cartas em uma direção oposta. O resultado é o colapso determinista da menor categoria de interseção restante.*

---

### Fluxograma do Modelo Proposto V2 (Hierárquico / Ordenado)
```
  [ SETUP DO JOGADOR ] (Soberania Máxima)
           │
           ▼
  [ GAME SESSION STATE ] (Guardião das Configurações de Partida)
           │
           ├──────────────────────────────┐
           ▼                              ▼
  [ EXPERIENCE PACK MANAGER ]   [ EXPERIENCE DIRECTOR AI ]
  (Filtros Temáticos Suaves)    (Modulação de Ritmo Emocional)
           │                              │
           └──────────────┬───────────────┘
                          ▼
               [ CONTENT DIRECTOR AI ]
            (Engine de Score Multicamadas)
                          │
                          ▼
            [ UNIVERSAL CONTENT LIBRARY ]
                (Cartas Selecionadas)
```

---

## 3. AS TRÊS CAMADAS DA HIERARQUIA V2

### Camada 1: O Setup do Jogador (Soberania Constitucional)
*   **Papel:** Representa a intenção literal e consciente do usuário no início do jogo.
*   **Escopo:** Define as fronteiras inegociáveis de Intensidade Máxima, Estilo de Jogo (Atmosfera) e Gênero/Configuração dos Participantes.
*   **Autoridade:** Nenhuma inteligência artificial ou pacote de expansão pode ultrapassar as escolhas da Camada 1. Elas funcionam como "leis fundamentais" do pipeline.

### Camada 2: A Direção de Ritmo & Expansões Temáticas (Assessores Estratégicos)
*   **Papel:** Monitorar o andamento da partida e injetar variações de ritmo (Curva de Tensão do Diretor) e sabor temático (Pacotes de Experiência).
*   **Escopo:**
    *   **Experience Director AI (EDS-X):** Determina se o momento pede um "pico de excitação", uma "pausa descontraída" ou uma "elevação de intimidade" baseado no histórico lúdico.
    *   **Experience Pack Manager:** Injeta tags de afinidade e sugere filtros de nicho comercial ativos para a rodada.
*   **Autoridade:** Orientar, priorizar e bonificar. Esta camada não possui poder de veto totalitário sobre categorias ou intensidades fora da barreira legal definida pela Camada 1.

### Camada 3: O Diretor de Conteúdo (Executor Técnico Supremo)
*   **Papel:** Analisar matematicamente o pool de cartas físicas, aplicar as restrições e regras estritas de segurança, calcular os scores baseando-se nas Camadas 1 e 2, aplicar penalidades de anti-monopólio e anti-repetição, e retornar a melhor carta formatada.
*   **Autoridade:** Tomada de decisão matemática de seleção. É o árbitro final responsável por garantir a imprevisibilidade lúdica de cada rodada.

---

## 4. ANÁLISE DE SEGURANÇA CONTRA DUPLA TOMADA DE DECISÃO

Na arquitetura V2, o risco de dupla tomada de decisão (quando dois módulos tentam controlar a mesma variável) é anulado por meio de um **isolamento de canais de controle**:

1.  **Controle de Intensidade:** A intensidade de entrega é controlada exclusivamente pelo Setup do Usuário (limite máximo teto) e modulada dinamicamente pelo `ExperienceDirectorAI` (ritmo adaptativo linear). Os pacotes de experiência não podem forçar intensidades fora do limite do Setup.
2.  **Controle de Visibilidade de Categorias:** A visibilidade de categorias pertence à camada do `ContentDirectorAI`, orientada por regras éticas de segurança e atenuada suavemente por preferências dos pacotes temáticos.
3.  **Controle de Sorteio de Participantes:** Pertence estritamente ao `UniversalGameDirector` da sessão de jogo, de forma puramente matemática e aleatória para rotação justa de turnos.
