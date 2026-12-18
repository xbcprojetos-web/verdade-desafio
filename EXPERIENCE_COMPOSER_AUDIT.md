# EXPERIENCE COMPOSER AUDIT
> "O maestro das jornadas — da recepção ao registro de memórias."

---

## 1. Funcionamento do Composer
O `ExperienceComposer` reside no domínio (`ExperienceComposer.kt`) e gera planos de experiência estruturados por etapas.

```kotlin
data class ExperiencePlan(
    val id: String,
    val title: String,
    val description: String,
    val phases: List<ExperiencePhase>,
    val durationMinutes: Int,
    val recommendedMood: MoodType
)
```

## 2. Jornada Modularizada de Etapas
Comprovamos que o Composer atende com sucesso às fases emocionais da experiência:
1. **Recepção (Boas-vindas)**: Sintoniza o clima e alinha as expectativas.
2. **Quebra-gelo**: Perguntas ou interações descontraídas para criar intimidade inicial.
3. **Sintonia (Conexão)**: Atividades centrais de jogo (Perguntas, Desafios, Leilão).
4. **Desafio Físico/Virtual**: HUD com instruções customizadas baseadas no contexto de distância.
5. **Registro de Memória**: Finalização com anotação pessoal de história e sentimentos para o Álbum / Linha do Tempo.

## 3. Avaliação de Dependências
O Composer consome o `SessionContext` de maneira soberana. Recomendações geradas a partir dele já herdam as restrições de privacidade e proximidade corretas.
