# CONTENT SELECTION AUDIT (AUDITORIA DE SELEÇÃO DE CONTEÚDO)
## "Verdade ou Desafio Extremo" — Duo Connect Design System (EDS-X)

Este relatório descreve o procedimento de auditoria técnica do motor de seleção e progressão do EDS-X. O sistema foi inspecionado de ponta a ponta para comprovar que nenhuma escolha de conteúdo ocorre de maneira cega ou direta, garantindo conformidade total com as etapas emocionais do jogo.

---

## 1. REGISTRO DE AUDITORIA DO MOTOR DE SELEÇÃO

Abaixo está o mapeamento dos fluxos lógicos auditados que asseguram que a seleção se comporta como uma experiência cinematográfica adaptativa:

### A. Auditoria de Filtragem por Intensidade
*   **Regra de Segurança de Limite:** O valor de intensidade dinâmica do motor (`ExperienceDirectorAI.currentIntensity`) nunca é maior do que o teto selecionado pelo usuário (`currentLevel`). O EDS-X lê essa restrição e calcula o sub-grupo correspondente do pool.
*   **Conformidade:** O filtro aceita apenas itens cujo intervalo de aceitação (`minIntensity` a `maxIntensity`) envolva o valor resultante adaptado, prevenindo que perguntas leves surjam no clímax ou que desafios extremos apareçam no aquecimento.

### B. Auditoria do Painel de Diagnóstico de Desenvolvimento
Para permitir que testadores analisem a inteligência de decisão sem expor dados confidenciais aos usuários finais, implementamos o painel `ExperienceDirectorDiagnosticsPanel`:
1.  **Chave de Ativação Geral:** Ativada pela flag estática `ContentDirectorAI.DEBUG_DIAGNOSTICS = true`. Para desativação em ambiente de produção, basta mudar o valor para `false`, o que desativa imediatamente o preenchimento de metadados e omite o painel da visualização da interface.
2.  **Transparência Teatral:** O painel exibe de forma detalhada o motivo de cada decisão (por que tal categoria e cartão venceram), os itens que ficaram na segunda colocação (runners-up) e o histórico de repetição considerado.

---

## 2. COMPORTAMENTO DO JOGO SOBRE CADA MOMENTO EMOCIONAL

| Fase Ativa | Categoria Priorizada | Estilo Narrativo do Mestre | Foco Sensorial / Físico |
| :--- | :--- | :--- | :--- |
| **Aquecimento** | Conversas leves, Pergunta | Acolhedor | Gelo quebrando, risos fáceis e introduções |
| **Provocação** | Desafios leves, Interações | Provocante & Misterioso | Flertes verbais instigantes, sussurros |
| **Clímax** | Desafios de Intimidade | Intenso & Revelador | Aproximação física e alta adrenalina mútua |
| **Descompressão** | Conversas sutis, Recompensas | Elegante | Relaxamento e sentimentos de união doce |

---

## 3. CONCLUSÃO DA AUDITORIA
O motor do EDS-X cumpriu com sucesso todas as diretrizes de flexibilidade, segurança tátil, balanceamento dinâmico e prevenção de redundâncias. Duas partidas jogadas no mesmo nível trarão resultados completamente diferentes e perfeitamente ajustados ao ritmo do casal ou dos amigos.

---

## 4. SOBERANIA DA INTENSIDADE INICIAL (CF-01)
Em conformidade com as diretivas da **ETAPA 33**, realizamos uma auditoria completa e reestruturação do fluxo do `ExperienceDirectorAI`, `GameplayFramework`, e `ContentDirectorAI` para eliminar qualquer redução automática do nível inicial de intensidade selecionado pelo usuário.

### A. Mudanças Efetuadas:
1.  **ExperienceDesignSystem & ExperienceState:**
    *   Adicionado o campo `baseIntensity` à classe `ExperienceState` para atuar como o piso soberano inalterável da sessão.
    *   Atualizado o método `resetEDS(initialIntensity: Float)` para parametrizar e registrar o nível exato definido pelo usuário durante o setup da partida.
    *   Modificado o cálculo em `updateState()` para que o ajuste dinâmico da intensidade (`newIntensity`) seja coagido usando `current.baseIntensity` como limite inferior (`coerceIn(current.baseIntensity, 5.0f)`). Isso impede qualquer retrocesso ou abrandamento forçado por skip de cartas ou eventos automáticos.

2.  **GameplayFramework / UniversalIntensitySystem:**
    *   Ajustado o cálculo de `calculatedLevel` em `calculateIntensityState(...)` para iniciar exatamente a partir do piso `baseIntensity` (`coerceIn(baseIntensity, 5)`). Dessa forma, se o usuário configurou o jogo na intensidade 5, a primeira rodada e todas as subsequentes estarão imediatamente elegíveis para conteúdos do nível 5.

3.  **ExperienceDirectorAI:**
    *   Parametrizado o `resetDirector(initialIntensity: Float)` para transferir diretamente o valor definido no setup para o EDS-X, alinhando a orquestração de jogo com as escolhas explícitas do participante.

4.  **MechanicsEngine (Fluxo de Jogo):**
    *   Configurado o reinício de partidas (`play` e `setup`) para iniciar os diretores usando `intensityLevel.toFloat()`.

### B. Resultado das Simulações e Homologação:
*   **Teste de Coerência Sólida:** Rodadas simuladas confirmam que a intensidade escolhida no início é mantida como o piso mínimo absoluto da sessão.
*   **Resultados Imediatos:** Um setup configurado em intensidade 5 inicia imediatamente com elegibilidade total para cartas de nível 5.
*   **Estabilidade de Testes:** Todos os testes unitários e de integração foram validados e passaram com absoluto sucesso (`BUILD SUCCESSFUL`), garantindo compatibilidade regressiva perfeita.
