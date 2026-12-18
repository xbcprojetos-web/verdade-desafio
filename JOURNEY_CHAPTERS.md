# Journey Chapters

No novo motor de narrativa, toda experiência é dividida em **Capítulos Narrativos**. Em vez de o usuário lidar apenas com rodadas ou perguntas soltas, ele vivencia fases completas com objetivos sentimentais claros.

## 1. Definição do Capítulo
Cada capítulo é representado pela classe `JourneyChapter` contendo:
- **Título**: O nome que estabelece a vibe da fase (ex: *Capítulo 1: Recepção*, *Capítulo 2: Conversa*).
- **Descrição**: O objetivo afetivo a ser alcançado.
- **GameId**: A identificação do jogo que herda as regras nativas para essa fase específica.
- **IntroMessage**: A mensagem introdutória apresentada pelo Mestre da IA no início do capítulo.
- **TransitionMessage**: O texto acolhedor exibido no respiro de transição de fase.

## 2. Sequência de Capítulos Padrão (Vibe Sintonizada)
O Journey Engine formata automaticamente a sequência de acordo com a meta da experiência:

```
[Recepção] ➔ [Conversa] ➔ [Desafio Corporal] ➔ [Reflexão] ➔ [Registro]
```

1. **Recepção e Sintonia**: Preparação inicial, foco mútuo, quebra-gelo. Geralmente utiliza `roda_sintonia`.
2. **Conversa Conectiva**: Perguntas sinceras para aproximar as mentes. Geralmente utiliza `quem_conhece_melhor`.
3. **Desafio Físico Sutil**: Ativação corporal, riso e cumplicidade. Geralmente utiliza `truth_or_dare_extreme`.
4. **Reflexão Conjunta**: Expressão de carinho e escrita mútua. Geralmente utiliza `capsula_tempo`.

## 3. Modificadores Inteligentes de IA
A IA adapta os capítulos com base em:
- **Tempo Disponível**:
  - *Rápido (15 min)*: Reduz para apenas 2 capítulos focados (ex: Recepção + Desafio).
  - *Equilibrado (30 min)*: 3 capítulos profundos.
  - *Profundo (45+ min)*: 4 a 5 capítulos completos.
- **Fadiga Emocional**:
  - Se houver sobrecarga de diálogo, substitui dinamicamente dinâmicas intelectuais complexas por jogos físicos leves ou de humor rápidos como `never_have_i_ever`.
- **Modo de Participação**: Adapta a linguagem e os jogos sugeridos conforme a compatibilidade escolhida (veja `SESSION_FLOW.md`).
