# PROPOSTA DE PIPELINE V2 (PIPELINE V2 DESIGN SPECIFICATION)
**Arquitetura Multicamadas para Seleção de Conteúdo Sem Bloqueios e Gargalos**

---

## 1. INTRODUÇÃO

Este documento apresenta a especificação técnica do **Pipeline de Decisão V2**. O novo design substitui o modelo aditivo linear simples por um fluxo em **Quatro Camadas Operacionais Isoladas** (Filtros de Sobrevivência, Alinhamento de Intenção, Ponderação Narrativa e Quebra-Gelo Randômico). Este design garante que bônus de pacotes ou curvas narrativas nunca anulem as escolhas explícitas e soberanas do usuário.

---

## 2. ARQUITETURA DO PIPELINE V2

O pipeline opera como uma linha de montagem industrial (Data Pipeline), onde cada fase atua sobre o resultado da fase anterior, aplicando transformações controladas e rastreáveis.

```
       [ BIBLIOTECA UNIVERSAL DE CARTAS ]
                       │
                       ▼
         [ FASE 1: FILTROS DE SOBREVIVÊNCIA ]
         (Segurança Ética, Gênero e Orientação)
                       │
                       ▼
       [ FASE 2: COERÊNCIA DE CONFIGURAÇÃO ]
       (Teto de Intensidade e Sincronização de Packs)
                       │
                       ▼
         [ FASE 3: SCORING DE RITMO EMOCIONAL ]
         (Pesos Dinâmicos Baseados no EDS-X)
                       │
                       ▼
         [ FASE 4: ANTI-MONOPÓLIO E FADIGA ]
         (Diminishing Returns e Penalidade Recente)
                       │
                       ▼
         [ FASE 5: VARIÂNCIA ORGANIZADA ]
         (Ruído Randômico Normalizado)
                       │
                       ▼
          [ CARTA SELECIONADA FINAL ]
```

---

## 3. AS CINCO FASES DO NOVO PIPELINE

### Fase 1: Filtros de Sobrevivência (Survival & Compliance Rules)
*   **Objetivo:** Garantir a conformidade ética e a segurança física/psicológica dos jogadores antes de qualquer cálculo estético.
*   **Regras Estritas:**
    *   Exclusão de cartas baseadas nos dados de gênero e orientação sexual dos participantes envolvidos na rodada atual (evitar interações incompatíveis).
    *   Exclusão de categorias restritas conforme o teto físico do local de jogo.
    *   Aplicação de bloqueios éticos estritos de classificação etária.
*   **Resultado:** Um pool reduzido de sobreviventes que cumprem 100% dos requisitos de segurança lúdica.

---

### Fase 2: Coerência de Configuração (User Intent Alignment)
*   **Objetivo:** Garantir o alinhamento absoluto com as configurações explícitas do Setup do usuário (Soberania).
*   **Mapeamento de Regras:**
    *   **Teto de Intensidade:** Exclusão sumária de qualquer carta cuja intensidade exigida seja estritamente superior ao nível configurado pelo usuário.
    *   **Sincronização de Expansões:** Se o estilo selecionado na UI for *"Safado 😈"*, o `ExperiencePackManager` desativa imediatamente o Romance Pack e ativa o Pack Apimentado, ajustando as preferências temáticas e as tags de sabor.
*   **Regra Soft-Bias para Whitelists:** Caso o pool de cartas fique escasso (abaixo de 10 cartas elegíveis), as whitelists de categorias dos pacotes são temporariamente afrouxadas para evitar o colapso e o travamento (starvation-prevention).

---

### Fase 3: Scoring de Ritmo Emocional (Narrative Weighting)
Nesta fase, as sobreviventes recebem pontuações de adequação baseadas no estado da sessão fornecido pelo `ExperienceDirectorAI` (EDS-X):

$$S_{bruto} = S_{categoria\_base} + W_{atmosfera} + W_{estado\_emocional} + W_{momento\_dramatico} + W_{sabor\_pack}$$

Onde os pesos dinâmicos são normalizados por um fator de escala para garantir proporcionalidade:
*   $S_{categoria\_base}$: Peso âncora da categoria (ex: `"Desafio"` = 40f).
*   $W_{atmosfera}$: Alinhamento com o estilo de jogo (pode variar de $-20$f a $+20$f).
*   $W_{estado\_emocional}$: Ajuste do EDS-X conforme a curva psicológica da partida (varia de $-25$f a $+25$f).
*   $W_{momento\_dramatico}$: Fator dramático de clímax (varia de $-15$f a $+15$f).
*   $W_{sabor\_pack}$: Bônus de tags prioritárias ativas (limitado a um teto máximo de $+15$f para evitar dominação absoluta de cartas com múltiplas correspondências).

---

### Fase 4: Anti-Monopólio & Fadiga (Dynamic Fatigue System)
Nesta camada crucial, as pontuações brutas são multiplicadas por fatores de fadiga e penalidades acumuladas para quebrar a dominância de qualquer carta de pontuação alta:

$$S_{ajustado} = S_{bruto} - P_{anti\_repeticao} - P_{fadiga\_categoria} - P_{fadiga\_tag}$$

Onde:
*   $P_{anti\_repeticao}$: Penalidade extrema (ex: $-500$f) caso o ID do card pertença ao histórico recente.
*   $P_{fadiga\_categoria}$: Penalidade progressiva aplicada a cartas da mesma categoria exibidas consecutivamente (ex: se o jogo já exibiu 3 Desafios seguidos, cartas de categoria Desafio sofrem $-30$f para incentivar perguntas ou quebra-gelos).
*   $P_{fadiga\_tag}$: Penalidade para tags recorrentes (ex: se o grupo abraçou muito, a tag `"Abraço"` sofre $-15$f por algumas rodadas).

---

### Fase 5: Variância Organizada (Normalized Noise & Selection)
*   **Objetivo:** Garantir a imprevisibilidade lúdica e a quebra de determinismo absoluto entre candidatas empatadas na liderança de score.
*   **Funcionamento:**
    1.  Adição de ruído randômico de amplitude controlada: $S_{final} = S_{ajustado} + \epsilon$, onde $\epsilon \sim U(0, 15)$.
    2.  O sistema filtra o top-3 (as 3 candidatas de maior pontuação resultante).
    3.  A seleção final faz um sorteio probabilístico ponderado sobre o top-3 (Roleta de Aptidão), em vez de simplesmente selecionar a 1ª colocada de forma cega.
*   **Resultado:** Um processo dinâmico, adaptativo e imune a monopólios matemáticos.
