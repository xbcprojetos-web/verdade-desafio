# GAME HUD STANDARD (Padronização do HUD dos Jogos)

Este documento dita a estrutura visual obrigatória e padronizada que envolve a renderização de qualquer jogo na Plataforma Experience First. Nenhum jogo poderá implementar um HUD exclusivo isolado da plataforma.

---

## 1. Estrutura de Layout do HUD

A tela do jogo ativo deve se integrar perfeitamente à área reservada da `JourneyScreen`, exibindo os seguintes componentes padrões organizados:

```
┌──────────────────────────────────────────────────────────┐
│  [X] Sair   📖 Capítulo 2 de 3 • Conexão   [❤️ 120 XP]   │  <- Cabeçalho Padrão
├──────────────────────────────────────────────────────────┤
│  ■■■■■■■■■■■■■■■■■■■□□□□□□□□□□□□□□□□□□□□ [55%]           │  <- Barra de Progresso
├──────────────────────────────────────────────────────────┤
│                                                          │
│                                                          │
│                 ÁREA DE GAMEPLAY DO JOGO                 │  <- Viewport Desacoplado
│                                                          │
│                                                          │
├──────────────────────────────────────────────────────────┤
│  ✨ Mood: Conectar                  ⏳ Tempo: 12 min     │  <- Rodapé & Indicador de Humor
└──────────────────────────────────────────────────────────┘
```

---

## 2. Elementos Obrigatórios

1.  **Cabeçalho Unificado:** Contém o título do capítulo corrente e seu progresso na jornada linear de atividades (Ex: `"Capítulo 1 de 3"`).
2.  **Barra de Progresso Linear:** Grita visualmente o progresso estimado da dinâmica em andamento, alimentado por chamadas do método `emitProgress()`.
3.  **Indicador de Humor (Mood):** Exibe o `MoodType` calibrado pelo casal, alterando automaticamente a cor primária de destaque de acordo com a paleta abaixo.
4.  **Botão de Saída Oficial:** Um botão visível (geralmente posicionado no canto superior esquerdo ou no rodapé do controlador) que abre o diálogo de confirmação para abortar a jornada com segurança.
5.  **Sistema Único de Animações:** Utiliza as animações de transição suave do Jetpack Compose (tais como `AnimatedContent` ou `fadeIn`/`fadeOut`) para evitar cortes ou piscadas brutas ao trocar de cartas ou perguntas.

---

## 3. Paleta Visual Baseada em `MoodType`

O HUD e os elementos decorativos do jogo devem adotar dinamicamente os valores de cor especificados pelo `MoodType` da sessão ativa:

*   **`Connect` / `DeepTalk`:** Cores baseadas em verdes azulados e azuis calmos (`#009688` / Teal). Estimulam a conversa aberta e o relaxamento.
*   **`Romance`:** Cores baseadas em rosas e magentas quentes (`#E91E63` / Rose). Foco em sentimentos e afeto.
*   **`Sensual` / `BDSM` / `Fantasy`:** Cores baseadas em tons de roxo profundo e violetas (`#9C27B0` / Purple). Foco em paixão e intimidade física.
*   **`Funny` / `Party`:** Cores baseadas em cianos elétricos e amarelos vibrantes (`#00E5FF` / Cyan). Estimulam risos e dinâmicas leves.
