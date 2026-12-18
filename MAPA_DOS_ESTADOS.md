# MAPA DOS ESTADOS E CICLO DE VIDA DOS DADOS

Este documento rastreia e expõe graficamente o fluxo de dados das propriedades de configuração escolhidas pelo usuário, revelando onde cada elemento é instanciado, copiado, ignorado ou destruído.

---

## 1. Fluxo de Vida Geral (Diagrama Conceitual)

```
[Tela de Configuração] (PerguntasScreen.kt)
        │
        ▼ (Instanciação de GameSessionConfig)
[GameSession] (com config de Setup)
        │
        ├───► [Packs de Conteúdo] ──────❌ (NÃO chegam à Session, IDs incompatíveis!)
        │
        ▼ (Delegado via plugin.RenderGamePlay)
[MechanicsEngine.kt] (Mapeamento Interno)
        │
        ├───► [SessionState] ───────────❌ (Descarte de baseIntensity e matchStyle!)
        │                                     (Recua para Festa e Intensidade 3)
        │
        ├───► [ExperienceDirectorAI] ──❌ (resetDirector() ignorado! Fica com defaults)
        │                                     (AQUECIMENTO e MUITO_TIMIDA)
        │
        ▼ (Geração de Prompts / Cartas)
[ContentDirectorAI.kt] (Pipeline de Scoring)
        │
        └───► [Carta Final] ──────────── (Resultado: Romance, Abraço, Grupo Tímido)
```

---

## 2. Rastreamento e Propriedades Físicas das Variáveis

Aqui mapeamos detalhadamente a vida útil, tipo e estado de cada uma das 7 propriedades de configuração fundamentais identificadas na auditoria forense.

### A. Intensidade Escolhida
*   **Declaração Inicial**: `selectedBaseIntensity` (tipo `Int`) no escopo de `PerguntasScreen.kt` (Linha 87, inicializado como `2`).
*   **Modificação**: Alterado via slider interativo na tela de setup no `PerguntasScreen.kt`.
*   **Cópia**: Copiado para a propriedade `baseIntensity` do `GameSessionConfig` (Linha 3903) ao clicar em "Começar Partida".
*   **Ignorado**: Ignorado completamente na construção do `SessionState` no `MechanicsEngine.kt`. O construtor de `SessionState` (Linha 288-300) não mapeia `gameSession.config.baseIntensity`.
*   **Sobrescrita / Perda de Referência**: O `MechanicsEngine` cria um estado local `intensityLevel` (Linha 278) inicializado com `game.intensityLevel` (o nível estático do jogo padrão que é `3` ou `2`) em vez da intensidade selecionada na sessão de jogo.
*   **Valor Padrão Assumido**: `3` (dentro de `SessionState`).
*   **Instanciação**: O `ExperienceDirectorAI` nunca recebe a chamada `resetDirector(intensity)` na inicialização, permanecendo com os valores herdados de instâncias de teste ou com a inicialização estática.

### B. Atmosfera Escolhida (Estilo de Jogo)
*   **Declaração Inicial**: `selectedSessionProfile` (tipo `String`) no escopo de `PerguntasScreen.kt` (Linha 85, inicializado como `"Festa"`).
*   **Modificação**: Atualizado pelos botões de seleção de atmosfera (Romântico, Safado, Caótico, etc.) no `PerguntasScreen.kt`.
*   **Cópia**: Copiado para `sessionProfile` dentro do `GameSessionConfig` (Linha 3902).
*   **Ignorado**: Ao criar o `SessionState` interno do `MechanicsEngine.kt` (Linha 288), a propriedade `sessionProfile` é completamente **descartada**.
*   **Valor Padrão Assumido**: O construtor secundário ou valor padrão de `SessionState` define `matchStyle` como `"Festa 🥂"`.
*   **Impacto Final**: A atmosfera real `"Safado"` torna-se `"Festa 🥂"`, alterando o peso de todos os cálculos de prompts no `ContentDirectorAI`.

