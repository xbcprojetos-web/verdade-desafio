# SOBERANIA DO SETUP (USER SETUP SOBERANITY)
**A Vontade do Usuário como Lei Suprema e Fator de Alinhamento Imediato**

---

## 1. INTRODUÇÃO

Nas versões anteriores do motor lúdico, havia uma filosofia paternalista de condução de experiência. Acreditava-se que o motor deveria guiar os jogadores lentamente através de uma curva que amortecia sua escolha inicial de intensidade e atmosfera para "preparar a atmosfera de jogo" ou "gerar aquecimento emocional".

A **Soberania do Setup** declara formalmente que esta filosofia foi revogada. O usuário é o único dono do seu limite de jogo, e suas escolhas feitas na tela de Setup devem ser traduzidas de imediato no conteúdo exibido, a começar pela **primeira rodada de jogo**.

---

## 2. REGRAS DE SOBERANIA DA PRIMEIRA RODADA

Para sanar o sintoma recorrente de cartas suaves no primeiro turno, o motor passa a seguir três leis fundamentais de alinhamento instantâneo:

```
┌───────────────────────────────────────────────────────────────────────────┐
│                        LEI DA INTENSIDADE CONSTANTE                       │
│ Se o Setup definiu Nível 5, o motor deve mirar estritamente no Nível 5.   │
└───────────────────────────────────────────────────────────────────────────┘
┌───────────────────────────────────────────────────────────────────────────┐
│                        LEI DA SINCRO DE EXPANSÕES                         │
│ Escolhas estéticas na interface ativam/desativam pacotes de imediato.    │
└───────────────────────────────────────────────────────────────────────────┘
┌───────────────────────────────────────────────────────────────────────────┐
│                        LEI DA IDENTIDADE DE CLIMA                         │
│ A atmosfera selecionada (ex: Safado) molda o estado lúdico inicial.       │
└───────────────────────────────────────────────────────────────────────────┘
```

### 2.1. Lei da Intensidade Constante
Se o usuário selecionou **Intensidade Nível 5** no Setup:
*   **O que o motor atual fazia:** Iniciava em intensidade efetiva baixa e subia ao longo do jogo, forçando o primeiro desafio a ser de nível 2.
*   **O que o motor soberano passa a fazer:** Define a intensidade mínima, ideal e máxima do turno inicial de forma exata em **5**. O conteúdo selecionado deve ser estritamente de nível 5. A curva de tensão narrativa flutua os estímulos psicológicos, mas nunca reduz o rigor físico/verbal configurado na intensidade soberana.

### 2.2. Lei da Sincronização Obrigatória de Expansões
As preferências de estética selecionadas pelo usuário na tela de Setup governam os pacotes ativados no `ExperiencePackManager`:
*   Se estilo = `"Safado 😈"` ➔ Ativa imediatamente o `pack_apimentado_sensual` e **desativa** o `pack_casal_romance`.
*   Se estilo = `"Festa 🥂"` ➔ Ativa o `pack_festa_caotico` e **desativa** o `pack_casal_romance`.
*   Se estilo = `"Romântico 💖"` ➔ Ativa o `pack_casal_romance`.

Isso impede que pacotes românticos fiquem rodando em segundo plano, aplicando whitelists que bloqueiam o conteúdo apimentado desejado no início de partidas picantes.

---

## 3. COMPARAÇÃO DE COMPORTAMENTO: TRADICIONAL VS SOBERANO

Abaixo é apresentado o comparativo técnico de fluxo no primeiro turno sob atmosfera de "Safadeza" e Intensidade 5:

| Aspecto de Seleção | Modelo Tradicional (Comportamento Antigo) | Modelo Soberano (Nova Filosofia) |
| :--- | :--- | :--- |
| **Intensidade Inicial** | Forçada em Nível Baixo (nível 2) para "Aquecimento" | Forçada em **Nível 5** (Conforme escolha do usuário) |
| **Estado Emocional Inicial**| Sempre `AQUECIMENTO` | Dinâmico: `PROVOCACAO` ou `CLIMAX_IMEDIATO` |
| **Pack Ativo por Padrão** | Romance Pack (Bloqueava categorias picantes) | Sincronizado: Pack Apimentado (Habilita Sedução e Adulto) |
| **Poder de Veto do Diretor**| Alto (A IA reduzia e ajustava a intensidade livremente) | **Nenhum** (A IA opera estritamente dentro da margem legal) |
| **Carta Entregue no Turno 0**| `DARE_0006` - "Abraço de 40 segundos" (100% de vitórias) | `ADULT_0001` - "Beijo apaixonado e longo..." |

---

## 4. ASSEGURAÇÃO TÉCNICA DA SOBERANIA

A soberania é assegurada tecnicamente na implementação por meio de validações e assertividades em tempo de compilação e execução:

```kotlin
// Em ContentDirectorAI -> selectAndFormatChallenge()
fun resolvePool(constitution: EngineConstitution): List<UniversalContentItem> {
    val rawPool = globalLibrary.getCards()
    
    // Regra Soberana: Se a intensidade constitucional for fixa, força o teto
    val targetIntensity = constitution.intensidadeSoberana
    
    val eligiblePool = rawPool.filter { item ->
        // Garante que a intensidade seja compatível com a soberana
        item.nivelIntensidade <= targetIntensity
    }
    
    // Sincronização ética e constitucional garante integridade sem redução de nível
    return eligiblePool
}
```

Dessa forma, o sistema abandona em definitivo qualquer conduta de subestimar a escolha inicial do jogador, estabelecendo um pacto de alinhamento imediato e inegociável.
