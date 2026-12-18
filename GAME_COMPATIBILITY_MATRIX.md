# GAME COMPATIBILITY MATRIX

Este documento define os critérios de acoplamento entre os tipos de jogos e os diferentes parâmetros de calibração configurados na plataforma pelos casais.

---

## 1. Tabela de Compatibilidade de Jogos por Parâmetros

| ID do Jogo | Nome do Jogo | Categoria | Moods Recomendados | Duração Recomendada (min) | Modos de Sessão Suportados |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `truth_or_dare_extreme` | Verdade ou Desafio Extremo | Roleta | `Sensual`, `BDSM`, `Fantasy` | 15 a 45 min | `LOCAL` (Compartilhado) / `REMOTE` |
| `never_have_i_ever` | Eu Nunca / Já Fiz | Cartas | `Connect`, `Funny`, `Party` | 10 a 30 min | `LOCAL` / `REMOTE` |
| `fantasy_power` | Fantasia & Poder | Especial | `Sensual`, `Fantasy` | 20 a 45 min | `LOCAL` (Compartilhado) |
| `desire_auction` | Leilão do Desejo | Especial | `Romance`, `Sensual` | 15 a 30 min | `LOCAL` (Compartilhado) |

---

## 2. Regras de Seleção Automatizada pelo PlatformOrchestrator

Para garantir a melhor experiência para os casais, o motor de calibração adota as seguintes regras de cruzamento:

1.  **Sessões à Distância (`REMOTE`):** Filtra e remove dinâmicas que dependem estritamente de contato físico pesado imediato (como algumas cartas mais intensas de `Fantasy & Power`). Substitui e prioriza jogos focados em comunicação aberta e perguntas de intimidade como `Eu Nunca` e `Verdade ou Desafio`.
2.  **Sessões Rápidas (15 minutos):** Reduz o número de capítulos na jornada para no máximo 2, selecionando dinâmicas rápidas com rodadas aceleradas e transições encurtadas.
3.  **Sessões de Desaceleração / Sono (`Bedtime Tranquility`):** Desativa jogos que estimulam alta excitação física ou risos estrondosos, substituindo-os por perguntas de gratidão, respiração guiada ou reflexão sobre o dia do casal.
