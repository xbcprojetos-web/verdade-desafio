package com.example.ui.screens.lobby

import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.ConnectivityMode
import com.example.domain.GameIdentityContract
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.MatchNavigationContract
import com.example.domain.ParticipationFormat
import com.example.domain.TruthOrDareModeId
import com.example.domain.profile.PlayerProfile
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.UniversalContentLibrary
import java.util.UUID

/**
 * MICRO-SPRINT 2.3-C — Modelos, Estado e Lógica Pura do Novo Lobby Modular.
 *
 * Mantém separação estrita entre:
 * - Identidade do jogo e modo (único ponto de seleção para Verdade ou Desafio).
 * - Formato de participação tipado ([ParticipationFormat]) e conectividade ([ConnectivityMode]).
 * - Participantes estruturados ([LobbyParticipantProfile]) com IDs estáveis (UUID) e preferência explícita.
 * - Contagem real de cartas compatíveis derivada da [UniversalContentLibrary] (zero números fictícios).
 */
enum class LobbyStage {
    CONFIGURE,
    WAITING_ROOM
}

enum class LobbyWizardStep(
    val index: Int,
    val shortLabel: String,
    val headerTitle: String
) {
    FORMAT(0, "1. Formato", "Experiência e Formato"),
    PLAYERS(1, "2. Jogadores", "Quem vai jogar"),
    CLIMATE(2, "3. Clima", "Clima e Regras");

    fun previous(): LobbyWizardStep? = when (this) {
        FORMAT -> null
        PLAYERS -> FORMAT
        CLIMATE -> PLAYERS
    }

    fun next(): LobbyWizardStep? = when (this) {
        FORMAT -> PLAYERS
        PLAYERS -> CLIMATE
        CLIMATE -> null
    }
}

data class LobbyPackOption(
    val canonicalId: String,
    val shortId: String,
    val displayName: String,
    val icon: String,
    val subtitle: String,
    val recommendedAtmosphere: String,
    val compatibleCardCount: Int,
    val isPremium: Boolean = false
)

object LobbyDomainRules {

    val AVATAR_OPTIONS: List<String> = listOf(
        "😎", "🔥", "👑", "😈", "💃", "🕺", "🥂", "🎯", "🦊", "💖"
    )

    val ATMOSPHERE_OPTIONS: List<String> = listOf(
        "❤️ Romântico",
        "😂 Divertido",
        "🎉 Festa",
        "🔥 Sensual",
        "🧠 Profundo"
    )

    val TIMER_PRESETS: List<Int> = listOf(30, 45, 60, 90)

    /**
     * Somente Verdade ou Desafio possui integração de conectividade LAN via LocalRoomSyncEngine.
     * Eu Nunca e Leilão de Desejos executam exclusivamente em dispositivo compartilhado.
     */
    fun supportsLocalLanMultiplayer(canonicalGameId: String): Boolean {
        return GameIdentityContract.normalizeGameId(canonicalGameId) == CanonicalGameId.TRUTH_OR_DARE
    }

    fun defaultIntensityFor(canonicalGameId: String, modeId: String?): Int {
        return when {
            canonicalGameId == CanonicalGameId.TRUTH_OR_DARE && modeId == TruthOrDareModeId.HOT -> 4
            else -> 3
        }
    }

    fun defaultAtmosphereFor(canonicalGameId: String, modeId: String?): String {
        return when {
            canonicalGameId == CanonicalGameId.DESIRE_AUCTION -> "🔥 Sensual"
            canonicalGameId == CanonicalGameId.NEVER_HAVE_I_EVER -> "🎉 Festa"
            modeId == TruthOrDareModeId.CASAL -> "❤️ Romântico"
            modeId == TruthOrDareModeId.HOT -> "🔥 Sensual"
            modeId == TruthOrDareModeId.GRUPO -> "😂 Divertido"
            else -> "🎉 Festa"
        }
    }

    fun modeDescription(modeId: String?): String {
        return when (modeId) {
            TruthOrDareModeId.CASAL -> "Conexão a dois, perguntas íntimas e desafios sob medida."
            TruthOrDareModeId.GRUPO -> "Dinâmica equilibrada para amigos, risadas e provocações."
            TruthOrDareModeId.FESTA -> "Ritmo animado, energia coletiva e desafios para agitar o ambiente."
            TruthOrDareModeId.HOT -> "Clima ousado e intenso com foco em experiências picantes."
            else -> "Experiência configurável para o seu grupo."
        }
    }

