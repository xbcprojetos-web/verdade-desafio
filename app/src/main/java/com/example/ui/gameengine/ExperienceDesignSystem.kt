package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

/**
 * Experience Design System (EDS) - Etapa 15
 * Centralized emotional and aesthetic vector system.
 * The absolute source of truth for the session's emotional climate.
 * Decouples emotional calculation from AI engines; they consume EDS state.
 */
object ExperienceDesignSystem {

    // =========================================================================
    // 1. EDS VECTOR STATES
    // =========================================================================

    enum class TableEnergy(val displayName: String, val emoji: String, val description: String) {
        MUITO_TIMIDA("Muito Tímida", "🫣", "Jogadores retraídos, necessitando de quebra-gelos lentos e seguros."),
        CURIOSA("Curiosa", "🔍", "Interesse despertando, curiosidade mútua sutil."),
        DESCONTRAIDA("Descontraída", "😂", "Clima amigável, risadas leves e piadas frequentes."),
        ANIMADA("Animada", "🔥", "Energia contagiante, agitação positiva do grupo."),
        COMPETITIVA("Competitiva", "⚔️", "Foco em vitórias, lances rápidos e rivalidade saudável."),
        PROVOCADORA("Provocadora", "😏", "Flertes inteligentes, olhares demorados e insinuações cúmplices."),
        INTIMA("Íntima", "💖", "Conexão profunda estabelecida, alta cumplicidade e afeto."),
        EXPLOSIVA("Explosiva", "⚡", "Adrenalina máxima, gargalhadas altas ou sedução extrema."),
        RELAXAMENTO("Relaxamento", "🍃", "Descompressão pós-pico, tranquilidade e alívio de estresse.")
    }

    enum class SessionRhythm(val displayName: String, val emoji: String, val description: String) {
        LENTO("Lento", "🐢", "Processamento profundo de interações, pausas longas."),
        NORMAL("Normal", "⚖️", "Fluxo equilibrado entre perguntas e reações."),
        RAPIDO("Rápido", "⚡", "Respostas automáticas, ações dinâmicas."),
        FRENETICO("Frenético", "💥", "Múltiplas escolhas sem pausas, alta pressão lúdica."),
        PAUSA("Pausa", "⏸️", "Silêncio estruturado para diálogo livre entre os jogadores."),
        SILENCIO("Silêncio", "🤫", "Momento dramático de suspense ou flerte ocular discreto."),
        CLIMAX("Clímax", "🌟", "O ápice de intensidade dramática, máxima entrega."),
        DESCOMPRESSAO("Descompressão", "🍃", "Vazão suave de adrenalina, restaurando conforto.")
    }

    enum class SocialDistance(val displayName: String, val emoji: String, val description: String) {
        DESCONHECIDOS("Desconhecidos", "👥", "Primeiro contato. Filtro restrito a quebra-gelo impessoal."),
        CONHECIDOS("Conhecidos", "🤝", "Familiaridade básica. Permite conversas sobre gostos gerais."),
        AMIGOS("Amigos", "🫂", "Amizade estabelecida. Desafios de mímica e piadas permitidos."),
        PARCEIROS("Parceiros", "💑", "Sintonia romântica e conexão cúmplice habilitada."),
        MUITO_INTIMOS("Muito Íntimos", "🔥", "Abertura máxima de vulnerabilidade e sedução.")
    }

    enum class ContactVector(val displayName: String, val emoji: String, val description: String) {
        NENHUM("Nenhum", "🚫", "Nenhum toque físico permitido. Puramente verbal e mental."),
        OPCIONAL("Opcional", "❓", "Toque físico de consentimento mútuo e sob demanda."),
        LEVE("Leve", "🤝", "Toques sociais sutis, como cafuné na cabeça ou carinho de 5 segundos no braço."),
        PROXIMO("Próximo", "💆‍♂️", "Massagens suaves, mãos dadas constantes ou abraço caloroso."),
        INTIMO("Íntimo", "💖", "Massagens longas, sussurros quentes no pescoço, abraços apertados.")
    }

    enum class NarrativeCurve(val displayName: String, val emoji: String, val description: String) {
        INICIO("Início", "🛫", "Acolhimento da mesa, estabelecendo tom inicial suave."),
        CONSTRUCAO("Construção", "🏗️", "Aumento gradativo do engajamento e revelação de dinâmicas."),
        CRESCIMENTO("Crescimento", "📈", "Aceleração narrativa em direção a revelações ousadas."),
        PICO("Pico", "🏔️", "O clímax definitivo de emoção, risadas ou sedução."),
        RESOLUCAO("Resolução", "🏁", "Sentimento de dever cumprido, premiações e rankings."),
        DESCANSO("Descanso", "🛋️", "Relaxamento absoluto e conversas livres.")
    }

