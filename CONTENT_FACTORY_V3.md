# CONTENT FACTORY V3 — SISTEMA EDITORIAL ENTERPRISE

Bem-vindo ao **Content Factory V3**, a evolução definitiva da engine editorial do nosso ecossistema de entretenimento adulto e de conexão íntima para casais e grupos.

Nesta especificação, superamos o modelo de catálogo de "cartas estáticas" e consolidamos a arquitetura de **Bibliotecas Especializadas**. Este documento detalha a fundação teórica, a arquitetura de dados e os princípios de design que orientam a expansão e classificação de conteúdo para atingir a meta corporativa de aproximadamente **6.300 cartas ativas**.

---

## 1. A FILOSOFIA EDITORIAL

O motor de jogo (Game Engine) e o *Experience Director AI* foram projetados com alto nível de acoplamento conceitual em relação à inteligência de regras, mas total desacoplamento editorial. Isso significa que as mecânicas operam em um vácuo comportamental até que as cartas forneçam a atmosfera desejada.

Sob a filosofia do **Content Factory V3**, cada atmosfera de jogo deve se comportar como um universo paralelo. O jogador que ativa o **Pack BDSM (Intensidade 5)** deve vivenciar um tom, vocabulário e rigor psicológico drasticamente diferentes daquele que joga o **Pack Romântico (Intensidade 5)**. 

### Pilares de Sucesso:
1. **Identidade Estrita por Pack:** Vocabulário qualificado e gatilhos linguísticos específicos de cada tema.
2. **Personalidade por Nível de Intensidade:** Progressão segura do nível 1 (aquecimento/quebra-gelo) ao nível 5 (clímax/extremo).
3. **Elegância Editorial:** Abordagem refinada e literária que evita termos vulgares ou pornografia direta, focando na tensão dramática e cumplicidade consensual.
4. **Respeito Absoluto a Limites:** Tratamento impecável de segurança através de *safewords*, restrições físicas e emocionais claras.

---

## 2. METADADOS E ESTRUTURA OFICIAL

Para garantir compatibilidade com o motor de seleção do *ContentDirectorAI*, cada entrada na biblioteca é indexada por uma rica matriz de metadados:

```kotlin
data class UniversalContentItem(
    val id: String,                         // Identificador Único Universal (ex: ROM_0001, BDSM_0542)
    val textTemplate: String,               // Texto dinâmico com placeholders ([PLAYER], [TARGET])
    val categoria: String,                  // Categoria Oficial (ex: Pergunta, Desafio, Ação Sensorial)
    val subcategoria: String,               // Subcategoria refinada (ex: Confissão, Limites, Controle)
    val tipo: String,                       // Tipo físico de renderização (ex: Texto, Ação, Carta Especial)
    val modoSuportado: List<String>,        // Modos de Jogo (Casal, Grupo, Trisal, etc.)
    val quantidadeMinima: Int,              // Mínimo de participantes necessários
    val quantidadeMaxima: Int,              // Máximo de participantes
    val nivelIntensidade: Int,              // Nível Sênior de Intensidade (1 a 5)
    val idadeMinima: Int,                   // Classificação indicativa (ex: 18)
    val premium: Boolean,                   // Exclusividade de licença premium
    val nsfw: Boolean,                      // Marcador de conteúdo maduro
    val casal: Boolean,                     // Habilitado para Casal
    val grupo: Boolean,                     // Habilitado para Grupo
    val festa: Boolean,                     // Habilitado para Festa/Casual
    val swing: Boolean,                     // Habilitado para Swing/Estilo de Vida
    val lgbt: Boolean,                      // Inclusividade e neutralidade de gênero
    val hetero: Boolean,                    // Compatibilidade heteronormativa opcional
    val trisal: Boolean,                    // Habilitado para Trisais
    val poliamor: Boolean,                  // Habilitado para Poliamor
    val tempoEstimado: Int,                 // Duração média da ação em segundos (ex: 30)
    val tempoIdealSessao: Int,              // Momento ideal em segundos da sessão de jogo
    val perfilPsicologicoRecomendado: String,// Perfil comportamental (ex: "Tímido", "Ousado", "Dominante")
    val climaIdeal: String,                 // Estágio emocional (ex: "Aquecimento", "Conexão", "Clímax")
    val objetivoEmocional: String,          // Propósito psicológico da carta
    val pesoNarrativo: String,              // Impacto no enredo da partida (baixo, medio, alto)
    val probabilidade: Float,               // Peso de sorteio na roleta estatística (0.0 a 1.0)
    val tags: List<String>                  // Palavras-chave para filtros dinâmicos de IA
)
```

---

## 3. PLANEJAMENTO DE VOLUMETRIA (DLCS E IA)

Para transformar o ecossistema em um modelo altamente escalável para futuras expansões por compra in-app (DLCs) e geração de conteúdo assistida por Inteligência Artificial em tempo real, a biblioteca está formatada na seguinte matriz de volumetria:

| Experiência de Destino (Pack) | Cartas Planejadas | Atmosfera Dominante | Foco Psicossocial |
| :--- | :---: | :--- | :--- |
| **Pack Romance** | 800 | Romântica / Afetiva | Fortalecimento de Vínculo, Cumplicidade e Intimidade |
| **Pack Safado** | 1000 | Safada / Apimentada | Provocação Sensual, Flerte e Jogos de Atração |
| **Pack BDSM** | 1000 | Dominação e Controle | Dinâmicas de Poder Consensuais, Sensorial e Confiança |
| **Pack Fantasia** | 800 | Fantástica / Roleplay | Cenários, Personagens Imaginativos e Teatralidade |
| **Pack Festa** | 800 | Caótica / Festa | Risadas, Quebra-gelo, Descontraído e Social |
| **Pack Swing** | 700 | Coletiva / Interativa | Troca consensual, Integração Multipartidária |
| **Pack Trisal** | 600 | Equilibrada | Relações triplas, Sincronia e Harmonia Equivalente |
| **Pack Lua de Mel** | 600 | Sensual Romântica | Descoberta Íntima Profunda, Toques Iniciais e Declarações |
| **TOTAL GERAL** | **6.300** | — | **Ecossistema Escalável de Conexão Íntima** |

---

## 4. O PAPEL DO CONTENTDIRECTORAI

O *ContentDirectorAI* funciona como o curador algorítmico que consome esta volumetria. Ele analisa continuamente:
1. O nível ativo de intensidade da sessão (`EngineSession.intensidadeSoberana`).
2. A atmosfera selecionada pelos jogadores.
3. O histórico recente de cartas exibidas (para evitar repetição num limite de 5 turnos).
4. O perfil de jogo predominante.

Com a reestruturação da biblioteca, o *ContentDirectorAI* garante que, mesmo que o pool cresça para mais de 6.000 cartas, a precisão e a segurança se mantenham intactas, sem impacto no desempenho computacional do dispositivo móvel.
