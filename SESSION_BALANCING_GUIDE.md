# SESSION BALANCING GUIDE (GUIA DE BALANCEAMENTO DE SESSÃO)
## "Verdade ou Desafio Extremo" — Duo Connect Design System (EDS-X)

O equilíbrio perfeito entre a diversão provocativa, a tensão lúdica e o romance íntimo é o que torna o jogo uma experiência premium fluida. Este documento orienta as regras matemáticas de equilíbrio de conteúdo aplicadas pelo motor do EDS-X durante as partidas.

---

## 1. DISTRIBUIÇÃO PROBABILÍSTICA POR NÍVEL DE INTENSIDADE

A seleção de categorias de rodada não é fixa. Ela segue pesos dinâmicos que variam dependendo da intensidade máxima configurada na sessão:

| Categoria | Nível 1 (Leve) | Nível 2 (Moderado) | Nível 3 (Provocativo) | Nível 4 (Ousado) | Nível 5 (Extremo) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Pergunta (Verdade)** | 70% | 50% | 40% | 25% | 20% |
| **Desafio (Físico)** | 20% | 35% | 40% | 50% | 50% |
| **Caos (Aposta / Castigo)**| — | — | — | 15% | 20% |
| **Carta Especial / Power** | — | — | 10% | — | — |
| **Eventos Sociais/Humor** | 10% | 15% | 10% | 10% | 10% |

---

## 2. REGRAS DE ANTI-REPETIÇÃO E MEMÓRIA DE SESSÃO

Para evitar a quebra de imersão de "jogar a mesma coisa duas vezes", o sistema utiliza uma memória buffer ativa estruturada:

### A. Memória de Histórico Recente
*   **Buffer de Desafios:** Armazena os últimos 20 cartões sorteados. Qualquer cartão que esteja nessa fila recebe um redutor exponencial de pontuação (-85 pontos), o que o torna estatisticamente impossível de ser re-selecionado a menos que a biblioteca inteira tenha se esgotado.
*   **Buffer de Categorias:** Armazena os últimos 8 tipos de categorias de rodada. Impede que a mesma categoria apareça por 3 rodadas seguidas, subtraindo 12 pontos por recorrência contínua.
*   **Evitação de Jogador Consecutivo:** O jogador que realizou a última ação recebe uma penalidade multiplicadora de `0.05f` em sua probabilidade de seleção no próximo turno. O sistema ativamente impulsiona jogadores menos frequentes para equilibrar o protagonismo da noite.

### B. Memória Psicológica de Modo de Jogo
*   **MODO CASAL (Sintonia Íntima):** Prioriza o afeto emocional, olhares cúmplices, vulnerabilidade partilhada, sussurros e conexões românticas. Desafios públicos ou competitivos de barulho são descartados.
*   **MODO GRUPO (Social e Caótico):** Prioriza risos fáceis, rivalidades pontuadas, piadas e micos, desafios compartilhados e interações cooperativas. O clima sensual íntimo é suavizado para evitar desconforto.
