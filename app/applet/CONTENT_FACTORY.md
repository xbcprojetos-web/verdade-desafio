# CONTENT_FACTORY.md — MANUAL DE ARQUITETURA DA CONTENT FACTORY (CF-01)

Este documento define os fundamentos arquiteturais, a filosofia de engenharia e os papéis do ecossistema de geração e validação de conteúdo do jogo **Verdade ou Desafio Extremo**.

---

## 1. INTRODUÇÃO E FILOSOFIA CF-01

A **Content Factory (CF-01)** é a linha de produção industrial de conteúdo do projeto. Ela foi concebida sob o princípio de **Zero Defeitos (Six Sigma Content)** e **Consistência Estatística**. 

Em um motor de jogo guiado por um *Experience Director* e por curvas de tensão emocional baseadas em pesos dinâmicos, o conteúdo (as cartas) não é apenas texto literário; ele é o **combustível regulador** do sistema de simulação. Se o lote de cartas apresentar distorções matemáticas, o *Experience Director* entrará em colapso por "starvation" (fome de cartas adequadas para um estado de jogo) ou repetitividade excessiva.

Portanto, a filosofia da CF-01 rege que **toda carta é um objeto de dados rico em metadados**, estruturado de forma estrita para alimentar a simulação em tempo real de forma balanceada.

---

## 2. ARQUITETURA GERAL DO ECOSSISTEMA

O fluxo de dados da Content Factory funciona como uma refinaria fechada e automatizada:

```
  [CONCEPÇÃO E GERAÇÃO DE CONTEÚDO] (Humano + IA)
                 ↓
      [VALIDAÇÃO SINTÁTICA] (Parser & Schema Matcher)
                 ↓
  [VALIDAÇÃO DE SEGURANÇA E CONSENTIMENTO] (Safety Guard)
                 ↓
  [BALANCEAMENTO E DISTRIBUIÇÃO] (Estatística Multi-Eixo)
                 ↓
     [AUDITORIA DE COBERTURA] (Gargalos & Furos de Matriz)
                 ↓
     [SIMULAÇÃO EM LARGA ESCALA] (Monte Carlo de 10.000 Jogadas)
                 ↓
 [HOMOLOGAÇÃO DA CONTENT FACTORY] (Assinatura de Entrada)
                 ↓
   [UNIVERSAL CONTENT LIBRARY] (Ingestão Oficial no Engine)
```

---

## 3. COMPONENTES DO PIPELINE E SEUS PAPÉIS

Para garantir a qualidade, o pipeline é composto por cinco módulos de verificação, operando de forma sequencial e lógica:

### A. Geração de Conteúdo IA (Enterprise Content Generator)
*   **Papel:** Motor de expansão criativa orientado por esquemas estruturados.
*   **Função:** Interpreta os vetores de atmosfera, intensidade, curva emocional e perfis recomendados e escreve os templates de texto, garantindo a variabilidade linguística.

### B. Validador (Parser & Schema Matcher)
*   **Papel:** Inspetor de Integridade de Dados.
*   **Função:** Garante que toda carta possua todos os campos tipados corretamente (IDs únicos, booleanos de escopo, listas de strings para tags e intervalos matemáticos corretos).

### C. Balanceador (Balanceador Estatístico)
*   **Papel:** Distribuidor de Frequência.
*   **Função:** Analisa o lote como um todo e verifica se as proporções entre as famílias de cartas, níveis de intensidade e atmosferas estão rigorosamente dentro das margens de tolerância especificadas no plano de lote.

### D. Auditor (Auditor de Cobertura)
*   **Papel:** Identificador de Pontos Cegos (Gargalos).
*   **Função:** Varre a matriz de cruzamentos (ex: Categoria "Desafio" + Intensidade "Nível 5" + Atmosfera "Tímido") para assegurar que não haja nenhuma célula da matriz vazia que possa causar falha de retorno do *Experience Director*.

### E. Simulador (Simulador de Monte Carlo)
*   **Papel:** Teste de Stress em Runtime.
*   **Função:** Simula 10.000 partidas completas usando agentes de IA que tomam decisões probabilísticas com base nos perfis e atmosferas. Avalia as taxas de descarte, desuso, reutilização repetitiva precoce e travamento de fluxo por falta de cartas adequadas.

---

## 4. ÍNDICE DE DOCUMENTAÇÃO DA ETAPA 32

Abaixo está o mapeamento dos documentos gerados que compõem a governança e a engenharia do **Lote 001** da Content Factory:

1.  **[PLANO_DO_LOTE_001.md](PLANO_DO_LOTE_001.md):** Justificativa técnica do dimensionamento do lote inaugural, distribuição macro de cartas e cronograma detalhado de execução.
2.  **[MATRIZ_DO_LOTE_001.md](MATRIZ_DO_LOTE_001.md):** Especificação matemática exata das cotas de distribuição do lote através de múltiplos eixos de intersecção (Intensidade, Atmosfera, Curva, Jogadores, Perfis).
3.  **[PIPELINE_DE_PRODUCAO.md](PIPELINE_DE_PRODUCAO.md):** Engenharia de fluxo, ferramentas, scripts de automação projetados para auditoria contínua e as etapas de avanço de conteúdo.
4.  **[PADRAO_DE_HOMOLOGACAO.md](PADRAO_DE_HOMOLOGACAO.md):** Critérios quantitativos e qualitativos rigorosos exigidos para assinar a entrada do Lote 001 no ecossistema do jogo.
5.  **[CHECKLIST_DE_QUALIDADE.md](CHECKLIST_DE_QUALIDADE.md):** Folha de verificação cirúrgica por carta e por lote, servindo de barreira final de controle de qualidade física e ética de conteúdo.

---

## 5. MANTENEDORES E DIRETRIZES DE REVISÃO

Este conjunto de documentos deve ser mantido sincronizado com qualquer modificação de arquitetura do jogo. 

*   **Regra de Ouro:** Qualquer nova mecânica de gameplay adicionada ao motor de jogo necessita de uma atualização correspondente nas matrizes de cotas da Content Factory.
