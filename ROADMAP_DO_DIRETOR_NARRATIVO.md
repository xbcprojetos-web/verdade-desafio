# Roadmap de Evolução: Rumo ao Mestre de Cerimônias Inteligente (Nível 5)

Este documento delineia o roadmap de evolução técnica e arquitetural para elevar o **Experience Director AI** do seu atual estado de excelência (Nível 4) ao nível máximo de maturidade (Nível 5 — Mestre de Cerimônias Inteligente).

---

## VISÃO GERAL DO ROADMAP

O objetivo deste plano é adicionar **capacidades generativas semânticas** e **sensoriamento multimodal físico** ao motor de jogo, permitindo que o Diretor escute, sinta e co-crie a experiência em tempo real com os jogadores.

```
       [ ESTADO ATUAL: NÍVEL 4 ]
                   ↓
 [ FASE 1: Geração Semântica (Gemini API) ]
                   ↓
 [ FASE 2: Sensoriamento por Áudio e Voz ]
                   ↓
 [ FASE 3: Visão Computacional de Expressões ]
                   ↓
     [ ESTADO ALVO: NÍVEL 5 (Mestre M3) ]
```

---

## DETALHAMENTO DAS FASES DE EVOLUÇÃO

### FASE 1 — Integração Semântica Generativa (Gemini API)

* **Estado Atual:** O `ContentDirectorAI` formata placeholders (`[PLAYER]`) em cima de uma biblioteca estática de cartas predefinidas.
* **Próxima Evolução:** Criar uma camada de integração com a API do Gemini (usando o SDK oficial do Google AI para Android). Quando a "Tensão" estiver baixa ou a mesa entrar em modo `CONEXAO`, o motor fará chamadas estruturadas enviando o perfil do grupo e o histórico das últimas rodadas para que a IA crie perguntas 100% originais e personalizadas sobre os jogadores ativos.
* **Impactos:**
  * O Content Director passará a trabalhar com JSON estruturado gerado em tempo real por LLMs de baixa latência (Gemini 2.5 Flash / 1.5 Flash).
  * Criação de uma fila offline em cache de contingência caso a conexão com a internet caia.
* **Benefícios:** Jogabilidade infinita. O jogo passará a fazer perguntas específicas mencionando fatos e piadas internas que os próprios jogadores revelaram nas primeiras rodadas.
* **Complexidade:** **Média-Baixa** (requer apenas estruturação de prompts, parametrização de esquemas JSON seguros e controle de custos de tokens).

---

### FASE 2 — Sensoriamento Acústico da Mesa (Audio Sensing)

* **Estado Atual:** Os jogadores precisam clicar manualmente no botão "Gargalhada" ou indicar manualmente o ritmo de jogo para alimentar o EDS-X.
* **Próxima Evolução:** Implementar análise de som ambiente contínua usando a API `AudioRecord` do Android com classificação de som em tempo real local (via TensorFlow Lite ou ML Kit). O aplicativo rodará em background monitorando a frequência e intensidade de risadas coletivas e o tempo que as pessoas levam para responder a uma pergunta (hesitação vocal).
* **Impactos:**
  * O `ExperienceDesignSystem` passará a atualizar o vetor de `Humor` e `Tensão` de forma 100% autônoma, sem cliques.
  * Requerimento de permissão em tempo de execução para gravação de áudio (`RECORD_AUDIO`), com processamento estritamente local (on-device) para garantir privacidade máxima e confidencialidade.
* **Benefícios:** Atrito de interface zero. Os jogadores jogam conversando naturalmente, e o celular na mesa reage de forma "mágica" ao barulho de risadas ou silêncios dramáticos prolongados.
* **Complexidade:** **Alta** (exige calibração acústica local e tratamento rigoroso de privacidade de dados).

---

### FASE 3 — Reconhecimento Facial e Corporal (Vision Sensing)

* **Estado Atual:** O motor "deduz" a vergonha ou intimidade apenas com base em aceites ou recusas teóricas de cartas.
* **Próxima Evolução:** Utilizar a câmera frontal do smartphone (ou câmera de mesa) aliada ao Google ML Kit Face Mesh Detection para processamento local na tela do dispositivo. O app poderá monitorar microexpressões faciais (sorrisos, desvios de olhar de casais, sinais visuais de vergonha ou desconforto).
* **Impactos:**
  * O indicador de `TableEnergy` passará a ler a linguagem corporal dos jogadores.
  * O limite de contato físico (`ContactVector`) poderá ser reduzido preventivamente na hora se a câmera detectar micro-sinais faciais de desconforto de algum participante.
* **Benefícios:** Segurança biológica e psicológica máxima. Intervenção preventiva imediata do diretor narrativo caso o jogo sinta que alguém está desconfortável com um desafio, garantindo um ambiente de diversão extremamente respeitoso.
* **Complexidade:** **Muito Alta** (requer processamento de imagem contínuo otimizado para economia de bateria do Android e conformidade absoluta com leis de proteção à imagem dos participantes).
