# NOVO PIPELINE DE DECISÃO (PIPELINE V4)
**Especificação Detalhada das Dez Camadas do Algoritmo de Seleção de Cartas**

---

## 1. INTRODUÇÃO E FLUXO DE EXECUÇÃO MULTICAMADAS

O **Novo Pipeline de Decisão (V4)** substitui o modelo aditivo linear antigo por uma linha de processamento robusta em dez etapas ordenadas. O objetivo é assegurar o alinhamento absoluto com o Setup constitucional, gerenciar de forma justa a alternância narrativa, neutralizar monopólios e aplicar a quebra de determinismo absoluto por meio de uma roleta probabilística ponderada de Top candidatos.

---

## 2. AS DEZ CAMADAS OPERACIONAIS DETALHADAS

```
                  [ UNIVERSAL CONTENT LIBRARY ]
                                │
                                ▼
           [ FASE 1: LEITURA DA CONSTITUIÇÃO DA SESSÃO ]
                                │
                                ▼
              [ FASE 2: FILTRAGEM DE SEGURANÇA ÉTICA ]
                                │
                                ▼
             [ FASE 3: COMPATIBILIDADE DE CONSENTIMENTOS ]
                                │
                                ▼
               [ FASE 4: DEFINIÇÃO DE ELEGIBILIDADE ]
                                │
                                ▼
             [ FASE 5: DIRETRIZES DO OBJETIVO DO NED ]
                                │
                                ▼
             [ FASE 6: CÁLCULO DE SCORE E AFINIDADES ]
                                │
                                ▼
             [ FASE 7: SISTEMA DE FADIGA SEMÂNTICA ]
                                │
                                ▼
             [ FASE 8: CONTROLE DE DIVERSIDADE DE DUPLAS ]
                                │
                                ▼
              [ FASE 9: SELEÇÃO E FILTRAGEM DO TOP-3 ]
                                │
                                ▼
             [ FASE 10: ROLETA PROBABILÍSTICA PONDERADA ]
                                │
                                ▼
                     [ SELEÇÃO FINAL DO CARD ]
```

### Fase 1: Ler Constituição da Sessão
*   **Objetivo:** Garantir alinhamento com a Intensidade Soberana e a Atmosfera eleita pelo usuário.
*   **Ação:** O `ContentDirectorAI` descarta cartas cujo nível de intensidade seja superior à `EngineConstitution.intensidadeSoberana`.
*   **Sincronização:** Garante que apenas o pacote correspondente à atmosfera esteja injetando bônus na partida.

### Fase 2: Aplicar Filtros de Segurança Ética
*   **Objetivo:** Proteger a integridade e privacidade física dos participantes envolvidos no turno.
*   **Ação:** Validar se a carta requer interações físicas que ultrapassam a classificação permitida para o local ou para os participantes da rodada.

### Fase 3: Aplicar Compatibilidade de Consentimentos
*   **Objetivo:** Respeitar limites e tabus explícitos declarados pelos participantes.
*   **Ação:** Filtrar e excluir cartas que contenham tags presentes em `limitesTabusExcluidos` ou exijam proximidades românticas não correspondentes à orientação afetiva e ao gênero dos jogadores selecionados para o turno.

### Fase 4: Definir Conteúdos Elegíveis (The Pool Container)
*   **Objetivo:** Consolidar o pool de candidatos aprovados pelas três camadas de filtragem iniciais (`EligiblePool`).
*   **Válvula de Segurança:** Se o `EligiblePool` resultar em menos de 10 cartas, o sistema desativa temporariamente as restrições de whitelists de categorias dos pacotes, forçando a reinjeção de cartas universais neutras para evitar o colapso e o travamento lúdico.

### Fase 5: Definir Objetivo Narrativo
*   **Objetivo:** Sintonizar a rodada com a orientação estética sugerida pelo Narrative Experience Director (NED).
*   **Ação:** Recuperar o DTO imutável `NarrativeState` (contendo fase narrativa, momento dramático e objetivo de rodada) para guiar as categorias sugeridas do turno.

### Fase 6: Calcular Score e Afinidades
*   **Objetivo:** Computar a pontuação de relevância conceitual de cada carta sobrevivente do pool.
*   **Normalização de Afinidades dos Packs:** O bônus máximo concedido por correspondência de tags dos pacotes ativos é amortecido de $+30$ pts para o limite de **$+15$ pontos**. Isto impede que correspondências de tags cosméticas anulem bônus estruturais de intensidade soberana.

### Fase 7: Aplicar Fadiga Semântica (Element Satiation)
*   **Objetivo:** Evitar repetições de temas, palavras-chave e mecânicas no curto prazo.
*   **Ação:** Aplicar penalidades progressivas a cartas que contenham tags ou categorias que foram jogadas nos últimos 5 turnos:
    
    $$P_{\text{fadiga}} = \text{Recorrências} \times 10.0\text{ pts}$$

### Fase 8: Aplicar Diversidade de Duplas (Interaction Rotation)
*   **Objetivo:** Garantir a rotação de interações sociais e físicas, envolvendo todos os participantes.
*   **Ação:** Aplicar penalidades de score a cartas de alta proximidade física caso a rodada envolva consecutivamente a mesma dupla de participantes do turno anterior (Jogador Ativo e Jogador Alvo repetidos).

### Fase 9: Selecionar Top Candidatos (Top-3 Selection)
*   **Objetivo:** Isolar as cartas de melhor adequação técnica e narrativa resultante da pontuação ajustada.
*   **Ação:** Ordenar o pool de forma decrescente de pontos e extrair estritamente as **três melhores colocadas**.

### Fase 10: Executar Roleta Probabilística Ponderada (Fitness Roulette)
*   **Objetivo:** Eliminar de forma absoluta o determinismo de seleção e quebrar monopólios de cartas (gargalos).
*   **Ação:** O sistema executa um sorteio probabilístico ponderado sobre as três cartas finalistas do Top-3:
    *   **Carta 1ª Colocada (Melhor score):** **70% de chance** de exibição.
    *   **Carta 2ª Colocada:** **20% de chance** de exibição.
    *   **Carta 3ª Colocada:** **10% de chance** de exibição.
*   **Resultado:** Garantia técnica de imprevisibilidade lúdica, com estabilidade matemática robusta.