    fun newStableParticipantId(): String = "part_${UUID.randomUUID()}"

    /**
     * Pré-preenche dados básicos do anfitrião a partir do [PlayerProfileManager]
     * SEM inferir gênero e SEM pré-selecionar consentimento físico ([InteractionPreferenceContract.ANY]).
     */
    fun hydrateHostProfile(
        savedProfile: PlayerProfile?,
        hostLevel: Int = 1
    ): LobbyParticipantProfile {
        val safeName = savedProfile?.displayName?.trim()?.take(24).orEmpty()
        val safeAvatar = savedProfile?.avatar?.trim()?.take(8)?.ifBlank { "👑" } ?: "👑"
        return LobbyParticipantProfile(
            participantId = newStableParticipantId(),
            displayName = safeName,
            avatarId = safeAvatar,
            gender = "Não informado",
            interactionPreference = InteractionPreferenceContract.UNSPECIFIED,
            playerLevel = hostLevel.coerceAtLeast(1),
            isReady = true,
            connectionStatus = "CONNECTED"
        )
    }

    fun createLocalParticipant(
        displayName: String,
        avatarId: String = AVATAR_OPTIONS.first(),
        gender: String = "Não informado",
        interactionPreference: String = InteractionPreferenceContract.UNSPECIFIED,
        playerLevel: Int = 1
    ): LobbyParticipantProfile {
        return LobbyParticipantProfile(
            participantId = newStableParticipantId(),
            displayName = displayName.trim().take(24),
            avatarId = avatarId.trim().take(8).ifBlank { AVATAR_OPTIONS.first() },
            gender = InteractionPreferenceContract.normalizeGender(gender),
            interactionPreference = InteractionPreferenceContract.normalize(interactionPreference),
            playerLevel = playerLevel.coerceAtLeast(1),
            isReady = true,
            connectionStatus = "CONNECTED"
        )
    }

    /**
     * Calcula pacotes canônicos com contagem REAL de itens compatíveis da biblioteca universal.
     */
    fun buildPackOptions(): List<LobbyPackOption> {
        val items = runCatching { UniversalContentLibrary.getAllItems() }.getOrDefault(emptyList())

        val classicCount = items.count { !it.premium && it.nivelIntensidade <= 3 }
        val casalCount = items.count { it.casal && !it.nsfw }
        val amigosCount = items.count { it.grupo && !it.nsfw }
        val festaCount = items.count { it.festa && !it.nsfw }
        val hotCount = items.count { it.nivelIntensidade >= 4 || it.nsfw }
        val eventoCount = items.count { it.festa || it.tags.any { tag -> tag.contains("evento", ignoreCase = true) } }
        val premiumCount = items.count { it.premium || it.nivelIntensidade >= 4 }

        return listOf(
            LobbyPackOption(
                canonicalId = CanonicalPackId.CLASSICO,
                shortId = "classico",
                displayName = "🎲 Clássico",
                icon = "🎲",
                subtitle = "Equilibrado para começar",
                recommendedAtmosphere = "😂 Divertido",
                compatibleCardCount = classicCount,
                isPremium = false
            ),
            LobbyPackOption(
                canonicalId = CanonicalPackId.CASAL,
                shortId = "casal",
                displayName = "❤️ Casal",
                icon = "❤️",
                subtitle = "Romântico e próximo",
                recommendedAtmosphere = "❤️ Romântico",
                compatibleCardCount = casalCount,
                isPremium = false
            ),
            LobbyPackOption(
                canonicalId = CanonicalPackId.AMIGOS,
                shortId = "amigos",
                displayName = "👥 Amigos",
                icon = "👥",
                subtitle = "Grupo e boas risadas",
                recommendedAtmosphere = "😂 Divertido",
                compatibleCardCount = amigosCount,
                isPremium = false
            ),
            LobbyPackOption(
                canonicalId = CanonicalPackId.FESTA,
                shortId = "festa",
                displayName = "🎉 Festa",
                icon = "🎉",
                subtitle = "Ritmo alto e coletivo",
                recommendedAtmosphere = "🎉 Festa",
                compatibleCardCount = festaCount,
                isPremium = false
            ),
            LobbyPackOption(
                canonicalId = CanonicalPackId.HOT,
                shortId = "hot",
                displayName = "🔥 Hot",
                icon = "🔥",
                subtitle = "Ousado e picante",
                recommendedAtmosphere = "🔥 Sensual",
                compatibleCardCount = hotCount,
                isPremium = true
            ),
            LobbyPackOption(
                canonicalId = CanonicalPackId.EVENTO,
                shortId = "evento",
                displayName = "🎄 Evento",
                icon = "🎄",
                subtitle = "Edição comemorativa",
                recommendedAtmosphere = "🎉 Festa",
                compatibleCardCount = eventoCount,
                isPremium = true
            ),
            LobbyPackOption(
                canonicalId = CanonicalPackId.PREMIUM,
                shortId = "premium",
                displayName = "👑 Premium",
                icon = "👑",
                subtitle = "Seleção VIP completa",
                recommendedAtmosphere = "🔥 Sensual",
                compatibleCardCount = premiumCount,
                isPremium = true
            )
        )
    }

