# Mapa de Decisão do Director AI (Cadeia de Decisão)

Este mapa descreve detalhadamente o caminho percorrido pelo motor do jogo, desde o toque físico do jogador na interface até a renderização do conteúdo textual personalizado na tela, detalhando todas as decisões lógicas, filtragens matemáticas e calibrações táticas.

---

## O FLUXO DA CADEIA DE DECISÃO: PASSO A PASSO

```
[ INTERFACE DO USUÁRIO ]
          ↓
[ 1. Toque do Jogador ]
          ↓
[ 2. Seleção de Turno e Jogadores ]
          ↓
[ 3. Consulta ao Experience Director (Vibe/Fase) ]
          ↓
[ 4. Filtragem do Content Director (Gargalo de Segurança) ]
          ↓
[ 5. Scoring do Pipeline (Ajuste Psicológico) ]
          ↓
[ 6. Filtro de Repetição Severo ]
          ↓
[ 7. Alinhamento de Intensidade Soberana ]
          ↓
[ 8. Sorteio Ponderado e Embaralhamento ]
          ↓
[ 9. Comentário Narrativo do Mestre ]
          ↓
[ 10. Formatação Dinâmica de Variáveis ]
          ↓
[ CARTA RENDERIZADA NA TELA ]
```

---

## DETALHAMENTO DE CADA ETAPA DA CADEIA

### 1. O Toque do Jogador (Gatilho na UI)
* **Ação:** O jogador ativo toca em **"Verdade"** ou **"Desafio"** na interface do `MechanicsEngine.kt`.
* **Entrada:** O sistema recebe a intenção do clique, o identificador do jogador atual, o nível de intensidade soberana escolhido no setup (`baseIntensity`) e a atmosfera selecionada (ex: "Safado/Pimenta", "Festa", "Romântico", "Caótico").

### 2. Seleção de Turno e Jogadores (Smart Distribution)
* **Lógica:** O motor consulta o `ExperienceDirectorAI.suggestNextPlayer(...)`.
* **Cálculo:** O Diretor tático avalia o mapa de participação dos jogadores (`playerParticipationCount`) e aplica um cálculo de peso: `100f / (turns + 1)`. O jogador anterior recebe uma penalidade extrema (multiplicador `0.05f`) para evitar turnos seguidos. Se o objetivo invisível for `PARTICIPACAO_JOGADOR`, o jogador com menor participação ganha um impulso de `2.5x`.
* **Resolução:** Define-se o Jogador Ativo e o Jogador Alvo da interação.

### 3. Chamada ao Content Director (selectAndFormatChallenge)
* **Lógica:** O `MechanicsEngine` invoca `ContentDirectorAI.selectAndFormatChallenge(...)` repassando a categoria solicitada, os dois participantes e as restrições de atmosfera.

### 4. Análise do Estado Emocional e Perfil do Grupo (EDS-X)
* **Lógica:** O `ContentDirectorAI` lê em tempo real os indicadores gerados pelo `ExperienceDesignSystem`:
  * O estado emocional ativo (`SessionEmotionalState` ex: `AQUECIMENTO`, `CONEXAO`, `CLIMAX`).
  * O momento dramático atual (`DramaticMoment` ex: `SUBIDA`, `DESCONTRACAO`, `PAUSA`).
  * O perfil comportamental deduzido (`GroupProfile` ex: `GRUPO_ROMANTICO`, `GRUPO_SENSUAL`, `GRUPO_TIMIDO`).

### 5. Filtragem Primária de Segurança (Gargalo de Segurança)
* **Lógica:** O motor percorre a `globalLibrary` contendo os templates e descarta candidatos que não se encaixam nas restrições físicas de segurança:
  * **Filtro de Família:** Se o jogador pediu "Verdade", descarta desafios físicos e vice-versa.
  * **Teto de Intensidade:** Descarta cartas que exijam nível de intimidade superior à intensidade soberana atual.
  * **Segurança de Toque:** Se a categoria for `Ação Sensual` mas o nível de jogo for inferior a `3`, a carta é banida. Se for `Ação Adulta` mas o nível de jogo for inferior a `4`, é banida preventivamente.
  * **Exclusão de Packs:** Aplica restrições de tags e categorias excluídas pelo pacote configurado no deck.

### 6. Scoring do Pipeline (Ajuste Psicológico Fino)
* **Lógica:** Cada carta sobrevivente ao corte recebe uma nota de pontuação baseada no seu alinhamento psicológico:
  * **Alinhamento de Atmosfera:** Se a atmosfera for "Romântico Conectado", cartas de `Ação Romântica` ganham `+80` pontos. Se for "Apimentado/Safado", cartas de `Ação Sensual` e `Ação Adulta` ganham `+80` pontos.
  * **Fase Emocional:** Na fase `AQUECIMENTO`, quebra-gelos ganham `+60` pontos, e cartas sensuais perdem `-50` pontos. No `CLIMAX`, desafios íntimos ganham `+65` pontos.
  * **Alinhamento de Perfil:** Cartas recomendadas para o perfil tático deduzido na mesa recebem `+45` pontos adicionais.
  * **Indicadores Contínuos:** Se a "Tensão" da mesa está alta, o sistema bonifica o Humor e pune cartas sensuais para relaxar o ambiente.

### 7. Filtro de Repetição Absoluto
* **Lógica:** O sistema confronta os IDs dos candidatos com a lista de cartas jogadas recentemente (`recentItemsHistory`).
* **Penalidade:** Qualquer item idêntico recebe uma penalidade avassaladora de **`-500` pontos**, garantindo que ele caia para o final do ranking e nunca seja repetido na sessão.

### 8. Alinhamento de Intensidade Soberana (Garantia do Setup)
* **Lógica:** O sistema bonifica em **`+65` pontos** cartas cujo nível de intensidade coincide exatamente com o nível soberano atual. Cartas do nível imediatamente inferior recebem `+25` pontos, e cartas mais fracas recebem penalidades. Isso garante que o usuário jogue no nível exato que configurou.

### 9. Sorteio Ponderado e Embaralhamento
* **Lógica:** Para evitar previsibilidade mecânica ou travamentos determinísticos, o sistema embaralha a lista (`shuffled()`), ordena decrescentemente pelos scores gerados e escolhe a melhor candidata.

### 10. Seleção do Estilo do Mestre & Formatação
* **Lógica:** O narrador virtual assume um estilo linguístico de acordo com a fase (ex: "Curioso & Instigante" ou "Provocante & Misterioso").
* **Formatação:** O template (ex: `"[PLAYER], olhe nos olhos de [TARGET] e faça uma revelação"`) é formatado substituindo os placeholders pelos nomes reais dos participantes.
* **Saída:** O texto final personalizado e formatado é devolvido à interface do `MechanicsEngine` e renderizado na tela de jogo com animações modernas e cores da paleta Material Design 3.
