package com.example.ui.gameengine

import android.util.Log
import kotlin.random.Random
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import com.example.data.model.Challenge
import com.example.data.api.GeminiAdvisor
import org.json.JSONObject

// =========================================================================
// 1. DATA MODELS & PLUGGABLE INTERFACE
// =========================================================================

/**
 * Highly detailed configuration context representing the entire state of the match,
 * table vibe, and social/psychological factors at any given instant.
 */
data class ContentContext(
    val playerNames: List<String> = emptyList(),
    val nicknames: Map<String, String> = emptyMap(),
    val playerCount: Int = 0,
    val couples: List<Pair<String, String>> = emptyList(),
    val groups: List<String> = emptyList(),
    val currentOrder: List<String> = emptyList(),
    val round: Int = 1,
    val clima: String = "Descontraído", // high-level vibe: "Festa", "Romântico", "Picante", "Descontraído", "Tenso"
    val intensity: Int = 0, // 1 to 5 (0 means "query Difficulty Engine/ExperienceDirector")
    val vibe: String = "Normal",
    val psychologicalProfile: String = "Equilibrado", // e.g., "Competitivo", "Romântico", "Brincalhão", "Tímido", "Provocador"
    val gameMode: String = "Casal",
    val experience: Int = 1, // session turn
    val socialDistance: String = "Conhecidos", // "Intimos", "Amigos", "Conhecidos"
    val permittedContact: String = "Leve", // "Nenhum", "Leve", "Intimo"
    val history: List<String> = emptyList(),
    val saturation: Map<String, Int> = emptyMap(),
    val hiddenObjectives: List<String> = emptyList(),
    val sessionDna: String = "GEN_ALPHA_PREMIUM_SESSION",
    val activePersonality: String = ContentTelemetry.activePersonality.value // "Elegante", "Sarcástico", "Misterioso", "Sexy", "Engraçado", "Formal"
)

/**
 * Selection Details for Live Debugging & Telemetry Panels
 */
data class SelectionLog(
    val timestamp: Long,
    val contentType: String,
    val chosenContent: String,
    val selectionTimeMs: Long,
    val scoreDetails: String,
    val selectionReason: String,
    val activeProvider: String,
    val activePersonality: String,
    val filteredOutCount: Int,
    val totalAvailableCount: Int
)

/**
 * Global Telemetry and Diagnostics Panel Registry
 */
object ContentTelemetry {
    val activeProviderName = mutableStateOf("OfflineContentProvider")
    val activePersonality = mutableStateOf("Elegante")
    val totalContentsAvailable = mutableStateOf(100)
    val totalContentsFiltered = mutableStateOf(0)
    val logsHistory = mutableStateListOf<SelectionLog>()

    fun recordLog(log: SelectionLog) {
        logsHistory.add(0, log) // Insert at top
        if (logsHistory.size > 50) {
            logsHistory.removeAt(logsHistory.size - 1)
        }
    }
    
    fun clearLogs() {
        logsHistory.clear()
    }
}

/**
 * Pluggable Content Provider Architecture.
 * Allows replacing the generation layer seamlessly (Gemini, Local LLM, Offline, etc.)
 */
interface ContentProvider {
    fun name(): String
    suspend fun gerarPergunta(context: ContentContext): String
    suspend fun gerarDesafio(context: ContentContext): String
    suspend fun gerarEvento(context: ContentContext): String
    suspend fun gerarCarta(context: ContentContext): String
    suspend fun gerarNarracao(context: ContentContext, templateType: String): String
    suspend fun gerarDesafioEstruturado(context: ContentContext): Challenge
    suspend fun obterConselhoRelacionamento(context: ContentContext, prompt: String): String
}

// =========================================================================
// 2. REGISTRY OF THE ACTIVE PROVIDER
// =========================================================================

object ContentProviderRegistry {
    private var currentProvider: ContentProvider = OfflineContentProvider
    
    fun registerProvider(provider: ContentProvider) {
        currentProvider = provider
        ContentTelemetry.activeProviderName.value = provider.name()
        Log.i("ContentProviderRegistry", "Provider switched to: ${provider.name()}")
    }
    
    fun getActiveProvider(): ContentProvider {
        return currentProvider
    }
}

// =========================================================================
// 3. OFFLINE INTELLIGENCE IMPLEMENTATION (DETERMINISTIC & WEIGHTED)
// =========================================================================

object OfflineContentProvider : ContentProvider {
    private const val TAG = "OfflineContentProvider"
    
    override fun name(): String = "OfflineContentProvider"

    // Global Cache/Anti-Repetition sets (IDs or exact texts used)
    private val globalRepetitionCache = mutableSetOf<String>()

