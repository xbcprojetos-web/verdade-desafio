# GUIA DE BALANCEAMENTO DE CONTEÚDO (CONTENT_BALANCING_GUIDE.md)

Este documento define as regras matemáticas de balanceamento, a curva de progressão de intensidade, as matrizes de compatibilidade e o tamanho ideal da biblioteca de conteúdos para garantir uma experiência de jogo equilibrada, dinâmica e envolvente em qualquer contexto.

---

## 1. DIMENSIONAMENTO IDEAL DA BIBLIOTECA DE CONTEÚDO

Para evitar a fadiga por repetição e garantir que o jogo permaneça fresco mesmo após dezenas de partidas consecutivas da mesma guilda de jogadores, definimos metas de tamanho da biblioteca ativa para três estágios de crescimento:

| Grupo de Conteúdos / Categoria | Lançamento (Mínimo) | Médio Prazo (Habilitado) | Longo Prazo (Escala Global) |
| :--- | :---: | :---: | :---: |
| **Perguntas Clássicas / Revelações** | 150 | 500 | 2.000 |
| **Desafios Clássicos (Físicos / Atuação)**| 150 | 500 | 2.000 |
| **Dinâmicas de Romance (Soft)** | 80 | 300 | 1.000 |
| **Provocações / Sensualidade** | 80 | 300 | 1.000 |
| **Intimidade Avançada (Adulto 18+)** | 80 | 300 | 1.000 |
| **Dinâmicas Coletivas (Eu Nunca / Prefere)**| 60 | 200 | 800 |
| **Cartas Especiais / Metagame** | 40 | 150 | 500 |
| **Mini-Games / Competições** | 30 | 100 | 400 |
| **Eventos Atmosféricos / Climas** | 30 | 100 | 300 |
| **Total da Biblioteca** | **700** | **2.450** | **9.000** |

---

## 2. CURVA DE PROGRESSÃO E DISTRIBUIÇÃO DE INTENSIDADE

A distribuição de intensidade evita que os jogadores alcancem dinâmicas de alta exposição de forma apressada ou que o jogo permaneça estagnado em interações fáceis. O pool global de conteúdos deve seguir a distribuição estatística estabelecida abaixo:

```
[Nível 1] (Fácil / Quebra-Gelo) ──────────► [ 35% do Pool ]
[Nível 2] (Médio / Interação Social) ──────► [ 30% do Pool ]
[Nível 3] (Avançado / Desafios Ousados) ────► [ 20% do Pool ]
[Nível 4] (Picante / Alta Exposição) ──────► [ 10% do Pool ]
[Nível 5] (Extremo / Máxima Tensão) ───────► [ 5% do Pool ]
```

### Dinâmica da Curva Emocional (Curva Senoidal)
*   **Abertura (Turnos 1-5):** O motor consome prioritariamente itens de **Nível 1** e **Nível 2** para abaixar a barreira social e criar confiança grupal.
*   **Desenvolvimento (Turnos 6-15):** Subida progressiva em direção ao **Nível 3** e **Nível 4** conforme a atmosfera do jogo se altera para Romântica ou Provocação.
*   **Clímax (Turnos 16-25):** Liberação controlada de dinâmicas de **Nível 5** em picos climáticos pontuais, reguladas de perto pelas restrições físicas de segurança.
*   **Descompressão (Turnos 26+):** O motor reduz temporariamente para o **Nível 2** para estabilizar o clima emocional antes do próximo arco.

---

## 3. MATRIZ DE COMPATIBILIDADE DE ATMOSFERAS

As Atmosferas de Jogo regulam diretamente quais categorias de cartas o `ExperienceDirector` pode injetar em cada rodada. Isso assegura que o tom da partida permaneça perfeitamente alinhado com o ambiente configurado pelo anfitrião.

| Atmosfera Primária | Categoria Habilitada | Probabilidade de Sorteio (%) | Restrição de Intensidade Máxima |
| :--- | :--- | :---: | :---: |
| **Leve 🍃** | Pergunta (Quebra-Gelo), Desafio Clássico, Dinâmica Coletiva | 100% | Nível 2.0 (Fixo) |
| **Romântico 💞** | Pergunta (Afeto), Dinâmica Romântica (Soft), Cartas Especiais | 70% Romance / 30% Geral | Nível 3.5 |
| **Festa 🥂** | Desafios Corporais, Mini-Games, Dinâmica Coletiva, Eventos | 40% Coletivo / 60% Físico | Nível 4.0 |
| **Provocação 🔥** | Pergunta (Intimidade), Sensualidade, Romance, Castigos | 60% Sensual / 40% Geral | Nível 4.5 |
| **Sensual / Adulto 🔞**| Intimidade Avançada, Sensualidade, Desafio Clássico, Recompensas | 80% Adulto / 20% Geral | Nível 5.0 (Sem limites) |
| **Caótico 🌀** | Eventos Atmosféricos, Cartas Especiais, Castigos, Mini-Games | 50% Especial / 50% Desafios | Nível 4.5 |

---

## 4. MATRIZ DE COMPATIBILIDADE MULTIDIMENSIONAL DO DIRETOR

Esta matriz atua como a tabela de decisão central que o `ExperienceDirector` consome de forma determinística para ajustar pesos probabilísticos com base no perfil do grupo, quantidade de jogadores e momento cênico:

```
+───────────────────────────+───────────────────────+───────────────────────────+
|         Vetor X           |        Vetor Y        |       Ajuste de Peso      |
+───────────────────────────+───────────────────────+───────────────────────────+
| Perfil: Tímido / Inicial  | Categoria: Sensual    | Multiplicador: 0.1f (Reduz) |
| Perfil: Extrovertido      | Categoria: Corporal   | Multiplicador: 1.5f (Eleva) |
| Jogadores: 2 (Casal)      | Categoria: Coletivo   | Multiplicador: 0.0f (Veta)  |
| Jogadores: 6+ (Grupo)     | Categoria: Intimidade | Multiplicador: 0.3f (Reduz) |
| Clima: Tensão Crescente   | Categoria: Metagame   | Multiplicador: 1.4f (Eleva) |
| Clima: Descompressão      | Categoria: Extremo    | Multiplicador: 0.0f (Veta)  |
+───────────────────────────+───────────────────────+───────────────────────────+
```

### Regras de Ouro de Sobrevivência do Balanceamento:
1.  **Veto por Consenso de Toque:** Qualquer dinâmica marcada com `requer_contato_fisico = true` deve ser automaticamente reduzida a peso zero se algum jogador participante ativo configurou o perfil de interação para "Sem Toque Corporal" no início da sessão.
2.  **Proteção contra Loops de Sorteio:** O histórico circular penaliza de forma implacável cartas recentes com `-150f` de peso, evitando repetições consecutivas de dinâmicas idênticas até que 75% da biblioteca disponível seja explorada.
