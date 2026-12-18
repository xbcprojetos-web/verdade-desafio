# LIVING_CATALOG (Catálogo Vivo) - Duo Connect

Este documento detalha o subsistema `LivingCatalog` introduzido na Sprint 71. O `LivingCatalog` foi concebido para unificar e gerenciar todas as listagens disponíveis no ecossistema do Duo Connect.

## Filosofia
O Duo Connect evoluiu de um aplicativo de jogos individuais para uma **plataforma unificada de experiências** que hospeda jogos e dinâmicas interativas. A filosofia do catálogo vivo foca em:
1. **Descoberta Natural**: Todos os conteúdos (Jogos, Experiências, Packs, Coleções) devem estar expostos de maneira intuitiva e diretamente navegáveis, eliminando definitivamente telas intermediárias ou de agrupamento repetitivas (como a antiga tela que agrupava jogos repetidamente).
2. **Inexistência de Telas Bloqueantes**: O clique em um card inicia ou monta imediatamente a sessão do jogo ou experiência selecionada.
3. **Busca Universal**: Mecanismo inteligente capaz de mapear queries por texto em títulos, tags, descrições, categorias e modalidades corporais, mesclando os resultados em um feed único.

## Estrutura do Módulo (`LivingCatalog`)
O módulo está localizado em `com.example.domain.LivingCatalog` e gerencia:
- **Catálogo de Conteúdos**: Listas contínuas de instâncias de `CatalogItem`.
- **Favoritos (In-Memory persistidos reativamente)**: Estado mutável de IDs favoritos.
- **Histórico Recente**: Fila FIFO de atividades recentemente utilizadas para engajamento contínuo.
- **Mecanismos de Inicialização Rápida**: Inicialização programática de sessões completas do `GameSession` do Duo Connect diretamente a partir do catálogo.

## Modelo de Dados (`CatalogItem`)
```kotlin
data class CatalogItem(
    val id: String,
    val type: CatalogType, // JOGO, EXPERIENCIA, PACK, COLECAO
    val title: String,
    val description: String,
    val tag: String,
    val icon: String,
    val category: String,
    val premium: Boolean = false,
    val isNew: Boolean = false
)
```
