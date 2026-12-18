# AUDITORIA DOS PESOS (WEIGHTS & SCORING AUDIT)
**Inspeção Matemática da Fórmula de Pontuação e Análise de Sensibilidade**

---

## 1. INTRODUÇÃO E ESCOPO

O **ContentDirectorAI** opera baseado em uma equação de pontuação linear e aditiva para determinar qual carta é a mais adequada para a rodada atual. Teoricamente, esta fórmula deveria equilibrar organicamente as escolhas lúdicas, adaptando-se em tempo real. Contudo, sob certas condições limítrofes (como a primeira rodada sob atmosfera "Safada" e Intensidade 5), a sensibilidade dos pesos colapsa, resultando em uma anomalia matemática previsível.

Este documento detalha o comportamento matemático da equação, os modificadores que atuam sobre ela e comprova como o bônus de tags e a penalidade de intensidade criaram um monopólio de seleção a favor da carta `DARE_0006`.

---

## 2. A EQUAÇÃO GERAL DE PONTUAÇÃO (THE SCORING EQUATION)

Para cada carta elegível na biblioteca, o sistema computa o seu score final ($S_{final}$) utilizando a seguinte soma linear aditiva:

$$S_{final} = W_{base} + W_{atmosfera} + W_{curva\_emocional} + W_{momento\_dramatico} + W_{perfil} + W_{emocoes} + W_{pack\_tags} + W_{intensidade} + \epsilon$$

Onde:
*   $W_{base}$: Pontuação base atribuída à categoria da carta (ex: `"Pergunta"` = 45f, `"Desafio"` = 45f, `"Ação Física"` = 30f).
*   $W_{atmosfera}$: Modificador dinâmico do estilo da partida (Atmosfera "Safado 😈" adiciona +80f para `"Ação Sensual"` e `"Ação Adulta"`, +40f para `"Ação Física"`, e reduz em -30f para `"Pergunta"`).
*   $W_{curva\_emocional}$: Modificador do estado emocional ativo da sessão (Fase de `"AQUECIMENTO"` adiciona +50f para `"Pergunta"`, +60f para `"Quebra-Gelo"`, mas penaliza `"Ação Sensual"` em -50f e `"Ação Adulta"` em -70f).
*   $W_{momento\_dramatico}$: Modificador do momento da curva narrativa (Na `"DESCONTRACAO"` do Turno 0, adiciona +40f para `"Eu Nunca"`, `"Você Prefere"` e `"Mini-Game"`).
*   $W_{perfil}$: Alinhamento com o perfil de grupo detectado (ex: `GRUPO_ROMANTICO` ou `GRUPO_EQUILIBRADO`).
*   $W_{emocoes}$: Ajustes conforme as emoções dinâmicas acumuladas do grupo.
*   $W_{pack\_tags}$: Bônus de tags correspondentes ao pacote de experiência ativo ($20\text{ pts base} + (\text{tags correspondentes} \times 5\text{ pts})$, até o teto de $+30\text{ pts}$).
*   $W_{intensidade}$: Modificador de soberania de intensidade (Adiciona $+65\text{ pts}$ se a carta for do nível exato solicitado, $+25\text{ pts}$ se for um nível abaixo, ou penaliza em $-40\text{ pts}$ se for significativamente mais fraca).
*   $\epsilon$: Ruído randômico fino orgânico uniforme $\epsilon \in [0, 12]$ para quebra de determinismo absoluto.

---

## 3. ANÁLISE DE SENSIBILIDADE DO CASO ANÔMALO (TURNO 0)

Vamos contrastar os componentes matemáticos de duas cartas cruciais sob o Setup anômalo:
*   **Carta A (`ADULT_0001` - Ação Adulta | Nível 4):** Beijo apaixonado longo no pescoço... (Intensidade alta, condizente com Safadeza Lvl 5).
*   **Carta B (`DARE_0006` - Desafio | Nível 2):** Abraçar apertado por 40 segundos... (Intensidade leve, romântica).

### 3.1. Caso 1: Romance Pack Ativo por Padrão (O Comportamento Atual)

Nesta simulação, o pacote de romance impõe a whitelist que elimina `ADULT_0001` logo na filtragem prévia. Restam apenas cartas leves no pool de Desafios. Vamos ver os componentes de score das cartas que sobraram, como `DARE_0006` e `DARE_0001` (ambas nível 2, categoria `"Desafio"`):

