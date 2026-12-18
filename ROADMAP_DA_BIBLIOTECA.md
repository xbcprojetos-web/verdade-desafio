# ROADMAP DA BIBLIOTECA — PLANO DE EXPANSÃO PARA 6.300 CARTAS

Para alcançar a meta editorial estabelecida de mais de **6.000 cartas ativas** distribuídas em 8 grandes pacotes de experiências, consolidamos o seguinte cronograma de lançamentos, desenvolvimento de conteúdo e integrações tecnológicas.

---

## 1. CRONOGRAMA DE EXPANSÃO (MILESTONES)

O projeto de redação e validação do conteúdo está estruturado em 4 grandes fases de entrega comercial:

### Fase 1: Fundação & Alinhamento (Sprint Atual - Concluída)
*   **Entregas:** Definição da matriz de 10 atmosferas, 5 intensidades e 16 categorias. Atualização dos metadados sistêmicos em `UniversalContentLibrary.kt`.
*   **Volume:** Pool de aquecimento de ~100 cartas hiper-qualificadas para testes de estresse mecânico.
*   **Foco:** Garantir que o *Experience Director* selecione corretamente por tags, sem quebrar o jogo.

### Fase 2: Expansão dos Packs Core (Q3 2026)
*   **Entregas:** Lançamento comercial dos pacotes fundamentais:
    *   **Pack Romântico (800 cartas)**
    *   **Pack Safado (1000 cartas)**
    *   **Pack BDSM (1000 cartas)**
*   **Volume:** Acumulado de **2.800 cartas**.
*   **Foco:** Contratação de roteiristas especializados em literatura romântica e fetiche consensual para redação manual do catálogo de alta intensidade.

### Fase 3: Expansão de Packs Sociais e Temáticos (Q4 2026)
*   **Entregas:** Lançamento comercial das DLCs secundárias:
    *   **Pack Fantasia (800 cartas)**
    *   **Pack Festa (800 cartas)**
    *   **Pack Lua de Mel (600 cartas)**
*   **Volume:** Acumulado de **5.000 cartas**.
*   **Foco:** Diversificação de mecânicas de roleplay, dinâmicas teatrais de improviso e jogos engraçados de mesa.

### Fase 4: Packs de Estilo de Vida & Nicho (Q1 2027)
*   **Entregas:** Lançamento das DLCs especializadas:
    *   **Pack Swing (700 cartas)**
    *   **Pack Trisal (600 cartas)**
*   **Volume:** Acumulado de **6.300 cartas**.
*   **Foco:** Inclusividade estrita, representatividade poliamorosa e dinâmicas consensuais multipartidárias em larga escala.

---

## 2. INTEGRAÇÃO COM IA GENERATIVA (GEMINI API)

Para apoiar os roteiristas humanos e fornecer cartas ilimitadas personalizadas de acordo com o histórico exato da partida, integraremos a **Gemini API** diretamente no pipeline de produção da seguinte forma:

1.  **Geração Assistida em Back-Office (Offline):** Utilização de LLMs sob as diretrizes rígidas do náuticos `MANUAL_DE_LINGUAGEM.md` para gerar lotes preliminares de 500 cartas por pack, enviando-os para curadoria de editores humanos.
2.  **Sopro Criativo em Tempo Real (In-Game):** Caso o jogador solicite uma "carta sob medida", a engine enviará o histórico recente de turnos da sessão e as preferências ativas para o modelo de IA gerar um prompt dinâmico, inserindo placeholders `[PLAYER]` e `[TARGET]` automaticamente de acordo com as regras gramaticais portuguesas.
3.  **Filtro Antianomalia Concorrente:** Antes de renderizar a carta gerada pela IA na tela do celular, o *ContentDirectorAI* executará o motor de validação estática local para verificar se o conteúdo desrespeita alguma restrição ou limite cadastrado no perfil de intimidade dos jogadores.

---

## 3. INTERNACIONALIZAÇÃO (LOCALIZATION - L10N)

Todas as cartas da biblioteca oficial são indexadas com a propriedade `idioma: String = "pt-BR"`. O plano de internacionalização prevê:
*   **Inglês (en-US):** Tradução adaptativa com foco na neutralidade de gênero característica da língua inglesa (Q2 2026).
*   **Espanhol (es-ES / es-MX):** Tradução localizada respeitando as variações regionais de gírias e expressões afetivas românticas.
*   **Regra de L10N:** Nenhuma tradução será puramente literal; todas passarão por especialistas em redação literária nativos para preservar o duplo sentido lúdico e a elegância erótica de cada cultura.