    fun resolvePackOption(packOptions: List<LobbyPackOption>, rawPackId: String?): LobbyPackOption {
        val norm = rawPackId?.trim()?.lowercase().orEmpty()
        return packOptions.firstOrNull {
            it.canonicalId.equals(norm, ignoreCase = true) ||
                it.shortId.equals(norm, ignoreCase = true) ||
                it.displayName.equals(rawPackId?.trim().orEmpty(), ignoreCase = true)
        } ?: packOptions.first()
    }

    fun canStartSharedDeviceMatch(participants: List<LobbyParticipantProfile>): Boolean {
        return participants.count { it.displayName.trim().isNotBlank() } >= 2
    }

    fun canCreateLanRoom(hostProfile: LobbyParticipantProfile): Boolean {
        return hostProfile.isProfileComplete()
    }

    fun canProceedFromFormatStep(
        participationFormat: ParticipationFormat,
        isOnlineMode: Boolean,
        isFirebaseSignedIn: Boolean
    ): Boolean {
        if (participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES && isOnlineMode) {
            return isFirebaseSignedIn
        }
        return true
    }

    fun formatStepBlockingHint(
        participationFormat: ParticipationFormat,
        isOnlineMode: Boolean,
        isFirebaseSignedIn: Boolean
    ): String? {
        return if (!canProceedFromFormatStep(participationFormat, isOnlineMode, isFirebaseSignedIn)) {
            "Entre com sua conta Google acima para criar uma sala online."
        } else {
            null
        }
    }

    fun canProceedFromPlayersStep(
        participationFormat: ParticipationFormat,
        localParticipants: List<LobbyParticipantProfile>,
        hostProfile: LobbyParticipantProfile
    ): Boolean {
        return if (participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES) {
            canCreateLanRoom(hostProfile)
        } else {
            canStartSharedDeviceMatch(localParticipants)
        }
    }

    fun playersStepBlockingHint(
        participationFormat: ParticipationFormat,
        localParticipants: List<LobbyParticipantProfile>,
        hostProfile: LobbyParticipantProfile
    ): String? {
        if (canProceedFromPlayersStep(participationFormat, localParticipants, hostProfile)) {
            return null
        }
        return when {
            participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES && hostProfile.displayName.isBlank() ->
                "Informe seu nome de Anfitrião para continuar."
            participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES ->
                "Escolha sua preferência de interação física para continuar."
            else ->
                "Adicione pelo menos 2 participantes para continuar."
        }
    }

    fun maxUnlockedWizardStep(
        participationFormat: ParticipationFormat,
        isOnlineMode: Boolean,
        isFirebaseSignedIn: Boolean,
        localParticipants: List<LobbyParticipantProfile>,
        hostProfile: LobbyParticipantProfile
    ): LobbyWizardStep {
        if (!canProceedFromFormatStep(participationFormat, isOnlineMode, isFirebaseSignedIn)) {
            return LobbyWizardStep.FORMAT
        }
        if (!canProceedFromPlayersStep(participationFormat, localParticipants, hostProfile)) {
            return LobbyWizardStep.PLAYERS
        }
        return LobbyWizardStep.CLIMATE
    }

