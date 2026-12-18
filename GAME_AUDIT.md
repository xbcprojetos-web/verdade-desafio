# GAME AUDIT
> "Análise detalhada de compatibilidade dos minijogos com a plataforma adaptativa."

---

## 1. Jogos Atuais no Sistema
- **Verdade ou Desafio**: O principal minijogo de cartas.
- **Never Have I Ever (Eu Nunca)**: Dinâmica de revelação e descontração.
- **Desire Auction (Leilão de Desejos)**: Interações baseadas em apostas românticas de casal.
- **Fantasy Power**: Exploração de intimidade emocional e fantasias.

## 2. Pontos de Atrito e Vulnerabilidades Legadas
- **Verdade ou Desafio**:
  - *Problema*: Ainda possui cartas geradas estaticamente que exigem toque físico ou supõem que existam exatamente duas pessoas fisicamente presentes.
  - *Mitigação Futura*: Adotar a Capability Matrix para filtrar ou reescrever cartas dinamicamente na renderização do HUD de jogo.
- **Leilão de Desejos & Fantasy Power**:
  - *Problema*: Estes dois modos quebram totalmente em sessões de grupo/festa devido ao teor extremamente íntimo/sensual.
  - *Mitigação Futura*: Ocultar completamente a inicialização dessas engines quando o `sessionMode` for `GROUP` ou `PARTY`.
