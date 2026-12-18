# Mapa Completo das Decisões do Director AI

Este mapa técnico detalha as variáveis de entrada, as etapas de filtragem lógica e os cálculos matemáticos executados pelo **Experience Director AI (EDS-X)** e pelo **Content Director AI** para processar uma rodada inteira do jogo.

---

## 1. DADOS DE ENTRADA DO SISTEMA (INPUTS)

A cada turno, o motor captura a situação atual e os perfis do grupo:

```
[ CONFIGURAÇÃO DE SETUP ] ──────> Atmosfera, Intensidade Soberana, Lista de Jogadores
[ REGISTROS DE TELEMETRIA ] ───> Turno Atual, Últimos Jogadores Ativos, Histórico de IDs de Cartas
[ INTERAÇÃO EM TEMPO REAL ] ───> Cliques (Aceito, Recusado, Gargalhada, Tempo Esgotado)
```

---

## 2. ETAPA DE PROCESSAMENTO EMOCIONAL (VETORES EDS-X)

Quando a rodada anterior termina, o `ExperienceDesignSystem.updateState(...)` recalcula instantaneamente os vetores do grupo de forma matemática e contínua:

$$\text{Novo Vetor} = \text{Vetor Anterior} + \text{Deltas de Entrada} + \text{Deriva Natural}$$

Os deltas aplicados baseiam-se em regras estritas:
* **Se o jogador aceitou o desafio:**
  * $\text{Confiança} \leftarrow \text{Confiança} + 0.05$
  * $\text{Diversão} \leftarrow \text{Diversão} + 0.04$
  * $\text{Tensão} \leftarrow \text{Tensão} - 0.02$ (Alívio)
* **Se o jogador recusou o desafio (Skip):**
  * $\text{Tensão} \leftarrow \text{Tensão} + 0.12$ (Tensão gerada pelo desconforto)
  * $\text{Vergonha} \leftarrow \text{Vergonha} + 0.08$
  * $\text{Intensidade} \leftarrow \text{Intensidade} - 0.35$ (Recuo de segurança automático)
* **Se a mesa acionou o botão "Gargalhada":**
  * $\text{Diversão} \leftarrow \text{Diversão} + 0.15$
  * $\text{Tensão} \leftarrow \text{Tensão} - 0.08$ (Quebra de tensão pelo riso)

---

## 3. O FILTRO DE CONTEÚDO (CONTENT PIPELINE)

Com o estado emocional atualizado, o `ContentDirectorAI` inicia a varredura da biblioteca de cartas em três filtros sucessivos:

```
                  [ 100% DAS CARTAS DISPONÍVEIS ]
                                 │
                                 ▼
                     ┌───────────────────────┐
                     │   Filtros Biológicos  │ ──> Elimina cartas com intensidade individual
                     │    e de Segurança     │     maior que a intensidade limite atual
                     └───────────────────────┘
                                 │
                                 ▼
                     ┌───────────────────────┐
                     │  Filtro de Repetição  │ ──> Penaliza com -500 pontos cartas
                     │        Severo         │     presentes no histórico recente
                     └───────────────────────┘
                                 │
                                 ▼
                     ┌───────────────────────┐
                     │  Scoring de Afinidade │ ──> Pontua as cartas de acordo com o
                     │       Emocional       │     alinhamento com a Vibe da Mesa
                     └───────────────────────┘
                                 │
                                 ▼
                       [ CARTA SELECIONADA ]
```

### Detalhamento do Scoring de Afinidade Emocional:
Cada carta sobrevivente ao funil passa por um somatório de pesos que determina sua elegibilidade final:

$$\text{Score Final} = \text{Base} + W_{\text{atmosfera}} + W_{\text{fase}} + W_{\text{alinhamento\_perfil}} + W_{\text{intensidade\_soberana}} - \text{Penalização\_Histórico}$$

* **$W_{\text{atmosfera}}$ (+80 pontos):** Se o tema da carta coincide perfeitamente com a atmosfera do jogo (ex: Safado/Romântico).
* **$W_{\text{fase}}$ (+60 pontos):** Se o objetivo dramático invisível (ex: `ELEVAR_SENSUALIDADE`) é atendido pelo conteúdo tático da carta.
* **$W_{\text{intensidade\_soberana}}$ (+65 pontos):** Se o nível de intensidade da carta corresponde exatamente ao nível configurado no setup ou atualizado pelo diretor.

---

## 4. MAPEAMENTO DAS SAÍDAS (OUTPUTS RENDERIZADOS)

Após escolher a carta com a maior pontuação ponderada, o motor realiza as seguintes tarefas finais:

1. **Ajuste de Tom do Narrador:** O `UniversalGameDirector` sincroniza a voz textual do Game Master virtual para refletir o estado emocional medido (ex: em momentos de alta vergonha, o narrador adota um tom acolhedor e leve; em momentos competitivos, assume uma postura instigadora e misteriosa).
2. **Formatação de Placeholders de Nomes:** Substitui chaves internas pelos nomes dos jogadores escolhidos, garantindo o protagonismo.
3. **Instanciação na UI:** Envia o resultado formatado e limpo para o `MechanicsEngine` renderizar na interface Jetpack Compose, decorado com as cores e vibrações visuais adequadas ao nível de adrenalina da rodada.
