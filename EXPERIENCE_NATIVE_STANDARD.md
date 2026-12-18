# EXPERIENCE NATIVE STANDARD

Este documento estabelece o padrão arquitetural definitivo para a integração de jogos na Plataforma Experience First. A partir da Sprint 76, todos os jogos existentes e futuros devem operar exclusivamente como módulos nativos da plataforma, perdendo qualquer independência de fluxo, configuração ou gerenciamento de estado.

## 1. Princípios de Standardização

A padronização "Experience Native" baseia-se em quatro pilares fundamentais:

1.  **Subordinação Total à Plataforma:** O jogo não é um aplicativo isolado. Ele é uma engrenagem que renderiza dinâmicas de revelação e conexão. Toda e qualquer configuração de sessão (participantes, tempo, intensidade, privacidade, modo) é delegada e herdada do `PlatformOrchestrator` via `ExperienceBlueprint`.
2.  **Livre de Telas de Setup (Setup-Free):** É expressamente proibido que o jogo solicite inputs de configuração pré-jogo aos usuários. Não devem existir telas de cadastro de nomes, seleção de quantidade de jogadores, seleção de intensidade de picância ou de tempo disponível dentro do módulo do jogo.
3.  **Ciclo de Vida Determinístico:** O jogo deve seguir estritamente as transições ditadas pelo `ExperienceJourneyEngine`. Ele não tem poder de veto sobre a navegação, nem pode decidir qual será o próximo capítulo da jornada.
4.  **Barramento de Eventos Unificado:** Toda progressão gerada em jogo (XP ganho, memórias escritas, conquistas destravadas, fadiga acumulada) deve ser comunicada por meio de um barramento de eventos padrão, permitindo que a plataforma sincronize o progresso em tempo real.

---

## 2. Diagrama de Fluxo Operacional

```
[Platform Orchestrator] ─(Gera Blueprint)─> [ExperienceJourneyEngine]
                                                   │
                                            (Passa Blueprint)
                                                   │
                                                   ▼
                                        [ExperienceGame Módulo]
                                        ├── 1. initialize(blueprint)
                                        ├── 2. start()
                                        ├── 3. adaptHUD(mood)
                                        ├── 4. loopGameplay()
                                        │      ├── emitProgress()
                                        │      ├── emitMemory()
                                        │      └── emitEvent(XP, etc)
                                        └── 5. finish() ──> [Journey Engine]
```

---

## 3. Classificação de Maturidade dos Jogos (Catálogo)

Todos os jogos integrados ao ecossistema devem ser auditados e classificados de acordo com três níveis de conformidade:

| ID do Jogo | Nome Comercial | Estado de Maturidade | Observações / Ações Necessárias |
| :--- | :--- | :--- | :--- |
| `truth_or_dare_extreme` | Verdade ou Desafio Extremo | **Experience Native** | 100% aderente ao novo contrato de ciclo de vida e sem fluxo paralelo. |
| `never_have_i_ever` | Eu Nunca / Já Fiz | **Experience Native** | Adaptador unificado para pular setup caso esteja em sessão ativa. |
| `fantasy_power` | Fantasia & Poder | **Experience Native** | Sincronizado com os perfis de casal herdados do Blueprint. |
| `desire_auction` | Leilão do Desejo | **Experience Native** | Utiliza a paleta de cores orientada pelo `MoodType`. |

Nenhum jogo ativo no catálogo da plataforma poderá possuir o status de **Legacy** sem um plano imediato de migração mapeado nesta Sprint.
