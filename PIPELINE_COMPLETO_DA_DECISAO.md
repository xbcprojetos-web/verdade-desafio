# PIPELINE COMPLETO DA DECISÃO (COMPLETE DECISION PIPELINE)
**Rastreabilidade Extrema do Fluxo de Decisão desde o Toque do Usuário até o Card na Tela**

---

## 1. INTRODUÇÃO

Este documento apresenta o mapeamento completo e detalhado de todas as etapas lógicas, transições de estado e tomadas de decisão intermediárias realizadas pela arquitetura de **Verdade ou Desafio Extremo**. O pipeline demonstra como uma ação iniciada pelo usuário na interface gráfica (UI) viaja por diversos subsistemas até que uma carta física formatada seja exibida na tela.

---

## 2. DIAGRAMA DE FLUXO (ESTADO DA SESSÃO AO RENDERING)

```
[ Usuário toca em "DESAFIO" ou "VERDADE" na UI ]
                     ↓
[ MechanicsEngine intercepta o evento e captura as variáveis de Setup ]
  - Estilo de jogo selecionado: "Safado 😈" (selectedStyle)
  - Intensidade soberana: 5 (intensityLevel)
  - Participantes ativos: Jogador A (Ativo) e Jogador B (Alvo)
                     ↓
[ Chamada ao DynamicPromptEngine via generateDare() ou generateTruth() ]
                     ↓
[ Delegação ao ContentDirectorAI.selectAndFormatChallenge() ]
                     ↓
[ Captura do Perfil do ExperiencePackManager.currentProfile ]
  - Leitura das Whitelists de categorias e Tags prioritárias do Pack ativo.
  - No estado atual, obtém os dados do "Pack Conexão Amorosa 💖" (Ativo por padrão).
                     ↓
[ Filtragem Preliminar de Candidatos (The Ingestion Filter) ]
  - Varredura de todos os itens da UniversalContentLibrary carregados em globalLibrary.
  - Filtro 1: Família requisitada ("VERDADE" ou "DESAFIO").
  - Filtro 2: Limite de intensidade (minIntensity <= nível do usuário).
  - Filtro 3: Regras de Segurança (ex: proíbe Ação Sensual se Lvl < 3; proíbe Ação Adulta se Lvl < 4).
  - Filtro 4: Whitelist e exclusões do ExperiencePack (Somente categorias e tags aceitas pelo Pack).
                     ↓
[ Geração do Pool Final de Candidatos (Candidatos Elegíveis) ]
                     ↓
[ Processamento de Pontuação de Cada Item (The Scoring Engine) ]
  - Cálculo do score bruto linear com modificadores dinâmicos de Atmosfera.
  - Modificadores de Estado Emocional (Aquecimento, Descoberta, Clímax, etc.).
  - Modificadores de Momento Dramático (Pausa, Descontração, Subida, etc.).
  - Modificadores de Alinhamento de Perfil Psicológico do Grupo.
  - Bônus de Tags Ativas do ExperiencePack (+20 pts base + 5 pts por tag correspondente, máx +30).
  - Modificadores de Alinhamento com a Intensidade Soberana (+65 pts se exato, -40 pts se menor).
  - Penalidade Absoluta de Anti-Repetição (-500 pts se o item estiver no histórico recente).
                     ↓
[ Aplicação de Variância Orgânica (Organic Noise) ]
  - Adição de fator randômico fino (+0.0f a +12.0f pts) para evitar repetições deterministas.
                     ↓
[ Ordenação e Seleção Final do Item Ganhador ]
  - Embaralhamento inicial (shuffled()) para garantir imprevisibilidade.
  - Ordenação decrescente de pontos (sortedByDescending { it.second }).
  - Escolha do primeiro item da lista (vencedor absoluto com maior pontuação).
                     ↓
[ Registro da Decisão na Memória e Histórico ]
  - Adição da categoria no histórico de categorias (recentCategoryHistory).
  - Adição do ID da carta selecionada no histórico de itens (recentItemsHistory).
  - Incremento no contador total de turnos (totalSessionTurns).
                     ↓
[ Formatação de Placeholders e Geração da String Final ]
  - Substituição de [PLAYER] pelo nome do Jogador Ativo.
  - Substituição de [TARGET] pelo nome do Jogador Alvo.
  - Substituição de [POINTS] por uma pontuação randômica calculada.
                     ↓
[ Retorno da Carta Formata à UI e Renderização Final ]
  - O texto formatado é entregue ao MechanicsEngine, atualizando o estado do componente visual.
```

