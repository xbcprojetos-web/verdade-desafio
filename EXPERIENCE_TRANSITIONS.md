# Experience Transitions

No **Duo Connect**, as transições são parte integrante da narrativa e da preparação neurológica. Elas não servem apenas como "telas de carregamento", mas como pausas meditativas projetadas para acalmar a mente e focar a atenção do casal.

## 1. O Conceito de "Pausa Ativa"
- Quando um capítulo termina, o casal não é arremessado imediatamente para o próximo jogo.
- O aplicativo exibe uma tela de **Transição Glassmorphic** estilizada sobre o gradiente animado.
- Uma frase estética gerada pela IA propõe um pequeno exercício respiratório ou de toque sutil antes do prosseguimento (ex: *"Respirem juntos por 10 segundos antes do próximo passo."*).

## 2. Implementação Com Jetpack Compose
Utilizamos `AnimatedContent` do Compose para criar transições cinematográficas e suaves:

```kotlin
AnimatedContent(
    targetState = state.phase,
    transitionSpec = {
        fadeIn(animationSpec = tween(700)) togetherWith fadeOut(animationSpec = tween(500))
    }
) { phase ->
    when (phase) {
        JourneyPhase.PREPARATION -> PrepScreen(...)
        JourneyPhase.ACTIVE_CHAPTER -> GameScreen(...)
        JourneyPhase.TRANSITION -> TransitionOverlay(...)
        JourneyPhase.FINAL_SUMMARY -> FinalSummaryScreen(...)
        JourneyPhase.COMPLETED -> { /* Back */ }
    }
}
```

- **Fades Suaves**: O tempo de entrada (`700ms`) e saída (`500ms`) suaviza a alteração visual, reduzindo estímulos mecânicos ou bruscos.
- **Glassmorphism**: Desfoque de fundo (`blur`) com transparências brancas e bordas sutis estabelece a identidade visual "Premium" sem sobrecarregar a memória de vídeo.
