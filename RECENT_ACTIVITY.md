# RECENT_ACTIVITY (Histórico de Atividade Recente)

Este documento detalha o sistema de rastreamento de uso recente para jogos e jornadas na aba Explorar.

## Motivação e Filosofia
Em plataformas com múltiplos conteúdos, os usuários tendem a revisitar suas experiências mais marcantes de forma frequente. Forçar o usuário a procurar na barra de busca ou percorrer categorias para encontrar o que jogou na noite anterior prejudica o engajamento. O carrossel de **Usados Recentemente** serve como um atalho dinâmico para reengajamento sem cliques extras.

## Mecanismo FIFO (First-In, First-Out)
O histórico recente é mantido como uma fila ordenada de capacidade máxima de até 8 itens.

### Lógica de Inserção em `LivingCatalog`
```kotlin
val recentIds = mutableStateListOf<String>("never_have_i_ever", "exp_esquentar")

fun addRecent(id: String) {
    recentIds.remove(id) // Evita duplicados na lista
    recentIds.add(0, id) // Insere no topo da pilha
    if (recentIds.size > 8) {
        recentIds.removeAt(recentIds.size - 1) // Remove o mais antigo (estouro de fila)
    }
}
```

## Exposição na UI
- O carrossel é renderizado horizontalmente utilizando um `LazyRow` leve.
- Cada card exibe o ícone representativo (emoji) do jogo/jornada, seu título principal, sua breve descrição e uma tag indicadora destacando se trata de um **Jogo**, **Jornada** ou **Pack**.
- O clique em qualquer card do carrossel inicia o motor instantaneamente, redirecionando o usuário para a interface de jogo ativa.
- A seção é exibida de forma condicional: caso o usuário não possua nenhum item jogado no histórico (por exemplo, na primeira inicialização), ela é ocultada automaticamente para economizar negative space da interface.
