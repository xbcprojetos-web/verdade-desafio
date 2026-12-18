# STATE AUDIT
> "Mapeamento do ecossistema de fluxos de dados e mitigação de redundâncias."

---

## 1. Inventário de Estados Ativos

| Nome do Estado | Composable / ViewModel | Escopo | Tipo | Objetivo |
| :--- | :--- | :--- | :--- | :--- |
| `activeSessionContext` | `HomeV5Screen` | Tela | `MutableState` | Contexto ativo soberano da plataforma. |
| `persistentSessionContext`| `HomeV5Screen` | Arquivo | `Private Var` | Persistência na memória do processo para retomada. |
| `currentScreen` | `MainViewModel` | Global | `StateFlow` | Tela de navegação ativa do app. |
| `activePlayerState` | `HomeV5Screen` | Tela | `MutableState` | Estado do jogador selecionado no HUD de jogo. |
| `showResumeDialog` | `HomeV5Screen` | Tela | `MutableState` | Controla modal de recuperação de sessão anterior. |

## 2. Mitigação de Redundâncias Saneada
- Sincronização dinâmica implementada via `LaunchedEffect(activeSessionContext)` para forçar a consistência das propriedades herdadas (`activeMood`, `activeIntent`, `activeHumanContext`, `activeSessionMode`, `activePrivacy`, `activeDurationMinutes`) com o contexto soberano ativo.
- Isso previne comportamentos desalinhados, como o cabeçalho mostrar que o usuário está jogando à distância enquanto a IA interna está gerando desafios de toque presencial.
