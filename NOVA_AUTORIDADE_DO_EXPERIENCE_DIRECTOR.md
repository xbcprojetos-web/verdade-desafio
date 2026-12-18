# NOVA AUTORIDADE DO EXPERIENCE DIRECTOR
**A Transição do Diretor de um Controlador de Níveis para um Orquestrador Narrativo**

---

## 1. INTRODUÇÃO E ESCOPO

O **Experience Director AI** (gerenciado por `ExperienceDirectorAI` / EDS-X) foi originalmente concebido com excesso de responsabilidades operacionais. Ao acumular autoridade sobre a intensidade efetiva das cartas, a IA criava interferências destrutivas sobre a experiência pretendida pelo usuário.

Com a reforma constitucional, o Diretor de Experiência é **destituído do controle de intensidade física**. Ele deixa de decidir se o jogo é "forte" ou "leve". Essa decisão pertence unicamente ao Setup. A responsabilidade do Diretor passa a ser estritamente de **Orquestração Narrativa e Psicológica**.

---

## 2. AS DEZ ATRIBUIÇÕES DO NOVO DIRETOR DE EXPERIÊNCIA

O Diretor de Experiência deixa de ditar o teto físico dos desafios e passa a atuar na excelência e sofisticação das rodadas, operando nestes dez pilares técnicos:

```
                      ┌─────────────────────────────────┐
                      │    NOVO EXPERIENCE DIRECTOR     │
                      └────────────────┬────────────────┘
                                       │
      ┌──────────────────┬─────────────┼──────────────┬──────────────────┐
      ▼                  ▼             ▼              ▼                  ▼
1. Ritmo de Sessão  2. Tensão   3. Distribuição  4. Alternância  5. Sequenciamento
                    Narrativa      Dramática    de Categorias        Emocional
      │                  │             │              │                  │
      ▼                  ▼             ▼              ▼                  ▼
6. Equilíbrio     7. Controle     8. Fator        9. Humor e     10. Metas Ocultas
de Participantes   de Fadiga       Surpresa       Estética          de Rodada
```

1.  **Ritmo da Sessão:** Controlar o andamento dos turnos e gerenciar momentos de descanso e picos de engajamento lúdico.
2.  **Tensão Narrativa:** Acompanhar a curva de tensão verbal e intimidade da partida, dosando desafios audaciosos e interações amenas.
3.  **Distribuição Dramática:** Determinar quando a mesa precisa de um momento de descompressão ou de um estímulo para elevar a atenção.
4.  **Alternância de Categorias:** Sugerir preferências de categorias de rodada (ex: intercalar um desafio físico com um minijogo ou uma pergunta íntima) para evitar a fadiga do formato de jogo.
5.  **Sequenciamento Emocional:** Guiar o fluxo narrativo através dos estados de espírito estabelecidos na nova curva narrativa (Abertura ➔ Conexão ➔ Construção ➔ Provocação ➔ Clímax ➔ Descompressão).
6.  **Equilíbrio de Participantes:** Garantir que todos os membros do grupo interajam na mesma proporção, evitando que a partida se concentre excessivamente em uma única dupla.
7.  **Controle de Fadiga Semântica:** Monitorar e aplicar penalidades sobre tags, categorias e atmosferas saturadas para manter o frescor de cada rodada.
8.  **Fator Surpresa (Imprevisibilidade):** Desregular padrões repetitivos de sorteio, alterando de forma imperceptível o fluxo de seleção para evitar o determinismo das jogadas.
9.  **Humor e Estética Narrativa:** Adaptar as falas, bônus de contextualização e complementos da interface de acordo com a atmosfera soberana (ex: falas divertidas em estilo Festa, provocações charmosas em Safadeza).
10. **Metas Ocultas da Rodada:** Formular objetivos invisíveis de gameplay (ex: aproximar casal, quebrar o gelo de novatos) e premiar em XP/Pontos os jogadores que cumprirem as ações.

---

## 3. O QUE É TERMINANTEMENTE PROIBIDO AO DIRETOR

Para proteger a integridade constitucional da partida, o `ExperienceDirectorAI` está proibido de:

*   **Reduzir a Intensidade Soberana:** Se a intensidade constitucional for 5, a IA não pode entregar cartas de nível 1, 2, 3 ou 4 sob pretexto de "estratégia", a menos que a categoria desejada sofra starvation absoluta de cartas nível 5.
*   **Alterar a Atmosfera Selecionada:** Se o jogo iniciou em Safadeza, o diretor não pode tentar transmutar o clima inicial para "Casal Romântico Inofensivo". Ele deve direcionar os bônus e as seleções de cartas picantes desde a rodada de abertura.
*   **Adulterar Ativações de Packs:** O diretor de experiência não pode ativar pacotes inibidores ou desativar o pacote de preferência eleito de forma imperceptível durante a partida.

---

## 4. O NOVO CONTRATO OPERACIONAL DO DIRETOR (NARRATIVE STATE DTO)

O diretor de experiência passa a interagir com o pipeline de seleção de cartas estritamente por meio de um objeto imutável de estado de ritmo, sem poder interferir nos algoritmos internos de seleção:

```kotlin
package com.example.ui.gameengine

/**
 * Estado Narrativo do Diretor - Imutável
 * 
 * Descreve as preferências estéticas e psicológicas que o Diretor de Experiência
 * sugere para calibrar as pontuações na rodada atual.
 */
data class NarrativeState(
    val faseCurvaNarrativa: CurvaNarrativaFase, // Abertura, Conexão, Provocação, etc.
    val momentoDramatico: DramaticMoment,      // SUBIDA, PAUSA, DESCONTRACAO, CLIMAX
    val objetivoOcultoAtivo: HiddenObjective,  // GERAR_RISADAS, QUEBRAR_GELO, PROVOCAR
    
    // Sugestões de pesos de afinidade (Nunca exclusões rígidas)
    val categoriaSugerida: String,             // Categoria que o ritmo atual prioriza
    val bônusCategoriaSugerida: Float,         // Intensidade de preferência (ex: +15f)
    val tagsPriorizadas: Set<String>           // Tags de proximidade psicológica ativas
)

enum class CurvaNarrativaFase {
    ABERTURA,
    CONEXAO,
    CONSTRUCAO,
    PROVOCACAO,
    CLIMAX,
    DESCOMPRESSAO
}
```

Com este design, o diretor reassume o seu verdadeiro papel estratégico, atuando como o maestro que rege o espetáculo sem adulterar o tom físico dos instrumentos selecionados pelo usuário.