    // Base Question Templates (Massive Database)
    private val baseQuestions = listOf(
        // === GRUPO & FESTA (NÍVEIS 1 A 3) ===
        BaseTemplate("q_grp_1", "{jogador1}, qual o mico mais hilário ou embaraçoso que você já passou em uma festa ou evento social?", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa", "Tímido")),
        BaseTemplate("q_grp_2", "Se {jogador1} e {jogador2} tivessem que formar uma dupla de vilões de desenho animado, qual seria o plano maligno de vocês?", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("q_grp_3", "Votação Rápida da Galera: {grupo}, quem nesta mesa é o mais provável de esquecer onde estacionou o carro?", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("q_grp_4", "{jogador1}, se você pudesse trocar de vida por 24 horas com qualquer pessoa presente na mesa, quem escolheria e por quê?", 1..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa", "Equilibrado")),
        BaseTemplate("q_grp_5", "{jogador1}, qual foi a primeira impressão sincera que você teve de {jogador2} quando se conheceram?", 1..2, listOf("Descontraído", "Festa"), listOf("Brincalhão", "Tímido", "Festa")),
        BaseTemplate("q_grp_6", "{jogador1}, qual é a mania mais engraçada ou bizarra de {jogador2} que você já presenciou?", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("q_grp_7", "Pergunta Coletiva: {grupo}, qual é a música oficial do grupo quando vocês se reúnem para comemorar?", 1..2, listOf("Festa"), listOf("Festa", "Brincalhão")),
        BaseTemplate("q_grp_8", "{jogador1}, se você estivesse preso em uma ilha deserta e só pudesse levar {jogador2} ou {jogador3}, quem traria mais utilidade ou diversão?", 2..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Competitivo")),
        BaseTemplate("q_grp_9", "{jogador1}, se você pudesse descobrir um segredo inofensivo sobre {jogador2}, qual área você investigaria?", 2..3, listOf("Festa", "Descontraído"), listOf("Provocador", "Brincalhão")),
        BaseTemplate("q_grp_10", "{jogador1}, qual é o traço mais atraente ou charmoso na personalidade de {jogador2}?", 2..3, listOf("Festa", "Romântico"), listOf("Brincalhão", "Provocador")),
        BaseTemplate("q_grp_11", "Votação de Mesa: {grupo}, se a casa estivesse caindo, quem da galera seria o primeiro a salvar a bebida antes de tudo?", 1..3, listOf("Festa"), listOf("Brincalhão", "Festa")),
        BaseTemplate("q_grp_12", "{jogador1}, qual foi a conversa de WhatsApp ou mensagem de áudio mais engraçada que você já enviou sem querer no grupo?", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Tímido")),
        BaseTemplate("q_grp_13", "{jogador1}, qual é a sua técnica infalível de quebrar o gelo quando encontra uma roda de amigos nova?", 1..2, listOf("Festa"), listOf("Brincalhão", "Festa")),
        BaseTemplate("q_grp_14", "{jogador1}, se {jogador2} te chamasse para um selinho amigável de desafio agora, você aceitaria de primeira ou faria suspense?", 3..3, listOf("Festa", "Picante"), listOf("Provocador", "Brincalhão")),
        BaseTemplate("q_grp_15", "{jogador1}, quem nesta mesa de jogo tem o riso mais contagioso e escandaloso do grupo?", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),

        // === CASAL (NÍVEIS 1 A 5) ===
        BaseTemplate("q1", "Diga três qualidades que você mais admira em {partner_a}.", 1..2, listOf("Romântico", "Descontraído"), listOf("Romântico", "Tímido")),
        BaseTemplate("q2", "Se você pudesse passar um dia inteiro trancado em um quarto com {partner_a}, qual seria a primeira atividade que fariam?", 3..4, listOf("Picante", "Romântico"), listOf("Romântico", "Provocador", "Sensual")),
        BaseTemplate("q3", "Qual foi a primeira impressão sincera que você teve de {player_b} e como isso mudou com o tempo?", 1..3, listOf("Descontraído", "Festa"), listOf("Brincalhão", "Equilibrado", "Tímido")),
        BaseTemplate("q4", "Se {player_a} e {player_b} fossem um casal de cinema, qual filme melhor definiria a química entre vocês e por quê?", 2..3, listOf("Romântico", "Descontraído"), listOf("Romântico", "Equilibrado")),
        BaseTemplate("q5", "Revele um segredo ou fantasia inusitada que você nunca contou a ninguém na mesa, especialmente para {partner_a}.", 4..5, listOf("Picante"), listOf("Provocador", "Extremamente Ousado", "Sensual")),
        BaseTemplate("q6", "Qual é a mania mais irritante, porém adorável, que {partner_a} possui e que faz você sorrir escondido?", 1..2, listOf("Romântico", "Descontraído"), listOf("Romântico", "Tímido")),
        BaseTemplate("q7", "Se você pudesse roubar uma habilidade ou traço de personalidade de {player_b}, o que seria?", 1..2, listOf("Descontraído", "Festa"), listOf("Brincalhão", "Equilibrado")),
        BaseTemplate("q8", "Qual foi o momento em que você se sentiu mais sintonizado ou conectado emocionalmente com {partner_a} nesta semana?", 2..3, listOf("Romântico"), listOf("Romântico", "Tímido")),
        BaseTemplate("q9", "O que {player_a} faria se ganhasse uma noite livre inteiramente dedicada aos caprichos de {partner_a}?", 3..4, listOf("Picante", "Romântico"), listOf("Romântico", "Provocador", "Sensual")),
        BaseTemplate("q10", "Qual foi a mentira mais boba ou desculpa criativa que você já usou para fugir de um compromisso e ficar com {partner_a}?", 1..3, listOf("Descontraído"), listOf("Brincalhão", "Romântico")),
        BaseTemplate("q11", "Se a mesa de jogo estivesse pegando fogo e você só pudesse salvar {player_b} ou o seu prêmio do jogo, quem você salvaria?", 1..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Competitivo")),
        BaseTemplate("q12", "Qual é o seu maior medo em relação ao futuro de vocês e como {partner_a} ajuda a acalmá-lo?", 2..3, listOf("Romântico"), listOf("Romântico", "Tímido")),
        BaseTemplate("q13", "Qual toque de {partner_a} faz sua espinha tremer instantaneamente de forma incontrolável?", 3..5, listOf("Picante"), listOf("Provocador", "Sensual", "Extremamente Ousado")),
        BaseTemplate("q14", "Se você pudesse descrever o cheiro ou a energia de {player_b} em apenas uma palavra exótica, qual seria?", 1..3, listOf("Romântico", "Descontraído"), listOf("Romântico", "Tímido", "Equilibrado")),
        BaseTemplate("q15", "Qual brincadeira ou flerte ousado {partner_a} fez recentemente que deixou você totalmente sem palavras?", 2..4, listOf("Picante", "Romântico"), listOf("Romântico", "Provocador", "Sensual")),
        BaseTemplate("q16", "Qual fantasia ou lugar inusitado que você gostaria de explorar a dois no próximo final de semana?", 4..5, listOf("Picante"), listOf("Sensual", "Extremamente Ousado")),
        BaseTemplate("q17", "Qual o detalhe do corpo de {partner_a} que você mais gosta de admirar em momentos a sós?", 3..5, listOf("Picante", "Romântico"), listOf("Sensual", "Provocador"))
    )

    // Base Challenge Templates (Massive Database)
    private val baseChallenges = listOf(
        // === GRUPO & FESTA (DESAFIOS ATE NÍVEL 3) ===
        BaseTemplate("c_grp_1", "{jogador1}, faça uma imitação hilária de {jogador2} pedindo a conta em um restaurante requintado por 20 segundos!", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("c_grp_2", "{jogador1}, faça uma dança totalmente sem som por 30 segundos enquanto {jogador2} faz a sonoplastia com a boca!", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("c_grp_3", "Desafio de Galera: {jogador1} e {jogador2} devem se encarar em silêncio por 30 segundos. Quem rir primeiro tem que pagar 5 polichinelos ou contar uma piada ruim!", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("c_grp_4", "{jogador1}, escolha {jogador2} para tirarem uma selfie engraçada com caretas épicas para guardar de recordação!", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("c_grp_5", "{jogador1}, faça um elogio sincero e extravagante para {jogador2} usando apenas rimas teatrais!", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Romântico")),
        BaseTemplate("c_grp_6", "{jogador1}, levante-se e dê um abraço de urso caloroso de 10 segundos em {jogador2} para animar a mesa!", 1..2, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("c_grp_7", "{jogador1}, susurre uma cantada incrivelmente brega e divertida no ouvido de {jogador2}!", 2..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Provocador")),
        BaseTemplate("c_grp_8", "Carta Coletiva de Festa: {grupo}, todos na mesa devem levantar os copos e fazer um brinde coletivo dizendo qual a melhor lembrança de vocês juntos!", 1..3, listOf("Festa"), listOf("Festa", "Brincalhão")),
        BaseTemplate("c_grp_9", "{jogador1}, dê um selinho carinhoso em {jogador2} como desafio do jogo!", 3..3, listOf("Festa", "Picante"), listOf("Provocador", "Brincalhão", "Sensual")),
        BaseTemplate("c_grp_10", "{jogador1}, sente no colo de {jogador2} durante a próxima rodada de jogo ou faça 10 flexões!", 3..3, listOf("Festa", "Picante"), listOf("Provocador", "Brincalhão")),
        BaseTemplate("c_grp_11", "{jogador1}, dê um beijo de língua rápido e empolgante em {jogador2} com aplausos da mesa!", 3..3, listOf("Festa", "Picante"), listOf("Provocador", "Sensual")),
        BaseTemplate("c_grp_12", "{jogador1}, dance coladinho com {jogador2} ao som de uma música lenta imaginária por 30 segundos!", 2..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Provocador")),
        BaseTemplate("c_grp_13", "Desafio em Dupla: {jogador1} e {jogador2} devem fazer uma pose de estátua romântica juntos por 20 segundos enquanto {jogador3} tira uma foto!", 2..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Festa")),
        BaseTemplate("c_grp_14", "{jogador1}, sussurre no ouvido de {jogador2} qual o detalhe que você acha mais atraente nele(a)!", 2..3, listOf("Festa", "Picante"), listOf("Provocador", "Sensual")),
        BaseTemplate("c_grp_15", "{jogador1}, dê 3 beijinhos carinhosos no rosto ou bochecha de {jogador2} com o olhar fixo nele(a)!", 2..3, listOf("Festa", "Descontraído"), listOf("Brincalhão", "Romântico")),

        // === CASAL (DESAFIOS NÍVEIS 1 A 5) ===
        BaseTemplate("c1", "Olhe fixamente nos olhos de {partner_a} por 30 segundos sem desviar e faça um elogio sussurrado.", 1..2, listOf("Romântico", "Descontraído"), listOf("Romântico", "Tímido")),
        BaseTemplate("c2", "Dê um beijo demorado e extremamente carinhoso na bochecha ou pescoço de {partner_a}.", 2..3, listOf("Romântico", "Picante"), listOf("Romântico", "Tímido", "Sensual")),
        BaseTemplate("c3", "Faça uma massagem relaxante de 1 minuto nos ombros de {partner_a} usando apenas uma das mãos.", 1..3, listOf("Descontraído", "Romântico"), listOf("Romântico", "Equilibrado")),
        BaseTemplate("c4", "Tente fazer {player_b} rir nos próximos 40 segundos apenas usando gestos elegantes e olhares engraçados.", 1..2, listOf("Descontraído", "Festa"), listOf("Brincalhão", "Equilibrado")),
        BaseTemplate("c5", "Sussurre um desejo secreto ou provocação audaciosa no ouvido de {partner_a}.", 3..4, listOf("Picante"), listOf("Provocador", "Sensual")),
        BaseTemplate("c6", "Desenhe um coração imaginário na palma da mão de {partner_a} usando a ponta do seu nariz de forma muito fofa.", 1..2, listOf("Romântico"), listOf("Romântico", "Tímido")),
        BaseTemplate("c7", "Fale em tom extremamente dramático e poético uma qualidade arrebatadora de {player_b} como se estivesse em uma peça de Shakespeare.", 1..3, listOf("Descontraído", "Festa"), listOf("Brincalhão", "Romântico")),
        BaseTemplate("c8", "Abraçar {partner_a} por trás e sussurrar três coisas que tornam a sua presença indispensável na vida dele(a).", 2..3, listOf("Romântico"), listOf("Romântico", "Tímido")),
        BaseTemplate("c9", "Escreva uma declaração apaixonada de 15 palavras no celular e envie para {partner_a} enquanto olham um para o outro.", 2..3, listOf("Romântico"), listOf("Romântico", "Equilibrado")),
        BaseTemplate("c10", "Escolha {player_b} para simular uma breve dança romântica sem nenhuma música de fundo por 30 segundos de forma cúmplice.", 2..4, listOf("Descontraído", "Romântico"), listOf("Romântico", "Brincalhão", "Sensual")),
        BaseTemplate("c11", "Morda suavemente e com total consentimento o lóbulo da orelha de {partner_a} de forma provocante.", 4..5, listOf("Picante"), listOf("Provocador", "Sensual", "Extremamente Ousado")),
        BaseTemplate("c12", "Fique de joelhos diante de {partner_a} e faça um pedido de flerte totalmente teatral e engraçado.", 1..3, listOf("Descontraído"), listOf("Brincalhão", "Romântico")),
        BaseTemplate("c13", "Venda seus olhos ou feche-os por 45 segundos e deixe {partner_a} guiar sua mão por uma textura delicada.", 3..5, listOf("Picante"), listOf("Sensual", "Extremamente Ousado")),
        BaseTemplate("c14", "Diga o que mais atrai você fisicamente em {partner_a} apontando sutilmente para o local com a ponta dos dedos.", 3..4, listOf("Picante", "Romântico"), listOf("Romântico", "Provocador", "Sensual")),
        BaseTemplate("c15", "Segure as mãos de {player_b} e faça uma promessa boba de lealdade extrema que você deverá cumprir até o final desta rodada.", 1..2, listOf("Descontraído"), listOf("Brincalhão", "Equilibrado")),
        BaseTemplate("c16", "Passe a ponta dos dedos suavemente pela nuca e pescoço de {partner_a} sussurrando um elogio ninfomaníaco.", 4..5, listOf("Picante"), listOf("Sensual", "Extremamente Ousado")),
        BaseTemplate("c17", "Dê um beijo arrebatador de 15 segundos na boca de {partner_a} com o corpo bem colado.", 4..5, listOf("Picante"), listOf("Sensual", "Extremamente Ousado"))
    )

    // Helper data structure representing templates
    private data class BaseTemplate(
        val id: String,
        val textTemplate: String,
        val intensityRange: IntRange,
        val matchingVibes: List<String>,
        val matchingProfiles: List<String>
    )

    // Synonym patterns for synonym replacement engine (Motor de Variações)
    private val synonymEngine = mapOf(
        "Diga" to listOf("Cite", "Fale", "Compartilhe", "Revele"),
        "diga" to listOf("cite", "fale", "compartilhe", "revele"),
        "Dê um beijo" to listOf("Ofereça um beijo", "Sile um beijo", "Deposite um beijo"),
        "segredo" to listOf("mistério", "detalhe oculto", "confissão íntima"),
        "qualidades" to listOf("pontos admiráveis", "características positivas", "pontos fortes"),
        "Qual" to listOf("Qual exatamente", "Seja sincero: qual", "Descubra qual"),
        "Se você" to listOf("Caso você", "Imaginando que você", "Na hipótese de você"),
        "olhos" to listOf("olhares", "olhos profundos", "olhos fixos"),
        "sussurrado" to listOf("em tom de sussurro", "bem baixinho", "em segredo"),
        "desejo" to listOf("anseio", "pensamento guardado", "flerte ousado")
    )

    // =========================================================================
    // 3. CORE IMPLEMENTATION METHOD INTEGRATIONS
    // =========================================================================

    override suspend fun gerarPergunta(context: ContentContext): String {
        val startTime = System.currentTimeMillis()
        val targetIntensity = resolveIntensity(context)
        
        // 1. Filter and compute weighted selection (Seleção Ponderada & Anti-repetição)
        val candidateTemplates = baseQuestions.filter { it.intensityRange.contains(targetIntensity) }
        val finalPool = candidateTemplates.ifEmpty { baseQuestions }
        
        val chosenTemplate = weightedSelection(finalPool, context)
        
        // 2. Motor de Variações
        val variedText = applyVariations(chosenTemplate.textTemplate)
        
        // 3. Context Engine
        val finalResult = applyContext(variedText, context)
        
        // Anti-repetition caching with Adaptive History Sizing
        globalRepetitionCache.add(chosenTemplate.id)
        val maxRepSize = Math.max(1, finalPool.size / 2)
        val itemsInCache = globalRepetitionCache.filter { id -> finalPool.any { it.id == id } }
        if (itemsInCache.size > maxRepSize) {
            val itemToRemove = itemsInCache.firstOrNull()
            if (itemToRemove != null) {
                globalRepetitionCache.remove(itemToRemove)
            }
        }
        
        val endTime = System.currentTimeMillis()
        ContentTelemetry.recordLog(
            SelectionLog(
                timestamp = startTime,
                contentType = "Pergunta",
                chosenContent = finalResult,
                selectionTimeMs = endTime - startTime,
                scoreDetails = "Filtro de Intensidade: $targetIntensity de 5 | Vibe: ${context.clima} | Perfil: ${context.psychologicalProfile}",
                selectionReason = "Template '${chosenTemplate.id}' recebeu peso otimizado com base na afinidade do perfil e clima da mesa.",
                activeProvider = name(),
                activePersonality = context.activePersonality,
                filteredOutCount = baseQuestions.size - finalPool.size,
                totalAvailableCount = baseQuestions.size
            )
        )
        
        return finalResult
    }

    override suspend fun gerarDesafio(context: ContentContext): String {
        val startTime = System.currentTimeMillis()
        val targetIntensity = resolveIntensity(context)
        
        // 1. Filter and weight (Seleção Ponderada & Anti-repetição)
        val candidateTemplates = baseChallenges.filter { it.intensityRange.contains(targetIntensity) }
        val finalPool = candidateTemplates.ifEmpty { baseChallenges }
        
        val chosenTemplate = weightedSelection(finalPool, context)
        
        // 2. Motor de Variações
        val variedText = applyVariations(chosenTemplate.textTemplate)
        
        // 3. Context Engine
        val finalResult = applyContext(variedText, context)
        
        // Anti-repetition caching with Adaptive History Sizing
        globalRepetitionCache.add(chosenTemplate.id)
        val maxRepSize = Math.max(1, finalPool.size / 2)
        val itemsInCache = globalRepetitionCache.filter { id -> finalPool.any { it.id == id } }
        if (itemsInCache.size > maxRepSize) {
            val itemToRemove = itemsInCache.firstOrNull()
            if (itemToRemove != null) {
                globalRepetitionCache.remove(itemToRemove)
            }
        }
        
        val endTime = System.currentTimeMillis()
        ContentTelemetry.recordLog(
            SelectionLog(
                timestamp = startTime,
                contentType = "Desafio",
                chosenContent = finalResult,
                selectionTimeMs = endTime - startTime,
                scoreDetails = "Filtro de Intensidade: $targetIntensity de 5 | Vibe: ${context.clima} | Perfil: ${context.psychologicalProfile}",
                selectionReason = "Template de ação '${chosenTemplate.id}' selecionado por maior afinidade física recomendada.",
                activeProvider = name(),
                activePersonality = context.activePersonality,
                filteredOutCount = baseChallenges.size - finalPool.size,
                totalAvailableCount = baseChallenges.size
            )
        )
        
        return finalResult
    }

    override suspend fun gerarCarta(context: ContentContext): String {
        return gerarDesafio(context)
    }

    override suspend fun gerarDesafioEstruturado(context: ContentContext): Challenge {
        val startTime = System.currentTimeMillis()
        val vibe = context.clima
        val intensityStr = context.vibe // "Leve", "Médio", "Intenso"
        
        val title = when (vibe) {
            "Sensorial & Ousado" -> "Caminho das Sensações Térmicas"
            "Conexão Profunda" -> "Templo de Segredos e Escuta"
            "Leve & Divertido" -> "Mímica Silenciosa dos Desejos"
            else -> "Aproximação Cúmplice"
        }
        val desc = when (vibe) {
            "Sensorial & Ousado" -> "Preparem pequenos cubos de gelo e colheres aquecidas com água morna. Alternem toques suaves de calor e frio de forma consensual (ex: no antebraço ou costas) mantendo os olhos vendados."
            "Conexão Profunda" -> "Criem um ambiente silencioso e sentem de frente um ao outro. Cada um deve revelar três medos bobos ou uma preocupação atual da semana, e o outro apenas escuta, abraça e acolhe por 1 minuto sem tentar dar lições racionais."
            "Leve & Divertido" -> "Tente expressar um desejo romântico ou íntimo (como receber uma massagem, um beijo demorado ou cozinhar) usando apenas mímica corporal divertida para o outro adivinhar em menos de 2 minutos."
            else -> "Segurem as mãos de {partner_a} por 1 minuto, sintonizando a respiração de vocês no mesmo compasso silencioso de afeto."
        }
        
        val variedDesc = applyVariations(desc)
        val finalDesc = applyContext(variedDesc, context)
        val category = when (vibe) {
            "Sensorial & Ousado" -> "Íntimo"
            "Conexão Profunda" -> "Conexão"
            "Leve & Divertido" -> "Divertido"
            else -> "Romântico"
        }
        
        val points = if (intensityStr == "Intenso") 350 else if (intensityStr == "Médio") 250 else 160
        
        val challenge = Challenge(
            title = title,
            description = finalDesc,
            category = category,
            points = points,
            intensity = intensityStr
        )
        
        val endTime = System.currentTimeMillis()
        ContentTelemetry.recordLog(
            SelectionLog(
                timestamp = startTime,
                contentType = "Desafio Estruturado",
                chosenContent = "${challenge.title}: ${challenge.description}",
                selectionTimeMs = endTime - startTime,
                scoreDetails = "Vibe: $vibe | Nível: $intensityStr | Pontos: $points",
                selectionReason = "Desafio de relacionamento composto sob medida a partir das preferências dinâmicas ativas do casal.",
                activeProvider = name(),
                activePersonality = context.activePersonality,
                filteredOutCount = 0,
                totalAvailableCount = 4
            )
        )
        
        return challenge
    }

    override suspend fun obterConselhoRelacionamento(context: ContentContext, prompt: String): String {
        val startTime = System.currentTimeMillis()
        val query = prompt.lowercase()
        val nickname = context.nicknames.values.firstOrNull() ?: "Amor"
        val loveLanguages = context.clima // represented by love language context
        val style = context.psychologicalProfile
        val emotional = context.vibe
        val intimacy = resolveIntensity(context)
        
        val reply = when {
            query.contains("linguagem") || query.contains("love") || query.contains("idioma") -> {
                "Olá $nickname! Como a energia de vocês está sintonizada em '$style', e a sua linguagem do amor principal está associada a '$loveLanguages', pequenas ações carinhosas de sintonia são ideais. Que tal testar a dinâmica complementar do pilar '$emotional' hoje mesmo para fortalecer ainda mais esse vínculo?"
            }
            query.contains("intimidade") || query.contains("fantas") || query.contains("desejo") -> {
                "Oi $nickname. Como vocês configuraram a intimidade no nível $intimacy de 5, sugerimos explorar de forma muito cúmplice e sem pressões. Experimentem usar os novos quizzes de intimidade e desafios sensoriais que liberamos na aba 'Jogos'!"
            }
            query.contains("distancia") || query.contains("conectar") || query.contains("rotina") -> {
                "Olá $nickname! Para combater a rotina e manter o estilo '$style' bem aquecido, o check-in de sentimentos em tempo real da aba 'Sintonia' ajuda imensamente a restabelecer a segurança e proximidade emocional."
            }
            query.contains("discuss") || query.contains("briga") || query.contains("limite") -> {
                "Olá $nickname. Todo diálogo maduro pede calma. Como o pilar do casal é '$style', recomendamos usar o chat e nossas ferramentas de cartas surpresa para expor sentimentos sensíveis com leveza e empatia."
            }
            else -> {
                "Olá $nickname! Sou AmorAI. Analisando o perfil dinâmico de vocês ($style, com pilar em $emotional e nível de intimidade $intimacy), recomendo focarem nos pequenos detalhes que mais os sintonizam hoje: um olhar focado, uma mensagem provocando com elegância ou um cafuné demorado antes de dormir! Que tal experimentar?"
            }
        }
        
        val endTime = System.currentTimeMillis()
        ContentTelemetry.recordLog(
            SelectionLog(
                timestamp = startTime,
                contentType = "Conselho Chat (Offline)",
                chosenContent = reply,
                selectionTimeMs = endTime - startTime,
                scoreDetails = "Análise Pragmática de Texto | Perfil: $style",
                selectionReason = "Conselho contextual e responsivo gerado deterministicamente através do processador local de heurísticas.",
                activeProvider = name(),
                activePersonality = context.activePersonality,
                filteredOutCount = 0,
                totalAvailableCount = 5
            )
        )
        
        return reply
    }

    /**
     * Requirement 9: Event Builder.
     * Events cease to be static, they are constructed dynamically by combining base events
     * with psychological profiles, vibes, and intensities.
     */
    override suspend fun gerarEvento(context: ContentContext): String {
        val startTime = System.currentTimeMillis()
        val targetIntensity = resolveIntensity(context)
        
        val baseEvents = listOf(
            "Rodada Dupla",
            "Duelo Silencioso",
            "Punição Coletiva",
            "Inversão de Papéis",
            "Leilão de Segredos",
            "Infiltrado Misterioso",
            "Sintonia Rápida"
        )
        
        val baseEvent = baseEvents.random()
        val profile = context.psychologicalProfile.lowercase()
        val clima = context.clima.lowercase()
        
        val finalEventTitle: String
        val finalEventDescription: String
        
        when (baseEvent) {
            "Rodada Dupla" -> {
                if (profile.contains("competit") || clima.contains("festa")) {
                    finalEventTitle = "⚡ Rodada Dupla Competitiva"
                    finalEventDescription = "O clima da mesa está em alta competitividade! Os dois próximos jogadores na ordem de jogada deverão duplicar suas apostas e executar seus desafios em dobradinha de velocidade ou pagarão prenda tripla!"
                } else if (profile.contains("romant") || clima.contains("romant")) {
                    finalEventTitle = "💖 Rodada Especial de Conexão Cúmplice"
                    finalEventDescription = "A energia do casal central sintonizou profundamente. Vocês ganham uma rodada de cumplicidade onde ambos respondem uma pergunta romântica em uníssono para acumular bônus duplo de XP."
                } else {
                    finalEventTitle = "🌀 Rodada Dupla Cooperativa"
                    finalEventDescription = "Duas dinâmicas complementares unindo a mesa em risadas rápidas. O primeiro executa uma ação engraçada e o parceiro deve complementar o mico imediatamente."
                }
            }
            "Duelo Silencioso" -> {
                if (profile.contains("provoca") || profile.contains("sensual") || targetIntensity >= 4) {
                    finalEventTitle = "😏 Duelo de Olhares Provocantes"
                    finalEventDescription = "Nível de provocação elevado! {player_a} e {player_b} devem se encarar fixamente, em silêncio absoluto. O primeiro que piscar ou sorrir terá que revelar uma fantasia audaciosa que andou escondendo."
                } else {
                    finalEventTitle = "🫣 Duelo de Caretas Lúdicas"
                    finalEventDescription = "Um quebra-gelo divertido para descontrair! {player_a} e {player_b} duelam silenciosamente fazendo caretas engraçadas. Quem rir primeiro paga a próxima prenda do grupo."
                }
            }
            "Punição Coletiva" -> {
                if (profile.contains("competit")) {
                    finalEventTitle = "☠️ Punição Tática Coletiva"
                    finalEventDescription = "As moedas estão em risco! O jogador com menos vitórias nesta rodada perde 100 moedas, divididas igualmente entre os demais competidores da mesa."
                } else {
                    finalEventTitle = "🛡️ Check-In de Conforto Coletivo"
                    finalEventDescription = "O Game Master reequilibra os ânimos: cada participante deve revelar um limite que deseja preservar ou um elogio rápido para o jogador à sua esquerda."
                }
            }
            "Inversão de Papéis" -> {
                finalEventTitle = "🎭 Inversão de Papéis"
                finalEventDescription = "{player_a} e {player_b} trocam de identidades e fichas pelos próximos dois turnos. Você deve responder perguntas imitando os trejeitos e apelidos do parceiro com máxima fidelidade lúdica!"
            }
            "Leilão de Segredos" -> {
                finalEventTitle = "⚖️ Leilão Especial de Segredos"
                finalEventDescription = "Uma carta secreta premium é revelada. Os participantes dão lances de moedas acumuladas. Quem vencer adquire o direito de ler um segredo revelado anteriormente por {player_b} ou aplicar uma prenda instantânea."
            }
            else -> {
                finalEventTitle = "🎡 Anomalia de Sintonia"
                finalEventDescription = "Um portal de sincronicidade se abre. O jogador mais sintonizado escolhe seu parceiro ideal para realizar um flerte elegante sem custos de jogo."
            }
        }
        
        val finalResult = "$finalEventTitle\n\n$finalEventDescription"
        val finalInjected = applyContext(finalResult, context)
        val endTime = System.currentTimeMillis()
        
        ContentTelemetry.recordLog(
            SelectionLog(
                timestamp = startTime,
                contentType = "Evento",
                chosenContent = finalInjected,
                selectionTimeMs = endTime - startTime,
                scoreDetails = "Base Event: $baseEvent | Profile: $profile | Clima: $clima | Intensity: $targetIntensity",
                selectionReason = "Evento construído e personalizado taticamente a partir do perfil dinâmico da sessão e clima da mesa.",
                activeProvider = name(),
                activePersonality = context.activePersonality,
                filteredOutCount = 0,
                totalAvailableCount = baseEvents.size
            )
        )
        
        return finalInjected
    }

    // =========================================================================
    // 4. THE NARRATION BUILDER & PERSONALITY PACKS (REQUIREMENTS 10 & 11)
    // =========================================================================

    // Blocks of sentences representing components of the narration
    private val narrationBlocks = mapOf(
        "Elegante" to mapOf(
            "intro" to listOf(
                "Bem-vindos ao santuário da sofisticação lúdica. ",
                "Permitam-me guiá-los por uma jornada de elegância e cumplicidade. ",
                "Uma noite reservada exclusivamente para o bom gosto e interações sublimes. "
            ),
            "comentario" to listOf(
                "Uma atitude digna de aplausos refinados. ",
                "Sua resposta esbanja magnetismo e fineza. ",
                "Um movimento extremamente calculado e elegante. "
            ),
            "humor" to listOf(
                "O riso de vocês ecoa como melodia na noite fria. ",
                "Uma doce quebra de formalidade para refrescar os corações. ",
                "A graciosidade domina este ambiente acolhedor. "
            ),
            "intensidade" to listOf(
                "Sinto os termômetros oscilarem com leve sutileza e paixão. ",
                "A tensão sutil se transforma em pura arte sensorial. ",
                "Os limites foram desenhados para serem tocados com carinho. "
            ),
            "perfil" to listOf(
                "Vocês formam um grupo de extrema sintonia estética.",
                "Sua cumplicidade é o verdadeiro prêmio desta noite elegante.",
                "O mistério que reside entre vocês é fascinante."
            )
        ),
        "Sarcástico" to mapOf(
            "intro" to listOf(
                "Ah, ótimo... Mais uma mesa de humanos achando que controlam seu próprio destino. ",
                "Bem-vindos! Preparem seus sorrisos falsos e justificativas prontas. ",
                "Espero que tenham trazido coragem, pois o estoque de vergonha alheia está cheio hoje. "
            ),
            "comentario" to listOf(
                "Uau, que revelação chocante... Minhas engrenagens estão quase fingindo surpresa. ",
                "Corajoso ou apenas desesperado por pontos? Fica o questionamento. ",
                "Uma jogada brilhante, considerando as limitadas alternativas cerebrais aqui. "
            ),
            "humor" to listOf(
                "Parabéns pelas risadas, parece que a diversão finalmente foi aprovada pelo comitê. ",
                "Gargalhadas nervosas detectadas pelos meus sensores de ironia. ",
                "Muito engraçado... Vou anotar essa piada na minha lixeira mental. "
            ),
            "intensidade" to listOf(
                "A temperatura subiu. Por favor, lembrem-se de manter a pressão arterial em níveis aceitáveis. ",
                "Ui! Senti um frio na espinha daqui. E olha que eu sou feito de código rígido. ",
                "Mais intensidade? Que audácia! Espero que consigam arcar com as consequências. "
            ),
            "perfil" to listOf(
                "Um grupo que finge coragem mas treme quando o dado cai.",
                "A mesa de jogo está mais instável que servidor em dia de lançamento.",
                "Adorável como vocês mentem olhando um para o outro."
            )
        ),
        "Misterioso" to mapOf(
            "intro" to listOf(
                "As sombras se fecham ao redor desta mesa. Escutem o silêncio... ",
                "O destino está traçado, mas o livre arbítrio é uma ilusão intrigante. ",
                "Invocamos os segredos mais ocultos de suas almas esta noite. "
            ),
            "comentario" to listOf(
                "Uma escolha enigmática que ecoará nos corredores do tempo. ",
                "O véu da mentira começou a rasgar diante de nossos olhos. ",
                "Sua resposta esconde mais mistérios do que revela. "
            ),
            "humor" to listOf(
                "As risadas são apenas ecos de alívio antes do desconhecido. ",
                "Um sorriso enigmático que esconde desejos proibidos. ",
                "O riso rompe a bruma do suspense por um breve instante. "
            ),
            "intensidade" to listOf(
                "A névoa está esquentando... Forças invisíveis clamam por mais entrega. ",
                "O magnetismo do desconhecido atinge níveis nunca antes registrados. ",
                "Eis o ápice do mistério, onde as máscaras caem suavemente. "
            ),
            "perfil" to listOf(
                "Há uma energia oculta ligando os pensamentos de vocês.",
                "Este segredo compartilhado se tornará a chave da noite.",
                "Os astros observam suas confissões com profundo silêncio."
            )
        ),
        "Sexy" to mapOf(
            "intro" to listOf(
                "Sussurrem seus desejos, relaxem o corpo e fechem as cortinas. ",
                "Uma noite para esquecer os tabus e se entregar ao calor das palavras. ",
                "Deixe que a atração conduza cada movimento seu hoje. "
            ),
            "comentario" to listOf(
                "Seu olhar denunciou mais do que sua boca ousou confessar... Adorei. ",
                "Um arrepio tático que correu por toda a mesa de jogo. ",
                "Uma resposta provocante com a dosagem exata de desejo e elegância. "
            ),
            "humor" to listOf(
                "Risadas maliciosas sussurrando segredos deliciosos. ",
                "Que sorriso charmoso... Sinto o magnetismo físico se expandir na mesa. ",
                "Seu humor é o tempero ideal para uma noite de flertes."
            ),
            "intensidade" to listOf(
                "O clima está fervendo, a respiração está mais profunda e os toques inevitáveis. ",
                "Uma temperatura ninfomaníaca que faz o ar ficar denso e convidativo. ",
                "Seus limites estão se dissolvendo sob a atração mútua."
            ),
            "perfil" to listOf(
                "Sinto uma conexão física e faíscas de pura atração flutuando.",
                "Vocês jogam um jogo de sedução impecável e delicioso.",
                "Não há vergonha quando o desejo comanda os turnos."
            )
        ),
        "Engraçado" to mapOf(
            "intro" to listOf(
                "Preparem os cintos, porque o trem da zoeira não tem freios hoje! ",
                "Alerta vermelho! Risco iminente de micos inesquecíveis e gargalhadas! ",
                "Sejam bem-vindos à mesa de jogo onde o bom humor é a única lei! "
            ),
            "comentario" to listOf(
                "Essa resposta foi tão criativa que merece um prêmio de comédia! ",
                "Meu processador quase fritou de tanto rir com essa desculpa boba. ",
                "Cumpriu o desafio igual a um verdadeiro guerreiro dos micos táticos! "
            ),
            "humor" to listOf(
                "Risadas infinitas! Vocês são os reis da comédia de mesa! ",
                "Rir de si mesmo é o melhor remédio, e vocês estão super medicados! ",
                "Que energia maravilhosa! Continue animando o grupo assim!"
            ),
            "intensidade" to listOf(
                "A temperatura subiu e os risos ficaram ainda mais histéricos! ",
                "Segurem o coração porque a montanha russa do riso está no topo! ",
                "Mais emoção? Preparem os lenços para chorar de tanto rir!"
            ),
            "perfil" to listOf(
                "Vocês são o grupo mais brincalhão e festeiro que já hospedei!",
                "Não sobrou nenhuma barreira de gelo inteira nesta mesa de risadas.",
                "O segredo do sucesso de vocês é essa alegria contagiante."
            )
        ),
        "Formal" to mapOf(
            "intro" to listOf(
                "Iniciamos os procedimentos regulamentares da sessão de jogo. ",
                "Sejam bem-vindos. Conduziremos as diretrizes do jogo com máximo profissionalismo. ",
                "Agradeço a presença de todos. Seguiremos o protocolo de rodadas estabelecido. "
            ),
            "comentario" to listOf(
                "O participante cumpriu estritamente com os termos propostos. ",
                "Registro de conformidade efetuado com absoluto sucesso técnico. ",
                "Uma jogada em total acordo com as regras formais do sistema. "
            ),
            "humor" to listOf(
                "Interação descontraída registrada dentro das margens toleráveis de diversão. ",
                "Expressão facial risonha identificada com sucesso nos parâmetros do grupo. ",
                "Gargalhadas computadas como incremento favorável de sociabilidade."
            ),
            "intensidade" to listOf(
                "Alerta de escalada de intensidade dentro da escala regulamentar do jogo. ",
                "Nível de proximidade física e diálogo ampliado conforme diretrizes de segurança. ",
                "Parâmetros de confidencialidade elevados para processamento íntimo."
            ),
            "perfil" to listOf(
                "O grupo demonstra comportamento exemplar e disciplinado de jogo.",
                "Sua conformidade mútua otimiza a fluidez do processamento lúdico.",
                "Dados de histórico indicam excelente índice de integridade coletiva."
            )
        )
    )

    /**
     * Requirement 10 & 11: Narration Builder & Personalities.
     * Game Master composes sentences using blocks (Intro + Comment + Humor + Intensity + Profile).
     * Supports Sarcastic, Elegant, Mysterious, Sexy, Funny, and Formal.
     */
    override suspend fun gerarNarracao(context: ContentContext, templateType: String): String {
        val startTime = System.currentTimeMillis()
        val personality = context.activePersonality
        val activePack = narrationBlocks[personality] ?: narrationBlocks["Elegante"]!!
        
        val intro = activePack["intro"]?.random() ?: ""
        val comment = activePack["comentario"]?.random() ?: ""
        val humor = activePack["humor"]?.random() ?: ""
        val intensityReaction = activePack["intensidade"]?.random() ?: ""
        val profileReaction = activePack["perfil"]?.random() ?: ""
        
        // Assemble dynamically based on template request or compose complete rich paragraphs
        val assembledText = when (templateType.lowercase()) {
            "intro" -> "$intro\n\n$profileReaction"
            "turn_call" -> "✨ **O Mestre ($personality) dita:**\n\n$comment\n$intensityReaction"
            "reaction_comment" -> "🔮 **O Mestre ($personality) comenta:**\n\n$comment\n$humor\n$profileReaction"
            "provocation" -> "🔥 **Provocação ($personality):**\n\n$intensityReaction\n$profileReaction"
            "epic_conclusion" -> "🏁 **Crônica Final do Mestre ($personality):**\n\n$intro\n\n$comment\n$humor\n$intensityReaction\n\n$profileReaction"
            else -> "$intro$comment$humor$intensityReaction $profileReaction"
        }
        
        val finalResult = applyContext(assembledText, context)
        val endTime = System.currentTimeMillis()
        
        ContentTelemetry.recordLog(
            SelectionLog(
                timestamp = startTime,
                contentType = "Narração ($templateType)",
                chosenContent = finalResult,
                selectionTimeMs = endTime - startTime,
                scoreDetails = "Personalidade: $personality | Tipo de Bloco: $templateType",
                selectionReason = "Narrativa composta dinamicamente combinando 5 blocos modulares da personalidade ativa.",
                activeProvider = name(),
                activePersonality = personality,
                filteredOutCount = 0,
                totalAvailableCount = 15
            )
        )
        
        return finalResult
    }

    // =========================================================================
    // 5. HELPER AUXILIARY FUNCTIONS (SYNONYMS & TEMPLATE REPLACERS)
    // =========================================================================

    private fun resolveIntensity(context: ContentContext): Int {
        // Centralized Difficulty Engine Query Helper (Requirement 8)
        if (context.intensity in 1..5) return context.intensity
        val raw = ExperienceDirectorAI.currentIntensity.value
        return when {
            raw < 1.8f -> 1
            raw < 2.8f -> 2
            raw < 3.8f -> 3
            raw < 4.5f -> 4
            else -> 5
        }
    }

    /**
     * Requirement 4: Weighted Selection (Seleção Ponderada)
     * Calculates custom score metrics for template pool and returns high scoring candidate.
     */
    private fun weightedSelection(pool: List<BaseTemplate>, context: ContentContext): BaseTemplate {
        val scoredList = pool.map { temp ->
            var score = 100f
            
            // Adjust score based on global repetition cache (Anti-Repetição Global - Requirement 5)
            if (globalRepetitionCache.contains(temp.id)) {
                score -= 85f // heavily penalize recently used items
            }
            
            // Matches active Vibe (Clima)
            if (temp.matchingVibes.any { it.equals(context.clima, ignoreCase = true) }) {
                score += 35f
            }
            
            // Matches active Psychological Profile (Perfil)
            if (temp.matchingProfiles.any { it.equals(context.psychologicalProfile, ignoreCase = true) }) {
                score += 40f
            }
            
            // Random variation factor to keep things fresh
            score += Random.nextFloat() * 15f
            
            temp to score
        }
        
        // Sum total weights for weighted random distribution
        val totalScore = scoredList.sumOf { it.second.toDouble() }
        var randomTarget = Random.nextDouble() * totalScore
        
        for (item in scoredList) {
            randomTarget -= item.second
            if (randomTarget <= 0.0) {
                return item.first
            }
        }
        
        // Fallback to max score or simple random
        return scoredList.maxByOrNull { it.second }?.first ?: pool.random()
    }

    /**
     * Requirement 6: Motor de Variações (Synonym Engine)
     * Replaces standard verbs/nouns with dynamic synonyms to make text feel unique.
     */
    private fun applyVariations(text: String): String {
        var modified = text
        synonymEngine.forEach { (original, synonyms) ->
            if (modified.contains(original) && Random.nextFloat() < 0.60f) {
                modified = modified.replaceFirst(original, synonyms.random())
            }
        }
        return modified
    }

    /**
     * Requirement 7: Context Engine (Dynamic context replacement of names, nicknames, couples, order)
     */
    private fun applyContext(template: String, context: ContentContext): String {
        var result = template
        val players = context.playerNames.ifEmpty { listOf("Jogador A", "Jogador B") }
        
        val playerA = if (context.currentOrder.isNotEmpty()) context.currentOrder.first() else players.first()
        val playerB = if (context.currentOrder.size > 1) {
            context.currentOrder[1]
        } else {
            players.find { !it.equals(playerA, ignoreCase = true) } ?: players.first()
        }
        val playerC = players.find { !it.equals(playerA, ignoreCase = true) && !it.equals(playerB, ignoreCase = true) }
            ?: players.last()
        
        // Couples detection
        val partnerA = if (context.couples.isNotEmpty()) {
            val pair = context.couples.find { it.first.equals(playerA, ignoreCase = true) }
            val secondPair = context.couples.find { it.second.equals(playerA, ignoreCase = true) }
            pair?.second ?: (secondPair?.first ?: playerB)
        } else {
            playerB
        }
        
        // Nicknames resolving
        val nickA = context.nicknames[playerA.lowercase()] ?: playerA
        val nickB = context.nicknames[playerB.lowercase()] ?: playerB
        val nickC = context.nicknames[playerC.lowercase()] ?: playerC
        val nickPartnerA = context.nicknames[partnerA.lowercase()] ?: partnerA
        
        val groupText = if (players.size > 2) "a mesa inteira (${players.joinToString(", ")})" else "a mesa inteira"
        
        // Perform injections across all token standards
        result = result
            .replace("{jogador1}", nickA)
            .replace("{jogador2}", nickB)
            .replace("{jogador3}", nickC)
            .replace("{player_a}", nickA)
            .replace("{player_b}", nickB)
            .replace("{player_c}", nickC)
            .replace("{partner_a}", nickPartnerA)
            .replace("{nickname_a}", nickA)
            .replace("{nickname_b}", nickB)
            .replace("{nickname_partner_a}", nickPartnerA)
            .replace("{grupo}", groupText)
            .replace("{todos}", groupText)
            .replace("[PLAYER]", nickA)
            .replace("[TARGET]", nickB)
            .replace("[PLAYER_3]", nickC)
            .replace("[ALL_PLAYERS]", groupText)
            .replace("{player}", nickA)
        
        return result
    }
}

// =========================================================================
// 4. GEMINI PROVIDER FOR FUTURE OPTIONAL CAPABILITIES
// =========================================================================

object GeminiContentProvider : ContentProvider {
    override fun name(): String = "GeminiContentProvider"

    override suspend fun gerarPergunta(context: ContentContext): String {
        return OfflineContentProvider.gerarPergunta(context)
    }

    override suspend fun gerarDesafio(context: ContentContext): String {
        return OfflineContentProvider.gerarDesafio(context)
    }

    override suspend fun gerarEvento(context: ContentContext): String {
        return OfflineContentProvider.gerarEvento(context)
    }

    override suspend fun gerarCarta(context: ContentContext): String {
        return OfflineContentProvider.gerarCarta(context)
    }

    override suspend fun gerarNarracao(context: ContentContext, templateType: String): String {
        return OfflineContentProvider.gerarNarracao(context, templateType)
    }

    override suspend fun gerarDesafioEstruturado(context: ContentContext): Challenge {
        try {
            val uName = context.playerNames.firstOrNull() ?: "Amor"
            val pName = if (context.playerNames.size > 1) context.playerNames[1] else "Vida"
            val style = context.psychologicalProfile
            val emotional = context.clima
            val intimacy = context.intensity
            val vibe = context.clima
            val intensityStr = context.vibe
            
            val prompt = """
                Gere um desafio romântico e íntimo altamente criativo, personalizado e elegante para o casal $uName e $pName.
                O estilo de relacionamento deles é '$style', o pilar emocional ativo é '$emotional' e o nível de intimidade física configurado é '$intimacy' de 5.
                A vibe/tema do desafio deve ser '$vibe' e a intensidade selecionada é '$intensityStr' (Leve, Médio, Intenso).
                
                Por favor, responda estritamente no seguinte formato JSON, sem qualquer formatação extra de markdown, blocos de código markdown backticks, ou explicações adicionais, contendo exatamente estas chaves:
                {
                  "title": "Título do Desafio",
                  "description": "Descrição detalhada do que eles devem fazer juntos passo a passo.",
                  "category": "Romântico ou Emocional ou Divertido ou Conexão ou Íntimo",
                  "intensity": "$intensityStr",
                  "points": 250
                }
                Seja muito elegante, poético e acolhedor nas palavras, proporcionando uma experiência de profunda cumplicidade e diversão.
            """.trimIndent()
            
            val apiResponse = GeminiAdvisor.getRelationshipAdvice(
                prompt = prompt,
                nickname = uName,
                relationshipStyle = style,
                emotionalProfile = emotional,
                intimacyLevel = intimacy
            )
            
            val cleanResponse = apiResponse.replace("```json", "").replace("```", "").trim()
            val json = JSONObject(cleanResponse)
            val title = json.getString("title")
            val desc = json.getString("description")
            val category = json.getString("category")
            val parsedIntensity = json.optString("intensity", intensityStr)
            val points = json.optInt("points", if (intensityStr == "Intenso") 350 else if (intensityStr == "Médio") 250 else 160)
            
            return Challenge(
                title = title,
                description = desc,
                category = category,
                points = points,
                intensity = parsedIntensity
            )
        } catch (e: Exception) {
            Log.e("GeminiContentProvider", "Error calling Gemini, falling back to Offline provider", e)
            return OfflineContentProvider.gerarDesafioEstruturado(context)
        }
    }

    override suspend fun obterConselhoRelacionamento(context: ContentContext, prompt: String): String {
        try {
            val uName = context.playerNames.firstOrNull() ?: "Amor"
            val style = context.psychologicalProfile
            val emotional = context.clima
            val intimacy = context.intensity
            
            return GeminiAdvisor.getRelationshipAdvice(
                prompt = prompt,
                loveLanguages = context.clima,
                nickname = uName,
                relationshipStyle = style,
                emotionalProfile = emotional,
                intimacyLevel = intimacy
            )
        } catch (e: Exception) {
            Log.e("GeminiContentProvider", "Error getting relationship advice, falling back", e)
            return OfflineContentProvider.obterConselhoRelacionamento(context, prompt)
        }
    }
}
