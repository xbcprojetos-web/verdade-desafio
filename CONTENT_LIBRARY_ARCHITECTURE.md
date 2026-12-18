# ARQUITETURA DA BIBLIOTECA DE CONTEÚDO (CONTENT_LIBRARY_ARCHITECTURE.md)

Este documento define a arquitetura estrutural e o modelo conceitual que rege a organização, o fluxo de dados, a seleção dinâmica e a escalabilidade do repositório de conteúdos do ecossistema **Verdade ou Desafio Extremo**.

---

## 1. VISÃO GERAL DO ECOSSISTEMA DE CONTEÚDO

A arquitetura de conteúdo é projetada de forma modular e desacoplada do motor de jogo principal (`GameEngine`), servindo como uma camada puramente declarativa de dados que alimenta o **Pipeline de Seleção de Conteúdo (PSC)** e o **Experience Director AI**.

```
+-------------------------------------------------------------+
|                UNIVERSAL CONTENT LIBRARY (UCL)             |
|   (Repositório unificado, estático e de alta performance)   |
+--------------------------+----------------------------------+
                           |
                           v
+--------------------------+----------------------------------+
|               CONTENT SELECTION PIPELINE (PSC)             |
|  (Filtragem por Intensidade, Família, Segurança e Packs)   |
+--------------------------+----------------------------------+
                           ^
                           | Controla regras / pesos
+--------------------------+----------------------------------+
|                   EXPERIENCE DIRECTOR AI                    |
| (Gerenciador do Clima, Curva Emocional e Perfil da Sessão)  |
+-------------------------------------------------------------+
```

### Princípios Arquiteturais Fundamentais
1. **Desacoplamento Declarativo:** Todo conteúdo é tratado como uma entidade imutável de dados com metadados auto-suficientes. O código do jogo não contém regras rígidas para cartas específicas.
2. **Escalabilidade Multidimensional:** A taxonomia suporta o crescimento orgânico de 100 para mais de 20.000 cartas sem necessidade de refatoração de código, utilizando agrupamento multidimensional por metadados.
3. **Soberania Reguladora do Diretor:** A biblioteca fornece o pool de candidatos, mas a escolha e a modulação da intensidade máxima (teto soberano definido no setup pelo usuário) são de inteira responsabilidade do `ExperienceDirector`.

---

## 2. ARQUITETURA DE ARMAZENAMENTO E FLUXO

A biblioteca opera em três níveis de representação física e lógica:

### Nível 1: Armazenamento Físico (Camada Estática/Persistente)
*   **Repositório Base (UCL):** Implementado atualmente na `UniversalContentLibrary` por meio de coleções otimizadas na memória do app (Kotlin Singletons) para acesso instantâneo com complexidade $O(1)$ ou $O(\log N)$.
*   **Suporte a Persistência Relacional (SQLite/Room):** Pronta para migração ou espelhamento em banco de dados local com indexação por `categoria`, `nivel_intensidade` e `clima_ideal`.

### Nível 2: Camada de Extensões Dinâmicas (Packs)
*   **Experience Pack Manager:** Gerencia pacotes oficiais instalados e extensões de comunidade. O sistema combina os ativos filtrando duplicatas e unificando os índices de busca em tempo de execução.

### Nível 3: Camada de Cache e Histórico de Sessão
*   Para evitar loops repetitivos e garantir a diversidade nas partidas, a arquitetura mantém um cache circular de IDs recentes sorteados (`recentItemsHistory`), com penalidade severa de pontuação aplicada a itens reciclados no mesmo dia ou sessão.

---

## 3. MECANISMO DE ACESSO E DESEMPENHO NO PIPELINE

Para suportar pools de dados massivos de até 20.000 itens operando em dispositivos móveis comuns com limite de consumo de memória, a arquitetura de acesso adota:

1. **Pré-filtragem por Particionamento Lógico (Mapas de Índices):**
   Os dados são agrupados por `Família` e `Intensidade` em dicionários indexados no momento da inicialização do app. Isso evita que o PSC percorra as 20.000 cartas a cada rodada. O pipeline reduz o escopo de busca para um subconjunto de no máximo 10% do banco antes de computar os scores.
   
2. **Avaliação Preguiçosa (Lazy Evaluation):**
   A pontuação dinâmica por afinidade climática, perfil e curva emocional ocorre apenas no pool pré-filtrado de candidatos ativos.
   
3. **Garantia Antideterminística por Shuffling Inteligente:**
   Para eliminar vieses estáveis e evitar que itens posicionados no fim da coleção sejam subutilizados, o pipeline executa um embaralhamento estatístico uniforme (`shuffled()`) antes de aplicar a ordenação final pelo peso computado.

---

## 4. DESIGN DE INFRAESTRUTURA PARA LOCALIZAÇÃO E INTERNACIONALIZAÇÃO

A estrutura de conteúdo separa o identificador semântico e os metadados mecânicos da representação textual (traduzível). 
As chaves de texto e templates de string utilizam IDs padronizados de recursos do Android (`strings.xml`) ou coleções chaveadas por idioma (por exemplo, mapas compostos `"pt-BR"`, `"en-US"`, `"es-ES"`), permitindo suporte multi-idiomas instantâneo sem alteração nos motores de decisão mecânica.

---

## 5. DIAGRAMA DE EXECUÇÃO DE SELEÇÃO (PASSO A PASSO)

```
[Início do Turno]
       │
       ▼
[Filtro 1: Ativação de Packs] ──────► Filtra cartas pertencentes apenas a pacotes ativos/habilitados.
       │
       ▼
[Filtro 2: Direcionamento de Família] ► Isola apenas "VERDADE" ou "DESAFIO" de acordo com o pedido.
       │
       ▼
[Filtro 3: Soberania da Intensidade] ─► Remove candidatos cuja intensidade exceda o teto configurado.
       │
       ▼
[Filtro 4: Regras Clínicas de Segurança] ─► Bloqueia cartas românticas/sensuais avançadas se o nível do clima for baixo.
       │
       ▼
[Construção do Pool de Candidatos] (Se vazio, aplica-se o Fallback Sem Restrições de Categoria)
       │
       ▼
[Embaralhamento de Base (Shuffle)] ───► Evita falhas determinísticas e repetições posicionais.
       │
       ▼
[Pipeline de Scoring Dinâmico] ─────► Computa peso de acordo com o Clima, Perfil, Curva Emocional e Histórico.
       │
       ▼
[Aplicação do Filtro de Repetição] ──► Penalização severa (-150f) para IDs no cache recente.
       │
       ▼
[Seleção do Melhor Candidato] ───────► Retorna a carta de maior pontuação para formatação e renderização na UI.
```
