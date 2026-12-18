# BÍBLIA DE CRIAÇÃO DE CONTEÚDO (CONTENT_CREATION_BIBLE.md)

Este documento funciona como a Bíblia Editorial e Guia de Qualidade para todos os redatores, designers de narrativa e geradores de conteúdo do ecossistema do jogo. Ele padroniza a redação, o tom de voz, as restrições linguísticas e a parametrização de substituição de variáveis.

---

## 1. TOM DE VOZ E IDENTIDADE DA NARRATIVA

O jogo adota a persona do **"Mestre de Cerimônias Elegante e Ousado"** (The Master of Ceremonies). A escrita das cartas nunca deve soar robótica, genérica ou de baixo calão.

*   **Provocativo, porém Respeitoso:** O mestre desafia os limites do jogador com ironia refinada e inteligência social, sem nunca constranger ou soar agressivo.
*   **Imersivo e Cênico:** A linguagem deve pintar uma cena na imaginação do grupo, transformando ações simples em momentos teatrais dignos de riso ou expectativa.
*   **Inclusivo e Aberto:** A redação deve utilizar formas neutras e adaptáveis para que a dinâmica funcione perfeitamente para casais heterossexuais, LGBTQIA+, reuniões de amigos ou confraternizações descontraídas.

---

## 2. REGRAS GERAIS DE ESCRITA E VOCABULÁRIO

### Diretrizes de Comprimento e Fluidez
*   **Limite de Caracteres:** Máximo de 140 caracteres para perguntas e 180 caracteres para desafios físicos. O texto precisa ser compreendido instantaneamente em telas de dispositivos móveis.
*   **Frases Curtas e Ativas:** Priorizar verbos no imperativo (ex: "Sussurre", "Faça", "Revele", "Selecione") para iniciar as descrições, promovendo ação direta.

### Vocabulário Permitido vs. Banido

*   **Permitido (Elegante, Divertido, Provocante):** *Confissão, enigma, cúmplice, audácia, sussurrar, destino, teatro, segredo, mistério, chama, duelo.*
*   **Banido (Baixo Calão, Grosseiro, Constrangedor):** *Palavrões vulgares, termos excessivamente anatômicos de baixo calão, expressões humilhantes ou invasivas que firam a integridade física ou psicológica dos participantes.*

---

## 3. PADRÃO SINTÁTICO DE SUBSTITUIÇÃO DE VARIÁVEIS

O motor de formatação de strings do jogo identifica padrões de chaves fechadas para injetar os nomes dos participantes na rodada em tempo de execução de forma gramaticalmente correta.

### Chaves de Substituição Obrigatórias

*   `{active_player}`: O jogador da vez que deve realizar o desafio ou responder à pergunta.
*   `{target_player}`: O jogador co-adjuvante selecionado pelo sistema de afinidade/oposição para interagir com o jogador ativo.
*   `{all_players}`: Mensagem que engaja todos os membros do grupo de forma síncrona.
*   `{item_objeto}`: Injeção de adereço comum selecionado pelo sistema (ex: "uma caneta", "um guardanapo", "um copo").

### Exemplo de Template Válido:
> "{active_player} deve encarar {target_player} nos olhos por 30 segundos sem rir. Se falhar, {active_player} deve revelar o primeiro nome de um crush do passado."

---

## 4. PADRÕES E DINÂMICAS ESTRITAMENTE PROIBIDOS (REGRAS DE SEGURANÇA)

Para blindar o jogo contra problemas éticos, as seguintes dinâmicas de conteúdo são terminantemente proibidas de serem criadas ou integradas:

1.  **Segurança Física:** Desafios que envolvam ingestão forçada de substâncias nocivas, consumo excessivo de álcool como meta principal, ou acrobacias físicas perigosas que possam resultar em lesões.
2.  **Consentimento Absoluto (Fronteira Sensual):** Cartas de toque íntimo que não deem ao jogador ativo a alternativa de declinar por meio de uma rota de fuga de custo igualitário no jogo (como perder pontos ou cumprir um castigo humorístico).
3.  **Segredos de Terceiros:** Perguntas que induzam a revelação de segredos comprometedores ou íntimos de pessoas ausentes na partida que não possam se defender.
4.  **Assédio Moral ou Bullying:** Desafios que ridicularizem de forma humilhante um participante baseado em características físicas, mentais ou de credo.

---

## 5. TEMPLATE DE CRIAÇÃO COMPLETO (CHECKLIST DE QUALIDADE)

Antes de aprovar qualquer lote de novos conteúdos para a biblioteca principal, o lote deve receber selo de aprovação baseado no seguinte checklist:

*   [ ] O texto está escrito na perspectiva do Mestre de Cerimônias?
*   [ ] Utiliza verbos de ação direta no início da descrição?
*   [ ] Os marcadores `{active_player}` e `{target_player}` estão configurados e espaçados perfeitamente?
*   [ ] A classificação de `nivel_intensidade` condiz estritamente com o nível de audácia do conteúdo?
*   [ ] A carta passa no filtro de consentimento e integridade física/moral?
*   [ ] Possui menos de 180 caracteres para caber de forma elegante na interface móvel de Material Design 3?
*   [ ] Contém tags emocionais e psicológicas mapeadas com precisão para consumo do algoritmo?
