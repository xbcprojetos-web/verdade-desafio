package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CanonicalGameId
import com.example.domain.ExperienceBlueprint
import com.example.domain.ExperienceConfig
import com.example.domain.GameConfigAdapter
import com.example.domain.GameIdentityContract
import com.example.domain.HumanContext
import com.example.domain.MatchNavigationContract
import com.example.domain.MoodType
import com.example.domain.SessionContext
import com.example.domain.SessionMode
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.parseChallengeDurationSeconds
import com.example.ui.screens.resolveNeverHaveIEverVibe
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchConfigContractSprint223Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SessionPersistence.clearActiveGameSession(context)
        SessionConstitution.activeSession = null
    }

    @After
    fun tearDown() {
        SessionPersistence.clearActiveGameSession(context)
        SessionConstitution.activeSession = null
        // Micro-Sprint 2.2.2 isolation rule: drain Main Looper + Compose snapshots
        shadowOf(Looper.getMainLooper()).idle()
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun contractTransfersAllFieldsIncludingFalseValuesToGameSessionConfig() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            packId = "pack_party",
            authorizedIntensity = 2,
            participants = listOf("Lucas", "Marina", "Rafael"),
            atmosphere = "🎉 Festa",
            timeLimitSeconds = 60,
            penaltiesEnabled = false,
            allowSkip = false,
            timerEnabled = false,
            groupVoting = false,
            randomOrder = false
        )

        val session = GameIdentityContract.createSessionFromContract(
            contract = contract,
            isPremium = false,
            hostLevel = 3
        )

        assertEquals(CanonicalGameId.TRUTH_OR_DARE, session.gameId)
        assertEquals(0, session.config.rounds)
        assertTrue(session.config.isContinuous)
        assertEquals(0, session.config.timeLimitSeconds)
        assertFalse(session.config.penaltiesEnabled)
        assertFalse(session.config.allowSkip)
        assertFalse(session.config.groupVoting)
        assertFalse(session.config.randomOrder)
        assertEquals("🎉 Festa", session.config.sessionProfile)
        assertEquals(2, session.config.baseIntensity)

        val reconstructed = GameIdentityContract.contractFromSession(session)
        assertFalse(reconstructed.penaltiesEnabled)
        assertFalse(reconstructed.allowSkip)
        assertFalse(reconstructed.timerEnabled)
        assertEquals(0, reconstructed.timeLimitSeconds)
        assertFalse(reconstructed.groupVoting)
        assertFalse(reconstructed.randomOrder)
    }

    @Test
    fun duplicateParticipantNamesReceiveUniqueIdsAndCoherentOrder() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            participants = listOf("Ana", "Ana", "Bruno"),
            randomOrder = false
        )

        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = false)
        val ids = session.config.players.map { it.id }

        assertEquals(listOf("player_1", "player_2", "player_3"), ids)
        assertEquals(3, ids.toSet().size)
        assertEquals(listOf("Ana", "Ana", "Bruno"), session.config.players.map { it.nickname })
        assertEquals(ids, session.config.playerOrder)
        assertEquals("player_1", session.config.whoStarts)
        assertEquals("player_1", session.currentPlayer?.id)
    }

    @Test
    fun randomOrderFalsePreservesOrderAndTrueShufflesDeterministicallyWithoutReshufflingOnReconstruct() {
        val participants = listOf("Alice", "Bruno", "Carla", "Diego", "Elena")
        val baseContract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            participants = participants,
            randomOrder = false,
            groupVoting = true,
            allowSkip = true,
            timerEnabled = true,
            timeLimitSeconds = 45
        )

        val orderedSession = GameIdentityContract.createSessionFromContract(
            contract = baseContract,
            isPremium = false,
            random = Random(1234)
        )
        val expectedLinearIds = listOf("player_1", "player_2", "player_3", "player_4", "player_5")
        assertEquals(expectedLinearIds, orderedSession.config.playerOrder)
        assertEquals("player_1", orderedSession.config.whoStarts)
        assertEquals(participants, orderedSession.participants.map { it.nickname })

        val shuffledSessionA = GameIdentityContract.createSessionFromContract(
            contract = baseContract.copy(randomOrder = true),
            isPremium = false,
            random = Random(42)
        )
        val shuffledSessionB = GameIdentityContract.createSessionFromContract(
            contract = baseContract.copy(randomOrder = true),
            isPremium = false,
            random = Random(42)
        )

        assertEquals(shuffledSessionA.config.playerOrder, shuffledSessionB.config.playerOrder)
        assertNotEquals(expectedLinearIds, shuffledSessionA.config.playerOrder)
        assertEquals(shuffledSessionA.config.playerOrder.first(), shuffledSessionA.config.whoStarts)
        assertEquals(shuffledSessionA.config.playerOrder.first(), shuffledSessionA.currentPlayer?.id)
        assertEquals(
            shuffledSessionA.config.playerOrder,
            shuffledSessionA.participants.map { it.id }
        )

        // contractFromSession must preserve flags and never mutate the session's existing playerOrder
        val beforeOrder = shuffledSessionA.config.playerOrder.toList()
        val extracted = GameIdentityContract.contractFromSession(shuffledSessionA)
        assertEquals(beforeOrder, shuffledSessionA.config.playerOrder)
        assertTrue(extracted.randomOrder)
        assertTrue(extracted.groupVoting)
        assertTrue(extracted.allowSkip)
        assertTrue(extracted.timerEnabled)
        assertEquals(45, extracted.timeLimitSeconds)
    }

    @Test
    fun capabilityMatrixMatchesEachCanonicalGameAndSanitizesUnsupportedRules() {
        val todCaps = GameIdentityContract.capabilitiesFor(CanonicalGameId.TRUTH_OR_DARE)
        assertTrue(todCaps.supportsPenalties)
        assertTrue(todCaps.supportsAllowSkip)
        assertTrue(todCaps.supportsTimer)
        assertTrue(todCaps.supportsGroupVoting)
        assertTrue(todCaps.supportsRandomOrder)
        assertTrue(todCaps.isContinuous)

        val nhieCaps = GameIdentityContract.capabilitiesFor(CanonicalGameId.NEVER_HAVE_I_EVER)
        assertTrue(nhieCaps.supportsPenalties)
        assertTrue(nhieCaps.supportsAllowSkip)
        assertFalse(nhieCaps.supportsTimer)
        assertFalse(nhieCaps.supportsGroupVoting)
        assertTrue(nhieCaps.supportsRandomOrder)

        val auctionCaps = GameIdentityContract.capabilitiesFor(CanonicalGameId.DESIRE_AUCTION)
        assertFalse(auctionCaps.supportsPenalties)
        assertFalse(auctionCaps.supportsAllowSkip)
        assertFalse(auctionCaps.supportsTimer)
        assertFalse(auctionCaps.supportsGroupVoting)
        assertTrue(auctionCaps.supportsRandomOrder)

        // Sanitize unsupported options for Eu Nunca
        val nhieSession = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                participants = listOf("Ana", "Bia"),
                penaltiesEnabled = true,
                allowSkip = false,
                timerEnabled = true,
                timeLimitSeconds = 60,
                groupVoting = true,
                randomOrder = true
            ),
            isPremium = false,
            random = Random(7)
        )
        assertTrue(nhieSession.config.penaltiesEnabled)
        assertFalse(nhieSession.config.allowSkip)
        assertEquals(0, nhieSession.config.timeLimitSeconds)
        assertFalse(nhieSession.config.groupVoting)
        assertTrue(nhieSession.config.randomOrder)

        // Sanitize unsupported options for Leilão do Amor
        val auctionSession = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.DESIRE_AUCTION,
                participants = listOf("Ana", "Bia"),
                penaltiesEnabled = true,
                allowSkip = true,
                timerEnabled = true,
                timeLimitSeconds = 90,
                groupVoting = true,
                randomOrder = true
            ),
            isPremium = false,
            random = Random(9)
        )
        assertFalse(auctionSession.config.penaltiesEnabled)
        assertFalse(auctionSession.config.allowSkip)
        assertEquals(0, auctionSession.config.timeLimitSeconds)
        assertFalse(auctionSession.config.groupVoting)
        assertTrue(auctionSession.config.randomOrder)
    }

    @Test
    fun sessionPersistenceRoundTripPreservesNewConfigFlagsAndPlayerOrder() {
        val original = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.TRUTH_OR_DARE,
                modeId = TruthOrDareModeId.GRUPO,
                packId = "pack_party",
                authorizedIntensity = 2,
                participants = listOf("Ana", "Bruno", "Carla", "Davi"),
                atmosphere = "🌙 Madrugada",
                timeLimitSeconds = 0,
                penaltiesEnabled = false,
                allowSkip = false,
                timerEnabled = false,
                groupVoting = true,
                randomOrder = true
            ),
            isPremium = false,
            random = Random(99)
        )

        SessionPersistence.saveActiveGameSession(context, original)
        val restored = SessionPersistence.loadActiveGameSession(context)

        assertNotNull(restored)
        assertEquals(original.gameId, restored!!.gameId)
        assertEquals(original.config.playerOrder, restored.config.playerOrder)
        assertEquals(original.config.whoStarts, restored.config.whoStarts)
        assertEquals(0, restored.config.rounds)
        assertEquals(0, restored.config.timeLimitSeconds)
        assertFalse(restored.config.penaltiesEnabled)
        assertFalse(restored.config.allowSkip)
        assertTrue(restored.config.groupVoting)
        assertTrue(restored.config.randomOrder)
        assertEquals("🌙 Madrugada", restored.config.sessionProfile)
    }

    @Test
    fun sessionPersistenceLoadsLegacyJsonWithoutNewConfigFieldsUsingSafeDefaults() {
        val legacyRoot = JSONObject().apply {
            put("gameId", CanonicalGameId.TRUTH_OR_DARE)
            put("currentRound", 3)
            put("activeTurnIndex", 1)
            put("historyAcceptedCount", 2)
            put("historySkippedCount", 0)
            put("config", JSONObject().apply {
                put("whoStarts", "player_1")
                put("rounds", 0)
                put("timeLimitSeconds", 45)
                put("penaltiesEnabled", true)
                put("rewardsEnabled", true)
                put("gameplayMode", GameplayMode.CASAL.name)
                put("modeId", TruthOrDareModeId.CASAL)
                put("sessionProfile", "❤️ Romântico")
                put("baseIntensity", 2)
                put("mestre", "Mestre Elegante")
                put("playerOrder", JSONArray(listOf("player_1", "player_2")))
                put("activePackIds", JSONArray(listOf("pack_romantic")))
                put("players", JSONArray().apply {
                    put(JSONObject().apply {
                        put("id", "player_1")
                        put("name", "Lucas")
                        put("nickname", "Lucas")
                    })
                    put(JSONObject().apply {
                        put("id", "player_2")
                        put("name", "Amanda")
                        put("nickname", "Amanda")
                    })
                })
            })
        }

        val prefs = context.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)
        prefs.edit().putString("active_match_json", legacyRoot.toString()).commit()

        val restored = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(restored)
        assertEquals(3, restored!!.currentRound)
        assertEquals(45, restored.config.timeLimitSeconds)
        assertTrue(restored.config.penaltiesEnabled)
        assertTrue(restored.config.allowSkip)
        assertFalse(restored.config.groupVoting)
        assertFalse(restored.config.randomOrder)
        assertTrue(restored.config.isContinuous)
    }

    @Test
    fun parseChallengeDurationSecondsReturnsZeroWhenTimerDisabledAndParsesWhenEnabled() {
        assertEquals(0, parseChallengeDurationSeconds("Beije o parceiro por 30 segundos", 0))
        assertEquals(0, parseChallengeDurationSeconds("Segure o olhar por 1 minuto", -1))
        assertEquals(30, parseChallengeDurationSeconds("Beije o parceiro por 30 segundos", 60))
        assertEquals(60, parseChallengeDurationSeconds("Desafio sem tempo explícito", 60))
    }

    @Test
    fun gameConfigAdapterBothOverloadsEnforceContinuousMatchRoundsZero() {
        val expConfig = ExperienceConfig(
            intensity = 2,
            atmosphere = "🎉 Festa",
            consentProfile = emptyList(),
            participants = listOf("Ana", "Ana"),
            mode = SessionMode.GROUP,
            activePacks = listOf("pack_party"),
            durationMinutes = 10,
            context = HumanContext.FRIENDS,
            mood = MoodType.Party
        )
        val translatedExp = GameConfigAdapter.translate(expConfig)
        assertEquals(0, translatedExp.rounds)
        assertTrue(translatedExp.isContinuous)
        assertEquals(listOf("player_1", "player_2"), translatedExp.players.map { it.id })

        val sessionCtx = SessionContext(
            sessionMode = SessionMode.LOCAL,
            humanContext = HumanContext.LOCAL_COUPLE,
            participants = listOf("Lucas", "Amanda"),
            relationshipContext = "Casal",
            privacyLevel = com.example.domain.SessionPrivacy.COUPLE_ONLY,
            estimatedDuration = 12,
            activeExperienceMode = "ROMANCE",
            intensity = 2
        )
        val blueprint = com.example.domain.PlatformOrchestrator.orchestrate(
            sessionContext = sessionCtx,
            relationshipState = com.example.domain.RelationshipState.values().first(),
            history = emptyList(),
            dna = com.example.domain.CoupleExperienceDNA()
        )
        val translatedBp = GameConfigAdapter.translate(blueprint)
        assertEquals(0, translatedBp.rounds)
        assertTrue(translatedBp.isContinuous)
        assertEquals(listOf("player_1", "player_2"), translatedBp.players.map { it.id })
    }

    @Test
    fun neverHaveIEverVibeResolverMapsLobbyAtmospheresAccurately() {
        assertEquals("Festa", resolveNeverHaveIEverVibe("🎉 Festa"))
        assertEquals("Festa", resolveNeverHaveIEverVibe("🍻 Happy Hour"))
        assertEquals("Casal", resolveNeverHaveIEverVibe("❤️ Romântico"))
        assertEquals("Casal", resolveNeverHaveIEverVibe("🍷 Jantar"))
        assertEquals("Provocante", resolveNeverHaveIEverVibe("🌙 Madrugada"))
        assertEquals("Provocante", resolveNeverHaveIEverVibe("🔥 Sensual"))
        assertEquals("Casual", resolveNeverHaveIEverVibe("😂 Divertido"))
    }
}
