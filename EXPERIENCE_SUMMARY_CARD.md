# Card de Resumo Compacto (EXPERIENCE SUMMARY CARD)

Este documento estabelece o padrão visual e informacional do novo card de resumo da sessão, que reduziu o desperdício de espaço e unificou o layout.

---

## 1. O Desafio da Versão Anterior

No layout anterior da Sprint 75, as informações técnicas de planejamento ocupavam quase metade da área disponível no celular. Havia excesso de texto repetitivo e dados redundantes (como repetir explicitamente capítulos, sessões e jogos), o que criava uma barreira visual e obrigava o usuário a rolar a tela para alcançar o botão principal de play.

---

## 2. A Solução: Resumo de Concierge Compacto (Redução de 60%)

A nova versão apresenta um card limpo, espaçado e extremamente focado na antecipação emocional da noite:

*   **Abordagem Simples:** Exibição direta do objetivo em duas colunas organizadas.
*   **Aparência Estética:** Fundo translúcido com uma borda sutil, integrando-se organicamente ao design.
*   **Informações Não-Redundantes:** Focamos apenas nos quatro pilares mais importantes que preparam o casal mentalmente:
    -   **Objetivo:** Fortalecer a conexão.
    -   **Duração:** O tempo total que a noite irá durar (atualizado em tempo real com base no seletor do BottomSheet).
    -   **Experiência:** O título do jogo ou dinâmica selecionada no catálogo.
    -   **Adicionais:** Indicação amigável de que mais dinâmicas surpresas poderão ocorrer para instigar curiosidade.

---

## 3. Estrutura do Layout em Jetpack Compose

O layout utiliza uma estrutura de colunas e linhas leves com tipografia precisa:

```kotlin
Row(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.weight(1f)) {
        Text(text = "❤️ OBJETIVO:", fontSize = 10.sp, ...)
        Text(text = "Fortalecer a conexão", fontSize = 12.sp, ...)
    }
    Column(modifier = Modifier.weight(1f)) {
        Text(text = "⏱ DURAÇÃO PREVISTA:", fontSize = 10.sp, ...)
        Text(text = "$activeDuration minutos", fontSize = 12.sp, ...)
    }
}
```
Isso garante responsividade absoluta em qualquer resolução de tela (pequena ou grande).
