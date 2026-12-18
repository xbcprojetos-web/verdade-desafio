# PIPELINE_DE_PRODUCAO.md — PIPELINE OPERACIONAL DA CONTENT FACTORY (CF-01)

Este manual operacional detalha o fluxo de engenharia, processamento de dados e as fases sequenciais necessárias para o processamento de novos lotes de conteúdo na plataforma **Verdade ou Desafio Extremo**.

---

## 1. ARQUITETURA DE ETAPAS DA LINHA DE MONTAGEM

O pipeline de processamento é constituído de 6 fases sequenciais estanques. Um lote só pode avançar para a fase subsequente se apresentar conformidade absoluta (100% de passagem) nas validações da fase anterior.

```
+------------------+     +-------------------+     +--------------------+
|  Fase 1: Escrita | --> |  Fase 2: Validador| --> |   Fase 3: Safety   |
|  (Geração IA)    |     |  (Estrutura & ID) |     |   (Consentimento)  |
+------------------+     +-------------------+     +--------------------+
                                                              |
                                                              v
+------------------+     +-------------------+     +--------------------+
|  Fase 6: Ingestão| <-- |  Fase 5: Simulador| <-- |  Fase 4: Balanceador|
|  (Room Database) |     |  (Estresse Monte) |     |  (Auditoria Matriz)|
+------------------+     +-------------------+     +--------------------+
```

---

## 2. DETALHAMENTO OPERACIONAL DAS FASES

### FASE 1: GERAÇÃO E ESCRITA (CONCEPÇÃO DO MODELO DE DADOS)
*   **Ação:** Ativação do *Enterprise Content Generator* (IA estruturada) para gerar arquivos de conteúdo brutos baseados em templates Kotlin/JSON.
*   **Filtros Operacionais:** Os prompts de IA são restritos a eixos exatos de atmosfera, perfis e intensidades determinados na `MATRIZ_DO_LOTE_001.md`.
*   **Formatadores de Escrita:**
    *   Todos os textos literais utilizam as chaves curingas formais do motor: `[PLAYER]` (jogador ativo) e `[TARGET]` (jogador receptor).
    *   Nenhum nome de jogador ou referência de gênero binário rígido é escrito diretamente nas cartas para garantir a total dinamicidade do motor.

### FASE 2: VALIDADOR SINTÁTICO DE SCHEMA
*   **Ação:** Execução de scripts automáticos de parsing e validação de schema.
*   **Pontos de Verificação Chave:**
    1.  **Exclusividade de IDs:** Garante que nenhum identificador de carta (ID) esteja duplicado no lote ou na biblioteca existente (ex: `TRUTH_0214` deve ser único).
    2.  **Validade Tipológica:** Confirma se os campos numéricos estão dentro dos intervalos definidos no motor (ex: `nivelIntensidade` entre 1 e 5; `tempoEstimado` positivo em segundos).
    3.  **Formato de Tags:** Verifica se o campo `tags` é uma lista de strings válidas sem caracteres especiais corrompidos.

### FASE 3: SAFETY GUARD (SEGURANÇA E CONSENTIMENTO)
*   **Ação:** Varredura estrita por filtros léxicos automatizados e revisão editorial de conformidade física e emocional.
*   **Pontos de Verificação Chave:**
    1.  **Exposição Física Segura:** Cartas que envolvam interações físicas sensuais ou ousadas devem, obrigatoriamente, possuir a flag `nsfw = true` e estar classificadas estritamente nos níveis de intensidade 4 ou 5.
    2.  **Conformidade de Consentimento:** Toda ação do tipo toque físico ativa o fluxo do motor do jogo que pergunta se os participantes aceitam prosseguir antes de mostrar as instruções do desafio. O validador garante que cartas físicas possuam os marcadores de tag adequados de interacção física corporal (`"Toque"`, `"Físico"`, `"Sensual"`, etc.).

### FASE 4: BALANCEADOR E AUDITOR DE COBERTURA
*   **Ação:** Mapeamento multidimensional de distribuição estatística.
*   **Pontos de Verificação Chave:**
    1.  **Divergência Máxima:** A distribuição real de categorias e intensidades do lote gerado não pode desviar em mais de **±5%** do planejamento alvo definido na `MATRIZ_DO_LOTE_001.md`.
    2.  **Identificação de Furos na Matriz:** O script varre todas as combinações de Atmosferas e Intensidades e alerta se alguma categoria necessária para a progressão emocional de uma atmosfera possuir menos de 10 cartas no total de pool integrado.

