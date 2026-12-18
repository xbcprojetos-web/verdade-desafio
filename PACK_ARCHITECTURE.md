# PACK ARCHITECTURE
> "Modelagem estrutural de bibliotecas temáticas baseadas em contexto humano."

---

## 1. Do Jogo para a Plataforma
Na arquitetura antiga, os pacotes de conteúdo pertenciam de forma rígida ao minijogo (Ex: *"Pack Picante do Verdade ou Desafio"*).
A partir da V5, os pacotes pertencem de forma soberana à plataforma inteira. Quando o usuário inicia uma sessão, os pacotes ativos são sintonizados com base no `SessionContext`:

- **Casal (Presencial)**:
  - *Pack Conexão Íntima*: Sintonia romântica e de convivência profunda.
  - *Pack Desejos Picantes*: Provocações sensuais e leilões de desejos.
  - *Pack Encontro Casual*: Cartas leves para noites descontraídas a dois.

- **Grupo (Amigos)**:
  - *Pack Party Games*: Atividades e desafios sociais de alta energia.
  - *Pack Quebra-gelo*: Perguntas hilárias para integrar a galera.
  - *Pack Competição*: Dinâmicas de apostas, risadas e pontuação coletiva.

- **À Distância (Virtual)**:
  - *Pack Sintonia Virtual*: Perguntas e dinâmicas profundas para casais remotos.
  - *Pack Papo Sincronizado*: Cartas de conexão adaptadas para áudio/vídeo.
  - *Pack Desafios Virtuais*: Ações criativas adaptáveis à chamada de vídeo.

## 2. Estrutura de Exibição
O carrossel de pacotes ativos na `HomeV5Screen` lê este mapeamento diretamente e exibe uma lista de pacotes contextuais ativos usando um componente `LazyRow`, dando clareza visual instantânea de qual biblioteca de cartas e desafios está em execução.
