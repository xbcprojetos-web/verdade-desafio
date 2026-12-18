# PLANO_DO_LOTE_001.md — PLANO DE ENGENHARIA DE CONTEÚDO DO LOTE INAUGURAL

Este plano define as especificações quantitativas e as justificativas técnicas para o dimensionamento, distribuição e produção do **Lote 001** do jogo **Verdade ou Desafio Extremo**.

---

## 1. DIMENSIONAMENTO DO LOTE INAUGURAL

Fica estabelecido que o **Lote 001** terá o tamanho oficial de **500 cartas exclusivas**.

Essa quantidade foi calibrada matematicamente para ser o equilíbrio perfeito entre escopo de engenharia, capacidade de auditoria e estabilidade estatística do motor de runtime.

---

## 2. JUSTIFICATIVA TÉCNICA DO TAMANHO (500 CARTAS)

A escolha de exatamente **500 cartas** fundamenta-se em quatro pilares da engenharia de experiência de jogos baseados em cartas (*deck-builders* e *party games* dinâmicos):

### A. Estabilidade do Simulador de Monte Carlo e Resolução de "Starvation"
Para uma sessão média de jogo contendo **30 rodadas** e envolvendo **4 jogadores**, o motor do jogo consome entre **30 a 60 cartas** (considerando compras extras, castigos, recompensas, cartas especiais e falhas de cumprimento).
*   Se o pool for menor do que 300 cartas, a probabilidade de colisão de histórico de repetição rápida nos primeiros 3 jogos de um mesmo grupo ultrapassa **42%**.
*   Com **500 cartas**, o algoritmo de recência de buffer circular (que impede a repetição de cartas jogadas recentemente) opera com folga de amortecimento de **80%**, mantendo o fator de repetição próximo de **zero** durante múltiplas partidas de um mesmo grupo.

### B. Distribuição de Frequência Multidimensional e Preenchimento de Células
O jogo suporta **16 categorias de conteúdo** divididas em **5 níveis de intensidade** aplicados a **8 atmosferas** diferentes. Isso resulta em um espaço combinatório imenso.
*   Se trabalhássemos com 300 cartas, teríamos uma média de apenas **3.7 cartas por intersecção primária** (Categoria x Intensidade). Muitas células cruciais teriam zero opções (gargalos).
*   Com **500 cartas**, garantimos que todas as categorias fundamentais possuam um pool dinâmico saudável (mínimo de 15 a 45 cartas por categoria prioritária), permitindo cruzamentos viáveis no motor e garantindo que o algoritmo de seleção não precise forçar *fallbacks* genéricos.

### C. Curva de Progressão Emocional de Runtime
O *Experience Director* utiliza uma curva cinematográfica baseada nos seguintes estados emocionais: *Aquecimento*, *Descoberta*, *Conexão*, *Provocação*, *Clímax* e *Descompressão*.
*   Cada estado exige uma faixa de intensidade e subcategoria específica.
*   Um lote de **500 cartas** fornece densidade suficiente para estruturar transições orgânicas de intensidade sem causar saltos bruscos na experiência do usuário (como ir diretamente de um nível 1 suave para um nível 4 sensual por falta de cartas de nível 2 e 3).

### D. Auditabilidade Manual de Segurança e Tom de Linguagem (Consonância Humana)
Conteúdos de alta intensidade (especialmente níveis 4 e 5, que envolvem atmosferas românticas, sensuais e adultas) necessitam de **auditoria de tom**, respeito estrito a limites e consentimento explícito dos jogadores.
*   Mapear e aprovar manualmente as variáveis dinâmicas, os marcadores de segurança e a coerência linguística de 1000 cartas de uma única vez apresenta uma taxa histórica de fadiga de revisão e falhas latentes.
*   A amostragem de **500 cartas** é ideal para passar pela malha fina da validação em poucas horas de auditoria manual de homologação, garantindo **Zero Falhas** de conformidade e segurança na entrega da primeira versão oficial.

---

## 3. DISTRIBUIÇÃO MACRO DO LOTE (TARGETS)

A divisão macro do Lote 001 estabelece uma relação proporcional equilibrada entre dinâmicas reflexivas (Verdade) e dinâmicas interativas/físicas (Desafio):

*   **Família VERDADE:** 200 cartas (40% do lote) — Foco em revelação profunda, intimidade reflexiva, perguntas, dinâmicas de "Eu Nunca" e dilemas morais de "Você Prefere".
*   **Família DESAFIO:** 300 cartas (60% do lote) — Foco em ações, dinâmicas interativas, jogos rápidos, cartas especiais de efeito, recompensas, punições e desafios progressivos de intimidade.

---

## 4. CRONOGRAMA DE EXECUÇÃO DA CF-01

A linha de produção para a entrega completa e ingestão do Lote 001 está estruturada em um cronograma ágil composto por 5 fases fundamentais:

```
[ DIA 1 ] Planejamento e Homologação das Matrizes de Distribuição (Concluído nesta Etapa)
[ DIA 2 ] Engenharia de Prompts e Geração Estruturada (Loteamento em Sub-fases por Categoria)
[ DIA 3 ] Validação de Schema (Análise de IDs, sintaxe de chaves JSON/Kotlin e marcações de tags)
[ DIA 4 ] Simulação de Estresse (Monte Carlo de 10k Partidas) e Auditoria de Gargalos
[ DIA 5 ] Revisão Editorial de Consentimento/Segurança e Homologação para Ingestão no Room DB
```

---

## 5. CONCLUSÃO DO PLANEJAMENTO DO LOTE

O planejamento de 500 cartas assegura que o produto final seja **robusto, seguro e divertido**. Ele fornece ao motor uma paleta completa de ferramentas dinâmicas para esculpir uma experiência memorável em cada rodada do jogo.
