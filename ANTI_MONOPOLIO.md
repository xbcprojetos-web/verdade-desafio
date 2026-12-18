# ANTI-MONOPÓLIO DE CONTEÚDO (ANTI-MONOPOLY & DIVERSITY SYSTEM)
**Mecanismos Matemáticos de Fadiga, Saturação e Desgaste de Tags e Categorias**

---

## 1. INTRODUÇÃO

Para evitar que uma única carta ou padrão lúdico (como abraços repetidos) monopolize a sessão de jogo na primeira rodada ou em rodadas subsequentes, a nova arquitetura introduz o **Sistema Anti-Monopólio**. Diferente do sistema de anti-repetição simples (que atua apenas penalizando IDs específicos de cartas jogadas recentemente), o novo sistema introduz um **Modelo de Fadiga de Elementos Semânticos** (categorias, tags, atmosferas e intensidade).

---

## 2. MECANISMOS DE FADIGA E SATURAÇÃO (THE FATIGUE ARCHITECTURE)

O sistema de fadiga atua aplicando penalidades progressivas a elementos abstratos que foram explorados à exaustão, promovendo organicamente a variação temática e a surpresa.

```
                  ┌────────────────────────────────────────┐
                  │          CATEGORIAS JOGADAS            │
                  │   [ Desafio, Desafio, Desafio ]        │
                  └──────────────────┬─────────────────────┘
                                     │
                                     ▼
                  ┌────────────────────────────────────────┐
                  │         FADIGA DE CATEGORIA            │
                  │   Aplica penalidade de -30 pts         │
                  │   para os próximos Desafios            │
                  └──────────────────┬─────────────────────┘
                                     │
                                     ▼
                  ┌────────────────────────────────────────┐
                  │    SELEÇÃO PREFERENCIAL DE PERGUNTAS   │
                  │   Força organicamente a alternância    │
                  └────────────────────────────────────────┘
```

---

## 3. OS QUATRO PILARES DO ANTI-MONOPÓLIO

### Pilar 1: Fadiga Progressiva de Categorias (Category Decay)
*   **Conceito:** Evitar que o jogo se transforme em uma sequência monótona de uma única categoria de cartas (ex: apenas desafios físicos seguidos).
*   **Funcionamento:** O sistema monitora as últimas 5 rodadas da sessão. Para cada aparição de uma categoria, as cartas dessa mesma categoria sofrem uma penalidade exponencial acumulada na rodada atual:
    
    $$P_{categoria} = C_{consecutivos}^2 \times 10.0\text{ pts}$$
    
    *   1ª carta da categoria: 0 pts de penalidade.
    *   2ª carta consecutiva: $-10$ pts.
    *   3ª carta consecutiva: $-40$ pts.
    *   4ª carta consecutiva: $-90$ pts.
*   **Impacto:** O motor descarta desafios repetitivos de forma elegante, obrigando o fluxo a passear por perguntas, quebra-gelos e minijogos.

---

### Pilar 2: Desgaste e Saturação de Tags (Semantic Tag Fatigue)
*   **Conceito:** Evitar que uma tag específica (como `"Abraço"`, `"Beijo"` ou `"Sussurro"`) seja executada repetidamente, saturando fisicamente ou psicologicamente os participantes da mesa.
*   **Funcionamento:** Toda vez que um card contendo uma tag é exibido, essa tag específica é adicionada a um buffer de fadiga por 4 rodadas. Durante a permanência da tag nesse buffer, qualquer outra carta da biblioteca que possua a mesma tag sofre uma penalidade fixa de saturação (ex: $-15.0$ pontos por tag fadigada).
*   **Impacto:** Se o grupo acabou de receber uma carta com a tag `"Abraço"`, a próxima rodada preferencialmente pedirá ações de toques diferentes (ex: sussurros, olhares, cócegas), estendendo a longevidade e o frescor das dinâmicas lúdicas.

---

### Pilar 3: Diminishing Returns de Pacotes Temáticos (Sabor Decrescente)
*   **Conceito:** Evitar que bônus de pacotes ativos (como Romance ou Apimentado) monopolizem a partida indefinidamente, forçando a seleção de cartas apenas do pacote em detrimento do conteúdo universal rico da base.
*   **Funcionamento:** O bônus concedido pelo pacote diminui à medida que o jogo se estende, restaurando-se gradualmente após rodadas de descanso (mecanismo de "resfriamento" do pacote):
    
    $$\text{Bônus Atual} = \text{Bônus Base} \times \left(1.0 - \frac{N_{\text{pack\_rodadas}}}{10}\right)$$
    
*   **Impacto:** Permite bônus de tags fortes no início do pacote (+15 pts), mas desgasta esse bônus caso a partida fique muito saturada do mesmo tema, permitindo que cartas neutras e descontraídas vençam de forma natural.

---

### Pilar 4: Rotação de Participantes e Alinhamento de Intimidade (Player Fatigue)
*   **Conceito:** Evitar que as interações físicas e íntimas fiquem presas de forma contínua no mesmo par de participantes (ex: Jogador A tocando sempre o Jogador B).
*   **Funcionamento:** O motor rastreia o histórico de duplas envolvidas nas ações. Quando uma dupla participa de uma ação de intensidade alta (nível 4 ou 5), o par de participantes recebe um "bloqueio de proximidade" por 3 turnos para ações de alta intensidade.
*   **Impacto:** O jogo redistribui as interações de forma justa, engajando todos os membros do grupo na mesma proporção e protegendo a integridade psicológica da mesa de jogo.
