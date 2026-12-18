# EXPERIENCE DIRECTOR 2.0 BIBLE (BÍBLIA DO DIRETOR DE EXPERIÊNCIA 2.0)
## "Verdade ou Desafio Extremo" — Duo Connect Design System (EDS-X)

Este documento dita a arquitetura operacional de decisão do **Diretor de Experiência 2.0 (EDS-X)**, o cérebro estratégico por trás do comportamento dinâmico e imprevisível do jogo. O EDS-X elimina as escolhas de conteúdo estáticas, convertendo cada jogada em um ritual em 10 etapas integradas que mapeiam a sintonia e as respostas emocionais do casal ou do grupo em tempo real.

---

## 1. A CADEIA OPERACIONAL DE DECISÃO (A JORNADA EM 10 PASSOS)

Toda seleção de carta no sistema Duo Connect deve seguir rigorosamente a cadeia de decisão unificada de 10 etapas:

```
[Etapa 1: Análise da Sessão] -> [Etapa 2: Identificação Emocional] -> [Etapa 3: Escolha de Categoria]
                                                                                ↓
[Etapa 6: Filtros Psicológicos] <- [Etapa 5: Filtro de Repetição] <- [Etapa 4: Curva de Intensidade]
             ↓
[Etapa 7: Filtros da Atmosfera] -> [Etapa 8: Seleção de Conteúdo] -> [Etapa 9: Estilo de Narrativa]
                                                                                ↓
                                                                   [Etapa 10: Registro Histórico]
```

### Detalhamento das Etapas:

1.  **Analisar a Sessão Atual:** Avaliação das variáveis estruturais da rodada ativa (quantidade total de turnos, contagem de participações de cada jogador e saturação de fluxo).
2.  **Identificar a Fase Emocional da Partida:** Coleta do estado emocional do grupo (`SessionEmotionalState`) através das flutuações das métricas observadas de Diversão, Conexão, Tensão, Excitação e Competição.
3.  **Escolher a Categoria Ideal:** Mapeamento probabilístico dinâmico que define se a rodada atual deve focar em `Pergunta`, `Desafio`, `Carta Especial`, `Mini Evento`, `Castigo`, `Aposta` ou `Momento de Conversa`, combinando a probabilidade de base e o sequenciamento inteligente.
4.  **Escolher a Intensidade Correta:** Medição contínua da curva emocional (`intensityState.level`), garantindo que ela funcione como uma onda senoidal orgânica, mantendo a intensidade configurada pelo usuário como o teto máximo absoluto (limite intransponível).
5.  **Aplicar Filtros de Repetição:** Aplicação imediata de penalidade exponencial de recência (`recentItemsHistory`). Elementos mostrados recentemente sofrem perda drástica de prioridade (-85 pontos) para impedir loops de conteúdo.
6.  **Aplicar Filtros Psicológicos:** Alinhamento estrito com o Perfil de Grupo ativo (`GroupProfile`). Se o grupo for romântico, amplifica-se o peso do amor e vulnerabilidade verbal. Se for caótico/competitivo, prioriza-se o humor audacioso e eventos de alta tensão.
7.  **Aplicar Filtros da Atmosfera:** Intercepção baseada em barreiras emocionais. Se a tensão calculada for exagerada (Tensão > 60%), o sistema favorece desafios divertidos de descontração para descompressão. Se a excitação corporal subir, acionam-se auras sensuais gentis.
8.  **Escolher o Conteúdo:** Cálculo e soma algébrica de todos os pesos de filtro para o pool de cartas elegíveis, elegendo o vencedor de maior pontuação somado a um fator de ruído sutil para garantir surpresa contínua.
9.  **Escolher a Narrativa do Mestre do Jogo:** Escolha da introdução dramática e do tom dramático do GameMasterAI de acordo com a atmosfera (Acolhedor, Misterioso, Provocante, Romântico ou Intenso).
10. **Registrar o Histórico da Rodada:** Salvamento do item no histórico de memória, atualização do indicador de saturação e recarga dos painéis de diagnóstico do desenvolvedor.

---

## 2. REGRAS DE ADAPTAÇÃO DINÂMICA DE PACING

*   **Pico e Vale Emocional:** O EDS-X impede a fadiga de intimidade ou de adrenalina. A intensidade cresce gradativamente, atinge o clímax no terço final e encerra com uma rampa suave de descompressão conversacional.
*   **Frequência de Caos e Eventos:** Cartas de surpresa e eventos inesperados (`ChaosEvent`) possuem probabilidade atrelada ao momento dramático: maior probabilidade em fases competitivas/descontraídas, e menor em rodadas de conexão e descanso físico.
