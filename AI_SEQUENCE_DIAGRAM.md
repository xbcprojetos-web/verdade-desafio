# AI SEQUENCE DIAGRAM
> "Diagrama de sequência de mensagens e chamadas síncronas de inteligência artificial"

---

## 1. Visão Geral
Este documento descreve detalhadamente as mensagens trocadas pelos subsistemas de inteligência artificial desde a entrada do usuário até a geração dos pacotes e desafios de jogo no Duo Connect.

---

## 2. Diagrama de Sequência de Inicialização da Sessão

```
[User UI]         [Orchestrator]     [Fatigue/Rel]      [Composer]      [Gemini API]
   │                    │                 │                  │               │
   │─(Discovery Flow)──►│                 │                  │               │
   │                    │─(Check History)►│                  │               │
   │                    │◄(Fatigue/State)─│                  │               │
   │                    │                                    │               │
   │                    │─(Compile Session Details)─────────►│               │
   │                    │                                    │─(Gen Prompt)─►│
   │                    │                                    │◄(Custom cards)│
   │                    │◄(Experience Plan with phases)──────│               │
   │                    │                                                    │
   │◄(Experience Plan)──│                                                    │
   │                    │                                                    │
   │─(Click Start Game)─│───────────────────────────────────────────────────►│
   │                    │                                                    │─(Read Blueprint)
   │◄(Challenge HUD)────┼────────────────────────────────────────────────────│─(Format prompt)
```

---

## 3. Fluxo de Execução da Rodada de Gameplay
Quando o usuário avança para uma rodada ativa:
1. A **Gameplay Screen** lê as restrições da matriz de capabilidade (por exemplo, `isPhysicalChallenge = false`).
2. O **GameMasterAI** formula o prompt para a API do Gemini injetando o `narratorStyle` (como *"Cúmplice e descontraído"*).
3. A chamada do Gemini é gerada de forma altamente contextualizada, evitando qualquer alusão a dinâmicas que fujam do escopo do relacionamento do casal ou que firam as restrições vigentes.
4. O resultado é renderizado com efeitos de animação suaves no celular dos participantes.
