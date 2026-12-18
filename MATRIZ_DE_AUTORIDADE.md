# MATRIZ DE AUTORIDADE (AUTHORITY MATRIX)
**Controle de Fronteiras de Atuação, Vetos Constitucionais e Regras de Escrita de Estado**

---

## 1. INTRODUÇÃO

Este documento estabelece as **regras de direito administrativo lúdico** da nossa engine. Ele lista explicitamente quais subsistemas possuem direito de leitura e escrita sobre as variáveis do jogo, definindo os vetos constitucionais e impedindo interferências ou acoplamentos destrutivos na tomada de decisões.

---

## 2. A MATRIZ DE AUTORIDADE POR NÍVEL (THE COMMAND CHART)

Abaixo está o gráfico de governança de escrita e influência direta de cada componente sobre as variáveis críticas da sessão de jogo:

| Parâmetro Lúdico / Variável | Nível 1: Constituição (Setup) | Nível 2: Experience Director AI | Nível 3: Experience Packs | Nível 4: Content Director AI |
| :--- | :---: | :---: | :---: | :---: |
| **Intensidade Máxima Física**| **ESCRITA ÚNICA (Imutável)**| Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) |
| **Intensidade Efetiva do Turno**| **ESCRITA ÚNICA (Imutável)**| Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) |
| **Atmosfera / Estilo de Jogo**| **ESCRITA ÚNICA (Imutável)**| Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) |
| **Ativação de Expansões (Packs)**| **ESCRITA ÚNICA (Imutável)**| Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) | Bloqueado (Apenas Leitura) |
| **Fase da Curva Emocional** | Bloqueado (Sem Escrita) | **AUTORIDADE MÁXIMA** | Bloqueado (Sem Escrita) | Bloqueado (Apenas Leitura) |
| **Objetivos Ocultos da Mesa**| Bloqueado (Sem Escrita) | **AUTORIDADE MÁXIMA** | Bloqueado (Sem Escrita) | Bloqueado (Apenas Leitura) |
| **Fadiga de Tags e Categorias**| Bloqueado (Sem Escrita) | Bloqueado (Apenas Leitura) | Bloqueado (Sem Escrita) | **AUTORIDADE MÁXIMA** |
| **Cálculo de Score e Seleção** | Bloqueado (Sem Escrita) | Bloqueado (Sem Escrita) | Bloqueado (Sem Escrita) | **AUTORIDADE MÁXIMA** |
| **Preenchimento de Placeholders**| Bloqueado (Sem Escrita) | Bloqueado (Sem Escrita) | Bloqueado (Sem Escrita) | **AUTORIDADE MÁXIMA** |

---

## 3. OS QUATRO VETOS CONSTITUCIONAIS ESTREITOS (THE ARCHITECTURAL VETOS)

Para blindar o pipeline de decisões contra monopólios e desvios de finalidade, o sistema estabelece quatro regras de veto absoluto:

### Veto 1: O Veto da Intensidade Mínima
*   **Regra:** O `ExperienceDirectorAI` está vetado de reduzir a intensidade efetiva do jogo abaixo da intensidade soberana escolhida pelo usuário. Se o usuário escolheu nível 5, a intensidade ideal do turno é sempre 5. A curva de tensão adapta a proximidade narrativa e verbal, mas nunca a força física do desafio.

### Veto 2: O Veto da Whitelist Oclusiva
*   **Regra:** Os `ExperiencePacks` estão vetados de aplicar exclusão rígida de categorias de cartas compatibles com o Setup soberano. O papel do pacote é estritamente injetar afinidades temáticas de score (+15 pts), permitindo que categorias universais sobrevivam no pool de seleção.

### Veto 3: O Veto do Reset de Aquecimento
*   **Regra:** O motor de reinicialização de partida está vetado de iniciar a sessão em estado de espírito `AQUECIMENTO` caso a atmosfera seja *"Safado 😈"* ou *"BDSM"*. O estado inicial deve ser sintonizado de imediato em `"PROVOCACAO"`.

### Veto 4: O Veto do Determinismo Cego
*   **Regra:** O `ContentDirectorAI` está vetado de adotar decisões de sorteio linear baseando-se estritamente na primeira colocada ordenada do score (monopólio). O sistema deve obrigatoriamente executar a roleta de aptidão ponderada sobre o top-3 candidatos.

---

## 4. RESOLUÇÃO DE IMPASSES (FALLBACK DE AUTORIDADE)

Caso ocorram cenários limítrofes não previstos pelas regras matemáticas (ex: conflitos de tags ou pools vazios por excesso de fadiga):
1.  **Soberania do Setup prevalece:** Em qualquer impasse, a integridade do Setup do usuário é a prioridade máxima de execução.
2.  **Abertura Emergencial de Whitelists:** Se o pool de candidatos ficar vazio ou abaixo de 10 opções após a filtragem de packs, a whitelist de categorias do pacote é sumariamente desativada, injetando novamente as cartas universais da biblioteca.
3.  **Reset de Fadiga:** Caso todas as tags e categorias estejam saturadas em partidas de longa duração, o buffer de fadiga semântica é limpo de forma transparente para evitar travamentos ou repetições.
