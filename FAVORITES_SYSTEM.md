# FAVORITES_SYSTEM (Sistema de Favoritos)

Este documento documenta o mecanismo reativo de favoritação de jogos e experiências na aba Explorar do Duo Connect.

## Arquitetura de Estado
O estado de favoritos é centralizado em `LivingCatalog` utilizando as estruturas reativas nativas do Jetpack Compose para garantir atualização instantânea da interface visual (síncrona) após a interação de toque.

### Estrutura em `LivingCatalog`
```kotlin
// Lista mutável que emite notificações de recomposição síncronas
val favoriteIds = mutableStateListOf<String>("truth_or_dare_extreme", "exp_reconexao")

fun toggleFavorite(id: String) {
    if (favoriteIds.contains(id)) {
        favoriteIds.remove(id)
    } else {
        favoriteIds.add(id)
    }
}
```

## Renderização e Feedback na UI
1. **Ícone Indicador**: Cada item de card na listagem exibe um botão de estrela no canto direito.
   - Favoritado: Estrela preenchida na cor dourada (`GoldAccent` / `#F59E0B`).
   - Não favoritado: Estrela vazia em tom translúcido suave (`Color.White.copy(0.3f)`).
2. **Seção Automática**: Quando o casal possui itens favoritos, uma seção especial intitulada **Meus Favoritos** é injetada no topo da tela (abaixo dos chips de filtro), reforçando o pertencimento e dando acesso rápido às dinâmicas mais amadas do casal.
3. **Filtro Dedicado**: Ao selecionar o chip "Favoritos", a tela exibe exclusivamente os itens favoritos em uma visualização limpa e focada.
