# PLANO DE MIGRAÇÃO V3 (V3 MIGRATION PLAN)
**Roteiro Técnico Passo a Passo para Implementação das Mudanças Arquiteturais**

---

## 1. INTRODUÇÃO E ESCOPO

Este documento detalha o **Plano de Migração V3**, estabelecendo o roteiro de engenharia necessário para refatorar os componentes de decisão do jogo e migrá-los para o padrão Constitucional. O plano é dividido em fases sequenciais seguras, projetadas para manter a compatibilidade com a base de código e os testes existentes.

---

## 2. AS QUATRO FASES DA MIGRAÇÃO V3

```
┌───────────────────────────────────────────────────────────────────────────┐
│                    FASE 1: INSTITUIÇÃO DA CONSTITUIÇÃO                    │
│ Implementação de EngineConstitution e do singleton de estado imutável.   │
└───────────────────────────────────────────────────────────────────────────┘
┌───────────────────────────────────────────────────────────────────────────┐
│                     FASE 2: SINCRONIZAÇÃO DE ATIVIDADE                    │
│ Conectar cliques da UI de Setup com a ativação direta de pacotes.         │
└───────────────────────────────────────────────────────────────────────────┘
┌───────────────────────────────────────────────────────────────────────────┐
│                 FASE 3: DESACOPLAMENTO DO RE-DIRETOR                      │
│ Remover o controle de intensidade do EDS-X e readequar a curva emocional. │
└───────────────────────────────────────────────────────────────────────────┘
┌───────────────────────────────────────────────────────────────────────────┐
│                 FASE 4: MULTICAMADAS NO CONTENT DIRECTOR                  │
│ Implementar o novo pipeline de score, fadiga e roleta de top-3.           │
└───────────────────────────────────────────────────────────────────────────┘
```

---

## 3. ROTEIRO DETALHADO DE EXECUÇÃO

### Fase 1: Instituição da Constituição do Motor (Nível 1)
1.  **Criar o arquivo `EngineConstitution.kt`** na pasta `com/example/ui/gameengine/`.
2.  Definir a estrutura do DTO imutável de configuração conforme especificado em `CONSTITUICAO_DO_MOTOR.md`.
3.  Atualizar o `SessionState` para abrigar a propriedade `val constitution: EngineConstitution`.
4.  Garantir que a criação do objeto de estado de sessão ocorra de forma atômica no momento do clique em "Iniciar Jogo".

---

### Fase 2: Sincronização Estética de Expansões (Nível 3)
1.  Localizar a ação de clique do botão de inicialização da partida em `MechanicsEngine.kt`.
2.  Inserir a rotina de orquestração de pacotes do `ExperiencePackManager` antes de instanciar a sessão.
3.  Desativar todos os pacotes temáticos ativos por padrão e, em seguida, ativar estritamente o pacote associado ao estilo de jogo selecionado na UI.
4.  Remover a ativação estática por defeito do Romance Pack no método `registerBuiltInPacks()` em `ExperiencePackManager.kt`.

---

### Fase 3: Desvinculação de Intensidade do Experience Director (Nível 2)
1.  Refatorar o método `resetDirector()` de `ExperienceDirectorAI.kt`.
2.  Fazer com que as propriedades `currentEmotionalState` e `currentDramaticMoment` leiam os dados da `EngineConstitution` para sintonizar o humor inicial (evitando iniciar sempre em `AQUECIMENTO` caso o estilo seja Safado).
3.  Remover a lógica que reduz gradativamente a intensidade no início da sessão. Fazer com que a intensidade ideal permaneça sintonizada estritamente com o valor constitucional imutável `EngineConstitution.intensidadeSoberana`.

---

### Fase 4: Implementação do Pipeline Multicamadas no Content Director (Nível 4)
1.  Abrir o arquivo `ContentDirectorAI.kt`.
2.  Ajustar a filtragem prévia de cartas para usar as whitelists dos pacotes apenas como sugestões de relevância e não mais como exclusões rígidas.
3.  Reduzir o teto de bônus de tags do `ExperiencePack` de $+30$ pts para o limite máximo de $+15$ pts.
4.  Implementar os buffers de fadiga semântica e desgaste de tags para penalização progressiva de repetições.
5.  Refatorar o método final de sorteio do card vencedor: em vez de pegar o primeiro elemento ordenado (`sortedByDescending`), capturar o Top-3 e executar o sorteio ponderado (Roleta de Aptidão: 1º colocado com 70% de chance, 2º com 20% e 3º com 10%).

---

## 4. ANÁLISE DE IMPACTO E PLANO DE TESTES DE REGRESSÃO

Após a execução das fases, a integridade do sistema deve ser validada por meio de rotinas e testes automatizados:

*   **Teste de Primeira Rodada (Monte Carlo):** Executar um script de simulação local semelhante ao `run_sim_100000.py` com a nova engine instalada. O teste deve certificar que a primeira rodada sob Safadeza Lvl 5 entrega cartas de alta intensidade (`ADULT_0001` ou similares) e possui variedade saudável, sem o monopólio da carta do abraço.
*   **Teste de Compilação Geral:** Executar `compile_applet` para certificar que as assinaturas das funções, tipos serializáveis e dependências do Gradle permanecem em conformidade, sem quebras no build do APK.
