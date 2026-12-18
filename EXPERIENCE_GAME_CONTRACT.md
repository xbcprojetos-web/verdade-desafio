# EXPERIENCE GAME CONTRACT

Este documento especifica a interface técnica `ExperienceGame` que serve como o contrato único de integração de jogos no ecossistema da Plataforma Experience First.

## 1. Definição da Interface em Kotlin

Todo jogo ou dinâmica participante do catálogo da plataforma deve implementar a seguinte assinatura de contrato:

```kotlin
package com.example.ui.gameengine

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.domain.ExperienceBlueprint

interface ExperienceGame {
    /**
     * Inicializa os recursos do jogo a partir do Blueprint calibrado pela plataforma.
     * Deve extrair participantes, regras de IA, restrições e intensidade para montar o estado inicial.
     */
    fun initialize(blueprint: ExperienceBlueprint)

    /**
     * Inicia a execução do loop de gameplay principal do jogo.
     */
    fun start()

    /**
     * Pausa temporariamente a atividade e o rastreamento de tempo.
     */
    fun pause()

    /**
     * Retoma a atividade pausada.
     */
    fun resume()

    /**
     * Finaliza o jogo salvando estatísticas internas finais e gerando o relatório final.
     */
    fun finish()

    /**
     * Emite a porcentagem de progresso estimada da atividade para atualizar a HUD padrão.
     * @param progress Valor de 0.0f a 1.0f representando o progresso da dinâmica corrente.
     */
    fun emitProgress(progress: Float)

    /**
     * Envia uma memória ou nota gerada dinamicamente pelo jogo para ser salva na cápsula de memórias.
     */
    fun emitMemory(title: String, memory: String)

    /**
     * Libera recursos de memória, limpa coroutines e encerra instâncias de forma limpa.
     */
    fun release()

    /**
     * Composable para renderização da gameplay.
     */
    @Composable
    fun Render(modifier: Modifier)
}
```

---

## 2. Regras de Ouro de Conformidade

*   **Proibição de Construtores Vazios sem Contexto:** Os jogos nunca devem inicializar seu estado utilizando valores estáticos ou mocks globais se houver uma sessão ativa configurada.
*   **Gestão de Recursos de Áudio/Sensores:** Recursos pesados como acelerômetros, microfones ou engines de som devem ser alocados dentro do método `initialize()` e obrigatoriamente liberados dentro do método `release()`.
*   **Emissão Obrigatória de Progresso:** A barra de progresso do HUD principal é retroalimentada pelas chamadas do jogo para o método `emitProgress()`. Recomenda-se chamar essa função a cada avanço de rodada ou revelação de pergunta.
