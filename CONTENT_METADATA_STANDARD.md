# PADRÃO DE METADADOS DE CONTEÚDO (CONTENT_METADATA_STANDARD.md)

Este documento define formalmente a estrutura de metadados obrigatória para cada item de conteúdo no ecossistema do jogo. Todos os conteúdos criados no futuro, incluindo pacotes de expansão oficiais ou de terceiros, devem aderir a este padrão de modelagem de dados para garantir a integridade do **Experience Director AI**.

---

## 1. ESQUEMA DE DADOS DA ENTIDADE DE CONTEÚDO

Cada carta (ou item de conteúdo) é representada lógicamente por um objeto contendo os seguintes atributos obrigatórios e opcionais estruturados:

| Atributo | Tipo de Dado | Obrigatório | Descrição |
| :--- | :--- | :---: | :--- |
| `id` | String | Sim | Identificador único global (UUID ou prefixo legível do pacote, ex: `base_v1_001`). |
| `familia` | Enum | Sim | Grupo macro de jogo (`VERDADE`, `DESAFIO` ou `METAGAME`). |
| `categoria` | String | Sim | Classificação mecânica primária (conforme sistema de classificação oficial). |
| `subcategoria` | String | Sim | Segmentação temática específica. |
| `nivel_intensidade_min` | Float | Sim | Intensidade mínima recomendada para ativação (escala de 1.0f a 5.0f). |
| `nivel_intensidade_max` | Float | Sim | Intensidade máxima suportada pela carta (escala de 1.0f a 5.0f). |
| `atmosferas_compativeis`| List<String> | Sim | Lista de climas ideais para sorteio (ex: `Leve`, `Romântico`, `Festa`, `Provocação`, `Sensual`, `Adulto`, `Caótico`). |
| `jogadores_min` | Int | Sim | Quantidade mínima de participantes ativos no cenário da carta (padrão: `1`). |
| `jogadores_max` | Int | Sim | Quantidade máxima de participantes envolvidos (padrão: `2` ou mais). |
| `tipo_interacao` | Enum | Sim | Forma de execução (`SOLO`, `PAR_AFINIDADE`, `PAR_OPONENTE`, `COLETIVO`, `GLOBAL`). |
| `tempo_estimado_segundos`| Int | Sim | Tempo médio para conclusão do desafio em segundos (padrão: `60`). |
| `requer_contato_fisico` | Boolean | Sim | Se o cumprimento exige aproximação ou toque corporal direto entre jogadores. |
| `requer_objetos` | Boolean | Sim | Se exige adereços físicos externos (copos, cartas extras, gelo, moedas, etc.). |
| `pode_gerar_punicao` | Boolean | Sim | Se a falha no cumprimento resulta em um castigo ou debuff no metagame. |
| `pode_gerar_recompensa`| Boolean | Sim | Se o sucesso concede XP extra, buffs ou cartas de vantagem (Power-Up). |
| `tags_emocionais` | List<String> | Sim | Sentimentos gerados pela carta (ex: `Riso`, `Tensão`, `Cumplicidade`, `Nostalgia`, `Provocação`). |
| `tags_psicologicas` | List<String> | Sim | Dinâmica de grupo envolvida (ex: `Exposição Social`, `Verbalização`, `Audácia`, `Confiança`). |
| `peso_selecao_base` | Float | Sim | Peso de prioridade intrínseco para o cálculo probabilístico (padrão: `1.0f`). |
| `prioridade_narrativa` | Float | Sim | Prioridade de aparecimento em arcos cênicos ou climáticos de pico (escala de 0 a 1). |
| `compatibilidade_expansao`| List<String> | Sim | IDs de expansões/packs que habilitam ou enriquecem esta dinâmica. |
| `text_template` | String | Sim | O texto principal da carta com chaves de substituição (ex: `{active_player}`). |

---

