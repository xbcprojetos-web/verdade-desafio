# SEARCH_ENGINE (Busca Universal e Filtros)

Este documento detalha o funcionamento técnico do mecanismo de busca inteligente unificada e filtragem reativa implementado na tela Explorar do Duo Connect.

## Arquitetura da Busca
A busca universal foi projetada para ir além de uma busca simples por correspondência de título de jogo. Ela realiza varredura simultânea em múltiplos campos das estruturas de dados.

### Campos Varridos
Cada consulta de texto (`searchQuery`) é formatada e comparada (case-insensitive) contra:
1. **Título (`title`)**
2. **Descrição (`description`)**
3. **Categoria (`category`)**
4. **Tag do Item (`tag`)**
5. **Tipo de Conteúdo (`type.name`)**

### Lógica de Mistura de Resultados
Se o usuário pesquisa termos associados a uma categoria ou tema, o motor mescla os resultados de todos os tipos disponíveis.

**Exemplo Prático**:
- **Termo pesquisado**: `"Noite"`
- **Resultados Retornados**:
  - *Jornada*: "Esquentar a Noite" (Experiência)
  - *Jogo*: "Cartas Secretas" (com menção a noites no texto)
  - *Coleção*: "Antes de Dormir" (Tag/Tema)

## Otimização de Desempenho
A filtragem e cálculo de resultados é calculada através do wrapper `derivedStateOf` do Jetpack Compose:
```kotlin
val searchResults by remember(searchQuery) {
    derivedStateOf {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val q = searchQuery.trim().lowercase()
            LivingCatalog.items.filter { item ->
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.tag.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.type.name.lowercase().contains(q)
            }
        }
    }
}
```
Isso garante que a busca não induza recomposições redundantes e pesadas do loop da `LazyColumn`, mantendo a rolagem da lista a 60 FPS estáveis mesmo em dispositivos modestos.

## Sistema de Filtros (Chips)
A barra horizontal de Chips filtra dinamicamente a `LazyColumn`:
- **Todos**: Mostra todas as seções unificadas sequencialmente.
- **Jogos**, **Experiências**, **Packs**, **Coleções**: Filtram e exibem especificamente a categoria selecionada.
- **Premium**: Exibe conteúdos VIP do catálogo.
- **Novidades**: Lista as novas experiências recém-adicionadas.
- **Favoritos**: Exibe os itens marcados pelo usuário.
