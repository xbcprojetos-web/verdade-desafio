# ATTENTION ARCHITECTURE BIBLE (AAB)
## Diretrizes de Foco Dinâmico e Apresentação Contínua (LGD)

Este documento estabelece as regras oficiais da **Arquitetura de Atenção** e do **Live Gameplay Director (LGD)** na plataforma Duo Connect, com o objetivo de eliminar a percepção de telas fragmentadas e unificar a partida em uma única sequência cinematográfica contínua.

---

## 1. O CONCEITO DE "CENA ÚNICA"

Em um produto premium, o usuário não deve experimentar a transição como uma troca abrupta de layouts. A interface do jogo deve ser percebida como uma **Experiência Evolutiva Síncrona**.

```
[Seleção de Jogador] ──(Foco na Roleta)──> [Game Master Intro] ──(Holograma Ativo)──> [Desafio] ──(Carta Elevada)
```

Toda a dinâmica ocorre sob a mesma cena base, onde apenas os elementos sobem de prioridade visual, entram, focam, desfocam ou saem seguindo tempos pré-estabelecidos.

---

## 2. CAMERA FOCUS SYSTEM (FOCALIZAÇÃO DINÂMICA)

A "câmera virtual" da interface se reajusta para guiar o olhar do participante aos elementos críticos em tempo real:

*   **Roleta Girando:** Reduz a opacidade de todo o HUD periférico e do plano de fundo para $40\%$. O foco de iluminação converge em um feixe de luz quente sobre a roleta.
*   **Roleta Parada:** Zoom animado no jogador selecionado ($Zoom = 1.05$), enquanto a roleta suaviza para segundo plano.
*   **Mestre do Jogo AI Ativo:** Um halo pulsante em torno do avatar do holograma do Game Master se acende com opacidade $100\%$.
*   **Apresentação de Carta:** A carta de desafio surge com elevação tonal e sobreposição de sombra tridimensional no centro absoluto, desfocando o fundo em $12dp$.

---

## 3. ENGINE DE PRIORIDADE VISUAL (VISUAL PRIORITY ENGINE)

Para evitar disputas visuais e garantir harmonia na renderização, a interface obedece a uma árvore rígida de prioridades de renderização (Z-Index):

| Nível de Prioridade | Componente Visual | Papel na Atenção |
| :--- | :--- | :--- |
| **Prioridade 100** | Feedbacks de Toque e Overlays | Confirmação imediata e interações críticas de emergência |
| **Prioridade 90** | Carta de Desafio & Timer | Foco de ação tática ativa |
| **Prioridade 80** | Objeto Interativo Principal (Roleta) | Centro mecânico do turno |
| **Prioridade 50** | Holograma do Game Master (Narrador) | Ambientação de contexto e provocações |
| **Prioridade 30** | HUD Geral (Pontuações, Rodada, Status) | Informações periféricas e controle tático persistente |
| **Prioridade 20** | Partículas Vivas & Atmosfera FX | Movimento contínuo e orgânico na interface |
| **Prioridade 10** | Plano de Fundo Atmosférico | Iluminação emocional e cor da rodada |

---

## 4. O SISTEMA DE CAMADAS (LAYER SYSTEM)

A tela é dividida em sete camadas desacopladas que operam de forma assíncrona, porém coordenadas:

1.  **Layer 1 (Background Atmosférico):** Gradientes de cor dinâmica e auras radiais de iluminação emocional.
2.  **Layer 2 (Partículas Vivas):** Poeira cósmica flutuante e brilhos discretos que mantém o aplicativo "respirando" mesmo em estados estáticos.
3.  **Layer 3 (Objeto Principal):** O centro mecânico (ex: Roleta Cósmica ou deck de cartas).
4.  **Layer 4 (Narrador):** O avatar holográfico do Game Master AI e caixas de diálogo narrativo.
5.  **Layer 5 (HUD):** Placar de XP, indicador de progresso e informações de conexão da partida.
6.  **Layer 6 (Efeitos de Entrada/Saída):** Filtros de blur, flashes de luz adaptativos e vibração visual suave.
7.  **Layer 7 (Feedback de Ação):** Diálogos de conclusão de desafio e recompensas conquistadas.

---

## 5. MOTION DIRECTOR: PARÂMETROS OFICIAIS DE ANIMAÇÃO

Todas as transições da plataforma obedecem a uma cadência matemática unificada para garantir consistência estética:

*   **Tempo de Entrada (Entrada Geral):** $350ms$ (Curva `FastOutSlowInEasing`).
*   **Tempo de Saída (Saída de Elementos):** $280ms$ (Curva `FastOutSlowInEasing`).
*   **Dissolução Suave (Fade Out/In):** $222ms$ (Curva `LinearEasing`).
*   **Efeito Zoom Cinematográfico:** $400ms$ (Aceleração elástica suave).
*   **Glow Pulsante (Aura do Cristal):** Ciclo contínuo de $1200ms$ (`RepeatMode.Reverse`).
*   **Pulsação de Atenção (Tensão):** Ciclo contínuo de $1500ms$ para elementos de clímax corporal.

---

## 6. ILUMINAÇÃO EMOCIONAL (EMOTIONAL LIGHTING)

A iluminação de fundo reflete o estado psicológico e a intensidade da partida:

*   **Modo Romântico / Intimidade:** Luz quente e aconchegante (`Color(0xFFE91E63)`).
*   **Caos / Rodada Especial:** Roxo elétrico e néon profundo (`Color(0xFF9C27B0)`).
*   **Competição / Tática:** Azul gelo e turquesa tecnológico (`Color(0xFF00E5FF)`).
*   **Alta Tensão / Clímax Corporal:** Crimson vivo e sombras pretas (`Color(0xFFFF1744)`).
*   **Relaxamento / Inicial:** Lavanda suave e azul escuro (`Color(0xFFB39DDB)`).

---

## 7. AMBIENTAL FX: DETALHES VIVOS E ORGÂNICOS

Para garantir uma interface orgânica, implementamos a poeira cósmica (`AmbientFX`) na qual 25 partículas flutuantes sobem pela tela de forma contínua em velocidade e opacidade variantes, respondendo à cor de iluminação do clima da partida. Isso garante que a tela nunca pareça morta ou congelada.
