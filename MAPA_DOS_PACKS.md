# MAPA DOS PACKS: DIVERGÊNCIA E INCOMPATIBILIDADE DE IDENTIFICADORES (IDs)

Este documento apresenta a auditoria forense dos pacotes de conteúdo e experiência ativos no projeto. O mapeamento revela uma desconexão total entre os IDs lidos pelo painel de Setup visual e os IDs processados pelo motor de experiência (EDS), o que gera um bloqueio sistemático de pacotes premium ou avançados (como o Pack BDSM).

---

## 1. Tabela Geral de Mapeamento e Incompatibilidades

| Nome do Pacote (Visual) | ID Usado na UI (`ContentEngine.kt`) | ID no Experience Director (`ExperiencePackManager.kt`) | ID no Content Director | Status da Integração | Gravidade do Impacto |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Pack Romântico & Sintonia** | `"pack_romantic"` | `"pack_casal_romance"` | Incompatível (Não mapeado) | **Mismatched (Desconectado)** | 🔴 Crítica (Recua para romance fofo padrão) |
| **Pack Festa & Quebra-Gelo** | `"pack_party"` | `"pack_festa_caotico"` | Incompatível (Não mapeado) | **Mismatched (Desconectado)** | 🔴 Crítica (Sistemas não se conversam) |
| **Pack Sensual & Ousado** | `"pack_spicy"` | `"pack_apimentado_sensual"` | Incompatível (Não mapeado) | **Mismatched (Desconectado)** | 🔴 Crítica (Flertes avançados bloqueados) |
| **Pack BDSM & Dominação** | `"pack_bdsm"` | *(Inexistente / Órfão)* | Incompatível (Não mapeado) | **Totalmente Perdido** | 🔴 Crítica (Fetiches e vendas indisponíveis) |
| **Pack Fantasias & Teatro** | `"pack_fantasy"` | *(Inexistente / Órfão)* | Incompatível (Não mapeado) | **Totalmente Perdido** | 🟡 Moderada (Cenários teatrais bloqueados) |
| **Pack Lua de Mel** | `"pack_honeymoon"` | *(Inexistente / Órfão)* | Incompatível (Não mapeado) | **Totalmente Perdido** | 🟡 Moderada (Bloqueado) |
| **Pack Swing & Troca** | `"pack_swing"` | *(Inexistente / Órfão)* | Incompatível (Não mapeado) | **Totalmente Perdido** | 🟡 Moderada (Bloqueado) |
| **Pack Trisal & Poliamor** | `"pack_trisal"` | *(Inexistente / Órfão)* | Incompatível (Não mapeado) | **Totalmente Perdido** | 🟡 Moderada (Bloqueado) |

---

## 2. Análise do Desengate de Dados (Data Flow Disconnect)

### 2.1. O Conflito Biunívoco de IDs
*   **A UI do Setup** utiliza como base exclusiva as definições registradas em `ContentEngine.kt`. Quando o usuário seleciona "Pack Romântico & Sintonia", a UI sinaliza que o pacote `"pack_romantic"` está selecionado.
*   **O `ExperiencePackManager.kt`** não sabe o que é `"pack_romantic"`. Ele foi configurado usando o identificador `"pack_casal_romance"`.
*   **Consequência**: Qualquer tentativa de ativar diretamente os pacotes escolhidos pelo usuário resultaria em um erro de busca ("Pack de ID pack_romantic não localizado no ExperiencePackManager"), fazendo o sistema ignorar a seleção e manter apenas as configurações clássicas fofas de fábrica.

### 2.2. O Problema das Categoria Órfãs (Packs sem Representação de Experiência)
Pacotes alternativos de extrema importância no setup (como **Pack BDSM & Dominação** e **Pack Fantasias & Teatro**) sequer possuem um correspondente lógico (`ExperiencePack` declarado) dentro de `ExperiencePackManager.kt`. 
Se o usuário selecionar esses pacotes:
1.  As dinâmicas e cartas específicas associadas a essas categorias (ex: usar vendas, amarrar lenços) não recebem nenhuma chancela de experiência ou categorias de conteúdo liberadas.
2.  Como não há um `ExperiencePack` de BDSM registrado com categorias permitidas (como `"Dominação"`, `"Sensorial"`), o filtro dinâmico de busca de cartas em `ExperiencePackManager.getFilteredContent()` as exclui preventivamente, trancando a partida em conteúdos genéricos.

---

## 3. Diretriz de Alinhamento e Solução (Para Etapas Futuras)

Para resolver definitivamente o mapa divergente de packs na fase de implementação, as seguintes estratégias de consolidação de IDs devem ser adotadas (escolhendo uma delas para implementação unificada):

### Estratégia A: Unificação de Assinaturas (Recomendado)
Refatorar as declarações estáticas em ambos os arquivos (`ContentEngine.kt` e `ExperiencePackManager.kt`) para que compartilhem **exatamente** o mesmo conjunto de IDs padrão de strings:
*   Unificar romance para: `"pack_romantic"`
*   Unificar festa para: `"pack_party"`
*   Unificar sensual para: `"pack_spicy"`
*   Criar e registrar os `ExperiencePack` ausentes no `ExperiencePackManager` com IDs `"pack_bdsm"`, `"pack_fantasy"`, etc., configurando suas respectivas categorias de conteúdo habilitadas de forma alinhada.

### Estratégia B: Registro de Tradutor/Adapter Dinâmico
Caso os modelos de dados não possam ser diretamente renomeados em virtude de persistências legadas, implementar um adaptador estático que realize o mapeamento biunívoco na inicialização do jogo:
```kotlin
object PackIdAdapter {
    private val uiToDirectorMap = mapOf(
        "pack_romantic" to "pack_casal_romance",
        "pack_party" to "pack_festa_caotico",
        "pack_spicy" to "pack_apimentado_sensual",
        "pack_bdsm" to "pack_bdsm_experiencia" // Após criar o correspondente
    )

    fun translate(uiPackId: String): String? = uiToDirectorMap[uiPackId]
}
```
