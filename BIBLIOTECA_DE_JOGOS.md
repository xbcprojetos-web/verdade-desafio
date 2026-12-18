# Biblioteca de Jogos Duo Connect: Proposta de Escalonamento e Organização
## Arquitetura de Exposição de Conteúdo para 10+ Jogos Concorrentes

---

### 1. O Desafio do Crescimento de Conteúdo
À medida que o Duo Connect deixa de ser um app de "Verdade ou Desafio" e se transforma em uma plataforma integrada, a seção de jogos deve se comportar como uma **galeria inteligente de descobertas**. Se apresentarmos 10 jogos listados sequencialmente em uma lista vertical simples, o usuário sofrerá de *fadiga de decisão*, diminuindo o uso do aplicativo.

Inspirados no design da *Netflix* e do *Spotify*, propomos uma arquitetura de biblioteca baseada em **Carrosséis Temáticos**, **Metadados Visuais de Rápido Escaneamento** e **Filtros Contextuais**.

---

### 2. Layout da Biblioteca: Carrosséis e Categorias Ativas

A biblioteca de jogos é dividida em seções horizontais (carrosséis) que mudam dinamicamente para manter o catálogo fresco e interessante:

#### A. Banner de Destaque (Hero Banner)
* **Objetivo:** Destacar o jogo recomendado da semana ou uma novidade recém-lançada.
* **UX:** Um banner largo com arte imersiva, estimativa de tempo e tag visual (ex: `"NOVO"`, `"POPULAR ENTRE CASAIS EM SINTONIA"`).

#### B. Carrossel: "Últimos Jogados & Seus Favoritos"
* **Objetivo:** Atalho de velocidade de acesso para os jogos prediletos do casal.
* **UX:** Miniaturas com barra de progresso (se for um jogo de campanha/perguntas continuadas) ou botão de repetição rápida em um clique.

#### C. Carrossel: "Escolha pelo Clima (Moods)"
* **Objetivo:** Entregar a experiência perfeita com base no estado emocional e na atmosfera do casal naquele momento.
  * 🧊 **Quebrar o Gelo (Icebreakers):** Jogos divertidos e leves para casais no início de relacionamento ou após um dia cansativo de trabalho.
  * 🗣️ **Conversa Profunda (Intimacy Spark):** Jogos para alinhar planos de vida e emoções de forma guiada.
  * 🔥 **Apimentar a Noite (Sensual Play):** Jogos com dinâmicas íntimas de provocação e sedução.

#### D. Carrossel: "Tempo de Jogo (Duração)"
* **Objetivo:** Ajustar o jogo ao tempo disponível.
  * ⏳ **Rápido (Até 5 minutos):** Ex: *Perguntas Relâmpago*, *Quem é mais provável*.
  * 🕒 **Imersivo (Mais de 20 minutos):** Ex: *Sessão de Verdade ou Desafio Completa*, *Leilão de Desejos*.

---

### 3. Filtros Rápidos (Smart Filtering)
No topo da biblioteca, teremos botões em estilo "pills" (pílulas de filtro) de seleção rápida:

```
[ Todos ]  [ Leves (Icebreakers) ]  [ Sensuais (Spicy) ]  [ Conversa ]  [ Desafios ]
```

---

### 4. Metadados Essenciais de Cada Card de Jogo (O que o usuário vê antes de clicar)
Cada card de jogo na biblioteca deve ser autoexplicativo, contendo:

1. **Título e Ilustração Hero:** Arte vibrante exclusiva do jogo que comunica visualmente a atmosfera.
2. **Tempo Estimado:** Ex: `⏱️ 10 - 15 min`.
3. **Complexidade / Nível de Intimidade:** Ex: `🔥 Moderado` ou `🌱 Conexão Emocional`.
4. **Indicação de Mecânica:** Ex: `🎲 Perguntas & Roleta` ou `🃏 Cartas & Desafios`.

---

### 5. Os 10 Jogos Planejados para a Plataforma Duo Connect

Para embasar a expansão do produto, sugerimos a inclusão das seguintes mecânicas na evolução da plataforma:

1. **Verdade ou Desafio (O Clássico):** O motor de engajamento atual refinado.
2. **Desejo em Leilão (Desire Auction):** Compra e venda de mimos e fetiches usando moedas do jogo.
3. **Nunca Fui (Never Have I Ever):** Quebrar tabus de maneira bem-humorada com dinâmica de rodadas.
4. **Quem é Mais Provável? (Most Likely To):** Alinhamento de percepção divertida de personalidade do parceiro.
5. **Cápsula do Tempo (Time Capsule):** Perguntas para registrar e reler daqui a 1 ano.
6. **Desafio de Elogios (Appreciation Bowl):** Dinâmica rápida de gratidão e validação diária.
7. **Batalha de Intimidade (Trivia do Amor):** Teste seus conhecimentos sobre as preferências exatas do seu parceiro.
8. **Mímica de Sentimentos (Emotional Charades):** Expressão física de emoções e brincadeiras táteis.
9. **Roleplay Facilitator:** Guias de improvisação leve para experimentar dinâmicas e fantasias secretas.
10. **Roleta da Paixão (Passion Wheel):** Desafios físicos rápidos baseados em áreas de toque e carinho.
