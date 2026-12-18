# FLUXO REAL DA CONFIGURAÇÃO (PASSO A PASSO)

Este documento detalha o caminho cronológico exato percorrido pelas escolhas do usuário, desde a seleção na tela de setup até a entrega final da carta de jogo, identificando o exato momento de desengate dos dados.

---

## Passo 1: Seleção na UI (`PerguntasScreen.kt`)
*   **O que ocorre**: O usuário interage com a tela de configuração visual e escolhe:
    *   **Intensidade**: Slider definido em `5` (guardado em `selectedBaseIntensity`).
    *   **Atmosfera**: Botão selecionado `"Safado"` (guardado em `selectedSessionProfile`).
    *   **Pack de Conteúdo**: Card selecionado `"Pack BDSM & Dominação"` (ID `"pack_bdsm"`, guardado no vetor `selectedContentPacks`).
*   **Estado**: Estável na memória do Compose de `PerguntasScreen`.

## Passo 2: Clique em "Começar Partida" (`PerguntasScreen.kt`)
*   **O que ocorre**: O manipulador do clique (`onClick`) monta a estrutura de configuração:
    *   O objeto `GameSessionConfig` é criado.
    *   `selectedBaseIntensity` (5) é inserido no campo `baseIntensity`.
    *   `selectedSessionProfile` ("Safado") é inserido no campo `sessionProfile`.
*   **Ponto de Falha Crítica 1 (Omissão de Packs)**: A variável de estado local `selectedContentPacks` (contendo `"pack_bdsm"`) **NÃO** é inserida em `GameSessionConfig`. O dado é retido localmente na tela externa e perdido para a execução do jogo.
*   **Estado**: `GameSession` é instanciada e enviada via parâmetro de navegação do plugin para `MechanicsEngine`.

## Passo 3: Inicialização do Motor (`MechanicsEngine.kt`)
*   **O que ocorre**: O `MechanicsEngine` é desenhado. Como `gameSession != null`, a tela de setup interno é pulada, indo direto para `"play"`.
*   **Ponto de Falha Crítica 2 (Mutilação do State)**: O construtor de `SessionState` é acionado para criar a variável `session`. Esse construtor recebe **apenas** a lista de participantes convertida.
    *   A propriedade `baseIntensity` é ignorada e volta ao valor default de `3`.
    *   A propriedade `matchStyle` (que guardaria "Safado") é ignorada e volta ao valor default de `"Festa 🥂"`.
*   **Ponto de Falha Crítica 3 (Falta de Reset do Diretor)**: O método `ExperienceDirectorAI.resetDirector(...)` não é executado para sincronizar as curvas emocionais.
*   **Estado**: O motor de jogo está rodando com um estado mutável local chamado `activeSession`, onde a intensidade é `3` e a atmosfera é `"Festa 🥂"`.

## Passo 4: Sorteio de Jogadores (Roleta / Garrafa)
*   **O que ocorre**: A roleta escolhe o jogador ativo e o jogador alvo. O sistema de jogo chama `DynamicPromptEngine` para gerar um desafio.
*   **Valores Enviados**:
    *   Para o desafio/verdade, é lido `activeSession.matchStyle` (que é `"Festa 🥂"`) e `activeSession.baseIntensity` (que é `3`).
*   **Estado**: O motor invoca o pipeline inteligente do `ContentDirectorAI`.

## Passo 5: Decisão do Diretor de Conteúdo (`ContentDirectorAI.kt`)
*   **O que ocorre**: O método `selectAndFormatChallenge` é executado recebendo `currentLevel = 3` e `style = "Festa 🥂"`.
*   **Ponto de Falha Crítica 4 (Interferência do Pack Padrão)**: O `ExperiencePackManager` roda sem pacotes adicionais configurados via UI. Ele recorre ao plano de fallback onde o único pacote ativo na inicialização do sistema é o `"pack_casal_romance"` (Conexão Amorosa 💖).
*   **Filtragem de Candidatos**:
    *   Como `"pack_casal_romance"` está ativo, a propriedade `categoriasConteudoHabilitadas` do pacote limita a busca estritamente às categorias: `"Pergunta"`, `"Desafio"`, `"Você Prefere"`, `"Ação Romântica"`, `"Ação Física"`, `"Narrativa"`.
    *   Qualquer conteúdo das categorias `"Ação Sensual"`, `"Ação Adulta"` ou `"BDSM"` é **descartado** sumariamente (filtrado no STEP 3, linha 206).
*   **Scoring do Pool Restrito**:
    *   Como a atmosfera enviada foi `"Festa 🥂"` (e não `"Safado"`), as cartas com palavras-chave fofas, românticas e de interação física suave ("Abraço", "Carinho", "Sintonia") ganham impulsos do scoring de atmosfera de romance do pack clássico.
*   **Resultado**: O pipeline seleciona uma carta de baixíssima intensidade (Nível 1 ou 2) focada em conexão amigável ou romance leve (Ex: "Dê um abraço apertado por 15 segundos").

## Passo 6: Exibição na Tela de Jogo (`MechanicsEngine.kt`)
*   **O que ocorre**: O jogador visualiza na tela o desafio de "Abraço", "Aquecimento" sob a chancela de "Grupo Tímido", frustrando completamente sua escolha inicial de jogo extremo.