### FASE 5: SIMULADOR DE MONTE CARLO (MOCK RUNTIME)
*   **Ação:** Ativação do script de stress de 10.000 jogadas.
*   **Pontos de Verificação Chave:**
    1.  **Análise de Starvation (Fome de Cartas):** O simulador roda partidas completas de diferentes perfis de setup de jogo. Se o *Experience Director* falhar em selecionar uma carta adequada por falta de conteúdo nas restrições vigentes, o lote é rejeitado.
    2.  **Taxa de Utilização Mínima:** Nenhuma carta do Lote 001 pode apresentar frequência de uso menor do que **0.05%** nas simulações gerais, indicando que ela está soterrada por regras restritivas demais e se tornou um "peso morto" de memória no banco.

### FASE 6: HOMOLOGAÇÃO E INGESTÃO OFICIAL
*   **Ação:** Geração de script SQL/Kotlin de ingestão no banco de dados local Room e escrita na `UniversalContentLibrary`.
*   **Formatador de Saída:** O lote é compilado em uma estrutura de dados de classe de dados Kotlin estática (`UniversalContentItem`) contendo toda a modelagem de atributos pronta para ser lida e indexada em runtime pelo banco persistente de SQLite.

---

## 3. ARQUITETURA CONCRETA DE SCRIPTS DE AUDITORIA (PSEUDO-PROJETO)

O sistema de auditoria automatizado do pipeline utiliza um script analisador de estrutura para varrer o lote bruto antes de compilar o aplicativo Android:

```python
# Arquitetura Conceitual do Auditor Automatizado de Lotes (auditor.py)
def verificar_lote(caminho_lote):
    cartas = carregar_arquivo_lote(caminho_lote)
    erros = []
    ids_vistos = set()
    
    for c in cartas:
        # 1. Validação de ID Único
        if c.id in ids_vistos:
            erros.append(f"Erro ID Duplicado: {c.id}")
        ids_vistos.add(c.id)
        
        # 2. Consistência de Intensidade vs Categoria
        if c.categoria == "Ação Adulta" and c.nivel_intensidade < 4:
            erros.append(f"Incoerência de Segurança: {c.id} - Ação Adulta exige Intensidade >= 4")
            
        # 3. Validade de Variáveis de Template
        variaveis = extrair_tags_template(c.texto_template)
        if "PLAYER" not in variaveis:
            erros.append(f"Erro de Template: {c.id} - Ausência do marcador de jogador principal [PLAYER]")
            
    return erros
```

---

## 4. FLUXOGRAMA DE REVERSÃO E TRATAMENTO DE ERROS (ROLLBACK)

Caso qualquer uma das validações do pipeline aponte inconsistências estruturais ou estatísticas, as seguintes ações de contenção são ativadas automaticamente:

1.  **Falha de Schema (Fase 2):** Bloqueia a compilação do APK imediatamente. O lote volta para a fase de correção de sintaxe.
2.  **Falha de Segurança (Fase 3):** A carta afetada é imediatamente rotulada com marcador de "Quarentena" e excluída do arquivo de dados até que ocorra a revisão editorial humana do texto.
3.  **Falha de Equilíbrio / Desvio estatístico (Fase 4):** Se um lote ultrapassar os ±5% de tolerância (ex: muitas perguntas nível 1 e nenhuma ação nível 3), a Content Factory suspende a inclusão de novas cartas daquela categoria sobre-representada e injeta uma diretriz para o *Enterprise Content Generator* produzir exclusivamente cartas para o setor de gargalo mapeado.
4.  **Falha de Simulação / Crash de Fluxo (Fase 5):** O script de simulação gera um dump de log rastreando exatamente qual era o estado emocional da partida, os jogadores presentes e a atmosfera vigentes no momento em que o *Experience Director* travou por starvation. O ecossistema usa esse dump para gerar uma "carta vacina" sob medida para tapar o buraco de dados identificado na malha do banco.
