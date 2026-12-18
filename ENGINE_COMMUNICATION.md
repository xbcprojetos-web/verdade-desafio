# ENGINE COMMUNICATION
> "Protocolos de troca de mensagens e sincronização de eventos entre subsistemas"

---

## 1. Visão Geral
Para garantir que a comunicação entre os motores (Moment, Intent, Fatigue, Recommendation e Composer) seja limpa, adotamos o padrão **Unidirectional Data Flow (UDF)** baseado em fluxos reativos em Kotlin (StateFlow/SharedFlow). Isto previne corrupções de estado e loops infinitos de atualização mútua.

---

## 2. Protocolo de Sincronização de Estados
Os subsistemas comunicam-se de forma assíncrona orientada a eventos através do seguinte barramento lógico:

```
[Cadastro / Histórico]
         │
         ▼ (Salva Sessão Concluída)
 [Room Database]
         │
         ▼ (Emite histórico atualizado)
  [MainViewModel] ──► [FatigueEngine] ──► [Recalcula Propostas]
                                                 │
                                                 ▼ (Atualiza)
                                        [PlatformOrchestrator]
```

### Eventos de Ciclo de Vida Cadastrados:
- **`ON_DISCOVERY_COMPLETED`**: Disparado pelo Discovery Flow com as respostas iniciais do usuário. Aciona imediatamente a orquestração do Blueprint.
- **`ON_BLUEPRINT_GENERATED`**: Emitido pelo Orchestrator. Sintoniza o cabeçalho e carrossel de pacotes da `HomeV5Screen`.
- **`ON_GAME_START`**: Tranca as abas da Bottom Bar e abre a gameplay arena com os pronomes e limitações aplicados.
- **`ON_SESSION_CLOSED`**: Salva a nota no banco Room, limpa o estado ativo da memória de retomada e redefine o fluxo para o próximo Discovery Flow.

---

## 3. Prevenção de Concorrência
- **Thread Safety**: Todas as computações pesadas de cruzamento de dados de DNA ou cálculos de fadiga rodam de forma não-bloqueante utilizando `Dispatchers.Default` do Kotlin Coroutines.
- **Imutabilidade**: Todos os modelos que transitam entre as engines são estritamente representados por `data class` imutáveis (com todas as propriedades marcadas como `val`), prevenindo alterações acidentais colaterais no meio do processamento da rodada.
