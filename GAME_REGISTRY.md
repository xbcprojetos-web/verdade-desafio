# GAME_REGISTRY (Registro de Jogos)

Este documento registra as especificações técnicas, objetivos e enquadramentos dos minijogos e dinâmicas interativas suportados no Duo Connect.

## Relação de Jogos e Mecânicas

### 1. Verdade ou Desafio (`truth_or_dare_extreme`)
- **Tipo**: Roleta / Decisão Sorteada.
- **Objetivo**: Gire a roleta e realize desafios corporais progressivos ou responda a perguntas íntimas divididas por intensidade.
- **Diferencial**: Integrado com a IA do `ContentDirectorAI` para modular as perguntas com base na afinidade atual do casal.

### 2. Roda da Sintonia (`roda_sintonia`)
- **Tipo**: Roleta / Cooperativo.
- **Objetivo**: Conduzir sorteios leves de gestos, massagens ou declarações rápidas de afeto, promovendo contato físico suave.

### 3. Quem Conhece Melhor (`quem_conhece_melhor`)
- **Tipo**: Quiz / Competitivo-Cooperativo.
- **Objetivo**: Colocar o casal para responder perguntas mútuas e pontuar de acordo com a precisão com que conhecem as preferências um do outro.

### 4. Roleta do Amor (`roleta_amor`)
- **Tipo**: Roleta / Romance.
- **Objetivo**: Desafios físicos e declarações rápidas baseadas em sorteios com feedback sensorial para reacender carinho.

### 5. Cápsula do Tempo (`capsula_tempo`)
- **Tipo**: Especial / Reflexivo.
- **Objetivo**: Um espaço de escrita mútua onde o casal define promessas, metas e anotações carinhosas que serão reveladas apenas no futuro.

### 6. Cartas Secretas (`cartas_secretas`)
- **Tipo**: Cartas / Sensual.
- **Objetivo**: Cartas misteriosas com missões e segredos íntimos a serem cumpridos discretamente.

### 7. Desejos Ocultos (`desejos_ocultos`)
- **Tipo**: Especial / Intimidade.
- **Objetivo**: Uma dinâmica baseada em votação silenciosa de preferências físicas e fetiches para alinhar fantasias sem constrangimento.
- **Integração**: Conectada diretamente ao módulo da `Biblioteca de Intimidade`.

### 8. Entre Nós (`entre_nos`)
- **Tipo**: Quiz / Diálogo.
- **Objetivo**: Perguntas reflexivas sobre planos conjuntos, sentimentos íntimos e conexão mútua profunda.

### 9. Eu Nunca (`never_have_i_ever`)
- **Tipo**: Cartas / Revelações.
- **Objetivo**: Revelar limites e fetiches corporais com base no clássico jogo de perguntas e copos d'água virtuais.

### 10. Fantasia & Poder (`fantasy_power`)
- **Tipo**: Especial / RPG.
- **Objetivo**: Teatro de intimidade lúdico focado em fetiches teatrais e regras divertidas de consentimento mútuo.

### 11. Leilão de Desejos (`desire_auction`)
- **Tipo**: Especial / Estratégico.
- **Objetivo**: Apostar e negociar fantasias íntimas usando fichas virtuais em rodadas de total consentimento.

## Acoplamento com o `GameEngine`
Os jogos listados são registrados nativamente ou simulados através da inicialização de sessões válidas no singleton `GameEngine` da plataforma, aproveitando as classes `GamePlugin` para carregar as telas de jogo correspondentes.
