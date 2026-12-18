# NARRATIVE EXPERIENCE DIRECTOR (NED)
**Especificação Técnica do Novo Regente Narrativo e Psicológico da Sessão**

---

## 1. PARADIGMA DO NARRATIVE EXPERIENCE DIRECTOR (NED)

O **Narrative Experience Director (NED)** é a evolução arquitetural do antigo *Experience Director AI*. Ele deixa oficialmente de controlar, atenuar ou reinterpretar a **intensidade física** das rodadas (tarefa delegada estritamente ao Setup Constitucional). 

Sua missão exclusiva passa a ser a **Orquestração Narrativa, Psicológica e de Ritmo** da mesa de jogo. O NED atua como um mestre de RPG invisível, modulando a tensão verbal, os momentos dramáticos e o engajamento dos participantes sem nunca transgredir as escolhas de intensidade soberana do jogador.

---

## 2. ATRIBUIÇÕES E RESPONSABILIDADES DO NED

O NED opera unicamente sobre o eixo do **Ritmo Narrativo** e executa nove tarefas estratégicas essenciais:

```
                      ┌─────────────────────────────────┐
                      │    NARRATIVE DIRECTORY (NED)    │
                      └────────────────┬────────────────┘
                                       │
      ┌──────────────────┬─────────────┼──────────────┬──────────────────┐
      ▼                  ▼             ▼              ▼                  ▼
1. Condução         2. Tensão     3. Controle     4. Alternância  5. Sequenciamento
   de Ritmo          Dramática     de Fadiga      de Categorias      Emocional
      │                  │             │              │                  │
      ▼                  ▼             ▼              ▼                  ▼
6. Distribuição   7. Momentos     8. Modulação    9. Descanso
   de Protagonismo   de Surpresa     de Humor        Emocional
```

1.  **Condução de Ritmo:** Acelerar ou desacelerar o andamento do jogo, decidindo os instantes adequados para picos de engajamento lúdico.
2.  **Controle de Tensão Dramática:** Ajustar a proximidade psicológica e a densidade verbal dos diálogos exigidos, acompanhando as respostas implícitas dos jogadores.
3.  **Controle de Fadiga Semântica:** Monitorar a recorrência de categorias, tags e dinâmicas, sugerindo atenuadores para preservar o frescor da partida.
4.  **Alternância de Categorias:** Definir preferências estéticas de alternância (ex: após dois desafios de alta proximidade verbal, induzir um minijogo social ou pergunta conceitual).
5.  **Sequenciamento Emocional:** Conduzir o andamento da partida através das fases da **Nova Curva Narrativa** (Abertura ➔ Descoberta ➔ Conexão ➔ Construção ➔ Provocação ➔ Clímax ➔ Descompressão).
6.  **Distribuição de Protagonismo:** Garantir que todos os participantes joguem e interajam de forma equilibrada, monitorando o histórico de interações por participante.
7.  **Momentos de Surpresa:** Romper com repetições e sequenciamentos óbvios, injetando eventos, cartas especiais e dinâmicas imprevistas na mesa.
8.  **Modulação de Humor:** Sintonizar o tom descritivo das narrativas e bônus estéticos ao clima eleito pelo usuário (ex: tom irreverente em Festa, instigante e sedutor em Safadeza).
9.  **Descanso Emocional:** Saber quando a mesa atingiu picos de tensão ou excitação psicológica e introduzir cartas de "pausa lúdica" para evitar exaustão mental dos jogadores.

---

## 3. AS FRONTEIRAS DE PROIBIÇÃO DO NED (CONSTITUTIONAL VETOS)

Para evitar interferências destrutivas e salvaguardar a soberania do usuário, o NED está **expressamente proibido** de realizar as seguintes ações:

*   **Proibição 1 (Redução de Intensidade):** Se o usuário configurou Intensidade 5, o NED nunca poderá sugerir, pontuar ou forçar cartas de intensidade inferior, sob pretexto de "preparação" ou "aquecimento", a menos que o pool de cartas nível 5 sofra starvation absoluta.
*   **Proibição 2 (Troca de Clima):** O NED não pode alterar a Atmosfera soberana da partida. Se a atmosfera eleita for Safadeza, ele não pode tentar impor dinâmicas românticas pueris no início da sessão.
*   **Proibição 3 (Manipulação de Packs):** O NED está proibido de desativar o pacote de expansão selecionado ou reativar pacotes conflitantes sem intervenção explícita do usuário.
*   **Proibição 4 (Veto Técnico de Exclusão):** O NED não possui autoridade para excluir fisicamente qualquer categoria de carta do jogo. Sua ação sobre o pipeline limita-se estritamente à injeção de **Soft-Biases** (afinidades de score).

---

## 4. CONTRATO DE SAÍDA DO NED (NARRATIVE STATE DTO)

O NED se comunica com o `ContentDirectorAI` (selecionador de cartas) exclusivamente por meio de um DTO imutável de sugestão estética, garantindo o isolamento completo de responsabilidade técnica:

```kotlin
package com.example.ui.gameengine

/**
 * NarrativeState - Contrato Imutável de Ritmo do NED
 */
data class NarrativeState(
    val faseNarrativa: CurvaNarrativaFase, // ABERTURA, DESCOBERTA, CONEXAO, etc.
    val momentoDramatico: DramaticMoment,  // SUBIDA, CLIMAX, PAUSA, DESCONTRACAO
    val objetivoNarrativoAtivo: NarrativeObjective, // PROVOCAR, GERAR_RISADAS, INTIMIDADE
    
    // Soft-Biases lidos pelo ContentDirectorAI para calibrar scores
    val categoriaSugerida: String,         // ex: "Mini-Game" (preferência semântica)
    val pesoCategoriaSugerida: Float,       // ex: +15f (bônus suave de afinidade)
    val tagsPrioritarias: Set<String>      // ex: setOf("Ousado", "Toque")
)

enum class CurvaNarrativaFase {
    ABERTURA,
    DESCOBERTA,
    CONEXAO,
    CONSTRUCAO,
    PROVOCACAO,
    CLIMAX,
    DESCOMPRESSAO
}
```

Deste modo, a arquitetura blinda o motor contra anomalias comportamentais, permitindo que a inteligência do NED reja a harmonia da história sem desrespeitar os limites físicos e conceituais exigidos pelos jogadores.
