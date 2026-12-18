# 🔮 CINEMATIC GAMEPLAY BIBLE (CGF)
## Verdade ou Desafio: Conexões Reveladas

Este documento serve como a referência técnica e conceitual oficial para o **Cinematic Gameplay Framework (CGF)** implementado na camada de apresentação do jogo, elevando-o a um patamar premium de imersão e elegância visual, seguindo estritamente as diretrizes da **Product Experience Bible (PEB)**.

---

## 1. Filosofia de Design: A Regra do Iceberg 🧊
A interface oculta a complexidade sistêmica dos motores de IA e foca puramente no estado imediato do jogador. O jogador conhece apenas o próximo passo, reduzindo a carga cognitiva e aumentando a imersão emocional.

- **Foco Único:** Cada tela/estado renderiza apenas um protagonista visual principal.
- **HUD Adaptativo:** Desaparecimento total de menus permanentes, substituídos por transições contextualizadas e temporizadas.
- **Climatização Dinâmica:** A cor da atmosfera reage em tempo real à temperatura física e emocional do jogo.

---

## 2. Pilares Visuais & Mecânicos do CGF

### A. Climatização Atmosférica Dinâmica (Etapa 5)
O plano de fundo do jogo se transforma dinamicamente em uma pintura abstrata animada baseada nos seguintes níveis:
- **Evento de Caos Ativo:** Gradiente místico e venenoso em Violeta Tóxico (`0xFF1C062B`) e Verde Sombrio (`0xFF071911`).
- **Alta Tensão (>= 70%):** Vermelho Fogo Crimson (`0xFF2B020B`) e Escuridão Profunda (`0xFF080103`), transmitindo urgência e excitação física.
- **Média Tensão (>= 40%):** Violeta Magnético (`0xFF1B0324`) e Midnight Slate (`0xFF05010B`), gerando clima de mistério e cumplicidade.
- **Baixa Tensão / Social:** Azul Profundo Místico (`0xFF0F0B1C`) e Escuridão Velada (`0xFF030206`), induzindo conforto e segurança no início da partida.

### B. HUD Adaptativo & Redução de Ruído (Etapa 9)
Nenhum painel administrativo poluído é exibido permanentemente:
- **Painel de Rodada:** Desliza e surge elegantemente via `AnimatedVisibility` apenas por **2.5 segundos** durante as transições de estado para orientar os jogadores, desaparecendo em seguida.
- **Medidor de Clímax Corporal (Tensão):** Monitora a pulsação do jogo. Só aparece por **3.0 segundos** quando o nível de tensão se altera, garantindo que o foco principal permaneça na ação física e no diálogo dos participantes.

### C. Game Master como Personagem (Etapa 14)
O Mestre do Jogo abandona o formato de texto estático e assume uma identidade mística e ativa:
- **Holograma Pulsante:** Uma esfera mística (`🔮`) flutua com animações suaves de escala infinita, cercada por um gradiente radial roxo pulsante.
- **Balão de Fala Premium:** O texto gerado pela inteligência artificial é emoldurado por um cartão de alta fidelidade translúcido, focado na intimidade e mistério.

### D. Roleta Cósmica e Feedback Físico (Etapa 15)
O seletor de jogadores foi transformado em um artefato místico de rotação contínua e desaceleração orgânica cúbica (`1f - (1f - progress)^3`):
- **Feedback de Movimento:** Lâmpadas circulares ao redor da roleta piscam em sincronia dinâmica com a velocidade de rotação.
- **Giro Inteligente:** Determina com precisão cirúrgica de ângulos o jogador que pergunta (alvo) e o jogador que responde (destinatário).

---

## 3. Microinterações & Game Feel
- **Botões com Escopo Inteligente:** Todos os botões aparecem de forma contextualizada usando `AnimatedVisibility` para guiar o fluxo sem interrupções.
- **Ripples e Toques Físicos:** Controles e cartões possuem feedback tátil visual integrado ao material de design Material 3, garantindo reações instantâneas a cada interação.

Este framework garante um ritmo dinâmico, transformando o jogo casual em uma jornada imersiva de alta fidelidade e conectividade humana.
