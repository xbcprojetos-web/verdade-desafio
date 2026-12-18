# SISTEMA DE CLASSIFICAÇÃO DE CONTEÚDO (CONTENT_CLASSIFICATION_SYSTEM.md)

Este documento estabelece o Sistema de Classificação de Conteúdo do ecossistema de jogos de Verdade ou Desafio, mapeando a hierarquia oficial de dados, a taxonomia de categorias, a fusão de legados redundantes e o alinhamento estrutural para escalabilidade massiva.

---

## 1. AUDITORIA DA BIBLIOTECA ATUAL E CONTEXTO LEGADO

A análise técnica do banco de dados atual de conteúdos revelou um cenário com fragmentação excessiva, redundância semântica e ausência de uma taxonomia clara de famílias de jogo.

### 1.1 Diagnóstico das Categorias Existentes
O repositório legado continha as seguintes categorias dispersas:
*   `Pergunta`, `Eu Nunca`, `Você Prefere`, `Quebra-Gelo`, `Narrativa`
*   `Desafio`, `Ação Física`, `Ação Romântica`, `Ação Sensual`, `Ação Adulta`
*   `Evento`, `Carta Especial`, `Power-Up`, `Castigo`, `Recompensa`, `Mini-Game`

### 1.2 Problemas Identificados (Redundâncias e Gargalos)
1.  **Redundância de Desafios Físicos e Ações:** As categorias `Desafio` e `Ação Física` colidiam semanticamente. Desafios de movimento corporal eram rotulados arbitrariamente.
2.  **Fragmentação de Ações Românticas e Sensuais:** `Ação Romântica` (💞), `Ação Sensual` (🔥) e `Ação Adulta` (🔞) possuíam limites pouco definidos, gerando quebras de expectativa na modulação de clima ou no limite de intensidade.
3.  **Redundância Instrumental de Cartas Especiais:** As categorias `Carta Especial` e `Power-Up` competiam pelo mesmo propósito (adicionar mecânicas de jogo/estratégia).
4.  **Sobrecarga da Categoria Base:** A categoria genérica `Desafio` agregava desde dinâmicas simples até desafios de alta exposição, dificultando a assertividade do `ExperienceDirector` sem uma classificação secundária.

---

## 2. HIERARQUIA OFICIAL DA BIBLIOTECA

Fica estabelecida a estrutura estrita de classificação em 5 níveis hierárquicos. Nenhuma carta poderá existir no sistema de arquivos ou nos pacotes de expansão fora desta árvore lógica:

```
[FAMÍLIA] (Nível Máximo de Direcionamento)
   │
   └───► [CATEGORIA] (Divisão por Mecânica Primária)
           │
           └───► [SUBCATEGORIA] (Segmentação por Contexto/Temática)
                   │
                   └───► [TIPO DE INTERAÇÃO] (Modo de Execução Física/Social)
                           │
                           └───► [CARTA] (Template com Metadados e Texto)
```

---

## 3. MAPEAMENTO DA ÁRVORE DA ARQUITETURA OFICIAL

A partir deste marco de arquitetura, o sistema consolida o universo de conteúdos nas seguintes ramificações estruturadas:

### FAMÍLIA 1: VERDADE (Foco Verbal e Revelação)
*   **CATEGORIA: Pergunta**
    *   *Subcategoria:* Segredos, Passado, Relacionamentos, Fantasias, Dilemas Éticos.
    *   *Tipos de Interação:* Confissão Direta (um jogador responde ao grupo), Interrogatório (grupo pergunta ao jogador), Debate (dois respondem à mesma pergunta).
*   **CATEGORIA: Quebra-Gelo**
    *   *Subcategoria:* Curiosidades, Histórias Engraçadas, Opiniões Impopulares, Primeira Impressão.
    *   *Tipos de Interação:* Roda de Respostas (todos respondem brevemente), Associação Rápida (apontar o mais provável).
*   **CATEGORIA: Dinâmica Coletiva**
    *   *Subcategoria:* Eu Nunca (Consolidado), Você Prefere (Consolidado), Votação Secreta.
    *   *Tipos de Interação:* Consumo de bebida/perda de pontos coletiva, Confronto direto de opiniões.

