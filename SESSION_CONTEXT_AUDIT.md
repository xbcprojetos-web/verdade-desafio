# SESSION CONTEXT AUDIT
> "Validação do estado soberano mestre que unifica a plataforma."

---

## 1. Atendimento de Requisitos
O objeto `SessionContext` unifica todas as informações sobre a sessão ativa:
- **`sessionMode`**: Define se o jogo é `LOCAL`, `REMOTE` ou `GROUP`.
- **`humanContext`**: Mapeia se estão juntos fisicamente ou online.
- **`participants`**: Lista dinâmica dos jogadores reais para as rodadas.
- **`privacyLevel`**: Ajusta se perguntas picantes ou de teor íntimo são ocultadas/mostradas.
- **`estimatedDuration`**: Controla o progresso de cronômetro e HUD.
- **`activeExperienceMode`**: Nome público amigável do modo de jogo.

## 2. Alinhamento de Subsistemas
As telas e motores da plataforma agora leem o `SessionContext` soberano:
- **Atmosfera/Vibe Row**: Oculta vibrações sensuais em modo Grupo ou Festa.
- **Packs Ativos Row**: Exibe dinamicamente pacotes baseados puramente no contexto selecionado.
- **HUD de Desafios**: Converte dinamicamente comandos de toque físico em dinâmicas virtuais se a chamada for remota.

## 3. Preservação de Estado (Session Resume)
Implementado no arquivo `HomeV5Screen` usando persistência de escopo em memória (`persistentSessionContext`). Quando o aplicativo é reaberto, se houver uma sessão ativa, um prompt de diálogo convida o usuário a continuar ou resetar para um novo fluxo.
