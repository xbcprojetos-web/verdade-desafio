# EXPERIENCE NATIVE CHECKLIST

Esta lista de verificação serve como critério oficial de aceitação para aprovação de jogos na plataforma. Todo módulo de jogo deve gabaritar todos os itens abaixo antes de ser integrado em produção.

---

## 1. Gestão de Configurações e Estado
*   [ ] O jogo recebe e armazena corretamente a instância de `ExperienceBlueprint` no método `initialize()`?
*   [ ] O jogo **NÃO** exibe telas próprias para cadastrar participantes, nomes ou avatares?
*   [ ] O jogo **NÃO** exibe seletores de tempo, duração em minutos, ou intensidade/picância?
*   [ ] O jogo herda e aplica corretamente a lista de nomes dos participantes do Blueprint?

## 2. HUD e Harmonização Estética
*   [ ] O jogo utiliza o cabeçalho padrão de capítulos fornecido pela plataforma?
*   [ ] O jogo adota dinamicamente a paleta de cores orientada pelo `MoodType` da sessão?
*   [ ] O jogo possui o botão padrão de saída que abre o pop-up de confirmação de aborto de jornada?
*   [ ] O progresso visual da atividade é atualizado periodicamente por meio de chamadas para `emitProgress()`?

## 3. Gestão de Fluxo e Eventos
*   [ ] O jogo emite corretamente o XP ganho pelo casal ao barramento `GameEventBus` usando `ExperienceGameEvent.XpEarned`?
*   [ ] O jogo registra memórias e conquistas relevantes através do barramento unificado?
*   [ ] O jogo **NÃO** realiza chamadas de navegação direta (`NavController`) para telas fora do fluxo da jornada?
*   [ ] O loop de jogabilidade do jogo encerra chamando `finish()`, passando de volta o controle absoluto para o `ExperienceJourneyEngine`?
*   [ ] O método `release()` limpa listeners de sensores, interrompe coroutines em andamento e previne vazamento de memória?