---

## 3. IDENTIFICAÇÃO DE TODAS AS DECISÕES INTERMEDIÁRIAS

A tabela abaixo descreve detalhadamente cada decisão tomada pelo sistema entre o toque do usuário e a renderização do card, explicitando os parâmetros lidos e a consequência direta de cada etapa.

| Ordem | Etapa do Pipeline | Subsistema Responsável | Parâmetros de Entrada Lidos | Decisão Executada | Consequência no Fluxo |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **1** | Intercepção da Ação | `MechanicsEngine` | Evento de clique em "Verdade" ou "Desafio" | Capturar jogador ativo, parceiro alvo, intensidade (1..5) e estilo selecionado | Prepara a chamada para a geração do texto da rodada |
| **2** | Roteamento de Geração | `DynamicPromptEngine` | Categoria selecionada, Jogador Ativo, Alvo, Nível e Estilo | Direcionar para a função correspondente (`generateTruth` ou `generateDare`) | Encaminha o fluxo diretamente para a engine estratégica de conteúdo |
| **3** | Solicitação ao Diretor | `ContentDirectorAI` | Categoria literal, Ativo, Alvo, Nível e Estilo | Inicializar o diagnóstico da escolha e mapear categoria em Família lúdica | Define o escopo semântico primário do pool |
| **4** | Leitura de Perfil Ativo | `ExperiencePackManager` | Estado dos pacotes ativos | Consolidar Whitelists e restrições dos pacotes ativos em um único perfil | Passa a controlar rigidamente quais categorias e tags de cartas podem entrar na rodada |
| **5** | Filtro de Whitelist | `ContentDirectorAI` | Lista completa de cartas (`globalLibrary`) | Descartar cartas que pertençam a categorias não presentes na whitelist do pacote ativo | Reduz drasticamente o pool de candidatos (Ex: de 92 cartas para 22) |
| **6** | Filtro de Intensidade Máxima | `ContentDirectorAI` | Nível máximo aceito (Intensidade Soberana) | Descartar qualquer carta cujo nível mínimo de intensidade exigido seja superior ao configurado pelo usuário | Protege o usuário contra conteúdos mais pesados do que o limite aceito |
| **7** | Filtro de Segurança | `ContentDirectorAI` | Nível da Sessão, Categorias Especiais | Bloquear `"Ação Sensual"` se intensidade < 3, e `"Ação Adulta"` se intensidade < 4 | Garante conformidade com o design de segurança lúdica |
| **8** | Pontuação Base e Bônus | `ContentDirectorAI` | Estado emocional, momento dramático, estilo de jogo, bônus de tags do pacote e intensidade soberana | Somar pesos e multiplicar alinhamentos para cada carta elegível restante no pool | Define a atratividade matemática de cada carta para o momento atual da sessão |
| **9** | Fator Randômico e Seleção | `ContentDirectorAI` | Scores individuais das cartas, gerador randômico | Adicionar ruído entre 0 e 12 pontos, ordenar decrescentemente e selecionar o líder | Define a carta vencedora do turno |
| **10** | Gravação de Histórico | `ContentDirectorAI` | Categoria escolhida, ID da carta escolhida | Adicionar ID no histórico de recentes e incrementar número total de turnos da sessão | Garante anti-repetição absoluta para as próximas rodadas |
| **11** | Substituição de Variáveis | `ContentDirectorAI` | Template textual da carta vencedora, nomes reais dos participantes | Formatar os placeholders do template substituindo por dados dinâmicos da partida | Gera a string física de texto a ser exibida |
| **12** | Renderização Visual | `MechanicsEngine` | Texto final formatado, estado da animação | Renderizar o card estilizado com animações do EDS-X na tela do smartphone | Exibe o desafio com alto valor de produção e excelente legibilidade |
