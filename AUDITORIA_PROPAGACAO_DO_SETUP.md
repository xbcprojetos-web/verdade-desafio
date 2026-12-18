# RELATÓRIO DE AUDITORIA FORENSE: PROPAGAÇÃO DO SETUP

**Etapa 40 — Investigação Sistemática de Perda de Estado da Sessão**

---

## 1. Introdução e Objetivo da Auditoria

Esta auditoria forense investiga por que as escolhas explícitas feitas pelo usuário na **Tela de Configuração (Setup)** — especificamente **Nível de Intensidade 5**, **Pack BDSM** e **Atmosfera Safado** — são completamente perdidas ou ignoradas durante a execução da partida, fazendo com que o motor de seleção de cartas inicie de forma ultra-restrita sob o padrão fixo de **"Grupo Tímido"**, **"Romance"**, **"Abraço"** e **"Aquecimento"**.

A investigação mapeou de ponta a ponta o ciclo de vida dos dados de configuração, desde o clique no botão iniciar até o pipeline de scoring do `ContentDirectorAI`. Foram descobertos **três gargalos críticos de perda de estado**, um **mismatch severo de IDs de pacotes**, e a **ausência completa de sincronização** entre os sistemas modularizados.

---

## 2. Resumo Executivo das Descobertas

O comportamento anômalo observado ("Por que inicia como Grupo Tímido, Romance, Abraço e Aquecimento?") é o resultado direto de múltiplos fatores de desengate de dados e estados obsoletos:

1. **Perda Crítica na Inicialização do Engine (`MechanicsEngine.kt`)**: 
   Quando o jogo é iniciado a partir do fluxo principal do aplicativo (`PerguntasScreen.kt`), o objeto `GameSession` com a configuração de setup soberana é transmitido corretamente. No entanto, o `MechanicsEngine` descarta as propriedades `baseIntensity` e `sessionProfile` (que contém o estilo/atmosfera) ao instanciar o seu estado interno `SessionState`. O estilo padrão recua para `"Festa 🥂"` e a intensidade padrão para `3`.
   
2. **Ignorância da Inicialização do Experience Director**: 
   A chamada para inicializar e calibrar o `ExperienceDirectorAI` (através de `resetDirector(...)`) é totalmente pulada quando o jogo começa direto da tela externa, porque essa inicialização estava atrelada exclusivamente ao botão de início da tela de setup interna do próprio `MechanicsEngine` (a qual é pulada). O Experience Director permanece com os valores padrão estáticos do seu arquivo (`SessionEmotionalState.AQUECIMENTO` e `TableEnergy.MUITO_TIMIDA` - que gera o perfil "Grupo Tímido").

3. **Mapeamento de Packs Quebrado (Mismatch Severo de IDs)**:
   Os pacotes de conteúdo exibidos e selecionados no Setup pertencem ao antigo `ContentEngine.kt` (com IDs como `"pack_romantic"`, `"pack_spicy"`, `"pack_bdsm"`). No entanto, o novo sistema constitucional baseado no `ExperiencePackManager.kt` utiliza um conjunto de pacotes totalmente paralelo com IDs diferentes (`"pack_casal_romance"`, `"pack_apimentado_sensual"`, `"pack_festa_caotico"`). 
   Além de os IDs serem incompatíveis, a lista de pacotes selecionados na tela nunca é transferida para o `ExperiencePackManager`. Como resultado, o sistema de experiência roda exclusivamente com o pacote padrão `"pack_casal_romance"` ativo (que é o único marcado como `ativo = true` de fábrica), limitando o pool de cartas a "Abraço", "Carinho" e "Conversa".

---

## 3. Arquitetura da Investigação (Fatos Científicos)

A tabela abaixo sintetiza o trajeto de cada propriedade e onde ocorre o seu "óbito" ou enfraquecimento técnico:

| Propriedade do Setup | Criador do Dado | Destino Inicial | Ponto de Perda / Mismatch | Impacto Final na Carta |
| :--- | :--- | :--- | :--- | :--- |
| **Intensidade** (Ex: Nível 5) | `selectedBaseIntensity` (`PerguntasScreen.kt`) | `GameSessionConfig` | Descartada ao instanciar `SessionState` no `MechanicsEngine`. | Inicializa no `MechanicsEngine` como `3`. O `ExperienceDirectorAI` nunca recebe a calibração de intensidade no início. |
| **Atmosfera** (Ex: Safado) | `selectedSessionProfile` (`PerguntasScreen.kt`) | `GameSessionConfig` | Ignorada na criação do `SessionState`. | Recua para o padrão `"Festa 🥂"` no motor de jogo e na seleção de prompts. |
| **Packs de Conteúdo** (Ex: BDSM) | `selectedContentPacks` (`PerguntasScreen.kt`) | Retido na View | Nunca transmitido ao `GameSession` ou ao `ExperiencePackManager`. IDs no setup são incompatíveis com o gerenciador real. | O `ExperiencePackManager` roda apenas com `"pack_casal_romance"`, travando as categorias e tags em fofas/românticas. |
| **Estado Emocional** | `ExperienceDirectorAI` | `ContentDirectorAI` | Falta de re-seed/reset com base na configuração inicial do usuário. | Forçado como `SessionEmotionalState.AQUECIMENTO` de forma imutável nos primeiros turnos. |
| **Perfil do Grupo** | `ExperienceDesignSystem` | `ContentDirectorAI` | Inicializado com `TableEnergy.MUITO_TIMIDA` fixo de forma rígida. | Mapeia diretamente para "Grupo Tímido" e prioriza apenas cartas leves. |

---

## 4. Conclusão

Nenhum componente está ativamente "sabotando" a vontade do usuário de má-fé, mas sim por uma **falta total de amarração e sincronização de dados** entre a tela de setup modular de alto nível (`PerguntasScreen`) e os engines de execução interna (`MechanicsEngine`, `ExperiencePackManager` e `ExperienceDirectorAI`). 

Nas seções e arquivos subsequentes desta auditoria, detalharemos passo a passo o mapeamento físico de cada classe, arquivo e linha de código onde estes dados são perdidos e como o sistema se comporta sob o véu desses dados fantasma.
