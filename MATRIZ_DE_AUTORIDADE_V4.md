# MATRIZ DE AUTORIDADE V4
**Controle Geral de Leitura, Escrita e Vetos Constitucionais do Motor**

---

## 1. INTRODUÇÃO E SEGURANÇA ARQUITETURAL

O projeto **Verdade ou Desafio Extremo** adota um protocolo estrito de governança de dados. Para mitigar conflitos de concorrência ou tomadas de decisão redundantes, cada subsistema lúdico possui competências estritamente demarcadas, regulamentadas pela **Matriz de Autoridade V4**.

A matriz define com precisão cirúrgica quais componentes possuem permissão de leitura e modificação sobre as variáveis globais da gameplay, estabelecendo barreiras técnicas intransponíveis contra violações de estado.

---

## 2. MAPA DE GOVERNANÇA DE ATRIBUTOS (RACI-CHART V4)

*   **E (Escrita):** Subsistema possui autoridade máxima para definir, gravar ou modificar a variável.
*   **L (Leitura):** Subsistema pode ler o estado da variável para calibrar decisões.
*   **B (Bloqueado):** Subsistema é tecnicamente proibido de acessar ou influenciar o parâmetro.

| Atributo / Parâmetro Lúdico | Setup / Interface | Session Constitution | Narrative Director (NED) | Content Director AI | Packs de Expansão |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Intensidade Soberana (1..5)**| **E** | L (Imutável) | L (Bloqueado p/ Escrita) | L (Bloqueado p/ Escrita) | L (Bloqueado p/ Escrita) |
| **Atmosfera / Estilo de Jogo**| **E** | L (Imutável) | L (Bloqueado p/ Escrita) | L (Bloqueado p/ Escrita) | L (Bloqueado p/ Escrita) |
| **Estado de Ativação de Packs**| **E** | L (Imutável) | L (Bloqueado p/ Escrita) | L (Bloqueado p/ Escrita) | L (Bloqueado p/ Escrita) |
| **Fase da Curva Narrativa** | B | L | **E** | L | B |
| **Objetivos Ocultos da Mesa**| B | L | **E** | L | B |
| **Fadiga de Tags e Categorias**| B | B | L | **E** | B |
| **Cálculo de Scores e Afinidades**| B | L | L | **E** | L |
| **Formatação de Textos** | B | L | B | **E** | B |
| **Gerenciamento de Histórico** | B | B | L | **E** | B |

---

## 3. OS QUATRO VETOS CONSTITUCIONAIS ESTREITOS (THE ARCHITECTURAL VETOS)

Para salvaguardar a soberania do usuário e impedir anomalias de jogo, a arquitetura estabelece quatro vetos invioláveis:

### Veto 1: Veto da Atenuação de Intensidade
*   **Dispositivo:** O `Narrative Experience Director (NED)` está terminantemente vetado de reduzir ou abrandar a intensidade ideal configurada pela constituição sob pretexto de "condução inicial suave". A intensidade de mira do primeiro ao último turno permanece determinista e igual ao valor da `SessionConstitution.intensidadeSoberana`.

### Veto 2: Veto da Whitelist Temática de Exclusão
*   **Dispositivo:** Os `ExperiencePacks` estão vetados de aplicar exclusões rígidas de categorias de cartas compatibles com o Setup do usuário. O papel dos pacotes de expansão limita-se estritamente à injeção de afinidades estéticas de pontuação (+15 pts), assegurando a flexibilidade de categorias universais e prevenindo a ocorrência de starvation de conteúdo.

### Veto 3: Veto de Inicialização de Fábrica
*   **Dispositivo:** O subsistema de reinicialização de gameplay está vetado de inicializar a partida em fase emocional de `AQUECIMENTO` caso a atmosfera eleita seja "Safado 😈" ou "BDSM" de Intensidade 5. O estado de espírito inicial deve ser ajustado de imediato em `PROVOCACAO` para sintonização imediata com o contexto escolhido.

### Veto 4: Veto da Seleção Determinista de Primeiro Lugar
*   **Dispositivo:** O `ContentDirectorAI` está vetado de adotar decisões de exibição baseadas estritamente na ordenação simples do topo de pontuação brutas (monopólio). O sistema deve obrigatoriamente executar a roleta probabilística ponderada sobre o top-3 candidatos finais para garantir a rotação lúdica e a diversidade saudável da sessão.

---

## 4. SISTEMA DE MITIGAÇÃO E FALLBACK DE CONFLITOS

No caso de ocorrência de inconsistências operacionais ou impasses de lógica em tempo de execução:
1.  **A Constituição Prevalece:** Em qualquer hipótese de conflito de valores, os parâmetros da `SessionConstitution` (Nível 1) anulam as sugestões secundárias das outras camadas.
2.  **Abertura Emergencial de Pools:** Se a aplicação de afinidades ou filtros de segurança esvaziar o pool de candidatos (menos de 10 opções), as restrições estéticas dos pacotes são sumariamente contornadas de forma transparente, reintroduzindo cartas universais neutras para manter o fluxo operacional.
3.  **Reset de Fadiga Semântica:** Caso todas as categorias e tags estejam saturadas em partidas de longa duração, o buffer de fadiga do diretor de conteúdo é zerado de forma segura, garantindo latência nula e fluidez constante.
