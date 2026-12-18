# PIPELINE CONSTITUCIONAL DE DECISÃO
**Especificação Técnica das Dez Etapas de Seleção de Cartas Sem Conflito de Autoridade**

---

## 1. INTRODUÇÃO

Este documento estabelece o **Pipeline Constitucional de Decisão**, mapeando de forma exaustiva as dez etapas ordenadas de processamento que o `ContentDirectorAI` deve executar para selecionar o card do turno. 

A arquitetura multicamadas garante que decisões tomadas em etapas secundárias (como o bônus de pacotes ou curvas narrativas) nunca invadam ou revoguem as leis pétreas e soberanas da primeira camada (Constituição do Setup).

---

## 2. FLUXOGRAMA DO PIPELINE CONSTITUCIONAL

```
             [ BIBLIOTECA UNIVERSAL DE CARTAS ]
                            │
                            ▼
           [ ETAPA 1: CONSTITUIÇÃO DO SETUP ]
            (Filtro de Intensidade e Modo)
                            │
                            ▼
           [ ETAPA 2: FILTROS DE SEGURANÇA ]
            (Restrições Físicas e Éticas)
                            │
                            ▼
            [ ETAPA 3: CONTEÚDOS ELEGÍVEIS ]
                (Pool Primário Filtrado)
                            │
                            ▼
           [ ETAPA 4: PREFERÊNCIAS DE PACKS ]
             (Packs Injetam Tags de Sabor)
                            │
                            ▼
           [ ETAPA 5: OBJETIVO DRAMÁTICO ]
             (Sugestão Narrativa do EDS-X)
                            │
                            ▼
             [ ETAPA 6: CÁLCULO DE SCORE ]
            (Equação Ponderada e Normalizada)
                            │
                            ▼
              [ ETAPA 7: SISTEMA DE FADIGA ]
           (Desgaste de Tags e Categorias Recentes)
                            │
                            ▼
            [ ETAPA 8: SISTEMA DE DIVERSIDADE ]
            (Atenuação de Consecutivos e Duplas)
                            │
                            ▼
           [ ETAPA 9: SELEÇÃO DE CANDIDATOS ]
              (Top-3 Melhores Resultados)
                            │
                            ▼
          [ ETAPA 10: RANDOMIZAÇÃO PONDERADA ]
                (Seleção por Roleta)
                            │
                            ▼
               [ CARD SELECIONADO FINAL ]
```

---

## 3. AS DEZ ETAPAS DETALHADAS DO FLUXO

### Etapa 1: Aplicar Constituição do Setup
*   **Ação:** Ler o objeto imutável `EngineConstitution`. Descartar sumariamente qualquer carta cuja intensidade exigida seja superior à intensidade soberana configurada.
*   **Sincronização:** Validar que o estilo de jogo e os pacotes ativos estejam emparelhados de forma unívoca na ingestão de dados.

### Etapa 2: Aplicar Filtros de Segurança
*   **Ação:** Cruzar o pool resultante com as restrições éticas, consentimentos declarados pelos participantes, gêneros e orientações dos envolvidos na rodada ativa.
*   **Garantia:** Bloquear qualquer interação de toque físico caso o local ou os participantes tenham configurado o nível `SAFE_SPACE`.

### Etapa 3: Definir Conteúdos Elegíveis
*   **Ação:** Isolar as cartas aprovadas nas Etapas 1 e 2 em um pool em memória (`EligiblePool`).
*   **Válvula de Segurança:** Se o `EligiblePool` possuir menos de 10 cartas, o motor dispara uma rotina de emergência que ignora whitelists de expansões para evitar starvation e garantir que o jogo continue operacional.

### Etapa 4: Aplicar Preferências dos Packs
*   **Ação:** Ler o perfil do `ExperiencePackManager`.
*   **Injeção de Sabor:** Capturar as tags prioritárias (ex: Romance, Dominação, Caótico) para posterior bonificação. Os pacotes perdem o direito de aplicar whitelists oclusivas de categorias nesta fase; eles atuam exclusivamente como impulsionadores estéticos e conceituais de pontuação.

### Etapa 5: Definir Objetivo Dramático
*   **Ação:** Consultar o `NarrativeState` imutável exportado pelo `ExperienceDirectorAI`.
*   **Sintonização:** Ler a fase da curva emocional (ex: Provocação, Conexão) e mapear a categoria preferencial sugerida para a rodada atual.

### Etapa 6: Calcular Score
*   **Ação:** Executar a equação de pontuação normalizada de cada carta sobrevivente do pool.
*   **Normalização:** Garantir que o bônus máximo de afinidade de tags (+15f) e os incentivos dramáticos (+10f) fiquem em patamares proporcionais, impedindo que critérios cosméticos anulem a preferência de intensidade do usuário.

### Etapa 7: Aplicar Fadiga
*   **Ação:** Analisar o histórico semântico recente e penalizar cartas que possuam tags, atmosferas ou categorias saturadas na sessão lúdica.
*   **Penalização:** Subtrair pesos proporcionais das cartas candidatas de acordo com o nível de repetição recente constatado.

### Etapa 8: Aplicar Diversidade
*   **Ação:** Analisar a rotação de participantes. Aplicar atenuadores sobre desafios que envolvam consecutivamente a mesma dupla de jogadores em interações de alta proximidade física ou verbal.

### Etapa 9: Selecionar Candidatos
*   **Ação:** Ordenar o pool de forma decrescente baseando-se no score final resultante. Filtrar e extrair as **três melhores cartas** (Top-3 de Aptidão).

### Etapa 10: Escolher Usando Randomização Ponderada
*   **Ação:** Em vez de selecionar cegamente a 1ª colocada de forma determinista, o motor executa uma **Seleção por Roleta Probabilística** sobre o Top-3.
*   **Probabilidade de Sorteio:**
    *   1ª colocada (Maior score): 70% de probabilidade de exibição.
    *   2ª colocada: 20% de probabilidade.
    *   3ª colocada: 10% de probabilidade.
*   **Resultado:** Eliminação absoluta de gargalos deterministas e monopólios matemáticos. A experiência mantém-se imprevisível e dinâmica em todas as rodadas.
