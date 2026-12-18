# CONSTITUIÇÃO DA SESSÃO (SESSION CONSTITUTION)
**Especificação do Objeto de Dados Imutável de Governança Lúdica**

---

## 1. INTRODUÇÃO E FILOSOFIA CONSTITUCIONAL

A **Constituição da Sessão** representa o Nível 1 da arquitetura de **Verdade ou Desafio Extremo**. Ela foi projetada sob o princípio absoluto de que a vontade declarada do usuário no Setup do jogo é a **lei soberana e suprema** da partida.

Este documento especifica o objeto de dados imutável que sela as escolhas do usuário no momento de início do jogo, blindando-as contra qualquer tentativa de modificação, atenuação ou censura invisível por parte de qualquer módulo lógico de IA ou subsistema do motor.

---

## 2. ARQUITETURA DO CONTRATO DE GESTÃO (KOTLIN SPECIFICATION)

Abaixo está a definição física e de engenharia de software da classe imutável `SessionConstitution`:

```kotlin
package com.example.ui.gameengine

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * SessionConstitution - O Objeto Imutável e Soberano da Partida
 * 
 * Instanciado uma única vez na transição da tela de Setup para a Gameplay.
 * Todas as propriedades são declaradas como constantes (val) de leitura exclusiva.
 */
@Serializable
data class SessionConstitution(
    val constitutionId: String = UUID.randomUUID().toString(),
    val creationTimestamp: Long = System.currentTimeMillis(),
    
    // 1. Eixos Soberanos do Usuário
    val atmosferaSoberana: String,               // ex: "Safado 😈", "Festa 🥂", "Romântico 💖"
    val intensidadeSoberana: Int,               // constante determinista obrigatória: 1..5
    val modoDeJogoSoberano: SessionGameMode,     // ex: CASAL, GRUPO, INTIMO
    
    // 2. Fronteiras de Segurança e Limites de Tabus
    val consentimentoObrigatorio: Boolean = true,
    val limitesTabusExcluidos: Set<String>,      // ex: setOf("Marcas", "Dor", "Humilhação")
    val nivelSegurancaFisica: PhysicalSafetyLevel,
    
    // 3. Configurações Técnicas de Ingestão
    val packAtivoId: String,                    // ID do pacote de preferência associado ao estilo
    val totalParticipantesIniciais: Int,
    val listaParticipantes: List<PlayerProfileDTO>
)

enum class SessionGameMode {
    CASAL,      // Partida entre 2 participantes de relacionamento próximo
    GRUPO,      // Partida social entre 3 ou mais pessoas
    INTIMO,     // Partida intimista ou de alta sedução para casais
    FESTA       // Partida descontraída para reuniões sociais e diversão coletiva
}

enum class PhysicalSafetyLevel {
    SAFE_SPACE, // Apenas dinâmicas verbais, perguntas e interações de toque nulo
    MODERATE,   // Permite abraços, massagens leves nos ombros e toques cordiais
    EXTREME     // Permite carícias intensas, sussurros e ações da categoria adulta
}

@Serializable
data class PlayerProfileDTO(
    val playerId: String,
    val nomeExibicao: String,
    val generoIdentificado: String,
    val orientacaoAfetiva: String
)
```

---

## 3. MECANISMO DE PROTEÇÃO DA CONSTITUIÇÃO (SECURITY LOCKS)

A integridade do objeto constitucional é mantida por meio de barreiras de proteção técnica implementadas nas seguintes camadas:

1.  **Imutabilidade por Compilação (`val`):** A ausência de propriedades declaradas como `var` impede qualquer modificação direta de variáveis em tempo de execução.
2.  **Encapsulamento de StateFlow:** O `GameSessionState` (gerenciador do estado da gameplay) expõe a Constituição apenas como um fluxo de leitura seguro:
    ```kotlin
    private val _constitution = MutableStateFlow<SessionConstitution>(initialConstitution)
    val constitution: StateFlow<SessionConstitution> = _constitution.asStateFlow()
    ```
    Não são fornecidas APIs ou assinaturas de métodos mutáveis como `.updateConstitution()` ou semelhantes. A única forma de alterar a constituição é reiniciando a sessão de jogo e retornando à tela de Setup.
3.  **Veto de Clonagem Parcial:** Outros componentes de inteligência artificial (como o NED) não possuem referências ao método `_constitution` privado, ficando tecnicamente impossibilitados de realizar cópias mutantes com alteração de intensidade soberana.

---

## 4. IMPACTO COMPORTAMENTAL NA ARQUITETURA

A instituição da `SessionConstitution` altera profundamente o comportamento do jogo:
*   **Respeito Imediato à Intensidade:** A intensidade ideal é fixada no exato nível escolhido pelo usuário. O motor de score elimina qualquer lógica de atenuação de nível.
*   **Coerência de Atmosfera:** A atmosfera de jogo é fixada desde a primeira rodada. Se o usuário escolher Safadeza, o jogo inicia no estado de Safadeza de forma imediata e irrevogável.
*   **Filtro Inegociável de Sobrevivência:** A Constituição torna-se a primeira barreira do pipeline de tomada de decisões. Nenhuma carta incompatível com a moldura constitucional poderá ser enviada para a fase de pontuação ou formatação textual.
