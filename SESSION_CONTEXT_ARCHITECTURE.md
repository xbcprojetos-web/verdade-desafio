# SESSION CONTEXT ARCHITECTURE — SPRINT 67
> "O Duo Connect não adapta apenas os jogos. Ele adapta a plataforma inteira."

---

## 1. Visão Geral e Filosofia do Produto

Anteriormente, o **Duo Connect** funcionava como um configurador ou catálogo técnico de jogos. O usuário precisava tomar múltiplas decisões sobre tempo, clima e contexto antes de poder acessar uma recomendação.

A **Sprint 67** introduz o conceito de **Sovereign Session Context**. A plataforma inteira passa a ser governada por um único estado mestre: o `SessionContext`. 

Antes de ver qualquer recomendação, o usuário passa por um **Discovery Flow** conversacional ("Como vocês querem jogar hoje?"), eliminando a carga cognitiva de formulários tradicionais e ativando um **Modo de Plataforma** coeso.

---

## 2. O Modelo de Dados Soberano

O modelo `SessionContext` reside na camada de domínio (`ExperienceDomain.kt`) e consolida todas as informações humanas, sociais e técnicas da sessão ativa:

```kotlin
data class SessionContext(
    val sessionMode: SessionMode,                 // LOCAL, REMOTE, GROUP
    val humanContext: HumanContext,               // LOCAL_COUPLE, REMOTE_COUPLE, LOCAL_GROUP, REMOTE_GROUP, FRIENDS
    val participants: List<String>,               // Lista de nomes/jogadores ativos
    val relationshipContext: String,              // Casal, Amigos, Festa, etc.
    val privacyLevel: SessionPrivacy,             // Nível de exibição de dados íntimos
    val estimatedDuration: Int,                   // Duração padrão da sessão
    val activeExperienceMode: String              // Label descritivo do modo ativo
)
```

---

## 3. Fluxo de Jornada Invisible UX

```
[Início] ➔ [Há sessão ativa na memória?]
              ├── Sim ➔ [Prompt de Confirmação: Continuar ou Iniciar Novo?]
              └── Não ➔ [Discovery Flow: "Como vocês querem jogar hoje?"]
                            ├── ❤️ Casal ➔ [🏠 Juntos | 📱 À distância]
                            ├── 👥 Grupo ➔ [3 | 4 | 5 | 6+ pessoas]
                            ├── 📱 À distância ➔ [❤️ Meu parceiro | 👥 Amigos]
                            ├── 🎉 Festa ➔ [Auto-complete]
                            └── ✨ Surpreenda-me ➔ [Auto-complete]
                                  │
                                  ▼
                    [Cinematic Loading Overlay]
            (Mapeando contexto, personalizando packs...)
                                  │
                                  ▼
                [Plataforma Totalmente Adaptada]
```

---

## 4. Adaptações Dinâmicas Implementadas

Quando um `SessionContext` é configurado, múltiplos subsistemas reagem instantaneamente na UI (`HomeV5Screen.kt`):

### A. Cabeçalho Adaptativo
- **Título Dinâmico**: Traduz o modo de jogo (`❤️ Nossa noite`, `🎉 Festa com amigos`, `📱 Conectados à distância`).
- **Subtítulo Contextual**: Exibe o contexto dos participantes ativos (Ex: `Modo Grupo • 4 integrantes`, `Modo Casal • Thiago & Larissa`).
- **Botão Sair do Modo**: Substitui o botão voltar por um controle de logout rápido (`Icons.Default.Logout`), limpando a sessão para reiniciar o Discovery Flow a qualquer momento.

### B. Filtro de Atmosferas e Vibe Selection
- **Modo Grupo**: Exibe somente vibas sociais e de descontração (`😂 Dar boas risadas`, `🥂 Receber amigos`), ocultando atmosferas íntimas de casal.
- **Modo Remoto**: Prioriza conexões virtuais e risadas digitais.
- **Modo Casal**: Oculta party games e conexões de grupo em prol de intimidade profunda.

### C. Packs Temáticos Contextuais (`LazyRow`)
Um carrossel dinâmico de coleções ativas é exibido dependendo do contexto soberano:
- **Casal**: *Conexão Íntima*, *Desejos Picantes*, *Encontro Casual*.
- **Grupo**: *Party Games*, *Quebra-gelo*, *Competição*.
- **Remoto**: *Sintonia Virtual*, *Papo Sincronizado*, *Desafios Virtuais*.

### D. HUD de Gameplay Inteligente (`textToShow`)
Todos os desafios e dinâmicas físicas são automaticamente convertidos em equivalentes compatíveis com a distância quando o modo `REMOTE` está ativo:
- **Desafio Físico de Casal (Presencial)**: *"Fiquem próximos e deem as mãos por 20 segundos..."*
- **Equivalente Virtual (Remoto)**: *"Olhem bem para a câmera e sustentem o olhar por 20 segundos na chamada de vídeo. Aquele que quebrar o contato visual primeiro deve enviar por mensagem privada ou sussurrar na chamada uma fantasia romântica."*

---

## 5. Engenharia de Persistência em Memória

Para honrar a diretiva de recuperar sessões, utilizamos variáveis de nível de pacote no escopo do arquivo `HomeV5Screen.kt`:

```kotlin
private var persistentSessionContext: SessionContext? = null
private var hasDeclinedResume = false
```

- Se o usuário navegar para abas de histórico ou navegar para fora do aplicativo e retornar, o estado do `SessionContext` é integralmente preservado.
- Na reinicialização, se houver um contexto persistido e o usuário não tiver recusado anteriormente, um **Prompt de Retomada** amigável é oferecido antes do Discovery Flow.

---

## 6. Sincronização de Estado via Jetpack Compose

Utilizamos um `LaunchedEffect` observando a mutação de `activeSessionContext` para sincronizar os múltiplos parâmetros internos legados da tela, mantendo a consistência arquitetural sem quebrar os motores de IA ou Experience Composer existentes:

```kotlin
LaunchedEffect(activeSessionContext) {
    activeSessionContext?.let { ctx ->
        activeHumanContext = ctx.humanContext
        activeSessionMode = ctx.sessionMode
        activePrivacy = ctx.privacyLevel
        activeDurationMinutes = ctx.estimatedDuration
        
        if (ctx.sessionMode == SessionMode.GROUP) {
            activeMood = MoodType.Party
            activeIntent = ExperienceIntent.CONNECT
            selectedVibeLabel = "🥂 Receber amigos"
        } else if (ctx.humanContext == HumanContext.REMOTE_COUPLE) {
            activeMood = MoodType.Romance
            activeIntent = ExperienceIntent.CONNECT
            selectedVibeLabel = "✈️ Jogar à distância"
        } else {
            activeMood = MoodType.Connect
            activeIntent = ExperienceIntent.CONNECT
            selectedVibeLabel = "❤️ Nos aproximar"
        }
    }
}
```

---
*Duo Connect — Invisible UX & Magic Experience.*
