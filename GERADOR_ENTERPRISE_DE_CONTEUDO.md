# GERADOR ENTERPRISE DE CONTEÚDO (GERADOR_ENTERPRISE_DE_CONTEUDO.md)

Este documento descreve formalmente a especificação técnica e de arquitetura do **Gerador Enterprise de Conteúdo (GEC)** para o ecossistema do jogo **Verdade ou Desafio Extremo**.

---

## 1. INTRODUÇÃO E ESCOPO

O GEC foi concebido como um sistema robusto e desacoplado de infraestrutura, dedicado exclusivamente ao ciclo de vida de geração massiva, validação, balanceamento estatístico, auditoria e simulação de novas dinâmicas de jogo.

```
       +───────────────────────────────────────+
       |   ENTRADA DE TEMPLATES / REQUISITOS   |
       +───────────────────┬───────────────────+
                           │
                           v
       +───────────────────┴───────────────────+
       |     ENTERPRISE CONTENT GENERATOR      |
       |  (Geração Procedural e Paramétrica)   |
       +───────────────────┬───────────────────+
                           │
                           v
       +───────────────────┴───────────────────+
       |               VALIDADOR               | <─── (Filtro Clínico, Inconsistência,
       |  (Sanidade, Linguagem, Segurança)     |       Duplicidade e Escala de Níveis)
       +───────────────────┬───────────────────+
                           │
                           v
       +───────────────────┴───────────────────+
       |              BALANCEADOR              | <─── (Distribuição Estatística por
       |     (Análise de Peso e Curva)         |       Categoria, Clima e Intensidade)
       +───────────────────┬───────────────────+
                           │
                           v
       +───────────────────┴───────────────────+
       |               AUDITOR                 | <─── (Relatório de Cobertura, Alertas
       |    (Diagnóstico de Acessibilidade)    |       de Gargalos e Conteúdo Órfão)
       +───────────────────┬───────────────────+
                           │
                           v
       +───────────────────┴───────────────────+
       |              SIMULADOR                | <─── (Stress Test de 10k/100k Rodadas,
       |      (Validação Estocástica)          |       Frequência de Repetição e Fluxo)
       +───────────────────────────────────────+
```

---

## 2. COMPONENTES ARQUITETURAIS DA CLASSE `EnterpriseContentGenerator`

Toda a lógica reside de forma centralizada e hermética no arquivo `/app/src/main/java/com/example/ui/gameengine/EnterpriseContentGenerator.kt`.

### 2.1 Modelo de Dados Unificado (`GeneratedEnterpriseContent`)
Implementa com rigidez todos os metadados requeridos pela arquitetura corporativa do jogo, garantindo total compatibilidade com o `ExperienceDirectorAI` e o `ContentDirectorAI`:
*   `id`: Identificador único inequívoco.
*   `familia`: "Verdade", "Desafio" ou "Metagame".
*   `categoria`: Uma das 14 categorias canônicas (Pergunta, Eu Nunca, Você Prefere, etc.).
*   `subcategoria`: Segmentação lógica interna.
*   `intensidade`: Classificação estrita de 1 a 5.
*   `atmosfera`: Alinhamento cênico e de climatologia (Festa, Romântico, Apimentado, etc.).
*   `tipoInteracao`: Mecânica de distribuição física/social (`SOLO`, `PAR_AFINIDADE`, `PAR_OPONENTE`, `COLETIVO`, `GLOBAL`).
*   `publicoRecomendado`: Adequação do grupo de jogo.
*   `quantidadeMinima` e `quantidadeMaxima`: Controle de participantes.
*   `restricoes`: Condicionantes contextuais.
*   `tags`: Marcadores emocionais e psicológicos para o diretor de experiência.
*   `pesoEstatistico`: Peso de probabilidade de sorteio base.
*   `compatibilidadeExperienceDirector` / `compatibilidadeCurvaEmocional` / `compatibilidadeClimaSessao`: Flags booleanos de autorização para arcos cênicos de jogo.
*   `textoPrincipal` / `textoAlternativo`: Formatação textual com suporte a injeção gramatical.
*   `variaveisDinamicas`: Variáveis dinâmicas para substituição (ex: `{active_player}`).
*   `regrasEspeciais`: Comportamentos complementares pós-cumprimento.

---

## 3. MECANISMOS DE EXECUÇÃO INTERNA

1.  **Validador Autônomo (`Validador`):** Analisa se cada campo respeita os limites (IDs vazios, categorias fora de domínio, min/max de jogadores inconsistente, detecção de repetições e ofensas via blacklist).
2.  **Balanceador Estatístico (`Balanceador`):** Compara a distribuição de intensidade atual em relação ao **Guia de Balanceamento de Conteúdo** (Meta de 35% N1, 30% N2, 20% N3, 10% N4, 5% N5). Computa o *Score de Desvio Estatístico* em uma régua de 0 a 100%.
3.  **Auditor de Integridade (`Auditor`):** Identifica cartas duplicadas, órfãs (com metadados inválidos) ou inacessíveis (como mínimo de jogadores impossivelmente alto), gerando relatórios de lacunas de cobertura por categoria e atmosfera.
4.  **Simulador de Partida (`Simulador`):** Executa rodadas estocásticas com base em um gerador pseudo-aleatório semeado (`Random(42)`). Eleva a fidelidade do stress-test incorporando regras de **Memória Recente (Cache Circular)** e **Sistemas de Fallback Dinâmicos (Relaxamento de Clima e Intensidade)** para simular o comportamento exato do jogo em produção.
