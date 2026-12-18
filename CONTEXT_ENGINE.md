# Context Engine: O Motor de Configuração de Contexto Humano
## Inteligência Contextual, Ajustes Automáticos de Interface e Injeção Reativa de Regras

---

### 1. Filosofia do Context Engine
Na Plataforma V4, o usuário não deve gastar tempo configurando regras de rede, limites de tempo ou censura de baralhos. O **Context Engine** analisa as variáveis selecionadas de **Contexto Humano** (ex: Casal Presencial, Casal Remoto, Reunião de Amigos, Noivado, Lua de Mel) e ajustas todos os aspectos operacionais do aplicativo de forma invisível.

---

### 2. Matriz de Automação de Contexto (Ajustes Automáticos)

| Contexto Humano | Regras de Fluxo Injetadas | Filtro de Cartas e Desafios | Ajustes de HUD | Curva Emocional e Tempo |
| :--- | :--- | :--- | :--- | :--- |
| **Casal Presencial** | Mecânica de passagem física de celular (*Pass-and-Play*). | Acesso completo a toques e intimidade física. | Botão único central grande de confirmação de passagem. | Sem cronômetro. Curva de intimidade livre e profunda. |
| **Casal Remoto** | Sincronização de tela em rede via WebSocket. | Foco em perguntas reflexivas e interações textuais/visuais. | Indicador de presença do parceiro; chat integrado e áudio de fundo. | Sem limites de tempo rígidos, mas com indicações de leitura rápida. |
| **Grupo Presencial** | Turnos circulares aleatórios (`Chaos Turn`). | Filtro de Censura Ativo (sem nudez ou perguntas sexuais). | Cores vibrantes de festa; painel central de mesa com letras grandes. | Cronômetro de 30s. Curva de humor rápida com picos frequentes de riso. |
| **Grupo Remoto** | Sala multiplayer por código PIN. Votação simultânea. | Trivias, perguntas de opinião geral e votações de grupo. | Painel estilo Game Show com placares e streaks ativos. | Cronômetro de 20s rígido para votação rápida. Ritmo acelerado. |
| **Primeiro Encontro** | Perguntas de quebra-gelo leves e de primeira impressão. | Filtro de intimidade restrito a assuntos casuais e divertidos. | Layout minimalista, focado em facilidade de conversa livre. | Tempo curto (sessões de 10 minutos) para evitar fadiga ou tédio. |
| **Lua de Mel** | Foco celebrativo, romântico e picante intercalados. | Máxima abertura a desafios picantes e românticos. | Cores douradas e violetas premium. Efeitos de confete e luzes. | Curva de intimidade intensa e prolongada (sessões de 30-40 min). |

---

### 3. Mecanismo de Injeção de Regras (Under the Hood)
Quando uma `ExperienceSession` é inicializada, o `ContextEngine` intercepta a configuração e gera um pacote de diretivas de regras (`SessionRules`):

```kotlin
// Estrutura representativa de regras injetadas pelo Context Engine
data class SessionRules(
    val passAndPlayEnabled: Boolean,
    val networkSyncEnabled: Boolean,
    val strictCensorshipLevel: CensorshipLevel,
    val maxTurnTimeSeconds: Int,
    val interactiveTouchChallengesAllowed: Boolean,
    val defaultHUDTheme: HUDTheme
)
```

O `GameEngine` (motor do jogo) lê esse objeto `SessionRules` e desativa/ativa seus componentes internos de forma reativa:
* Se `passAndPlayEnabled` for falso, a tela de "Passe para o parceiro" é omitida, avançando o turno via WebSocket.
* Se `strictCensorshipLevel` for `HIGH` (ex: em reuniões de grupo), cartas com metadados sensuais são descartadas da pilha antes de serem expostas.
* Se `maxTurnTimeSeconds` for maior que zero, o motor exibe um cronômetro regressivo com animação de barra de progresso no HUD.
Isso isola a lógica de gameplay e garante a flexibilidade total de expansão futura.