### C. Pack Escolhido (Pacotes de Conteúdo)
*   **Declaração Inicial**: `selectedContentPacks` (tipo `SnapshotStateList<String>`) no `PerguntasScreen.kt` (Linha 86, inicializado por padrão com `["pack_romantic", "pack_spicy"]`).
*   **Modificação**: O usuário adiciona ou remove IDs de pacotes (como `"pack_bdsm"`) clicando nos cards correspondentes (Linhas 3722-3728).
*   **Perda Absoluta**: Essa lista de IDs **NUNCA** é copiada para o `GameSessionConfig` ou para o `GameSession`. Ela fica retida localmente na memória volátil da UI do `PerguntasScreen.kt`.
*   **Mismatch Técnico**: Os IDs no setup (`ContentEngine.kt`) são `"pack_romantic"`, `"pack_spicy"`, `"pack_bdsm"`. Os IDs no motor de experiência (`ExperiencePackManager.kt`) são `"pack_casal_romance"`, `"pack_festa_caotico"`, `"pack_apimentado_sensual"`. Mesmo se fossem propagados, gerariam falha de busca ("pack não encontrado").
*   **Valor Padrão Assumido**: Como nenhum pack é recebido, o `ExperiencePackManager.kt` ativa seu plano de contingência (`combineActivePacks()` no fallback, Linha 193), mantendo apenas o pacote de romance clássico ativo (`pack_casal_romance`).

### D. Mestre Escolhido (Game Master / Narrador)
*   **Declaração Inicial**: `selectedGameplayMode` (tipo `String`) no `PerguntasScreen.kt` (Linha 88, inicializado como `"Normal"`).
*   **Cópia**: Copiado para `gameplayMode` no `GameSessionConfig` (Linha 3901).
*   **Uso / Perda**: Utilizado apenas para decisões superficiais de exibição visual do HUD ou som, mas o estilo de fala de narração e regras profundas de fluxo são assumidas pelo mestre padrão em `GameMasterAI.kt` que lê o estado emocional forçado em `AQUECIMENTO`.

### E. Grupo Escolhido (Perfil Psicológico / Table Energy)
*   **Declaração Inicial**: O perfil do grupo é derivado implicitamente pela atmosfera selecionada pelo usuário.
*   **Ignorado**: Como o perfil de atmosfera é ignorado ao instanciar o `SessionState`, o sistema de Design de Experiência (`ExperienceDesignSystem.kt`) nunca recebe uma reconfiguração de grupo.
*   **Valor Padrão Assumido**: Recua rigidamente para `TableEnergy.MUITO_TIMIDA` (Grupo Tímido) e `SocialDistance.CONHECIDOS` na inicialização de `resetEDS(...)` (Linhas 120-133).

### F. Consentimentos
*   **Declaração Inicial**: Habilitadores de penalidades (`penaltiesEnabled`) e recompensas (`rewardsEnabled`) no `PerguntasScreen.kt` (Linhas 3899, 3900).
*   **Cópia**: Inseridos no `GameSessionConfig`.
*   **Ignorado**: Não são convertidos em restrições de tags ou restrições de categorias do `ExperiencePackManager`. O motor roda sem limitar os pacotes com base nessas autorizações profundas do usuário, confiando apenas nas restrições internas e duras de intensidade.

### G. Configurações da Sessão (Limites)
*   **Declaração Inicial**: Limite de rodadas (`matchRoundsLimit`) e limite de tempo (`matchTimeLimitSeconds`) no `PerguntasScreen.kt`.
*   **Cópia**: Transmitidos para o `GameSessionConfig`.
*   **Ignorado**: São tratados como metadados periféricos do ciclo de jogo (término da partida), mas nunca chegam a influenciar a curva de desgaste do `ExperienceDirectorAI`, a qual roda de forma paralela e isolada ignorando o tempo total restante da partida.
