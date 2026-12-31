package com.example.domain

import org.json.JSONObject

/**
 * Canal de mídia digital externa exigido (opcionalmente) por uma carta de Adulto Virtual.
 * O aplicativo NUNCA recebe, transmite, armazena ou faz upload de mídias: atua apenas como
 * organizador das regras e da seleção compatível, deixando qualquer interação opcional
 * exclusivamente para canais externos escolhidos pelos participantes.
 */
enum class DigitalMediaRequirement(val displayName: String, val emoji: String) {
    NONE("Apenas verbal / sem mídia", "💬"),
    TEXT("Mensagens de texto (canal externo)", "✍️"),
    AUDIO("Mensagens de áudio (canal externo)", "🎙️"),
    PHOTO("Fotografias (canal externo)", "📸"),
    VIDEO_RECORDED("Vídeos gravados (canal externo)", "🎬"),
    VIDEO_CALL("Chamadas de vídeo (canal externo)", "📹");

    val involvesExternalMedia: Boolean
        get() = this != NONE
}

/**
 * Preferências individuais de interação digital adulta ("Intimidade à distância 🔥").
 *
 * Regras de segurança e consentimento (fail-closed):
 * 1. Todos os campos iniciam como `false` por padrão (nenhuma mídia autorizada automaticamente).
 * 2. Nunca inferido de preferência física (`physicalPreference`) nem da intensidade da partida (4 ou 5).
 * 3. Categoria adulta restrita a maiores de 18 anos (`adultConfirmed18Plus == true`).
 * 4. Diferencia autorização de envio (`allowSend*`) e recebimento (`allowReceive*`) para áudio, foto e vídeo gravado.
 * 5. Nunca armazena fotos, vídeos, áudios, links externos, endereços de contato ou histórico de conversas.
 * 6. Nunca restaurado automaticamente de sessões encerradas anteriores.
 */
data class DigitalInteractionPreferences(
    val adultConfirmed18Plus: Boolean = false,
    val allowText: Boolean = false,
    val allowSendAudio: Boolean = false,
    val allowReceiveAudio: Boolean = false,
    val allowSendPhoto: Boolean = false,
    val allowReceivePhoto: Boolean = false,
    val allowSendRecordedVideo: Boolean = false,
    val allowReceiveRecordedVideo: Boolean = false,
    val allowVideoCall: Boolean = false
) {
    val hasAnyExternalMediaAuthorized: Boolean
        get() = adultConfirmed18Plus && (
            allowText ||
                allowSendAudio || allowReceiveAudio ||
                allowSendPhoto || allowReceivePhoto ||
                allowSendRecordedVideo || allowReceiveRecordedVideo ||
                allowVideoCall
            )

    fun intersectRestrictive(other: DigitalInteractionPreferences): DigitalInteractionPreferences =
        DigitalInteractionPreferences(
            adultConfirmed18Plus = adultConfirmed18Plus && other.adultConfirmed18Plus,
            allowText = allowText && other.allowText,
            allowSendAudio = allowSendAudio && other.allowSendAudio,
            allowReceiveAudio = allowReceiveAudio && other.allowReceiveAudio,
            allowSendPhoto = allowSendPhoto && other.allowSendPhoto,
            allowReceivePhoto = allowReceivePhoto && other.allowReceivePhoto,
            allowSendRecordedVideo = allowSendRecordedVideo && other.allowSendRecordedVideo,
            allowReceiveRecordedVideo = allowReceiveRecordedVideo && other.allowReceiveRecordedVideo,
            allowVideoCall = allowVideoCall && other.allowVideoCall
        )

    fun toJson(): JSONObject = JSONObject().apply {
        put("adultConfirmed18Plus", adultConfirmed18Plus)
        put("allowText", allowText)
        put("allowSendAudio", allowSendAudio)
        put("allowReceiveAudio", allowReceiveAudio)
        put("allowSendPhoto", allowSendPhoto)
        put("allowReceivePhoto", allowReceivePhoto)
        put("allowSendRecordedVideo", allowSendRecordedVideo)
        put("allowReceiveRecordedVideo", allowReceiveRecordedVideo)
        put("allowVideoCall", allowVideoCall)
    }

    fun summaryShortLabel(): String {
        if (!adultConfirmed18Plus) return "18+ não ativado"
        val enabled = buildList {
            if (allowText) add("Texto")
            if (allowSendAudio || allowReceiveAudio) add("Áudio")
            if (allowSendPhoto || allowReceivePhoto) add("Foto")
            if (allowSendRecordedVideo || allowReceiveRecordedVideo) add("Vídeo")
            if (allowVideoCall) add("Chamada")
        }
        return if (enabled.isEmpty()) "18+ apenas verbal" else "18+: ${enabled.joinToString(", ")}"
    }

    companion object {
        val DEFAULT_DISABLED = DigitalInteractionPreferences()

        fun textOnlyAdult(): DigitalInteractionPreferences = DigitalInteractionPreferences(
            adultConfirmed18Plus = true,
            allowText = true
        )

        fun fromJson(obj: JSONObject?): DigitalInteractionPreferences {
            if (obj == null) return DEFAULT_DISABLED
            return DigitalInteractionPreferences(
                adultConfirmed18Plus = obj.optBoolean("adultConfirmed18Plus", false),
                allowText = obj.optBoolean("allowText", false),
                allowSendAudio = obj.optBoolean("allowSendAudio", false),
                allowReceiveAudio = obj.optBoolean("allowReceiveAudio", false),
                allowSendPhoto = obj.optBoolean("allowSendPhoto", false),
                allowReceivePhoto = obj.optBoolean("allowReceivePhoto", false),
                allowSendRecordedVideo = obj.optBoolean("allowSendRecordedVideo", false),
                allowReceiveRecordedVideo = obj.optBoolean("allowReceiveRecordedVideo", false),
                allowVideoCall = obj.optBoolean("allowVideoCall", false)
            )
        }
    }
}

