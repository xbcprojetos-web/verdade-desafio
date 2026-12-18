# Runtime Initialization — Inicialização de Motores

O ciclo de vida da tela de carregamento é sincronizado perfeitamente com os ciclos de processamento assíncronos do Android para garantir que, ao final da transição visual, todos os dados estejam carregados na memória de runtime de maneira sólida.

---

## 1. Ciclo de Vida da Inicialização
A orquestração de dados acontece de maneira síncrona com o ciclo de vida visual da Composable `ExperienceLoadingScreen`:

```
[Composition Start]
        ↓
  LaunchedEffect(Unit) ────> [Inicia Som Ambiente Futuro]
                             [Calcula Seed de Personalização]
                             [Busca Blueprint/Plan do ViewModel]
        ↓
  Loop de Narrativas ──────> [Transição de Mensagens (Fade In/Out)]
                             [Aguarda timer técnico / gatilho síncrono]
        ↓
[Loading Complete / Skip] ──> [Para Áudios]
                             [Inicializa com.example.domain.ExperienceJourneyEngine.startFirstChapter()]
                             [Transiciona Rota de Tela na MainActivity]
```

---

## 2. Pontos de Extensão para Áudio
Para preparar a arquitetura para futuras extensões sonoras imersivas de forma limpa, definimos a interface singleton `ExperienceLoadingAudioController` com três pontos de inserção cruciais:

```kotlin
object ExperienceLoadingAudioController {
    fun playAmbientSound() {
        // Ponto de extensão para som ambiente futuro
    }
    
    fun playEfx(soundId: String) {
        // Ponto de extensão para pequenos efeitos de transição futuros
    }
    
    fun playBackgroundMusic() {
        // Ponto de extensão para música de fundo futura
    }
    
    fun stopAll() {
        // Parar todos os áudios quando a tela sumir
    }
}
```

Essas funções são invocadas nativamente nos momentos chave da transição da tela, garantindo que o acoplamento de qualquer player de áudio futuro (como MediaPlayer ou ExoPlayer) requeira apenas a alteração desse objeto de controle, sem mexer no layout do Compose.
