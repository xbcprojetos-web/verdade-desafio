# PADRAO_DE_HOMOLOGACAO.md — PADRÃO DE HOMOLOGAÇÃO E CRITÉRIOS DE ACEITAÇÃO

Este documento estabelece as métricas quantitativas, níveis de tolerância matemática e as condições estritas para que um lote de conteúdo seja oficialmente aprovado para inclusão na base de dados do aplicativo **Verdade ou Desafio Extremo**.

---

## 1. LIMITES DE TOLERÂNCIA ESTRUTURAL E MATEMÁTICA

Para que um lote seja homologado, as distribuições reais obtidas após a geração devem se enquadrar nas seguintes margens de erro em relação ao planejado na `MATRIZ_DO_LOTE_001.md`:

```
+------------------------------------+--------------------------+
| Métrica                            | Margem de Tolerância     |
+------------------------------------+--------------------------+
| Consistência de IDs                | Rigorosamente 0% Erros   |
| Preenchimento de Metadados Chave   | 100% Preenchidos         |
| Desvio por Categoria Alvo          | Máximo ±5% de Tolerância |
| Desvio por Nível de Intensidade    | Máximo ±3% de Tolerância |
| Desvio por Atmosfera Alvo          | Máximo ±5% de Tolerância |
| Desvio por Curva Emocional         | Máximo ±4% de Tolerância |
+------------------------------------+--------------------------+
```

### Explicação dos Limites de Tolerância:
*   **0% Erros em IDs:** Qualquer colisão de chave alfanumérica de ID causa falha de indexação no banco de dados SQLite Room, resultando em erro catastrófico em tempo de compilação ou falha silenciosa de sobrescrita. A tolerância é zero.
*   **100% Metadados Chave:** Toda carta deve conter obrigatoriamente os valores válidos para `id`, `textTemplate`, `categoria`, `subcategoria`, `tipo`, `nivelIntensidade`, `climaIdeal`, `perfilPsicologicoRecomendado` e booleanos de escopo de grupo/festa/casal.
*   **±5% Desvio por Categoria/Atmosfera:** Garante que o *Experience Director* mantenha a densidade de jogabilidade homogênea pré-calculada para cada perfil de grupo.

---

## 2. REQUISITOS DO SIMULADOR (TESTE DE STRESS DE 10K PARTIDAS)

A simulação de 10.000 partidas sob o modelo de Monte Carlo é a barreira final de validação do equilíbrio dinâmico. O lote é rejeitado imediatamente se violar qualquer um dos seguintes indicadores de runtime:

### A. Taxa de Starvation (Falta de Conteúdo Disponível)
*   **Definição:** Frequência de rodadas nas quais o motor de busca do *Experience Director* realizou uma consulta no banco de dados, mas o retorno foi vazio por falta de cartas que preenchessem os filtros de clima e intensidade ativos na sessão.
*   **Critério de Homologação:** **A taxa de starvation deve ser de exatamente 0.00%**. O pool de cartas do lote deve ser autossuficiente para cobrir todas as combinações de clima e progressão lúdica configuradas.

### B. Taxa de Repetitividade Excessiva Precoce
*   **Definição:** Ocorrência de uma mesma carta sendo apresentada ao mesmo grupo de simulação em um intervalo menor do que 12 rodadas de distância na mesma partida.
*   **Critério de Homologação:** **Ocorrência em menos de 1.5% das rodadas simuladas**. Se a repetitividade for maior, indica que o pool de uma subcategoria específica está muito raso, forçando o motor a reciclar o buffer circular rapidamente.

### C. Coeficiente de Utilização do Acervo (Uso de Cartas Mortas)
*   **Definição:** Proporção de cartas do lote que foram acionadas e jogadas pelo menos uma vez ao longo do teste estressado de 10.000 partidas completas.
*   **Critério de Homologação:** **Mínimo de 90.00% de utilização do acervo**. Se mais de 10.00% das cartas nunca forem jogadas em 10.000 simulações aleatórias diversificadas, isso indica que as restrições estáticas dessas cartas estão muito apertadas (ex: tags contraditórias, combinação impossível de clima e perfil), tornando o conteúdo inacessível em condições ordinárias de jogo.

---

## 3. MODELO OFICIAL DE CERTIFICADO DE HOMOLOGAÇÃO (SIGN-OFF SHEET)

Todo lote submetido para compilação final no ecossistema Android do aplicativo deve anexar em seus metadados de commit/documentação o seguinte formulário de certificação preenchido e assinado digitalmente pelo pipeline de qualidade da Content Factory:

```
========================================================================
       CERTIFICADO OFICIAL DE HOMOLOGAÇÃO DE CONTEÚDO (CF-01)
========================================================================
ID do Lote: LOTE_001_OFFICIAL
Data de Processamento: [DD/MM/AAAA]
Total de Cartas Ingeridas: 500 Unidades

[STATUS DE VALIDAÇÃO DE DATA SCHEMA]
[ OK ] Validação de Sintaxe e Estrutura JSON/Kotlin (Rigoroso 100%)
[ OK ] Verificação de Exclusividade de IDs Primários (Zero Colisões)
[ OK ] Conformidade de Templates de Strings ([PLAYER], [TARGET])

[DISTRIBUIÇÃO MATEMÁTICA REAL VS PLANEJADA]
- Família Verdade: _____ Cartas (Planejado: 200 | Tolerância: ±5%)
- Família Desafio: _____ Cartas (Planejado: 300 | Tolerância: ±5%)
- Desvio Máximo Detectado por Intensidade: _____% (Limite: ±3%)
- Desvio Máximo Detectado por Categoria: _____% (Limite: ±5%)

[MÉTRICAS DO SIMULADOR DE MONTE CARLO - 10.000 RUNS]
- Taxa de Falha de Seleção (Starvation): 0.00% [ APROVADO ]
- Taxa de Repetitividade Precoce: _____% (Limite: <1.5%) [ APROVADO ]
- Coeficiente de Utilização do Lote: _____% (Mínimo: >90%) [ APROVADO ]

========================================================================
                         ASSINATURA DE ENTRADA
                         
Por meio deste documento, certifico que o LOTE 001 atende de forma integral
a todos os requisitos de segurança, balanceamento e arquitetura estipulados
na Etapa 32 do projeto. Fica autorizada a compilação e ingestão na biblioteca.

Assinado: [ENGINE_QUALITY_BOT] & [CONTENT_DIRECTOR]
========================================================================
```
