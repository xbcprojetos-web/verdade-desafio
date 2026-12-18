package com.example

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
import com.example.domain.billing.BillingGateway
import com.example.domain.billing.BillingProductRecord
import com.example.domain.billing.BillingPurchaseRecord
import com.example.domain.billing.PlayBillingManager
import com.example.domain.billing.ProductCatalogState
import com.example.domain.premium.PremiumManager
import com.example.domain.profile.PlayerPreferences
import com.example.domain.profile.PlayerProfileManager
import com.example.ui.audio.AudioChannel
import com.example.ui.audio.AudioMixer
import com.example.ui.components.DebugScreenIdentifier
import com.example.ui.components.premium.PremiumPaywallDialog
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.immersion.AmbientSoundEngine
import com.example.ui.screens.HostWaitingLobbyView
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * MICRO-SPRINT 1 — Testes Automatizados de Blindagem de Produção
 * Cobertura: Billing, Proteção Debug/Release e Integração/Persistência de Áudio.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionHardeningSprint1Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("vd_premium_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("smart_sound_engine_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("vd_player_profile_v1", Context.MODE_PRIVATE).edit().clear().commit()

        PremiumManager.init(context)
        PremiumManager.setPremiumStatus(false)
        PlayBillingManager.resetForTesting()
        AudioMixer.resetForTesting()
        AmbientSoundEngine.resetForTesting()
        PlayerProfileManager.init(context)
        PlayerProfileManager.updatePreferences(PlayerPreferences())
    }

    @After
    fun tearDown() {
        PlayBillingManager.resetForTesting()
        PremiumManager.setPremiumStatus(false)
        AudioMixer.resetForTesting()
        AmbientSoundEngine.resetForTesting()
    }

    private fun billingResult(code: Int, message: String = ""): BillingResult {
        return BillingResult.newBuilder()
            .setResponseCode(code)
            .setDebugMessage(message)
            .build()
    }

    private fun testActivity(): Activity {
        return Robolectric.buildActivity(ComponentActivity::class.java).create().get()
    }

    private class FakeBillingGateway(
        override var isReady: Boolean = true,
        var availableProducts: Set<String> = setOf(
            PlayBillingManager.PRODUCT_WEEKLY,
            PlayBillingManager.PRODUCT_MONTHLY,
            PlayBillingManager.PRODUCT_ANNUAL
        ),
        var offerTokensPresent: Set<String> = setOf(
            PlayBillingManager.PRODUCT_WEEKLY,
            PlayBillingManager.PRODUCT_MONTHLY,
            PlayBillingManager.PRODUCT_ANNUAL
        ),
        var launchFlowResultCode: Int = BillingClient.BillingResponseCode.OK,
        var restoreResultCode: Int = BillingClient.BillingResponseCode.OK,
        var activePurchases: List<BillingPurchaseRecord> = emptyList(),
        var acknowledgeResultCode: Int = BillingClient.BillingResponseCode.OK,
        var productPrices: Map<String, String> = emptyMap(),
        var querySubscriptionsResultCode: Int = BillingClient.BillingResponseCode.OK,
        var deferQuerySubscriptions: Boolean = false,
        var dispatchRestoreOnBackgroundThread: Boolean = false
    ) : BillingGateway {
        var startConnectionCalls = 0
        var querySubscriptionsCalls = 0
        var launchBillingFlowCalls = 0
        var queryActiveSubscriptionsCalls = 0
        val acknowledgedTokens = mutableListOf<String>()
        var lastRestoreCallbackThreadName: String? = null
        var restoreWorkerDoneLatch: CountDownLatch? = null
        private var pendingSubscriptionsCallback: ((BillingResult, List<BillingProductRecord>) -> Unit)? = null

        override fun startConnection() {
            startConnectionCalls++
        }

        override fun hasProductDetails(productId: String): Boolean {
            return productId in availableProducts
        }

        override fun hasOfferToken(productId: String): Boolean {
            return productId in offerTokensPresent
        }

        override fun launchBillingFlow(activity: Activity, productId: String): BillingResult {
            launchBillingFlowCalls++
            return BillingResult.newBuilder()
                .setResponseCode(launchFlowResultCode)
                .setDebugMessage("fake_launch_$launchFlowResultCode")
                .build()
        }

        override fun querySubscriptions(onResult: (BillingResult, List<BillingProductRecord>) -> Unit) {
            querySubscriptionsCalls++
            if (deferQuerySubscriptions) {
                pendingSubscriptionsCallback = onResult
                return
            }
            emitSubscriptionsResult(onResult)
        }

        fun completePendingQuerySubscriptions() {
            val callback = pendingSubscriptionsCallback ?: return
            pendingSubscriptionsCallback = null
            emitSubscriptionsResult(callback)
        }

        private fun emitSubscriptionsResult(onResult: (BillingResult, List<BillingProductRecord>) -> Unit) {
            val records = productPrices.map { (productId, price) ->
                BillingProductRecord(
                    productId = productId,
                    formattedPrice = price,
                    productDetails = null
                )
            }
            onResult(
                BillingResult.newBuilder()
                    .setResponseCode(querySubscriptionsResultCode)
                    .setDebugMessage("fake_query_subs_$querySubscriptionsResultCode")
                    .build(),
                records
            )
        }

        override fun queryActiveSubscriptions(
            onResult: (BillingResult, List<BillingPurchaseRecord>) -> Unit
        ) {
            queryActiveSubscriptionsCalls++
            val result = BillingResult.newBuilder()
                .setResponseCode(restoreResultCode)
                .setDebugMessage("fake_restore_$restoreResultCode")
                .build()
            if (dispatchRestoreOnBackgroundThread) {
                val latch = CountDownLatch(1)
                restoreWorkerDoneLatch = latch
                val worker = Thread({
                    lastRestoreCallbackThreadName = Thread.currentThread().name
                    onResult(result, activePurchases)
                    latch.countDown()
                }, "fake-billing-worker")
                worker.start()
            } else {
                lastRestoreCallbackThreadName = Thread.currentThread().name
                onResult(result, activePurchases)
            }
        }

        override fun acknowledgePurchase(purchaseToken: String, onResult: (BillingResult) -> Unit) {
            acknowledgedTokens.add(purchaseToken)
            onResult(
                BillingResult.newBuilder()
                    .setResponseCode(acknowledgeResultCode)
                    .build()
            )
        }
    }

    // =========================================================================
    // 7.1. BILLING — BLINDAGEM CONTRA BYPASS E RESTAURAÇÃO SEGURA
    // =========================================================================

    @Test
    fun billing_clientNull_blocksPurchaseAndNeverGrantsPremium() {
        PlayBillingManager.setGatewayForTesting(null)
        var errorMessage: String? = null

        val launched = PlayBillingManager.launchPurchaseFlow(
            activity = testActivity(),
            selectedPlanId = "annual",
            onError = { errorMessage = it }
        )

        assertFalse("Fluxo não pode iniciar sem BillingClient", launched)
        assertNotNull("Erro amigável deve ser notificado", errorMessage)
        assertFalse("Premium NÃO pode ser concedido quando BillingClient é nulo", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_clientDisconnected_blocksPurchaseReconnectsAndNeverGrantsPremium() {
        val fakeGateway = FakeBillingGateway(isReady = false)
        PlayBillingManager.setGatewayForTesting(fakeGateway)
        var errorMessage: String? = null

        val launched = PlayBillingManager.launchPurchaseFlow(
            activity = testActivity(),
            selectedPlanId = "monthly",
            onError = { errorMessage = it }
        )

        assertFalse("Fluxo não pode iniciar com BillingClient desconectado", launched)
        assertNotNull("Erro amigável deve ser notificado", errorMessage)
        assertEquals("Deve tentar reconectar à Google Play", 1, fakeGateway.startConnectionCalls)
        assertEquals("Não deve chamar launchBillingFlow desconectado", 0, fakeGateway.launchBillingFlowCalls)
        assertFalse("Premium NÃO pode ser concedido desconectado", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_productMissing_blocksPurchaseAndNeverGrantsPremium() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            availableProducts = emptySet()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)
        var errorMessage: String? = null

        val launched = PlayBillingManager.launchPurchaseFlow(
            activity = testActivity(),
            selectedPlanId = "annual",
            onError = { errorMessage = it }
        )

        assertFalse("Fluxo não pode iniciar sem ProductDetails", launched)
        assertNotNull("Erro amigável deve ser notificado", errorMessage)
        assertEquals("Deve tentar recarregar os produtos da Play Store", 1, fakeGateway.querySubscriptionsCalls)
        assertFalse("Premium NÃO pode ser concedido quando produto está ausente", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_offerTokenMissing_blocksPurchaseAndNeverGrantsPremium() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            availableProducts = setOf(PlayBillingManager.PRODUCT_MONTHLY),
            offerTokensPresent = emptySet()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)
        var errorMessage: String? = null

        val launched = PlayBillingManager.launchPurchaseFlow(
            activity = testActivity(),
            selectedPlanId = "monthly",
            onError = { errorMessage = it }
        )

        assertFalse("Fluxo não pode iniciar sem offerToken", launched)
        assertNotNull("Erro amigável deve ser notificado", errorMessage)
        assertEquals("Não deve chamar launchBillingFlow sem offerToken", 0, fakeGateway.launchBillingFlowCalls)
        assertFalse("Premium NÃO pode ser concedido sem offerToken", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_launchBillingFlowFailure_returnsFalseAndNeverGrantsPremium() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            launchFlowResultCode = BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)
        var errorMessage: String? = null

        val launched = PlayBillingManager.launchPurchaseFlow(
            activity = testActivity(),
            selectedPlanId = "weekly",
            onError = { errorMessage = it }
        )

        assertFalse("Falha ao abrir BillingFlow deve retornar false", launched)
        assertNotNull("Erro deve ser reportado ao usuário", errorMessage)
        assertEquals(1, fakeGateway.launchBillingFlowCalls)
        assertFalse("Premium NÃO pode ser concedido em falha do BillingFlow", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_userCanceled_doesNotGrantPremium() {
        val fakeGateway = FakeBillingGateway(isReady = true)
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.USER_CANCELED, "User canceled"),
            null
        )

        assertFalse("Cancelamento pelo usuário não deve conceder Premium", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_serviceError_doesNotGrantPremium() {
        val fakeGateway = FakeBillingGateway(isReady = true)
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE, "Offline"),
            null
        )

        assertFalse("Erro de serviço não deve conceder Premium", PremiumManager.isPremiumUser())
    }

    @Test
    fun billing_itemAlreadyOwnedWithoutActivePurchase_doesNotGrantPremium() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = emptyList()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED, "Already owned"),
            null
        )

        assertEquals("ITEM_ALREADY_OWNED deve consultar compras ativas na Google Play", 1, fakeGateway.queryActiveSubscriptionsCalls)
        assertFalse(
            "ITEM_ALREADY_OWNED sem compra ativa confirmada NÃO deve liberar Premium hardcoded",
            PremiumManager.isPremiumUser()
        )
    }

    @Test
    fun billing_itemAlreadyOwnedWithActiveAnnualPurchase_grantsRealPlanAndAcknowledges() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = listOf(
                BillingPurchaseRecord(
                    products = listOf(PlayBillingManager.PRODUCT_ANNUAL),
                    purchaseState = Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = false,
                    purchaseToken = "tok_annual_123"
                )
            )
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED, "Already owned"),
            null
        )

        assertTrue("Compra anual ativa confirmada deve conceder Premium", PremiumManager.isPremiumUser())
        assertEquals("Deve aplicar o plano real da assinatura (annual)", "annual", PremiumManager.selectedPlan.value)
        assertEquals(listOf("tok_annual_123"), fakeGateway.acknowledgedTokens)
    }

    @Test
    fun billing_restoreWithActivePurchase_unlocksRealPlanAndAcknowledges() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = listOf(
                BillingPurchaseRecord(
                    products = listOf(PlayBillingManager.PRODUCT_WEEKLY),
                    purchaseState = Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = false,
                    purchaseToken = "tok_weekly_999"
                )
            )
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        var restoredFlag: Boolean? = null
        PlayBillingManager.restorePurchases { found -> restoredFlag = found }

        assertEquals(true, restoredFlag)
        assertTrue("Restauração com assinatura ativa deve liberar Premium", PremiumManager.isPremiumUser())
        assertEquals("weekly", PremiumManager.selectedPlan.value)
        assertEquals(listOf("tok_weekly_999"), fakeGateway.acknowledgedTokens)
    }

    @Test
    fun billing_restoreOkWithEmptyList_revokesLocalPremium() {
        PremiumManager.unlockPremium("monthly")
        assertTrue(PremiumManager.isPremiumUser())

        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = emptyList()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        var restoredFlag: Boolean? = null
        PlayBillingManager.restorePurchases { found -> restoredFlag = found }

        assertEquals(false, restoredFlag)
        assertFalse(
            "Quando Google Play confirma OK + lista vazia, Premium local deve ser revogado",
            PremiumManager.isPremiumUser()
        )
    }

    @Test
    fun billing_restoreWithConnectionError_doesNotRevokeExistingLocalPremium() {
        PremiumManager.unlockPremium("annual")
        assertTrue(PremiumManager.isPremiumUser())

        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            activePurchases = emptyList()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        var restoredFlag: Boolean? = null
        PlayBillingManager.restorePurchases { found -> restoredFlag = found }

        assertEquals(false, restoredFlag)
        assertTrue(
            "Falha de conexão/serviço na restauração NUNCA deve revogar Premium local legítimo",
            PremiumManager.isPremiumUser()
        )
    }

    @Test
    fun billing_restoreWhenClientDisconnected_doesNotRevokeExistingLocalPremium() {
        PremiumManager.unlockPremium("monthly")
        assertTrue(PremiumManager.isPremiumUser())

        val fakeGateway = FakeBillingGateway(isReady = false)
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        var restoredFlag: Boolean? = null
        PlayBillingManager.restorePurchases { found -> restoredFlag = found }

        assertEquals(false, restoredFlag)
        assertTrue(
            "BillingClient desconectado NUNCA deve revogar Premium local",
            PremiumManager.isPremiumUser()
        )
    }

    @Test
    fun billing_pendingPurchase_doesNotGrantPremium() {
        val fakeGateway = FakeBillingGateway(isReady = true)
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.OK),
            listOf(
                BillingPurchaseRecord(
                    products = listOf(PlayBillingManager.PRODUCT_MONTHLY),
                    purchaseState = Purchase.PurchaseState.PENDING,
                    isAcknowledged = false,
                    purchaseToken = "tok_pending"
                )
            )
        )

        assertFalse("Compra pendente (ex.: Pix/boleto não compensado) não deve conceder Premium", PremiumManager.isPremiumUser())
        assertTrue(fakeGateway.acknowledgedTokens.isEmpty())
    }

    // =========================================================================
    // 7.2. PROTEÇÃO DE DEPURAÇÃO — DEBUG VS RELEASE & PAYWALL SEM BYPASS
    // =========================================================================

    @Test
    fun debugScreenIdentifier_isNotRenderedInReleaseMode() {
        composeTestRule.setContent {
            DebugScreenIdentifier(
                fileName = "GameHomeScreen.kt",
                composableName = "GameHomeScreen()",
                screenInfo = "HOME",
                isDebugBuild = false
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("debug_assistive_touch_icon").assertDoesNotExist()
    }

    @Test
    fun debugScreenIdentifier_isRenderedInDebugMode() {
        composeTestRule.setContent {
            DebugScreenIdentifier(
                fileName = "GameHomeScreen.kt",
                composableName = "GameHomeScreen()",
                screenInfo = "HOME",
                isDebugBuild = true
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("debug_assistive_touch_icon").assertExists()
    }

    @Test
    fun debugScreenIdentifier_copyButtonCopiesAllThreePartsToClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.clearPrimaryClip()

        composeTestRule.setContent {
            DebugScreenIdentifier(
                fileName = "GameLobbyScreen.kt",
                composableName = "GameLobbyScreen()",
                screenInfo = "LOBBY",
                isDebugBuild = true
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("debug_assistive_touch_icon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("debug_dialog_copy_button").performClick()
        composeTestRule.waitForIdle()

        val copiedText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        assertNotNull("Clipboard deve receber texto copiado", copiedText)
        assertTrue("Deve conter o arquivo", copiedText!!.contains("Arquivo: GameLobbyScreen.kt"))
        assertTrue("Deve conter o composable", copiedText.contains("Composable: GameLobbyScreen()"))
        assertTrue("Deve conter a tela/rota", copiedText.contains("Tela / Rota: LOBBY"))
    }

    @Test
    fun hostWaitingLobbyView_hidesDiagnosticsButtonInReleaseAndShowsInDebug() {
        val session = LocalRoomSession(
            roomCode = "1234",
            hostDeviceId = "host_1",
            devices = listOf(
                ConnectedDevice(
                    id = "host_1",
                    name = "Anfitrião",
                    role = DeviceRole.HOST,
                    avatarEmoji = "👑",
                    isReady = true
                )
            )
        )

        composeTestRule.setContent {
            HostWaitingLobbyView(
                roomSession = session,
                participants = listOf("Anfitrião"),
                onNudgeGuests = {},
                onOpenSecretModal = {},
                onOpenHostDiagnostics = {},
                onStartMatch = {},
                isDebugBuild = false
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_host_diagnostics_panel").assertDoesNotExist()
    }

    @Test
    fun hostWaitingLobbyView_showsDiagnosticsButtonInDebug() {
        val session = LocalRoomSession(
            roomCode = "1234",
            hostDeviceId = "host_1",
            devices = listOf(
                ConnectedDevice(
                    id = "host_1",
                    name = "Anfitrião",
                    role = DeviceRole.HOST,
                    avatarEmoji = "👑",
                    isReady = true
                )
            )
        )

        composeTestRule.setContent {
            HostWaitingLobbyView(
                roomSession = session,
                participants = listOf("Anfitrião"),
                onNudgeGuests = {},
                onOpenSecretModal = {},
                onOpenHostDiagnostics = {},
                onStartMatch = {},
                isDebugBuild = true
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_host_diagnostics_panel").assertExists()
    }

    @Test
    fun paywallDialog_clickingSubscribeWithoutPlayBilling_neverGrantsPremium() {
        PlayBillingManager.setGatewayForTesting(null)
        var unlockedCalled = false

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = {},
                onUnlocked = { unlockedCalled = true }
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_subscribe_confirm").performClick()
        composeTestRule.waitForIdle()

        assertFalse("Paywall nunca deve acionar onUnlocked sem compra real", unlockedCalled)
        assertFalse("Paywall nunca deve ativar Premium por fallback", PremiumManager.isPremiumUser())
    }

    // =========================================================================
    // 7.3. ÁUDIO — DEFAULTS, PREFERÊNCIAS, CANAIS INDEPENDENTES E REINÍCIO
    // =========================================================================

    @Test
    fun audio_coldInitWithoutSavedPrefs_startsUnmutedWithDefaultVolume() {
        AudioMixer.init(context)

        val state = AudioMixer.state.value
        assertFalse("AudioMixer não deve iniciar em silentMode por padrão", state.silentMode)
        assertEquals("masterVolume padrão deve ser 0.8f", 0.8f, state.masterVolume, 0.001f)
        assertTrue("Vibração padrão deve iniciar ativada", state.vibrationEnabled)
        assertTrue("Volume efetivo deve ser maior que zero no início", state.getEffectiveVolume(AudioChannel.UI) > 0f)
    }

    @Test
    fun audio_initWithSavedPlayerPreferences_synchronizesMixerAndAmbientEngine() {
        val saved = PlayerPreferences(
            soundEffects = true,
            volume = 0.65f,
            vibration = false
        )
        PlayerProfileManager.updatePreferences(saved)

        AudioMixer.init(context)
        val loaded = PlayerProfileManager.preferences.value
        AudioMixer.applyPlayerPreferences(loaded.soundEffects, loaded.volume, loaded.vibration)
        AmbientSoundEngine.applyPlayerPreferences(loaded.soundEffects, loaded.volume)

        val mixer = AudioMixer.state.value
        assertFalse(mixer.silentMode)
        assertEquals(0.65f, mixer.masterVolume, 0.001f)
        assertFalse(mixer.vibrationEnabled)
        assertTrue(AmbientSoundEngine.sfxEnabled)
        assertEquals(0.65f, AmbientSoundEngine.getEffectiveSfxVolume(), 0.001f)
    }

    @Test
    fun audio_soundEffectsToggle_controlsMixerSilentModeAndAmbientSfx() {
        AudioMixer.init(context)

        // Desativado
        AudioMixer.applyPlayerPreferences(soundEffectsEnabled = false, volume = 0.8f, vibrationEnabled = true)
        AmbientSoundEngine.applyPlayerPreferences(soundEffectsEnabled = false, volume = 0.8f)

        assertTrue("soundEffects=false deve ativar silentMode no AudioMixer", AudioMixer.state.value.silentMode)
        assertEquals(0f, AudioMixer.state.value.getEffectiveVolume(AudioChannel.EFFECTS), 0.001f)
        assertEquals(0f, AudioMixer.state.value.getEffectiveVolume(AudioChannel.UI), 0.001f)
        assertFalse("soundEffects=false deve desativar SFX no AmbientSoundEngine", AmbientSoundEngine.sfxEnabled)
        assertEquals(0f, AmbientSoundEngine.getEffectiveSfxVolume(), 0.001f)

        // Reativado
        AudioMixer.applyPlayerPreferences(soundEffectsEnabled = true, volume = 0.75f, vibrationEnabled = true)
        AmbientSoundEngine.applyPlayerPreferences(soundEffectsEnabled = true, volume = 0.75f)

        assertFalse("soundEffects=true deve desativar silentMode no AudioMixer", AudioMixer.state.value.silentMode)
        assertEquals(0.75f, AudioMixer.state.value.getEffectiveVolume(AudioChannel.EFFECTS), 0.001f)
        assertTrue(AmbientSoundEngine.sfxEnabled)
        assertEquals(0.75f, AmbientSoundEngine.getEffectiveSfxVolume(), 0.001f)
    }

    @Test
    fun audio_volumeAndVibrationChanges_areReflectedAccurately() {
        AudioMixer.init(context)

        AudioMixer.applyPlayerPreferences(soundEffectsEnabled = true, volume = 0.5f, vibrationEnabled = false)
        AmbientSoundEngine.applyPlayerPreferences(soundEffectsEnabled = true, volume = 0.5f)

        val mixer = AudioMixer.state.value
        assertEquals(0.5f, mixer.masterVolume, 0.001f)
        assertEquals(0.5f * 0.8f, mixer.getEffectiveVolume(AudioChannel.MUSIC), 0.001f)
        assertFalse(mixer.vibrationEnabled)
        assertEquals(0.5f, AmbientSoundEngine.getEffectiveSfxVolume(), 0.001f)
    }

    @Test
    fun audio_simulatedAppRestart_preservesPreferencesAndIndividualChannelVolumes() {
        AudioMixer.init(context)

        // Personaliza todos os canais individuais do mixer
        AudioMixer.updateMusic(0.35f)
        AudioMixer.updateUI(0.45f)
        AudioMixer.updateCards(0.55f)
        AudioMixer.updateCompanion(0.25f)
        AudioMixer.updateAmbience(0.15f)
        AudioMixer.updateEffects(0.90f)
        AudioMixer.updateVoice(0.60f)
        AudioMixer.updateVoiceProvider("custom_tts_provider")

        // Aplica preferências globais do perfil
        val updatedPrefs = PlayerPreferences(
            soundEffects = true,
            volume = 0.7f,
            vibration = false
        )
        PlayerProfileManager.updatePreferences(updatedPrefs)
        AudioMixer.applyPlayerPreferences(updatedPrefs.soundEffects, updatedPrefs.volume, updatedPrefs.vibration)
        AmbientSoundEngine.applyPlayerPreferences(updatedPrefs.soundEffects, updatedPrefs.volume)

        // Simula encerramento e reinício do processo (cold restart)
        AudioMixer.resetForTesting()
        AmbientSoundEngine.resetForTesting()

        AudioMixer.init(context)
        val persistedPrefs = PlayerProfileManager.preferences.value
        AudioMixer.applyPlayerPreferences(
            soundEffectsEnabled = persistedPrefs.soundEffects,
            volume = persistedPrefs.volume,
            vibrationEnabled = persistedPrefs.vibration
        )
        AmbientSoundEngine.applyPlayerPreferences(
            soundEffectsEnabled = persistedPrefs.soundEffects,
            volume = persistedPrefs.volume
        )

        val restored = AudioMixer.state.value
        // Preferências globais preservadas
        assertFalse(restored.silentMode)
        assertEquals(0.7f, restored.masterVolume, 0.001f)
        assertFalse(restored.vibrationEnabled)
        assertTrue(AmbientSoundEngine.sfxEnabled)
        assertEquals(0.7f, AmbientSoundEngine.getEffectiveSfxVolume(), 0.001f)

        // Canais individuais preservados sem sobrescrita
        assertEquals(0.35f, restored.musicVolume, 0.001f)
        assertEquals(0.45f, restored.uiVolume, 0.001f)
        assertEquals(0.55f, restored.cardsVolume, 0.001f)
        assertEquals(0.25f, restored.companionVolume, 0.001f)
        assertEquals(0.15f, restored.ambienceVolume, 0.001f)
        assertEquals(0.90f, restored.effectsVolume, 0.001f)
        assertEquals(0.60f, restored.voiceVolume, 0.001f)
        assertEquals("custom_tts_provider", restored.activeVoiceProvider)
    }

    // =========================================================================
    // MICRO-SPRINT 1.4 — CORREÇÕES PRÉ-HOMOLOGAÇÃO (R1, R2 E PREÇOS REATIVOS)
    // =========================================================================

    @Test
    fun billing_restoreFromBackgroundThread_deliversCallbackAndPaywallUiEffectsOnMainThread() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = listOf(
                BillingPurchaseRecord(
                    products = listOf(PlayBillingManager.PRODUCT_MONTHLY),
                    purchaseState = Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = false,
                    purchaseToken = "tok_bg_restore_01"
                )
            ),
            dispatchRestoreOnBackgroundThread = true
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        // 1) Verifica diretamente que onComplete de restorePurchases executa na Main Thread
        val callbackRanOnMainThread = AtomicBoolean(false)
        val callbackResult = AtomicReference<Boolean?>(null)
        PlayBillingManager.restorePurchases { found ->
            callbackRanOnMainThread.set(Looper.myLooper() == Looper.getMainLooper())
            callbackResult.set(found)
        }

        assertTrue(
            "Worker de Billing em background deveria concluir dentro do timeout",
            fakeGateway.restoreWorkerDoneLatch!!.await(5, TimeUnit.SECONDS)
        )
        assertEquals("fake-billing-worker", fakeGateway.lastRestoreCallbackThreadName)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue("onComplete da restauração deve executar na Main Thread", callbackRanOnMainThread.get())
        assertEquals(true, callbackResult.get())
        assertTrue(PremiumManager.isPremiumUser())
        assertEquals("monthly", PremiumManager.selectedPlan.value)
        assertEquals(listOf("tok_bg_restore_01"), fakeGateway.acknowledgedTokens)

        // 2) Verifica fluxo real no PremiumPaywallDialog disparado de thread de background
        PremiumManager.setPremiumStatus(false)
        fakeGateway.restoreWorkerDoneLatch = null
        val unlockedOnMain = AtomicBoolean(false)
        val dismissedOnMain = AtomicBoolean(false)
        val unlockedCount = AtomicInteger(0)
        val dismissCount = AtomicInteger(0)

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = {
                    dismissedOnMain.set(Looper.myLooper() == Looper.getMainLooper())
                    dismissCount.incrementAndGet()
                },
                onUnlocked = {
                    unlockedOnMain.set(Looper.myLooper() == Looper.getMainLooper())
                    unlockedCount.incrementAndGet()
                }
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_restore_purchases")
            .performScrollTo()
            .performClick()

        val paywallLatch = fakeGateway.restoreWorkerDoneLatch
        assertNotNull("Clique em Restaurar Compras deve acionar consulta em background", paywallLatch)
        assertTrue(
            "Worker de restauração disparado pelo Paywall deveria concluir dentro do timeout",
            paywallLatch!!.await(5, TimeUnit.SECONDS)
        )
        shadowOf(Looper.getMainLooper()).idle()
        composeTestRule.waitForIdle()

        assertTrue("onUnlocked do Paywall deve executar na Main Thread", unlockedOnMain.get())
        assertTrue("onDismiss do Paywall deve executar na Main Thread", dismissedOnMain.get())
        assertEquals("onUnlocked não pode duplicar", 1, unlockedCount.get())
        assertEquals("onDismiss não pode duplicar", 1, dismissCount.get())
    }

    @Test
    fun paywall_restoreSuccessDoesNotDuplicateCallbacksAndErrorDoesNotDismissPaywall() {
        // Caso 1: Erro na consulta de restauração não fecha o Paywall nem libera Premium
        val errorGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            activePurchases = emptyList()
        )
        PlayBillingManager.setGatewayForTesting(errorGateway)

        val unlockedCount = AtomicInteger(0)
        val dismissCount = AtomicInteger(0)

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = { dismissCount.incrementAndGet() },
                onUnlocked = { unlockedCount.incrementAndGet() }
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_restore_purchases")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, errorGateway.queryActiveSubscriptionsCalls)
        assertEquals("Erro na restauração não deve chamar onUnlocked", 0, unlockedCount.get())
        assertEquals("Erro na restauração não deve fechar o Paywall", 0, dismissCount.get())
        assertFalse(PremiumManager.isPremiumUser())

        // Caso 2: Sucesso na restauração aciona onUnlocked e onDismiss exatamente uma vez
        errorGateway.restoreResultCode = BillingClient.BillingResponseCode.OK
        errorGateway.activePurchases = listOf(
            BillingPurchaseRecord(
                products = listOf(PlayBillingManager.PRODUCT_ANNUAL),
                purchaseState = Purchase.PurchaseState.PURCHASED,
                isAcknowledged = true,
                purchaseToken = "tok_paywall_once"
            )
        )

        composeTestRule.onNodeWithTag("btn_restore_purchases")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, errorGateway.queryActiveSubscriptionsCalls)
        assertTrue(PremiumManager.isPremiumUser())
        assertEquals("onUnlocked deve ser invocado uma única vez", 1, unlockedCount.get())
        assertEquals("onDismiss deve ser invocado uma única vez", 1, dismissCount.get())
    }

    @Test
    fun billing_mainActivityOnResumeForegroundSync_skipsInitialDuplicateAndUnlocksActiveSubscriptionOnReturn() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = listOf(
                BillingPurchaseRecord(
                    products = listOf(PlayBillingManager.PRODUCT_ANNUAL),
                    purchaseState = Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = false,
                    purchaseToken = "tok_foreground_annual"
                )
            ),
            productPrices = mapOf(
                PlayBillingManager.PRODUCT_WEEKLY to "R$ 9,90",
                PlayBillingManager.PRODUCT_MONTHLY to "R$ 19,90",
                PlayBillingManager.PRODUCT_ANNUAL to "R$ 49,90"
            )
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        try {
            // Inicialização fria: onResume inicial NÃO deve duplicar consulta do init()
            controller.create().start().resume()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))

            assertEquals(
                "Primeiro onResume no startup não deve disparar syncOnForeground duplicado",
                0,
                fakeGateway.queryActiveSubscriptionsCalls
            )
            assertFalse(PremiumManager.isPremiumUser())

            // Retorno ao primeiro plano (background -> foreground): deve sincronizar assinatura ativa
            controller.pause().resume()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))

            assertEquals(
                "Retorno ao primeiro plano deve consultar assinaturas ativas uma vez",
                1,
                fakeGateway.queryActiveSubscriptionsCalls
            )
            assertTrue("Assinatura ativa retornada no onResume deve liberar Premium", PremiumManager.isPremiumUser())
            assertEquals("annual", PremiumManager.selectedPlan.value)
            assertEquals(listOf("tok_foreground_annual"), fakeGateway.acknowledgedTokens)
        } finally {
            controller.pause().stop().destroy()
            ShadowChoreographer.reset()
        }
    }

    @Test
    fun billing_syncOnForegroundWithoutActiveSubscription_revokesLocalPremium() {
        PremiumManager.unlockPremium("annual")
        assertTrue(PremiumManager.isPremiumUser())

        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = emptyList()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.syncOnForeground()

        assertEquals(1, fakeGateway.queryActiveSubscriptionsCalls)
        assertFalse(
            "syncOnForeground com resposta OK e lista vazia deve revogar Premium local",
            PremiumManager.isPremiumUser()
        )
    }

    @Test
    fun billing_syncOnForegroundWhenDisconnected_reconnectsWithoutRevokingLocalPremium() {
        PremiumManager.unlockPremium("monthly")
        assertTrue(PremiumManager.isPremiumUser())

        val fakeGateway = FakeBillingGateway(isReady = false)
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        PlayBillingManager.syncOnForeground()

        assertEquals("Desconectado no retorno deve acionar reconexão existente", 1, fakeGateway.startConnectionCalls)
        assertEquals("Não deve consultar compras enquanto desconectado", 0, fakeGateway.queryActiveSubscriptionsCalls)
        assertTrue(
            "Billing desconectado no retorno ao primeiro plano NUNCA deve revogar Premium local",
            PremiumManager.isPremiumUser()
        )
    }

    @Test
    fun billing_pendingPurchaseApprovedInBackground_unlocksOnForegroundSync() {
        val fakeGateway = FakeBillingGateway(isReady = true)
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        // Etapa 1: Compra chega como PENDING (ex.: Pix/boleto aguardando aprovação)
        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.OK),
            listOf(
                BillingPurchaseRecord(
                    products = listOf(PlayBillingManager.PRODUCT_MONTHLY),
                    purchaseState = Purchase.PurchaseState.PENDING,
                    isAcknowledged = false,
                    purchaseToken = "tok_pix_pending_42"
                )
            )
        )
        assertFalse("Compra PENDING não pode liberar Premium", PremiumManager.isPremiumUser())
        assertTrue("Compra PENDING não pode receber acknowledge", fakeGateway.acknowledgedTokens.isEmpty())

        // Etapa 2: Usuário aprova fora do app e retorna ao primeiro plano -> PURCHASED
        fakeGateway.activePurchases = listOf(
            BillingPurchaseRecord(
                products = listOf(PlayBillingManager.PRODUCT_MONTHLY),
                purchaseState = Purchase.PurchaseState.PURCHASED,
                isAcknowledged = false,
                purchaseToken = "tok_pix_pending_42"
            )
        )

        PlayBillingManager.syncOnForeground()

        assertTrue("Compra aprovada em segundo plano deve liberar Premium ao retornar ao app", PremiumManager.isPremiumUser())
        assertEquals("monthly", PremiumManager.selectedPlan.value)
        assertEquals(listOf("tok_pix_pending_42"), fakeGateway.acknowledgedTokens)
    }

    @Test
    fun paywall_pricesUpdateReactivelyWhenQuerySubscriptionsCompletes() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            deferQuerySubscriptions = true,
            productPrices = mapOf(
                PlayBillingManager.PRODUCT_WEEKLY to "R$ 11,90",
                PlayBillingManager.PRODUCT_MONTHLY to "R$ 24,90",
                PlayBillingManager.PRODUCT_ANNUAL to "R$ 89,90"
            )
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = {},
                onUnlocked = {}
            )
        }
        composeTestRule.waitForIdle()

        // Estado inicial enquanto consulta está em andamento: nunca exibe preço fixo fictício
        assertEquals(ProductCatalogState.LOADING, PlayBillingManager.catalogState.value)
        composeTestRule.onNodeWithTag("plan_price_weekly", useUnmergedTree = true).assertTextEquals("Carregando...")
        composeTestRule.onNodeWithTag("plan_price_monthly", useUnmergedTree = true).assertTextEquals("Carregando...")
        composeTestRule.onNodeWithTag("plan_price_annual", useUnmergedTree = true).assertTextEquals("Carregando...")

        // Consulta da Play Store retorna preços oficiais -> UI recompõe automaticamente
        fakeGateway.completePendingQuerySubscriptions()
        composeTestRule.waitForIdle()

        assertEquals(ProductCatalogState.AVAILABLE, PlayBillingManager.catalogState.value)
        composeTestRule.onNodeWithTag("plan_price_weekly", useUnmergedTree = true).assertTextEquals("R$ 11,90")
        composeTestRule.onNodeWithTag("plan_price_monthly", useUnmergedTree = true).assertTextEquals("R$ 24,90")
        composeTestRule.onNodeWithTag("plan_price_annual", useUnmergedTree = true).assertTextEquals("R$ 89,90")
    }

    @Test
    fun paywall_unavailableProducts_showsUnavailableAndNeverDisplaysHardcodedFakePrices() {
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            querySubscriptionsResultCode = BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            productPrices = emptyMap()
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = {},
                onUnlocked = {}
            )
        }
        composeTestRule.waitForIdle()

        assertEquals(ProductCatalogState.UNAVAILABLE, PlayBillingManager.catalogState.value)
        composeTestRule.onNodeWithTag("plan_price_weekly", useUnmergedTree = true).assertTextEquals("Indisponível")
        composeTestRule.onNodeWithTag("plan_price_monthly", useUnmergedTree = true).assertTextEquals("Indisponível")
        composeTestRule.onNodeWithTag("plan_price_annual", useUnmergedTree = true).assertTextEquals("Indisponível")

        // Garante ausência total de preços fixos fictícios ou descontos hardcoded na UI
        composeTestRule.onNodeWithText("R$ 9,90", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("R$ 19,90", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("R$ 49,90", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("R$ 4,15", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Economize", substring = true, useUnmergedTree = true).assertDoesNotExist()

        // Garante que PremiumManager.getPlanDisplayName também não expõe preços hardcoded em R$
        assertFalse(PremiumManager.getPlanDisplayName("weekly").contains("R$"))
        assertFalse(PremiumManager.getPlanDisplayName("monthly").contains("R$"))
        assertFalse(PremiumManager.getPlanDisplayName("annual").contains("R$"))
    }

    @Test
    fun billing_temporaryErrorsDuringForegroundSync_preserveLocalPremium() {
        val temporaryErrors = listOf(
            BillingClient.BillingResponseCode.NETWORK_ERROR,
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
            BillingClient.BillingResponseCode.ERROR
        )

        for (errorCode in temporaryErrors) {
            PremiumManager.unlockPremium("annual")
            val fakeGateway = FakeBillingGateway(
                isReady = true,
                restoreResultCode = errorCode,
                activePurchases = emptyList()
            )
            PlayBillingManager.setGatewayForTesting(fakeGateway)

            PlayBillingManager.syncOnForeground()

            assertTrue(
                "Erro temporário ($errorCode) no syncOnForeground NUNCA deve revogar Premium local",
                PremiumManager.isPremiumUser()
            )
            assertEquals("annual", PremiumManager.selectedPlan.value)
        }
    }

    @Test
    fun billing_unknownSkuInPurchaseOrRestore_neverGrantsPremium() {
        val unknownPurchase = BillingPurchaseRecord(
            products = listOf("vip_unknown_legacy_sku"),
            purchaseState = Purchase.PurchaseState.PURCHASED,
            isAcknowledged = false,
            purchaseToken = "tok_unknown_sku"
        )
        val fakeGateway = FakeBillingGateway(
            isReady = true,
            restoreResultCode = BillingClient.BillingResponseCode.OK,
            activePurchases = listOf(unknownPurchase)
        )
        PlayBillingManager.setGatewayForTesting(fakeGateway)

        // 1) Compra com SKU desconhecido via onPurchasesUpdated
        PlayBillingManager.onPurchasesUpdatedInternal(
            billingResult(BillingClient.BillingResponseCode.OK),
            listOf(unknownPurchase)
        )
        assertFalse("SKU desconhecido em onPurchasesUpdated nunca deve conceder Premium", PremiumManager.isPremiumUser())
        assertTrue("SKU desconhecido não deve receber acknowledge", fakeGateway.acknowledgedTokens.isEmpty())

        // 2) Restauração com SKU desconhecido também não concede Premium
        var restored: Boolean? = null
        PlayBillingManager.restorePurchases { restored = it }
        assertEquals(false, restored)
        assertFalse("SKU desconhecido na restauração nunca deve conceder Premium", PremiumManager.isPremiumUser())
        assertTrue(fakeGateway.acknowledgedTokens.isEmpty())
    }
}
