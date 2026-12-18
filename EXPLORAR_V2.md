# EXPLORAR_V2 — Novo Fluxo do Usuário

Este documento descreve as atualizações de design, usabilidade e hierarquia visual introduzidas na aba **Explorar** da plataforma Duo Connect na versão 2.0 (Sprint 71).

## Hierarquia Visual da Tela
A tela `ExplorarScreen` foi reprojetada para organizar as seções verticalmente em uma estrutura clara e limpa:

1. **Cabeçalho Principal**:
   - Título: **Explorar Conexões**
   - Subtítulo: *"Descubra experiências, jogos, packs e novas formas de criar momentos inesquecíveis."*
2. **Busca Universal**:
   - Barra de busca translúcida com ícone de pesquisa destacado.
   - Respostas de busca unificadas em tempo real com tags coloridas por tipo de conteúdo.
3. **Filtros por Tipo de Item**:
   - Fileira horizontal de chips deslizáveis: `Todos`, `Jogos`, `Experiências`, `Packs`, `Coleções`, `Premium`, `Novidades` e `Favoritos`.
4. **Continuar Jogando**:
   - Se houver sessão em andamento ativa em `SessionConstitution`, um card no formato do Glassmorphism aparece em destaque para permitir a retomada instantânea do jogo com apenas 1 toque.
5. **Meus Favoritos**:
   - Seção automática exibindo os itens favoritos marcados com a estrela dourada pelo casal.
6. **Usados Recentemente**:
   - Carrossel horizontal das experiências e jogos mais recentes acessados, facilitando retorno rápido.
7. **Jogos em Destaque**:
   - Exposição imediata de todos os minijogos e dinâmicas da plataforma com lançamento imediato.
8. **Experiências e Jornadas Completas**:
   - Seção contendo as jornadas completas montadas pelo compositor inteligente.
9. **Coleções Temáticas**:
   - Fileiras horizontais no formato Netflix para navegação por temas (como Romance, Sensual, Conversas, etc.).
10. **Packs de Conteúdo**:
    - Listagem de pacotes específicos de perguntas e dinâmicas avançadas.
11. **Talvez Vocês Gostem (Recomendações da IA)**:
    - Três sugestões personalizadas no final da tela.

## Comportamento Interativo
- **Lançamento Direto**: Todo card possui uma ação direta. Clicar em um jogo inicializa o `GameSession` e roteia o usuário imediatamente para a tela `PERGUNTAS`, carregando o motor correspondente (`MechanicsEngine`, `NeverHaveIEverEngine`, etc.) sem fluxos intermediários burocráticos.
- **Favoritos Integrados**: Um botão de estrela (`⭐`) permite marcar ou desmarcar favoritos sem sair da tela, atualizando o estado visual de maneira síncrona.
- **Filtros Funcionais**: Clicar em um filtro oculta instantaneamente as demais categorias, otimizando o foco visual do usuário.