    // =========================================================================
    // 2. CENTRAL EXPERIENCE STATE OBJECT
    // =========================================================================

    data class ExperienceState(
        val tableEnergy: TableEnergy = TableEnergy.MUITO_TIMIDA,
        val rhythm: SessionRhythm = SessionRhythm.NORMAL,
        val socialDistance: SocialDistance = SocialDistance.CONHECIDOS,
        val exposureLevel: Int = 1, // 1 to 5
        val contactVector: ContactVector = ContactVector.NENHUM,
        val narrativeCurve: NarrativeCurve = NarrativeCurve.INICIO,
        val contentSaturation: Float = 0.0f, // 0.0 (fresh) to 1.0 (highly saturated)
        val emotionalMap: Map<String, Float> = emptyMap(),
        val intensity: Float = 1.0f, // 1.0 to 5.0f
        val baseIntensity: Float = 1.0f, // Sovereign floor
        val totalSessionTurns: Int = 0,
        val consecutiveQuestionsCount: Int = 0
    ) {
        val exposureLevelName: String
            get() = when (exposureLevel) {
                1 -> "Curiosidade"
                2 -> "Opinião"
                3 -> "Experiência"
                4 -> "Confissão"
                5 -> "Vulnerabilidade"
                else -> "Curiosidade"
            }
    }

    // Compose State observable for real-time reactive UI updates
    val experienceState = mutableStateOf(ExperienceState())

    init {
        resetEDS()
    }

    /**
     * Resets the EDS to the baseline configuration.
     */
    fun resetEDS(initialIntensity: Float = 2.0f) {
        val activeSession = SessionConstitution.activeSession
        val initialEnergy = activeSession?.sessionInitialEnergy ?: (initialIntensity * 20f).coerceIn(15f, 95f)

        // Convert 0-100% to 0.0-1.0 range
        val energyFactor = initialEnergy / 100f

        val defaultMap = mapOf(
            "Diversão" to (0.4f + energyFactor * 0.2f).coerceIn(0f, 1f),
            "Conexão" to (0.3f + energyFactor * 0.3f).coerceIn(0f, 1f),
            "Competição" to (0.2f + energyFactor * 0.2f).coerceIn(0f, 1f),
            "Humor" to (0.3f + energyFactor * 0.2f).coerceIn(0f, 1f),
            "Vergonha" to (0.2f - energyFactor * 0.2f).coerceIn(0f, 1f),
            "Provocação" to (0.15f + energyFactor * 0.65f).coerceIn(0f, 1f),
            "Confiança" to (0.5f + energyFactor * 0.3f).coerceIn(0f, 1f),
            "Tensão" to energyFactor,
            "Sensualidade" to (0.05f + energyFactor * 0.75f).coerceIn(0f, 1f),
            "Curiosidade" to (0.4f + energyFactor * 0.3f).coerceIn(0f, 1f),
            "Excitacao" to (0.05f + energyFactor * 0.75f).coerceIn(0f, 1f)
        )

        val tableEnergy = if (energyFactor >= 0.8f) TableEnergy.EXPLOSIVA
            else if (energyFactor >= 0.6f) TableEnergy.INTIMA
            else if (energyFactor >= 0.45f) TableEnergy.PROVOCADORA
            else if (energyFactor >= 0.3f) TableEnergy.DESCONTRAIDA
            else TableEnergy.MUITO_TIMIDA

        val socialDistance = if (energyFactor >= 0.8f) SocialDistance.MUITO_INTIMOS
            else if (energyFactor >= 0.5f) SocialDistance.PARCEIROS
            else SocialDistance.DESCONHECIDOS

        val contactVector = if (socialDistance == SocialDistance.MUITO_INTIMOS) ContactVector.INTIMO
            else if (socialDistance == SocialDistance.PARCEIROS) ContactVector.PROXIMO
            else ContactVector.LEVE

        val narrativeCurve = if (energyFactor >= 0.8f) NarrativeCurve.PICO
            else if (energyFactor >= 0.5f) NarrativeCurve.CRESCIMENTO
            else NarrativeCurve.INICIO

        experienceState.value = ExperienceState(
            tableEnergy = tableEnergy,
            rhythm = SessionRhythm.NORMAL,
            socialDistance = socialDistance,
            exposureLevel = if (energyFactor >= 0.8f) 5 else if (energyFactor >= 0.6f) 4 else if (energyFactor >= 0.4f) 3 else 1,
            contactVector = contactVector,
            narrativeCurve = narrativeCurve,
            contentSaturation = 0.0f,
            emotionalMap = defaultMap,
            intensity = initialIntensity,
            baseIntensity = initialIntensity,
            totalSessionTurns = 0,
            consecutiveQuestionsCount = 0
        )
    }

