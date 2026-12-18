# CONSTITUIÇÃO DO MOTOR (ENGINE CONSTITUTION)
**Especificação Técnica do Objeto Imutável de Configuração da Sessão**

---

## 1. INTRODUÇÃO E CONTEXTO

O projeto **Verdade ou Desafio Extremo** passa a adotar um modelo constitucional de autoridade de decisões. No modelo anterior, as escolhas do usuário durante a tela de Setup podiam ser atenuadas ou ignoradas por componentes invisíveis do motor (como o gerenciador de pacotes e o diretor emocional) sob o pretexto de "preparar" ou "proteger" os jogadores.

Esta violação de expectativa é sanada pela instituição da **Constituição do Motor (Nível 1)**. A Constituição estabelece que as escolhas do usuário são soberanas, expressas por um objeto de dados imutável criado no início da sessão e blindado contra modificações secundárias por qualquer outro agente lúdico ou técnico.

---

## 2. ESPECIFICAÇÃO DO CONTRATO CONSTITUCIONAL (KOTLIN CONTRACT)

Abaixo está a definição formal do contrato imutável da Constituição do Motor (`EngineConstitution`):

```kotlin
package com.example.ui.gameengine

import kotlinx.serialization.Serializable

/**
 * Constituição do Motor - Nível 1 (Imutável)
 * 
 * Este objeto é gerado estritamente no momento em que o usuário toca em "Iniciar Jogo"
 * e permanece inalterável por toda a vida útil da sessão lúdica.
 */
@Serializable
data class EngineConstitution(
    val sessionId: String,
    val timestamp: Long,
    
    // 1. Soberania do Setup
    val atmosferaSoberana: String,            // ex: "Safado 😈", "Festa 🥂", "Romântico 💖"
    val intensidadeSoberana: Int,            // constante determinista: 1..5
    val modoSoberano: SessionGameMode,        // ex: CASAL, GRUPO, APIMENTADO
    
    // 2. Fronteiras de Segurança e Consentimento
    val consentimentoAtivo: Boolean,
    val limitesAtivos: Set<String>,          // Filtros de tabus excluídos
    val segurancaNivelFisico: PhysicalSecurityLevel,
    
    // 3. Configuração Técnica Inicial
    val packInicialId: String,               // ID do pacote de inicialização preferencial
    val quantidadeJogadores: Int,
    val participantesAtivos: List<PlayerProfile>
)

enum class SessionGameMode {
    CASAL,
    GRUPO,
    FESTA,
    INTIMO
}

enum class PhysicalSecurityLevel {
    SAFE_SPACE,     // Sem interações de alto toque
    MODERATE,       // Toques suaves consentidos
    EXTREME         // Atribuições completas do motor apimentado
}

@Serializable
data class PlayerProfile(
    val id: String,
    val nome: String,
    val genero: String,
    val orientacao: String
)
```

---

## 3. GARANTIAS DE BLINDAGEM E IMUTABILIDADE

Para assegurar que nenhum outro componente consiga adulterar ou reinterpretar a Constituição, o sistema impõe três barreiras de isolamento:

1.  **Imutabilidade por Declaração (`val`):** Todas as propriedades de `EngineConstitution` são definidas como de leitura apenas (`val`) e contêm coleções intrinsecamente imutáveis (como `Set` e `List` de tipos primitivos ou DTOs selados).
2.  **Singleton de Acesso Exclusivo (`GameSessionState`):** O estado ativo do jogo expõe a Constituição por meio de um fluxo de leitura unificado imutável (`StateFlow<EngineConstitution>`). Não são fornecidas funções de escrita (`set` ou mutabilidade pública) após a criação da partida.
3.  **Barreira de Cópia Retratada:** Métodos internos de outros componentes (como `ContentDirectorAI` ou `ExperienceDirectorAI`) são proibidos de invocar a função `.copy()` sobre a constituição para mascarar modificações. Qualquer tentativa de burlar essas propriedades gerará inconsistência técnica detectada na compilação.

---

## 4. IMPACTO DA CONSTITUIÇÃO NA ARQUITETURA

Com a instituição deste objeto:
*   **A intensidade soberana** (ex: Nível 5) torna-se uma constante inegociável. O diretor ou o selecionador de conteúdo não podem tentar "aquecer" o jogo entregando cartas de nível inferior para "proteger" a mesa, a menos que a biblioteca sofra starvation absoluta de cartas desse nível.
*   **A atmosfera soberana** (ex: Safadeza) passa a determinar a tipagem principal e o tom da narrativa. Ela não pode ser sobreposta por pacotes padrão passivos.
*   A Constituição torna-se o **filtro de sobrevivência número zero** em qualquer pipeline de seleção futura.