## 2. ESQUEMA DE SERIALIZAÇÃO DE REFERÊNCIA (JSON)

Para fins de portabilidade e integração futura em bancos de dados remotos ou carregamento a partir de arquivos `.json` de expansão externos, o formato de serialização de referência é o seguinte:

```json
{
  "id": "exp_sensual_014",
  "familia": "DESAFIO",
  "categoria": "Dinâmica Romântico-Sensual",
  "subcategoria": "Sensualidade",
  "nivel_intensidade_min": 3.0,
  "nivel_intensidade_max": 4.0,
  "atmosferas_compativeis": ["Provocação", "Sensual"],
  "jogadores_min": 2,
  "jogadores_max": 2,
  "tipo_interacao": "PAR_AFINIDADE",
  "tempo_estimado_segundos": 90,
  "requer_contato_fisico": true,
  "requer_objetos": false,
  "pode_gerar_punicao": true,
  "pode_gerar_recompensa": true,
  "tags_emocionais": ["Cumplicidade", "Tensão", "Provocação"],
  "tags_psicologicas": ["Confiança", "Exposição Social"],
  "peso_selecao_base": 1.2,
  "prioridade_narrativa": 0.8,
  "compatibilidade_expansao": ["pack_provocacao_v1", "pack_casais_vip"],
  "text_template": "{active_player} deve sussurrar um segredo picante no ouvido de {target_player} ou beber duas doses como punição."
}
```

---

## 3. DECLARAÇÃO DE MODELO FORTEMENTE TIPADO (KOTLIN)

Esta é a definição de referência da classe de dados em Kotlin para compatibilidade com o ecossistema Android e frameworks de serialização (Ktor/Kotlinx Serialization):

```kotlin
package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameFamily {
    VERDADE,
    DESAFIO,
    METAGAME
}

@Serializable
enum class InteractionType {
    SOLO,
    PAR_AFINIDADE,
    PAR_OPONENTE,
    COLETIVO,
    GLOBAL
}

@Serializable
data class ContentMetadataStandard(
    val id: String,
    val familia: GameFamily,
    val categoria: String,
    val subcategoria: String,
    val nivelIntensidadeMin: Float,
    val nivelIntensidadeMax: Float,
    val atmosferasCompativeis: List<String>,
    val jogadoresMin: Int,
    val jogadoresMax: Int,
    val tipoInteracao: InteractionType,
    val tempoEstimadoSegundos: Int,
    val requerContatoFisico: Boolean,
    val requerObjetos: Boolean,
    val podeGerarPunicao: Boolean,
    val podeGerarRecompensa: Boolean,
    val tagsEmocionais: List<String>,
    val tagsPsicologicas: List<String>,
    val pesoSelecaoBase: Float = 1.0f,
    val prioridadeNarrativa: Float = 0.5f,
    val compatibilidadeExpansao: List<String>,
    val textTemplate: String
)
```

---

## 4. VALIDAÇÃO DE INTEGRIDADE DA ARQUITETURA

O carregamento da biblioteca ou a importação de novos pacotes pelo `ExperiencePackManager` deve executar testes unitários ou rotinas internas de validação para garantir as seguintes restrições:
1.  **Finitude de Intensidade:** O valor de `nivel_intensidade_min` deve ser estritamente menor ou igual a `nivel_intensidade_max`, e ambos devem estar contidos na escala fechada de `[1.0, 5.0]`.
2.  **Disponibilidade de Jogadores:** `jogadores_min` não pode ser maior que `jogadores_max`.
3.  **Template de Texto Não Vazio:** O `text_template` não pode ser vazio e deve conter marcadores sintaticamente válidos (chaves fechadas, ex: `{active_player}`).
4.  **Chave de Unicidade de ID:** Nenhum ID de conteúdo pode colidir dentro da biblioteca unificada em execução. Chaves duplicadas devem ser rejeitadas pelo gerenciador com alertas explícitos no log.
