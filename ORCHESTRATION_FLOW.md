# ORCHESTRATION FLOW
> "Os nós de decisão e comportamentos adaptativos do motor soberano"

---

## 1. Visão Geral
O **Platform Orchestrator** toma decisões dinâmicas baseadas em nós condicionais lógicos e ponderados. Este documento serve como manual operacional para debugar os caminhos de decisão percorridos pelo cérebro da plataforma.

---

## 2. Mapa Lógico de Decisão

```
                        [Início da Orquestração]
                                   │
                                   ▼
                   [A. Qual o RelationshipState?]
                    /              │             \
         (FirstDates)          (Married)       (LongDistance)
              │                    │                  │
         - Tom Cauteloso       - Tom Cúmplice      - Tom Digital
         - Intensidade 0.8x    - Intensidade 1.0x  - Intensidade 1.0x
                                   │
                                   ▼
                     [B. Existe Fadiga Emocional?]
                      /                         \
                (Sim, Romance)                (Não)
                      │                          │
         - Altera Mood para Funny                - Preserva Mood selecionado
         - Reduz duração em 10 min
                                   │
                                   ▼
                 [C. Quais os limites de Capabilidade?]
                  /                             \
             (Remoto)                         (Presencial)
                │                                  │
         - PhysicalTouch = false             - PhysicalTouch = true
         - VideoCallCamera = true            - VideoCallCamera = false
                                   │
                                   ▼
                  [D. Compilação do ExperienceBlueprint]
                                   │
                                   ▼
                        [Saída para o GameAdapter]
```

---

## 3. Resolução de Fallbacks Críticos
Caso o sistema encontre inconsistências ou dados corrompidos (por exemplo, participantes vazios ou estados nulos):
- **RelationshipState Fallback**: Assume automaticamente `RelationshipState.Discovery` como padrão seguro de baixo atrito.
- **Participants Fallback**: Assume `["Thiago", "Larissa"]` se o modo for casal e a lista estiver vazia.
- **Capabilidade de Segurança**: Na dúvida sobre a conectividade ou contexto do local físico, o sistema assume `isRemote = true` e `isGroup = true` por padrão de segurança, ocultando conteúdo intimista de casal ou de toque físico até que o contexto correto seja devidamente verificado.