/**
 * Avaliador bilateral fail-closed de consentimento digital para experiências Adulto Virtual (18+).
 *
 * - Jogador nulo ou sem `adultConfirmed18Plus == true` bloqueia categoria Adulto Virtual e mídias.
 * - Autorização de apenas um participante NUNCA é suficiente.
 * - Para canais direcionais (Áudio, Foto, Vídeo gravado), o remetente (`actor`) precisa autorizar envio
 *   e o destinatário (`target`) precisa autorizar recebimento.
 * - Em modo recíproco (`requiresSymmetricMedia = true`), ambos precisam autorizar envio e recebimento.
 */
object DigitalConsentEvaluator {

    fun isVirtualAdultUnlockedForPair(
        actor: DigitalInteractionPreferences?,
        target: DigitalInteractionPreferences?
    ): Boolean {
        if (actor == null || target == null) return false
        return actor.adultConfirmed18Plus && target.adultConfirmed18Plus
    }

    fun evaluateBilateralDigitalConsent(
        actor: DigitalInteractionPreferences?,
        target: DigitalInteractionPreferences?,
        mediaRequirement: DigitalMediaRequirement,
        isVirtualAdultCard: Boolean,
        requiresSymmetricMedia: Boolean = false
    ): Boolean {
        if (!isVirtualAdultCard && mediaRequirement == DigitalMediaRequirement.NONE) {
            return true
        }
        if (actor == null || target == null) return false
        if (!actor.adultConfirmed18Plus || !target.adultConfirmed18Plus) return false

        return when (mediaRequirement) {
            DigitalMediaRequirement.NONE -> true
            DigitalMediaRequirement.TEXT -> actor.allowText && target.allowText
            DigitalMediaRequirement.AUDIO -> {
                val forward = actor.allowSendAudio && target.allowReceiveAudio
                if (requiresSymmetricMedia) forward && (target.allowSendAudio && actor.allowReceiveAudio) else forward
            }
            DigitalMediaRequirement.PHOTO -> {
                val forward = actor.allowSendPhoto && target.allowReceivePhoto
                if (requiresSymmetricMedia) forward && (target.allowSendPhoto && actor.allowReceivePhoto) else forward
            }
            DigitalMediaRequirement.VIDEO_RECORDED -> {
                val forward = actor.allowSendRecordedVideo && target.allowReceiveRecordedVideo
                if (requiresSymmetricMedia) forward && (target.allowSendRecordedVideo && actor.allowReceiveRecordedVideo) else forward
            }
            DigitalMediaRequirement.VIDEO_CALL -> actor.allowVideoCall && target.allowVideoCall
        }
    }
}