### FAMÍLIA 2: DESAFIO (Foco Físico, Social e Cênico)
*   **CATEGORIA: Desafio Clássico**
    *   *Subcategoria:* Atuação/Imitação, Mímica, Troca de Papéis, Chamadas/Mensagens Engraçadas.
    *   *Tipos de Interação:* Solo (um jogador executa), Cooperativo (dois ou mais jogam juntos).
*   **CATEGORIA: Ação Corporal**
    *   *Subcategoria:* Equilíbrio, Resistência, Coordenação Desafiadora, Dança ou Gestos Teatrais.
    *   *Tipos de Interação:* Desafio Motor, Exposição Cênica.
*   **CATEGORIA: Dinâmica Romântico-Sensual**
    *   *Subcategoria:* Romance Soft (Consolidado de Ação Romântica), Sensualidade (Consolidado de Ação Sensual), Intimidade Avançada (Consolidado de Ação Adulta).
    *   *Tipos de Interação:* Par (dois jogadores selecionados pelo sistema de afinidade física), Alvo Único, Contato Opcional.

### FAMÍLIA 3: METAGAME (Controle de Jogo, Recompensas e Eventos)
*   **CATEGORIA: Cartas Especiais**
    *   *Subcategoria:* Power-Up (Efeitos Benéficos), Castigo (Penalidades), Recompensas (Vantagens imediatas ou futuras).
    *   *Tipos de Interação:* Escudo (bloquear desafio), Espelho (refletir para quem mandou), Mutador (elevar intensidade), Curinga.
*   **CATEGORIA: Eventos Atmosféricos**
    *   *Subcategoria:* Mudança de Clima (Atmosfera), Regras Globais Temporárias (ex: "proibido falar a palavra 'não' por 2 rodadas").
    *   *Tipos de Interação:* Modificação Global de Estado, Ativação de Contador de Rodadas.
*   **CATEGORIA: Mini-Game**
    *   *Subcategoria:* Duelo Rápido, Competição de Resistência Mental/Visual (ex: encarar sem rir), Rodadas de Velocidade.
    *   *Tipos de Interação:* Competição em tempo real com cronômetro integrado.

---

## 4. PLANO DE CONSOLIDAÇÃO E FUSÃO DE LEGADOS

Para eliminar os gargalos operacionais sem quebrar o motor de decisão atual, fica instituído o seguinte de-para de consolidação sintática:

| Categoria Legada (UniversalContentItem.categoria) | Categoria Destino Consolidada | Subcategoria Recomendada | Motivo da Fusão / Ajuste |
| :--- | :--- | :--- | :--- |
| `Ação Física` | `Desafio Clássico` | `Ação Corporal` | Evita quebra de fluxo e resolve redundância semântica. |
| `Ação Romântica` | `Dinâmica Romântico-Sensual` | `Romance Soft` | Classificação progressiva unificada em uma única trilha. |
| `Ação Sensual` | `Dinâmica Romântico-Sensual` | `Sensualidade` | Melhora o isolamento de segurança baseado no teto de clima do app. |
| `Ação Adulta` | `Dinâmica Romântico-Sensual` | `Intimidade Avançada`| Permite a filtragem estrita de conteúdos sensíveis e de segurança. |
| `Power-Up` | `Cartas Especiais` | `Power-Up` | Unificação em uma única categoria de baralho tático (MetaGame). |
| `Castigo` | `Cartas Especiais` | `Castigo` | Agrupamento de cartas de penalização no subconjunto tático de metagame. |
| `Recompensa` | `Cartas Especiais` | `Recompensa` | Consolida os efeitos positivos integrados ao fluxo do EDS. |
| `Eu Nunca` | `Dinâmica Coletiva` | `Eu Nunca` | Transforma dinâmicas informais de massa em variantes da família de Verdade. |
| `Você Prefere` | `Dinâmica Coletiva` | `Você Prefere` | Padroniza dinâmicas de escolha polêmica para engajamento grupal. |
