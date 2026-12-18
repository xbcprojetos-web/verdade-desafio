# Experience Graph: O Sequenciador Dinâmico de Mecânicas de Jogo
## Estrutura de Fluxo do Motor de Transições de Conteúdo Duo Connect V4

---

### 1. O Conceito de Grafo de Experiência
Em vez de tratar os jogos como caminhos sem saída (onde o usuário inicia um jogo, joga e volta para a tela de catálogo), a Plataforma V4 trata os jogos como **Módulos de Entrega de Estímulos**. 

O **Experience Graph** é a especificação que governa como múltiplos jogos se encadeiam de forma transparente para construir um arco narrativo e emocional coeso.

---

### 2. Fluxograma 1: "Quero Conectar" (Arco de Conexão Emocional)
* **Objetivo:** Retirar o casal do silêncio ou da rotina exaustiva do dia a dia, guiando-os do papo leve ao alinhamento íntimo de vida.

```
[ INÍCIO ]
    │
    ▼ (Aquecimento)
[ JOGO: Café com Perguntas ] ──> 3 rodadas leves de quebra-gelo diário.
    │
    ▼ (Aprofundamento)
[ JOGO: Trivia do Amor ] ───────> Jogo rápido de adivinhar preferências mútuas.
    │
    ▼ (Conexão Profunda)
[ JOGO: Sintonia de Segredos ] ──> Perguntas reflexivas sobre sonhos e sentimentos.
    │
    ▼ (Consolidação)
[ TELA DE FECHAMENTO ] ─────────> Salva resoluções do casal e concede XP de cumplicidade.
```

---

### 3. Fluxograma 2: "Quero Apimentar" (Arco de Intimidade Física e Desejo)
* **Objetivo:** Elevar o clima e instigar a sensualidade de forma gradual, divertida e totalmente segura, mitigando a ansiedade de desempenho.

```
[ INÍCIO ]
    │
    ▼ (Descontração e Riso)
[ JOGO: Nunca Fui (Sensual) ] ──> Perguntas picantes divertidas com bebida ou pontos.
    │
    ▼ (Exploração Mútua)
[ JOGO: Desejo em Leilão ] ─────> Compra e venda de mimos físicos com moedas do jogo.
    │
    ▼ (Intensidade Máxima)
[ JOGO: Verdade ou Desafio ] ───> Desafios táteis e confissões sensuais audaciosas.
    │
    ▼ (Encerramento Seguro)
[ TELA DE FECHAMENTO ] ─────────> Desativa o jogo físico, foca em conexão de acolhimento.
```

---

### 4. Fluxograma 3: "Quero Festa" (Arco de Reunião e Grupo Presencial)
* **Objetivo:** Divertir grupos de casais ou amigos reunidos, garantindo inclusão e eliminando qualquer risco de constrangimento social.

```
[ INÍCIO ]
    │
    ▼ (Raciocínio Rápido e Gargalhadas)
[ JOGO: Quiz de Amigos ] ────────> Competição rápida de múltipla escolha por pontos.
    │
    ▼ (Interação Expressiva)
[ JOGO: Mímica Maluca ] ─────────> Um jogador do sofá gesticula para o grupo acertar.
    │
    ▼ (Provocações Leves)
[ JOGO: Quem é Mais Provável ] ──> Votação instantânea de "quem faria o quê".
    │
    ▼ (Comemoração e Pódio)
[ TELA DE FECHAMENTO ] ──────────> Placar final da noite, fotos e conquistas do grupo.
```

---

### 5. Mecânica de Transição (O Seamless Flow)
A transição entre os jogos do grafo é imperceptível para o casal. 
1. Ao concluir o bloco de conteúdo do *Jogo 1* (ex: 3 perguntas de aquecimento), o `ExperienceDirectorAI` exibe uma tela de transição suave com gradiente animado e uma frase de apoio: *"Vocês estão indo muito bem! Agora, que tal apostar alguns desejos?"*.
2. A tela do *Jogo 2* surge com uma transição suave de fade-in. Os nomes dos participantes e o estado do casal são herdados instantaneamente, sem exigir lobbies, seleções ou reinicializações.
3. O casal se sente em uma única jornada contínua de conexão, o que duplica o tempo de engajamento ativo no aplicativo.
