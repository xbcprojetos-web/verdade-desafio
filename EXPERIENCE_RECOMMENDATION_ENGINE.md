# Experience Recommendation Engine: Especificação do Motor de Recomendações
## Arquitetura de IA Adaptativa, Modelagem de Pontuação e Redução de Fadiga de Conteúdo

---

### 1. Visão de Produto do Mecanismo de Recomendação
Na Plataforma V4, **o algoritmo nunca recomenda "jogos" de forma seca**. Ele recomenda **Sessões de Experiência Emocional**. 

A recomendação baseia-se em uma fórmula de ponderação dinâmica que cruza dados de contexto físico, limitações do relacionamento, momento do dia, histórico de interações e níveis de cansaço ou saturação de mecânicas do casal (fadiga de atenção).

---

### 2. A Fórmula Matemática de Pontuação de Experiência (Scoring Engine)

Cada Experiência disponível no catálogo do Duo Connect recebe uma pontuação de relevância em tempo real para o casal ativa. A experiência com maior pontuação é apresentada como a **"Recomendação Hero"** do dia na Home.

$$\text{Relevância} = (W_m \times S_m) + (W_c \times S_c) + (W_h \times S_h) + (W_t \times S_t) - F_{\text{fatiga}}$$

#### Onde:
* $S_m$ (**Mood Match Score**): Afinidade da experiência com o objetivo de humor declarado do usuário ou do casal na abertura do app (ex: se escolheram "Apimentar", jogos íntimos pontuam alto).
* $S_c$ (**Context Match Score**): Compatibilidade com o contexto humano atual (ex: se o contexto é "Casal Remoto", jogos presenciais recebem pontuação zero).
* $S_h$ (**History Relevance**): Pontuação baseada no histórico. Jogos nunca jogados ou jogados há muito tempo recebem bônus para estimular novidade.
* $S_t$ (**Temporal Match**): Relevância baseada no horário atual. Sessões rápidas pontuam alto de manhã; sessões profundas e intensas pontuam alto à noite.
* $F_{\text{fatiga}}$ (**Fatigue Penalty**): Fator de penalização se o casal jogou a mesma dinâmica repetidamente nos últimos dias, forçando a rotação de jogabilidade e mantendo o catálogo fresco.

---

### 3. Filtros Estritos de Segurança (Hard Constraints)
Antes de rodar a fórmula de pontuação, o recomendador aplica filtros que removem sumariamente qualquer conteúdo inadequado da lista:

1. **Filtro de Consentimento:** Se o casal configurou no onboarding que não deseja desafios do tipo "fetiche" ou "sensual extremo", esses baralhos são banidos de qualquer recomendação.
2. **Filtro Family-Friendly de Grupo:** Se o contexto ativo for `LOCAL_GROUP` ou `REMOTE_GROUP`, todo o conteúdo sensual ou íntimo de casal é excluído, impedindo constrangimentos sociais indesejados.
3. **Filtro de Tempo Disponível:** Se o usuário indica que tem apenas "5 minutos", o motor descarta automaticamente experiências de longa duração (como campanhas ou tabuleiros de alta imersão).

---

### 4. Exemplos de Recomendações Contextuais Práticas

* **Cenário A: Terça-feira às 08:30h da manhã**
  * **Contexto:** Casal remoto, pouco tempo disponível.
  * **Experiência Recomendada:** *"Café com Saudade"* — Uma sessão rápida de 3 minutos de perguntas de sintonia diária para começar o dia pensando um no outro.
* **Cenário B: Sexta-feira às 21:00h da noite**
  * **Contexto:** Casal presencial no sofá, tempo livre abundante, clima romântico/sensual selecionado.
  * **Experiência Recomendada:** *"Noite de Confissões"* — Uma sessão de 25 minutos combinando *Desejo em Leilão* com *Verdade ou Desafio - Edição Íntima*, conduzida pelo `ExperienceDirectorAI`.
* **Cenário C: Sábado às 16:00h da tarde**
  * **Contexto:** 6 amigos reunidos na sala física da casa.
  * **Experiência Recomendada:** *"Quebra-Gelo do Sábado"* — Uma sessão hilária de 20 minutos contendo *Quem é Mais Provável* e *Mímica de Amigos*, projetada para rodar com o celular no centro da mesa.
