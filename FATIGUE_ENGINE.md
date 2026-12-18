# FATIGUE ENGINE
> "O regulador de homeostase emocional e equilíbrio de mecânicas"

---

## 1. Visão Geral
O **Fatigue Engine** foi projetado com um único objetivo: **evitar a repetição exaustiva de climas e mecânicas no Duo Connect**. Sessões humanas muito focadas no mesmo polo emocional tendem a saturar rapidamente os participantes. O Fatigue Engine analisa o histórico das últimas 3 sessões gravadas no banco de dados local e propõe contra-balanços ativos na orquestração atual.

---

## 2. Tipos de Sobrecarga Detectados
O motor rastreia ativamente cinco pilares de exaustão:

1. **ROMANCE_OVERLOAD (Excesso de Romance)**:
   - *Gatilho*: Últimas 3 sessões baseadas estritamente em conexão profunda ou romantismo.
   - *Ação*: Altera o humor sugerido para descontraído/engraçado (`Funny`), estimulando risadas e piadas internas para arejar a relação.
   
2. **BDSM_OVERLOAD (Excesso de Intensidade Sensual)**:
   - *Gatilho*: Últimas 2 sessões focadas no modo BDSM ou jogos de extrema sensualidade.
   - *Ação*: Recomenda adicionar etapas de conexão leve, diálogo afetivo (`Connect`) ou jogos de tabuleiro calmos para preservar a segurança emocional.

3. **DIALOGUE_OVERLOAD (Excesso de Diálogo)**:
   - *Gatilho*: Histórico recente contendo alto volume de perguntas reflexivas.
   - *Ação*: Altera a curadoria para dinâmicas de ação física rápida, trivia competitiva ou minijogos de sorte.

4. **DURATION_OVERLOAD (Fadiga de Tempo)**:
   - *Gatilho*: Sessões longas (superiores a 45 minutos) sequenciais.
   - *Ação*: Reduz de forma inteligente o tempo recomendado em 10 a 15 minutos, apresentando uma jornada "pocket" ultra-objetiva.

5. **COMPETITIVE_OVERLOAD (Excesso de Competição)**:
   - *Gatilho*: Muitas rodadas de disputa de pontos seguidas.
   - *Ação*: Modifica a dinâmica para modo colaborativo, onde os participantes pontuam juntos contra o tabuleiro.

---

## 3. Fluxo de Análise Matemática
O motor processa o histórico de forma síncrona dentro da pipeline do Orchestrator:

```
[Histórico de Sessões Recentes]
               │
               ▼
   [Varredura de Sobrecargas]
               │
   ┌───────────┼───────────┐
   ▼           ▼           ▼
[Romance?]  [BDSM?]   [Duração?]
   │           │           │
   └───────────┼───────────┘
               ▼
 [Geração de Proposta de Mitigação]
               │
               ├─► Proposta de Ajuste de Mood (Sugerido)
               └─► Proposta de Redução de Tempo (Sugerida)
```

Isso garante que cada nova noite com o Duo Connect seja única, surpreendente e perfeitamente equilibrada para o bem-estar do casal.
