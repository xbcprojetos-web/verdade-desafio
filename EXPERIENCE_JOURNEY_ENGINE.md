# Experience Journey Engine

O **Experience Journey Engine** é o cérebro narrativo do Duo Connect. Ele foi projetado para transformar sessões de jogos frias e diretas em verdadeiras jornadas emocionais imersivas e contínuas para casais e grupos de amigos.

## 1. Filosofia de Design
Historicamente, as plataformas de jogos iniciam dinâmicas abruptamente ("Escolher Experiência ➔ Abrir Jogo ➔ Fim"). O **Duo Connect** rompe com esse paradigma ao atuar como um concierge afetivo:
- **Nenhum jogo começa "do nada"**: Cada interação é precedida por ambientação e sintonia emocional.
- **Narrativa Contínua**: O fluxo é estruturado como um filme, possuindo introdução, desenvolvimento, transições e conclusão cinematográfica.
- **Respeito ao Tempo e Vibe**: A IA analisa e adapta dinamicamente os capítulos conforme a disponibilidade do casal e fadiga detectada.

## 2. Arquitetura Técnica
Localizado em `com.example.domain.ExperienceJourneyEngine`, o motor atua como um coordenador independente que não interfere nas regras internas de cada jogo, apenas gerenciando seu ciclo de vida.

### Fluxo de Estados (`JourneyPhase`)
1. **PREPARATION**: Checklist de ambientação física (luz, som, foco) e sintonia inicial.
2. **ACTIVE_CHAPTER**: Renderização dinâmica da jogabilidade modular delegada do capítulo corrente.
3. **TRANSITION**: Tela de respiro com mensagens estéticas e prompts de sintonia antes de alterar o ritmo.
4. **FINAL_SUMMARY**: Apresentação de estatísticas de conexão e campo de escrita para a cápsula de memórias.
5. **COMPLETED**: Encerramento oficial e retorno ao catálogo.

### Diagrama de Integração
```
[LivingCatalog] ➔ [Config Dialog] ➔ [Journey Engine (Setup)]
                                           │
                                           ▼ (Fatigue & Compatibility checks)
                                    [JourneyState]
                                           │
   ┌───────────────────────────────────────┴───────────────────────────────────────┐
   ▼                                       ▼                                       ▼
[Prep Screens]                     [Chapter Loop]                           [Final Capture]
Checklist Ambiência                 ●───○───○───○                           Registro de Memória
                       ┌───────────────────┴───────────────────┐            Mapeamento no Perfil
                       ▼                                       ▼
                 [Active Game]                           [Transitions]
              Modular Rendering                          Glassmorphism
```

## 3. Integração com Sistemas de Sprint Anterior
- **PlatformOrchestrator**: Consome o plano para calibrar os jogos selecionáveis.
- **FatigueEngine**: Consulta indicadores de sobrecarga (`DIALOGUE_OVERLOAD`, `ROMANCE_OVERLOAD`) para reduzir capítulos ou alterar a vibe para humorística caso o casal demonstre exaustão.
- **LivingCatalog**: Utiliza os metadados dos itens do catálogo para sintonizar títulos, ícones e compatibilidades nativas.
