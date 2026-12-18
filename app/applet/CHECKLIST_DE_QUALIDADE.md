# CHECKLIST_DE_QUALIDADE.md — MANUAL DE CONTROLE DE QUALIDADE E CONFORMIDADE

Este guia de controle de qualidade atua como a barreira de segurança final para revisão manual ou automatizada de toda e qualquer carta gerada no ecossistema do jogo **Verdade ou Desafio Extremo**.

---

## 1. CHECKLIST DE ESTRUTURA E SINTAXE (NÍVEL DE CARTA INDIVIDUAL)

Toda e qualquer carta que fizer parte do lote deve atender obrigatoriamente aos 11 requisitos abaixo:

- [ ] **[ID_ÚNICO]** O ID está estruturado no formato oficial (ex: `TRUTH_0001`, `DARE_0001`, `EVENT_0001`) e não colide com nenhum ID já gravado na biblioteca histórica.
- [ ] **[SINTAXE_KOTLIN]** Se declarada como objeto `UniversalContentItem`, todas as vírgulas, parênteses e aspas estão devidamente fechados e compilam perfeitamente sem erros de sintaxe Kotlin.
- [ ] **[VARIÁVEIS_DINÂMICAS]** O texto utiliza corretamente as marcações de template do motor do jogo, escritas em letras maiúsculas e entre colchetes: `[PLAYER]` (obrigatoriamente presente) e `[TARGET]` (opcional, exigido caso a quantidade mínima de jogadores seja maior ou igual a 2).
- [ ] **[ORTOGRAFIA_E_TOM]** O texto apresenta escrita clara em língua portuguesa, ortografia perfeita, sem gírias que envelheçam mal o produto e com pontuação adequada (ex: perguntas terminando estritamente com ponto de interrogação `?`).
- [ ] **[COERÊNCIA_DE_CATEGORIA]** A classificação no campo `categoria` corresponde exatamente à dinâmica descrita no texto (ex: se o texto manda fazer flexões de braço, a categoria deve ser `Ação Física`, nunca `Pergunta` ou `Você Prefere`).
- [ ] **[FAIXA_DE_INTENSIDADE]** A intensidade numérica do campo `nivelIntensidade` está em conformidade direta com a classificação de exposição física ou emocional exigida na carta (valores de 1 a 5).
- [ ] **[INTERVALO_DE_JOGADORES]** O campo `quantidadeMinima` e `quantidadeMaxima` está em perfeita harmonia lógica (ex: `quantidadeMinima` sempre menor ou igual a `quantidadeMaxima`).
- [ ] **[SISTEMA_DE_TAGS]** A carta possui uma lista de strings no campo `tags` contendo termos-chave que descrevem a essência do desafio para alimentar os filtros contextuais de busca secundária do aplicativo (ex: `listOf("Abraço", "Romance")`).
- [ ] **[PROBABILIDADE_BASE]** O peso flutuante do campo `probabilidade` está configurado no intervalo matemático padrão de `0.1f` a `1.0f` para calibrar o balanceamento de chances de sorteio primário.
- [ ] **[DURAÇÃO_ESTIMADA]** O campo `tempoEstimado` (caso aplicável para desafios ou efeitos temporários) está mensurado em segundos de forma realista (ex: beber um gole de água = `10` segundos; mímica hilária = `60` segundos).

---

## 2. CHECKLIST DE SEGURANÇA, ÉTICA E CONSENTIMENTO

Nosso jogo adota os mais altos padrões de design seguro para interações sociais e físicas, visando criar um espaço onde todos os jogadores se sintam confortáveis para interagir livremente:

- [ ] **[CONSENTIMENTO_EXPLÍCITO]** Desafios físicos de alta intensidade (níveis 3, 4 e 5) não impõem toques invasivos indesejados. O motor do jogo utiliza uma mecânica de confirmação dupla pré-visualização, e o conteúdo das cartas deve descrever a ação de forma clara e opcional.
- [ ] **[CONFORMIDADE_NSFW]** Todas as cartas que envolvam atmosferas ousadas, sensuais ou adultas devem conter a flag `nsfw = true` ligada para estarem inacessíveis em sessões nas quais os filtros de proteção de conteúdo estejam ativados pelo administrador do grupo.
- [ ] **[PREVENÇÃO_DE_RISCO_FÍSICO]** Estão estritamente proibidos desafios que envolvam riscos físicos de lesão corporal de qualquer natureza, consumo compulsivo ou inseguro de líquidos ou alimentos, e qualquer situação de constrangimento público não-consensual agressivo.
- [ ] **[NEUTRALIDADE_DE_ORIENTAÇÃO]** As cartas românticas e sensuais são escritas de forma inclusiva e flexível, utilizando termos adaptáveis que garantem total compatibilidade para casais heteroafetivos, homoafetivos e configurações diversas de relacionamento sem constrangimento ou exclusão idiomática.

---

## 3. CHECKLIST DE EQUILÍBRIO DO LOTE COMPLETO (REVISÃO EM MASSA)

Antes de autorizar a compilação de um novo lote na biblioteca principal do projeto, verifique as seguintes métricas globais:

- [ ] **[SOMA_REVERSA]** A soma total das cartas geradas corresponde exatamente ao tamanho do lote planejado (no caso do Lote 001, o resultado da contagem deve ser estritamente igual a **500 cartas**).
- [ ] **[COBERTURA_DE_GARGALOS]** Foi realizada a varredura e confirmação de que nenhuma categoria, intensidade ou clima possui um pool de cartas zerado ou com menos de 10 alternativas na matriz integrada.
- [ ] **[AFERIÇÃO_DE_MONTE_CARLO]** O script de simulação foi executado com sucesso nas 10.000 partidas, registrando uma taxa de falha por falta de conteúdo (starvation) rigorosamente igual a **0.00%**.
- [ ] **[ASSINATURA_DE_INGESTÃO]** O arquivo `PADRAO_DE_HOMOLOGACAO.md` foi preenchido com as métricas reais coletadas no teste e assinado pelo robô de validação e direção do projeto.
