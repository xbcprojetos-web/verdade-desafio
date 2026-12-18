# Journey Timeline

A **Journey Timeline** é o indicador visual de progresso exibido no topo da tela durante toda a fase ativa de jogo. Ela comunica sutilmente o ritmo da sessão, fornecendo aos usuários uma estimativa clara do percurso sentimental.

## 1. Design Visual (●────○────○────○)
A linha do tempo adota um formato minimalista e fluído de pontos conectados:
- **Ponto Preenchido (●)**: Capítulos ou fases concluídas com sucesso.
- **Ponto Destacado (🔘)**: O capítulo ou fase que está sendo jogada no momento atual.
- **Ponto Vazio (○)**: Próximas etapas da jornada.

## 2. Implementação no Canvas Compose
Configurada de forma adaptativa no topo de `JourneyScreen.kt`, a timeline calcula a largura horizontal e distribui os nós de acordo com o total de capítulos gerados dinamicamente:

```kotlin
Row(
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically
) {
    chapters.forEachIndexed { idx, chapter ->
        TimelineNode(
            status = when {
                idx < currentIndex -> NodeStatus.COMPLETED
                idx == currentIndex -> NodeStatus.ACTIVE
                else -> NodeStatus.PENDING
            }
        )
        if (idx < chapters.size - 1) {
            TimelineLine(active = idx < currentIndex)
        }
    }
}
```
- A progressão traz previsibilidade sem quebrar a imersão cinematográfica do casal, unindo visualmente as fases em uma jornada coesa.