#### Pontuação Detalhada para `DARE_0006`:
1.  $W_{base}$ (Categoria `"Desafio"`): **+45.0 pts**
2.  $W_{atmosfera}$ (Estilo `"Safado 😈"` sobre `"Desafio"`): **0.0 pts** (não há modificador específico de Safadeza sobre categoria Desafio genérica)
3.  $W_{curva\_emocional}$ (Fase `"AQUECIMENTO"` sobre `"Desafio"`): **0.0 pts**
4.  $W_{momento\_dramatico}$ (Momento `"DESCONTRACAO"` sobre `"Desafio"`): **0.0 pts**
5.  $W_{perfil}$ (`GRUPO_EQUILIBRADO`): **0.0 pts**
6.  $W_{emocoes}$ (Tensão e Excitação baixas no início): **0.0 pts**
7.  $W_{pack\_tags}$ (2 correspondências de tags do Romance Pack - `Abraço` e `Conexão`): $+20.0 + (2 \times 5.0) =$ **+30.0 pts**
8.  $W_{intensidade}$ (Nível 2 sob Intensidade 5: $2 < 4$, penalidade severa): **-40.0 pts**
9.  $\epsilon$ (Ruído randômico): **0.0f a 12.0f pts**

$$S_{DARE\_0006} = 45.0 + 0.0 + 0.0 + 0.0 + 0.0 + 0.0 + 30.0 - 40.0 + \epsilon = \mathbf{35.0} \mathbf{+ \epsilon}\text{ pts}$$

#### Pontuação Detalhada para `DARE_0001` (Outro desafio nível 2 sem as tags românticas):
1.  $W_{base}$ (Categoria `"Desafio"`): **+45.0 pts**
2.  $W_{pack\_tags}$ (0 correspondências com as tags do pack): **0.0 pts**
3.  $W_{intensidade}$ (Nível 2 sob Intensidade 5, penalidade severa): **-40.0 pts**
4.  $\epsilon$ (Ruído randômico): **0.0f a 12.0f pts**

$$S_{DARE\_0001} = 45.0 + 0.0 + 0.0 + 0.0 + 0.0 + 0.0 + 0.0 - 40.0 + \epsilon = \mathbf{5.0} \mathbf{+ \epsilon}\text{ pts}$$

#### Conclusão Matemática do Conflito:
*   A diferença determinista ($S_{DARE\_0006} - S_{DARE\_0001}$) é de **30.0 pontos**.
*   Como a variação aleatória máxima $\epsilon$ é de apenas **+12.0 pontos**, é estatisticamente impossível para `DARE_0001` (ou qualquer outra das 19 cartas leve do pool de Desafios) derrotar `DARE_0006`.
*   **A probabilidade de vitória de `DARE_0006` é de 100%.** Ela possui o monopólio absoluto da seleção inicial de Desafios.

---

### 3.2. Caso 2: Modo Puro (Nenhum Pack Ativo, Fallback / Sincronização Perfeita)

Caso os pacotes inativos permitam a inclusão de `"Ação Adulta"`, a carta `ADULT_0001` (Nível 4) entra na disputa. Vamos calcular sua pontuação sob Atmosfera "Safado 😈" e Intensidade 5:

#### Pontuação Detalhada para `ADULT_0001`:
1.  $W_{base}$ (Categoria `"Ação Adulta"`): **+25.0 pts**
2.  $W_{atmosfera}$ (Estilo `"Safado 😈"` sobre `"Ação Adulta"`): **+80.0 pts**
3.  $W_{curva\_emocional}$ (Fase `"AQUECIMENTO"` sobre `"Ação Adulta"` - penalidade preventiva de aquecimento): **-70.0 pts**
4.  $W_{pack\_tags}$ (Nenhum pack ativo): **0.0 pts**
5.  $W_{intensidade}$ (Nível 4 sob Intensidade 5, ou seja, $4 == 5-1$, proximidade suave): **+25.0 pts**
6.  $\epsilon$ (Ruído randômico): **0.0f a 12.0f pts**

$$S_{ADULT\_0001} = 25.0 + 80.0 - 70.0 + 0.0 + 0.0 + 0.0 + 0.0 + 25.0 + \epsilon = \mathbf{60.0} \mathbf{+ \epsilon}\text{ pts}$$

No mesmo cenário (Modo Puro), `PHYSICAL_0001` (Ação Física | Nível 2) obtém:
$$S_{PHYSICAL\_0001} = 30.0 + 40.0 + 0.0 + 0.0 + 0.0 + 0.0 + 0.0 - 40.0 + \epsilon = \mathbf{30.0} \mathbf{+ \epsilon}\text{ pts}$$

E a carta `DARE_0006` decai para apenas **5.0 pts** (pois perdeu o bônus de $+30$ pts de tags românticas).

#### Conclusão Matemática de Sucesso:
*   Com os pacotes ajustados, `ADULT_0001` lidera com folga (**60.0 + \epsilon**).
*   A carta se sobressai de forma consistente, correspondendo perfeitamente ao desejo de sedução intensa (Nível 4/5) configurado no Setup pelo jogador.

Este estudo de sensibilidade matemática demonstra com absoluta clareza que o comportamento do motor é estritamente previsível e governado por desbalanceamentos entre o bônus de tags do Romance Pack (+30) e as penalidades de intensidade (-40).
