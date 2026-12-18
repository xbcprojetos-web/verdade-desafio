# GAME LIFECYCLE (O Ciclo de Vida Oficial)

Este documento dita a ordem exata de execução que qualquer jogo acoplado à plataforma deve obedecer do início ao fim de sua execução na jornada ativa.

---

## 1. As Fases do Ciclo de Vida

O ciclo é dividido em 9 fases lineares sequenciais e inquebráveis:

```
[1. Receber Blueprint]
         │
         ▼
[2. Inicializar Recursos]
         │
         ▼
[3. Adaptar HUD ao Mood]
         │
         ▼
[4. Executar Gameplay] <──┐
         │                 │  (Loop de Rodadas)
         ▼                 │
[5. Emitir Eventos] ───────┘
         │
         ▼
[6. Salvar Estatísticas]
         │
         ▼
[7. Atualizar Progressão]
         │
         ▼
[8. Encerrar Sessão]
         │
         ▼
[9. Devolver Controle ao Journey Engine]
```

---

## 2. Detalhes Técnicos de Cada Fase

### Fase 1: Receber Blueprint
A plataforma entrega a instância atual de `ExperienceBlueprint` para a função `initialize(blueprint)`. O jogo decodifica as informações e configura seus parâmetros.

### Fase 2: Inicializar Recursos
Alocação de canais de coroutines, carregamento de perguntas e desafios com base no `MoodType` calibrado, e restauração de estados anteriores caso haja reconexão rápida de rede.

### Fase 3: Adaptar HUD ao Mood
A paleta de cores e o estilo tipográfico do jogo mudam para refletir o humor selecionado (ex: tons românticos de rosa para `Romance`, tons profundos e envolventes para `Sensual`).

### Fase 4: Executar Gameplay
O jogo renderiza o tabuleiro, roleta ou cartas. O fluxo do jogo é comandado pelo casal, avançando rodada por rodada em sincronia.

### Fase 5: Emitir Eventos
Durante a jogabilidade, as interações disparam eventos periódicos de progresso, XP e conquistas para o barramento `GameEventBus`.

### Fase 6: Salvar Estatísticas
Ao atingir a condição de conclusão, as pontuações e caminhos percorridos pelo casal são consolidados no banco local Room através das chamadas de persistência da plataforma.

### Fase 7: Atualizar Progressão
O saldo de XP total ganho é incrementado de forma visível ao casal, preparando a animação de celebração e subida de nível de parceria.

### Fase 8: Encerrar Sessão
O jogo chama o método `release()` para limpar a memória de listeners e interromper tarefas assíncronas ativas.

### Fase 9: Devolver Controle ao Journey Engine
A plataforma é notificada do encerramento oficial da dinâmica atual, disparando a próxima atividade da jornada ou a tela final de preservação de memórias.
