# GAMEPLAY ATTENTION AUDIT
## Auditoria de Fluxo Contínuo e Direção de Cena (LGD)

Este documento apresenta a auditoria técnica da experiência de jogo da plataforma Duo Connect sob os critérios de apresentação contínua, consistência de animação e integração de Sound Hooks da Etapa 25 (Live Gameplay Director).

---

## 1. OBJETIVO DA AUDITORIA

Garantir que as mecânicas de jogo (especialmente no jogo central, **Verdade ou Desafio Extremo**) sigam uma transição cinematográfica sem saltos visuais ou quebras de imersão que façam o jogador se sentir navegando por "telas separadas".

---

## 2. MAPEAMENTO DO FLUXO DE CENA CONTÍNUA

Abaixo está o mapeamento de como a máquina de estados unificada transita sem recarregar a tela:

```
[WAITING_ROUND] ──(Preparar)──> [SELECTING_PLAYER] ──(Spin/Girar)──> [PLAYER_REVEAL]
                                                                        │
[PLAYER_CONFIRMATION] <──(Auto-transição após 3s)── [GAME_MASTER_INTRO] ┘
       │
[CONTENT_SELECTION] ──(Diretor de Conteúdo)──> [CONTENT_PRESENTATION] ──> [PLAYER_ACTION]
                                                                                │
[ROUND_SUMMARY] <──(Aprovação de Recompensa/Prenda)── [RESULT_PROCESSING] <─────┘
```

### Análise dos Pontos de Transição Críticos:
1.  **Transição da Roleta para Revelação:**
    *   *Status:* **Aprovado**. Quando a roleta para de girar, o estado muda instantaneamente para `PLAYER_REVEAL` acionando animações suaves de fade e redimensionamento sem alterar o fundo gradiente dinâmico.
2.  **Transição de Revelação para o Game Master:**
    *   *Status:* **Aprovado**. Introduzido uma transição automática com delay de $3.0$ segundos no ciclo de vida Compose. O jogador não precisa clicar para avançar o ritmo visual básico, gerando um efeito de fluxo automatizado de filme.
3.  **Transição de Introdução para Confirmação:**
    *   *Status:* **Aprovado**. Nova transição automática após $4.0$ segundos mantém o ritmo engajado, alertando os jogadores sobre o controle de privacidade sem cliques redundantes.

---

## 3. AUDITORIA DE SOUND HOOKS (PONTOS DE ÁUDIO OFICIAIS)

Os gatilhos oficiais de áudio foram devidamente incorporados no motor de jogo (`MechanicsEngine.kt` e `LiveGameplayDirector.kt`), de modo que possam ser conectados à biblioteca de áudio final sem nenhuma alteração estrutural no núcleo da engine:

| Sound Hook Enum | Localização no Código | Evento de Disparo |
| :--- | :--- | :--- |
| `WheelStart` | `MechanicsEngine.kt` (No clique do botão central) | Início do giro da Roleta Cósmica |
| `WheelStop` | `MechanicsEngine.kt` (Ao fim do laço de interpolação) | Parada completa da roleta física |
| `PlayerSelected` | `MechanicsEngine.kt` (Imediatamente após parar) | Jogador e alvo definidos com precisão |
| `ClimaxReached` | `MechanicsEngine.kt` (Ao adicionar tensão cumulativa) | Nível de tensão corporal cruza o limite de 70% |
| `SceneStarted` | `LiveGameplayDirector.kt` | Ativação de um novo estado cinematográfico |
| `ChallengeShown` | `MechanicsEngine.kt` | Carta de desafio animada sobe à tela |
| `Reward` | `MechanicsEngine.kt` | XP ou prestígio atribuído ao jogador ativo |
| `Punishment` | `MechanicsEngine.kt` | Ativação do motor de punição por desistência |
| `SessionFinished` | `MechanicsEngine.kt` | Conclusão e navegação para tela de fechamento |

---

## 4. VERIFICAÇÃO DE EDGE-TO-EDGE E SEGURANÇA VISUAL

*   **Uso de Edge-to-Edge:** O sistema de iluminação emocional e partículas vivas flui abaixo das barras de navegação e status, gerando um preenchimento total e imersivo ("full bleed").
*   **Touch Targets:** Todos os botões centrais e interativos das cartas mantêm o tamanho recomendado de no mínimo `48dp`, garantindo excelente usabilidade física e conformidade de acessibilidade.