    fun buildAdvancedRulesSummary(
        canonicalGameId: String,
        penaltiesEnabled: Boolean,
        allowSkip: Boolean,
        timerEnabled: Boolean,
        timerSeconds: Int,
        groupVoting: Boolean,
        randomOrder: Boolean
    ): String {
        val capabilities = GameIdentityContract.capabilitiesFor(canonicalGameId)
        val tokens = mutableListOf<String>()
        if (capabilities.supportsTimer) {
            tokens.add(if (timerEnabled) "⏱️ ${timerSeconds}s" else "⏱️ Livre")
        }
        if (capabilities.supportsPenalties) {
            tokens.add(if (penaltiesEnabled) "Punição ativa" else "Sem punição")
        }
        if (capabilities.supportsAllowSkip) {
            tokens.add(if (allowSkip) "Pular livre" else "Sem pular")
        }
        if (capabilities.supportsGroupVoting && groupVoting) {
            tokens.add("Votação ativa")
        }
        if (capabilities.supportsRandomOrder && randomOrder) {
            tokens.add("Ordem aleatória")
        }
        return if (tokens.isEmpty()) {
            "Partida contínua padrão"
        } else {
            tokens.joinToString(" · ")
        }
    }

    fun connectedDevicesToProfiles(devices: List<ConnectedDevice>): List<LobbyParticipantProfile> {
        return devices.map { dev ->
            LobbyParticipantProfile(
                participantId = dev.id,
                displayName = dev.name.trim(),
                avatarId = dev.avatarEmoji.ifBlank { "😎" },
                gender = InteractionPreferenceContract.normalizeGender(dev.gender),
                interactionPreference = InteractionPreferenceContract.normalize(dev.physicalPreference),
                playerLevel = dev.playerLevel.coerceAtLeast(1),
                isReady = dev.isReady,
                connectionStatus = dev.connectionStatus.name,
                digitalPreferences = dev.digitalPreferences
            )
        }
    }

    fun buildMatchNavigationContract(
        canonicalGameId: String,
        selectedModeId: String?,
        packOption: LobbyPackOption,
        authorizedIntensity: Int,
        atmosphere: String,
        penaltiesEnabled: Boolean,
        allowSkip: Boolean,
        timerEnabled: Boolean,
        timerSeconds: Int,
        groupVoting: Boolean,
        randomOrder: Boolean,
        participationFormat: ParticipationFormat,
        localParticipants: List<LobbyParticipantProfile>,
        connectedDevices: List<ConnectedDevice> = emptyList()
    ): MatchNavigationContract {
        val capabilities = GameIdentityContract.capabilitiesFor(canonicalGameId)
        val effectiveFormat = if (supportsLocalLanMultiplayer(canonicalGameId)) {
            participationFormat
        } else {
            ParticipationFormat.SHARED_DEVICE
        }
        val effectiveConnectivity = if (effectiveFormat == ParticipationFormat.INDIVIDUAL_DEVICES) {
            ConnectivityMode.LOCAL_LAN
        } else {
            ConnectivityMode.NONE
        }

        val resolvedProfiles = if (effectiveFormat == ParticipationFormat.INDIVIDUAL_DEVICES && connectedDevices.isNotEmpty()) {
            connectedDevicesToProfiles(connectedDevices)
        } else {
            localParticipants.filter { it.displayName.trim().isNotBlank() }
        }

        val effectiveTimerEnabled = capabilities.supportsTimer && timerEnabled
        val effectiveTimerSeconds = if (effectiveTimerEnabled) timerSeconds.coerceAtLeast(10) else 0

        return MatchNavigationContract(
            gameId = canonicalGameId,
            modeId = if (GameIdentityContract.supportsModeSelection(canonicalGameId)) selectedModeId else null,
            packId = packOption.canonicalId,
            authorizedIntensity = authorizedIntensity.coerceIn(1, 5),
            participants = resolvedProfiles.map { it.displayName },
            participantProfiles = resolvedProfiles,
            atmosphere = atmosphere,
            timeLimitSeconds = effectiveTimerSeconds,
            penaltiesEnabled = capabilities.supportsPenalties && penaltiesEnabled,
            allowSkip = capabilities.supportsAllowSkip && allowSkip,
            timerEnabled = effectiveTimerEnabled,
            groupVoting = capabilities.supportsGroupVoting && groupVoting,
            randomOrder = capabilities.supportsRandomOrder && randomOrder,
            participationFormat = effectiveFormat,
            connectivityMode = effectiveConnectivity
        )
    }
}