    // =========================================================================
    // 3. ENGINE & MUTATIONS
    // =========================================================================

    /**
     * Intercepts and processes all event inputs in the match, recalculating
     * the vectors deterministically.
     */
    fun updateState(
        accepted: Boolean,
        hasLaughter: Boolean,
        usedSpecialCard: Boolean,
        usedPower: Boolean,
        wasPunished: Boolean,
        contentType: String // e.g., "Pergunta", "Desafio", "Carta Especial", "Mini Evento"
    ) {
        val current = experienceState.value
        val turns = current.totalSessionTurns + 1
        val activeSession = SessionConstitution.activeSession

        // 1. Content Saturation Monitor
        val isQuestion = contentType.equals("Pergunta", ignoreCase = true)
        val newConsecutiveQuestions = if (isQuestion) {
            current.consecutiveQuestionsCount + 1
        } else {
            0
        }
        // Saturation goes up rapidly if players do consecutive questions, goes down if events occur
        val saturation = (newConsecutiveQuestions * 0.25f).coerceIn(0.0f, 1.0f)

        // 2. Emotional Map recalculations
        val map = current.emotionalMap.toMutableMap()
        var intensityDelta = 0.0f

        var div = map["Diversão"] ?: 0.4f
        var con = map["Conexão"] ?: 0.3f
        var comp = map["Competição"] ?: 0.2f
        var hum = map["Humor"] ?: 0.3f
        var verg = map["Vergonha"] ?: 0.2f
        var prov = map["Provocação"] ?: 0.15f
        var conf = map["Confiança"] ?: 0.5f

        // Get initial and current energy from activeSession if available
        val initialEnergy = activeSession?.sessionInitialEnergy ?: 30f
        val currentEnergy = activeSession?.sessionCurrentEnergy ?: (current.emotionalMap["Tensão"]?.times(100f) ?: 30f)
        var ten = currentEnergy / 100f

        var sens = map["Sensualidade"] ?: 0.05f
        var cur = map["Curiosidade"] ?: 0.4f

        if (accepted) {
            con = (con + 0.07f).coerceIn(0f, 1f)
            conf = (conf + 0.05f).coerceIn(0f, 1f)
            cur = (cur + 0.04f).coerceIn(0f, 1f)
            verg = (verg - 0.04f).coerceIn(0f, 1f)
            ten = (ten - 0.03f).coerceIn(0f, 1f)
            intensityDelta += 0.12f
        } else {
            ten = (ten + 0.10f).coerceIn(0f, 1f)
            verg = (verg + 0.07f).coerceIn(0f, 1f)
            div = (div - 0.04f).coerceIn(0f, 1f)
            conf = (conf - 0.03f).coerceIn(0f, 1f)
            intensityDelta -= 0.35f
        }

        if (hasLaughter) {
            div = (div + 0.12f).coerceIn(0f, 1f)
            hum = (hum + 0.15f).coerceIn(0f, 1f)
            ten = (ten - 0.06f).coerceIn(0f, 1f)
            intensityDelta += 0.04f
        }

        if (usedSpecialCard) {
            comp = (comp + 0.08f).coerceIn(0f, 1f)
            ten = (ten + 0.03f).coerceIn(0f, 1f)
            intensityDelta += 0.05f
        }

        if (usedPower) {
            comp = (comp + 0.06f).coerceIn(0f, 1f)
            conf = (conf + 0.02f).coerceIn(0f, 1f)
        }

        if (wasPunished) {
            ten = (ten + 0.06f).coerceIn(0f, 1f)
            verg = (verg + 0.04f).coerceIn(0f, 1f)
            div = (div + 0.03f).coerceIn(0f, 1f)
        }

        val autoEscalate = activeSession?.config?.autoEscalateAuthorized == true
        val authorizedCeiling = (activeSession?.config?.baseIntensity?.toFloat() ?: current.baseIntensity).coerceIn(1.0f, 5.0f)
        val newIntensity = if (autoEscalate) {
            // Only drift upward when explicitly authorized by players
            (current.intensity + intensityDelta + 0.03f).coerceIn(current.baseIntensity, 5.0f)
        } else {
            // Respect authorized ceiling: never escalate above what players authorized
            val boundedDelta = if (intensityDelta > 0f) 0f else intensityDelta
            (current.intensity + boundedDelta).coerceIn(1.0f, authorizedCeiling)
        }

        map["Diversão"] = div
        map["Conexão"] = con
        map["Competição"] = comp
        map["Humor"] = hum
        map["Vergonha"] = verg
        map["Provocação"] = prov
        map["Confiança"] = conf
        map["Tensão"] = ten
        map["Sensualidade"] = sens
        map["Curiosidade"] = cur

        // Write the calculated current energy back to activeSession to guarantee synchronization
        activeSession?.sessionCurrentEnergy = ten * 100f

        val energyFactor = initialEnergy / 100f

        // 3. Compute Table Energy
        val tableEnergy = when {
            turns <= 1 -> {
                if (energyFactor >= 0.8f) TableEnergy.EXPLOSIVA
                else if (energyFactor >= 0.6f) TableEnergy.INTIMA
                else if (energyFactor >= 0.45f) TableEnergy.PROVOCADORA
                else if (energyFactor >= 0.3f) TableEnergy.DESCONTRAIDA
                else TableEnergy.MUITO_TIMIDA
            }
            ten > 0.45f && sens > 0.4f -> TableEnergy.PROVOCADORA
            con > 0.6f && sens > 0.4f -> TableEnergy.INTIMA
            comp > 0.6f -> TableEnergy.COMPETITIVA
            div > 0.6f && hum > 0.5f -> TableEnergy.DESCONTRAIDA
            div > 0.6f && comp > 0.4f -> TableEnergy.ANIMADA
            ten > 0.6f -> TableEnergy.EXPLOSIVA
            cur > 0.5f -> TableEnergy.CURIOSA
            turns >= 15 -> TableEnergy.RELAXAMENTO
            else -> TableEnergy.DESCONTRAIDA
        }

        // 4. Compute Session Rhythm
        val rhythm = when {
            newIntensity >= 4.3f -> SessionRhythm.CLIMAX
            saturation > 0.75f -> SessionRhythm.FRENETICO
            hum > 0.6f -> SessionRhythm.RAPIDO
            ten > 0.55f -> SessionRhythm.SILENCIO
            turns >= 16 -> SessionRhythm.DESCOMPRESSAO
            turns % 5 == 0 -> SessionRhythm.PAUSA
            else -> SessionRhythm.NORMAL
        }

        // 5. Compute Social Distance & Contact Vector
        // Limits content appropriately based on continuous emotional trust/connection
        val socialDistance = when {
            con > 0.75f && conf > 0.75f -> SocialDistance.MUITO_INTIMOS
            con > 0.55f && conf > 0.55f -> SocialDistance.PARCEIROS
            con > 0.35f && conf > 0.35f -> SocialDistance.AMIGOS
            turns <= 3 -> {
                if (energyFactor >= 0.8f) SocialDistance.MUITO_INTIMOS
                else if (energyFactor >= 0.5f) SocialDistance.PARCEIROS
                else SocialDistance.DESCONHECIDOS
            }
            else -> SocialDistance.CONHECIDOS
        }

        val contactVector = when {
            socialDistance == SocialDistance.MUITO_INTIMOS && sens > 0.6f -> ContactVector.INTIMO
            socialDistance == SocialDistance.PARCEIROS && sens > 0.4f -> ContactVector.PROXIMO
            socialDistance == SocialDistance.AMIGOS -> ContactVector.LEVE
            socialDistance == SocialDistance.CONHECIDOS -> ContactVector.OPCIONAL
            else -> ContactVector.NENHUM
        }

        // 6. Compute Exposure Level (1..5 scale matching user requests)
        val exposureLevel = when {
            newIntensity >= 4.2f && con > 0.6f -> 5 // Vulnerabilidade
            newIntensity >= 3.4f && con > 0.4f -> 4 // Confissão
            newIntensity >= 2.5f -> 3 // Experiência
            newIntensity >= 1.6f -> 2 // Opinião
            else -> 1 // Curiosidade
        }

        // 7. Compute Narrative Curve
        val narrativeCurve = when {
            turns <= 2 -> {
                if (energyFactor >= 0.8f) NarrativeCurve.PICO
                else if (energyFactor >= 0.5f) NarrativeCurve.CRESCIMENTO
                else NarrativeCurve.INICIO
            }
            turns in 3..6 -> NarrativeCurve.CONSTRUCAO
            turns in 7..11 -> NarrativeCurve.CRESCIMENTO
            turns in 12..14 && newIntensity >= 3.8f -> NarrativeCurve.PICO
            turns >= 18 -> NarrativeCurve.DESCANSO
            else -> NarrativeCurve.RESOLUCAO
        }

        // Save updated experience state (preserving baseIntensity across turns)
        experienceState.value = ExperienceState(
            tableEnergy = tableEnergy,
            rhythm = rhythm,
            socialDistance = socialDistance,
            exposureLevel = exposureLevel,
            contactVector = contactVector,
            narrativeCurve = narrativeCurve,
            contentSaturation = saturation,
            emotionalMap = map,
            intensity = newIntensity,
            baseIntensity = current.baseIntensity,
            totalSessionTurns = turns,
            consecutiveQuestionsCount = newConsecutiveQuestions
        )
    }
}
