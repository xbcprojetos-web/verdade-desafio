package com.example

import com.example.domain.InteractionPreferenceContract
import com.example.network.GuestClient
import com.example.network.HostServer
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import com.example.network.WebGuestHttpServer
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomAuthRegistry
import com.example.ui.gameengine.RoomStartBlockReason
import com.example.ui.gameengine.RoomState
import kotlinx.coroutines.Dispatchers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.PrintWriter
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * MICRO-SPRINT 2.3-C-R1 — Testes Abrangentes de Reconexão Web, Simetria TCP/Web,
 * Concorrência, Autorização e Integridade do Ciclo de Vida dos Participantes.
 *
 * Cobre explicitamente todos os 18 cenários obrigatórios da especificação 2.3-C-R1.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebReconnectionLifecycleSprint23CR1Test {

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    @Before
    fun setUp() {
        resetEngineDefaults()
    }

    @After
    fun tearDown() {
        resetEngineDefaults()
    }

    private fun resetEngineDefaults() {
        LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = null
        LocalRoomSyncEngine.reconnectionGraceWindowMs = HostServer.DEFAULT_CLIENT_TIMEOUT_MS
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = WebGuestHttpServer.DEFAULT_STALE_GUEST_TIMEOUT_MS
        LocalRoomSyncEngine.webCleanupIntervalMs = WebGuestHttpServer.DEFAULT_CLEANUP_INTERVAL_MS
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
    }

    private fun waitUntil(timeoutMs: Long = 2_500L, pollMs: Long = 25L, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(pollMs)
        }
        return condition()
    }

    private data class WebGuestHandle(
        val deviceId: String,
        val token: String,
        val baseUrl: String
    )

    private fun joinWebGuest(
        pin: String,
        name: String = "Marina Web",
        avatar: String = "🦊",
        gender: String = "Feminino",
        physicalPreference: String = InteractionPreferenceContract.WOMEN_ONLY
    ): WebGuestHandle {
        val baseUrl = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"
        val res = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(
                    JSONObject()
                        .put("pin", pin)
                        .put("name", name)
                        .put("avatar", avatar)
                        .put("gender", gender)
                        .put("physicalPreference", physicalPreference)
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals("POST /api/join legítimo deve retornar HTTP 200", 200, res.code)
        val json = JSONObject(res.body?.string() ?: "{}")
        res.close()
        return WebGuestHandle(
            deviceId = json.getString("deviceId"),
            token = json.getString("sessionToken"),
            baseUrl = baseUrl
        )
    }

    private fun postReady(guest: WebGuestHandle): Int {
        return client.newCall(
            Request.Builder()
                .url("${guest.baseUrl}/api/ready")
                .header("Authorization", "Bearer ${guest.token}")
                .post("{}".toRequestBody(jsonType))
                .build()
        ).execute().use { it.code }
    }

    private fun getState(baseUrl: String, token: String?): Pair<Int, String> {
        val reqBuilder = Request.Builder().url("$baseUrl/api/state").get()
        if (token != null) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        return client.newCall(reqBuilder.build()).execute().use { res ->
            res.code to (res.body?.string() ?: "")
        }
    }

    // =========================================================================
    // CENÁRIOS 1, 2, 3, 4 e 13:
    // Timeout Web -> RECONNECTING, preserva token na janela, perde isReady,
    // cancela countdown imediatamente e bloqueia início da partida.
    // =========================================================================
    @Test
    fun webTimeoutEntersTransientReconnectingPreservesTokenCancelsCountdownAndBlocksStart() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 180L
        LocalRoomSyncEngine.webCleanupIntervalMs = 40L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 2_000L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = joinWebGuest(room.roomCode)
        assertEquals(200, postReady(guest))
        assertEquals(RoomState.READY_TO_START, LocalRoomSyncEngine.currentRoom.value?.roomState)

        val cancelledLatch = CountDownLatch(1)
        val finishedCalled = AtomicBoolean(false)
        assertTrue(
            "Countdown deve iniciar com todos prontos",
            LocalRoomSyncEngine.startSynchronizedCountdown(
                stepDelayMs = 400L,
                callbackDispatcher = Dispatchers.Default,
                onFinished = { finishedCalled.set(true) },
                onCancelled = { cancelledLatch.countDown() }
            )
        )

        // Interrompe polling Web -> deve transicionar para RECONNECTING sem remover imediatamente
        assertTrue(
            "Timeout de inatividade Web deve marcar RECONNECTING dentro da janela esperada",
            waitUntil(1_500L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }
                    ?.connectionStatus == ParticipantConnectionStatus.RECONNECTING
            }
        )

        val roomDuringGrace = LocalRoomSyncEngine.currentRoom.value!!
        val guestDuringGrace = roomDuringGrace.devices.find { it.id == guest.deviceId }
        // Cenário 1: Não removido imediatamente
        assertNotNull("Convidado Web não pode ser removido imediatamente ao sofrer timeout transitório", guestDuringGrace)
        assertEquals(ParticipantConnectionStatus.RECONNECTING, guestDuringGrace!!.connectionStatus)

        // Cenário 2: Credencial preservada durante a janela de tolerância
        assertNotNull(
            "Credencial Bearer deve permanecer válida durante a janela de reconexão",
            LocalRoomSyncEngine.getAuthRegistryForTesting()
                .authenticate(guest.token, room.roomInstanceId, room.roomCode)
        )

        // Cenário 3: Perde isReady e sala volta para LOBBY_WAITING
        assertFalse("Convidado em RECONNECTING deve perder isReady", guestDuringGrace.isReady)
        assertEquals(RoomState.LOBBY_WAITING, roomDuringGrace.roomState)

        // Cenário 4: Countdown ativo cancelado imediatamente
        assertFalse("Countdown deve ser cancelado imediatamente na desconexão transitória Web", LocalRoomSyncEngine.isCountdownActive())
        assertEquals(0, roomDuringGrace.snapshot.countdownSeconds)
        assertFalse("Countdown cancelado não pode iniciar a partida", finishedCalled.get())

        // Cenário 13: Validação de domínio bloqueia início e novo countdown enquanto houver RECONNECTING
        val validation = LocalRoomSyncEngine.validateRoomStart()
        assertFalse("validateRoomStart deve bloquear início enquanto houver convidado Web em RECONNECTING", validation.canStart)
        assertTrue(
            "Motivo DISCONNECTED_OR_RECONNECTING_GUESTS deve constar no bloqueio",
            RoomStartBlockReason.DISCONNECTED_OR_RECONNECTING_GUESTS in validation.blockingReasons
        )
        assertTrue(guest.deviceId in validation.disconnectedDeviceIds)
        assertFalse("startRoomMatch deve retornar false durante RECONNECTING", LocalRoomSyncEngine.startRoomMatch())
        assertFalse(
            "startSynchronizedCountdown deve retornar false durante RECONNECTING",
            LocalRoomSyncEngine.startSynchronizedCountdown(callbackDispatcher = Dispatchers.Default)
        )
    }

    // =========================================================================
    // CENÁRIOS 5, 6, 7 e 14:
    // Reconexão Web autenticada dentro da janela recupera participante (mesmo ID,
    // sem duplicação, perfil completo preservado, SEM restaurar isReady),
    // e reconfirmar prontidão libera novamente o início.
    // =========================================================================
    @Test
    fun authenticatedWebRecoveryWithinGraceWindowRestoresConnectionPreservesProfileKeepsUnreadyAndReenablesStartAfterReady() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 160L
        LocalRoomSyncEngine.webCleanupIntervalMs = 40L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 2_000L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = joinWebGuest(
            pin = room.roomCode,
            name = "Camila Safari",
            avatar = "🔥",
            gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.MEN_ONLY
        )
        assertEquals(200, postReady(guest))

        // Aguarda entrar em RECONNECTING
        assertTrue(
            waitUntil(1_500L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }
                    ?.connectionStatus == ParticipantConnectionStatus.RECONNECTING
            }
        )

        // Reconexão autenticada via polling GET /api/state dentro da janela de tolerância
        val (status, body) = getState(guest.baseUrl, guest.token)
        assertEquals("Polling autenticado dentro da janela deve retornar 200 OK", 200, status)

        val currentRoom = LocalRoomSyncEngine.currentRoom.value!!
        // Cenário 5: Mesmo deviceId, sem duplicação, restaurado para CONNECTED
        assertEquals("Reconexão Web não pode duplicar participantes", 2, currentRoom.devices.size)
        val recovered = currentRoom.devices.find { it.id == guest.deviceId }
        assertNotNull(recovered)
        assertEquals(ParticipantConnectionStatus.CONNECTED, recovered!!.connectionStatus)

        // Cenário 6: Perfil completo preservado integralmente
        assertEquals("Camila Safari", recovered.name)
        assertEquals("🔥", recovered.avatarEmoji)
        assertEquals("Feminino", recovered.gender)
        assertEquals(InteractionPreferenceContract.MEN_ONLY, recovered.physicalPreference)
        val stateJson = JSONObject(body)
        val myProfile = stateJson.getJSONObject("myProfile")
        assertEquals("Camila Safari", myProfile.getString("name"))
        assertEquals("🔥", myProfile.getString("avatarEmoji"))
        assertEquals("Feminino", myProfile.getString("gender"))
        assertEquals(InteractionPreferenceContract.MEN_ONLY, myProfile.getString("physicalPreference"))

        // Cenário 7: Recuperação NÃO restaura isReady automaticamente
        assertFalse("Reconexão nunca deve restaurar isReady automaticamente", recovered.isReady)
        assertEquals(RoomState.LOBBY_WAITING, currentRoom.roomState)
        val afterRecoveryValidation = LocalRoomSyncEngine.validateRoomStart()
        assertFalse("Após reconectar sem confirmar pronto, início ainda deve estar bloqueado", afterRecoveryValidation.canStart)
        assertTrue(RoomStartBlockReason.UNREADY_GUESTS in afterRecoveryValidation.blockingReasons)

        // Aguarda além da janela antiga para provar que o timer cancelado não remove o participante recuperado
        // mantendo polling vivo para evitar novo timeout de inatividade
        repeat(6) {
            Thread.sleep(80)
            val (keepAliveCode, _) = getState(guest.baseUrl, guest.token)
            assertEquals(200, keepAliveCode)
        }
        assertEquals(
            ParticipantConnectionStatus.CONNECTED,
            LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }?.connectionStatus
        )

        // Cenário 14: Reconfirmar prontidão via POST /api/ready libera início novamente
        assertEquals(200, postReady(guest))
        assertTrue(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guest.deviceId }.isReady)
        assertEquals(RoomState.READY_TO_START, LocalRoomSyncEngine.currentRoom.value!!.roomState)
        assertTrue("Após reconfirmar prontidão, validateRoomStart deve autorizar início", LocalRoomSyncEngine.validateRoomStart().canStart)
        assertTrue("startRoomMatch deve iniciar partida após recuperação e prontidão", LocalRoomSyncEngine.startRoomMatch())
        assertEquals(RoomState.GAME_IN_PROGRESS, LocalRoomSyncEngine.currentRoom.value!!.roomState)
    }

    // =========================================================================
    // CENÁRIO 5b + 8:
    // Reconexão autenticada via POST /api/join preserva identidade; credencial
    // inválida/forjada/revogada ou deviceId arbitrário NÃO recupera a sessão.
    // =========================================================================
    @Test
    fun invalidOrForgedCredentialsCannotRecoverSessionAndFreeFormDeviceIdCannotHijackReconnectingGuest() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 150L
        LocalRoomSyncEngine.webCleanupIntervalMs = 40L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 2_000L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = joinWebGuest(
            pin = room.roomCode,
            name = "Rafael Web",
            avatar = "😎",
            gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.ANY
        )

        assertTrue(
            waitUntil(1_500L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }
                    ?.connectionStatus == ParticipantConnectionStatus.RECONNECTING
            }
        )

        // 1. Token forjado em GET /api/state -> 401 e participante permanece RECONNECTING
        val (forgedStateCode, _) = getState(guest.baseUrl, "forged_token_invalid_1234567890")
        assertEquals(401, forgedStateCode)
        assertEquals(
            ParticipantConnectionStatus.RECONNECTING,
            LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }?.connectionStatus
        )

        // 2. Token forjado em POST /api/ready -> 401
        val forgedReadyCode = client.newCall(
            Request.Builder()
                .url("${guest.baseUrl}/api/ready")
                .header("Authorization", "Bearer forged_token_invalid_1234567890")
                .post("{}".toRequestBody(jsonType))
                .build()
        ).execute().use { it.code }
        assertEquals(401, forgedReadyCode)

        // 3. Token forjado em POST /api/join -> 401 (NÃO pode criar duplicata silenciosamente!)
        val forgedJoinCode = client.newCall(
            Request.Builder()
                .url("${guest.baseUrl}/api/join")
                .header("Authorization", "Bearer forged_token_invalid_1234567890")
                .post(
                    JSONObject()
                        .put("pin", room.roomCode)
                        .put("deviceId", guest.deviceId)
                        .put("name", "Impostor")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute().use { it.code }
        assertEquals("POST /api/join com Bearer inválido deve retornar 401", 401, forgedJoinCode)
        assertEquals("Tentativa com token forjado não pode alterar contagem de participantes", 2, LocalRoomSyncEngine.currentRoom.value!!.devices.size)

        // 4. Tentativa de hijack via body.deviceId livre + PIN isolado sem token -> nunca assume o deviceId do convidado
        val hijackAttemptRes = client.newCall(
            Request.Builder()
                .url("${guest.baseUrl}/api/join")
                .post(
                    JSONObject()
                        .put("pin", room.roomCode)
                        .put("deviceId", guest.deviceId)
                        .put("name", "OutroVisitante")
                        .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, hijackAttemptRes.code)
        val hijackJson = JSONObject(hijackAttemptRes.body?.string() ?: "{}")
        hijackAttemptRes.close()
        assertNotEquals(
            "deviceId enviado livremente pelo cliente jamais pode recuperar identidade existente",
            guest.deviceId,
            hijackJson.getString("deviceId")
        )
        assertEquals(
            "Convidado legítimo deve permanecer RECONNECTING após tentativa sem token",
            ParticipantConnectionStatus.RECONNECTING,
            LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }?.connectionStatus
        )

        // 5. Reconexão legítima via POST /api/join com Bearer válido recupera exatamente o mesmo deviceId sem restaurar isReady
        val legitReconnectRes = client.newCall(
            Request.Builder()
                .url("${guest.baseUrl}/api/join")
                .header("Authorization", "Bearer ${guest.token}")
                .post(
                    JSONObject()
                        .put("pin", room.roomCode)
                        .put("name", "Rafael Web")
                        .put("avatar", "😎")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, legitReconnectRes.code)
        val legitJson = JSONObject(legitReconnectRes.body?.string() ?: "{}")
        legitReconnectRes.close()
        assertEquals(guest.deviceId, legitJson.getString("deviceId"))
        val recovered = LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guest.deviceId }
        assertEquals(ParticipantConnectionStatus.CONNECTED, recovered.connectionStatus)
        assertFalse(recovered.isReady)
        assertEquals(InteractionPreferenceContract.ANY, recovered.physicalPreference)
    }

    // =========================================================================
    // CENÁRIOS 9 e 10:
    // Expiração da janela revoga credencial, rejeita reconexão tardia (401)
    // e remove participante exatamente uma vez (idempotência sob callbacks repetidos).
    // =========================================================================
    @Test
    fun graceWindowExpirationRevokesCredentialRejectsLateReconnectAndRemovesExactlyOnce() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 150L
        LocalRoomSyncEngine.webCleanupIntervalMs = 40L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 220L

        val finalDisconnectCount = AtomicInteger(0)
        LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = { id ->
            if (id.startsWith("WEB_")) {
                finalDisconnectCount.incrementAndGet()
            }
        }

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = joinWebGuest(room.roomCode, name = "Lucas Expirado")

        assertTrue(
            waitUntil(1_500L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }
                    ?.connectionStatus == ParticipantConnectionStatus.RECONNECTING
            }
        )

        // Dispara notificações repetidas de desconexão transitória enquanto já está em RECONNECTING (idempotência)
        LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(guest.deviceId)
        LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(guest.deviceId)

        // Aguarda expiração definitiva da janela de tolerância
        assertTrue(
            "Participante Web deve ser removido ao expirar a janela de tolerância",
            waitUntil(2_000L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.none { it.id == guest.deviceId } == true
            }
        )
        // Aguarda alguns ciclos extras de limpeza para garantir que não há duplicação de remoção
        Thread.sleep(200)

        // Cenário 10: Removido exatamente uma vez e credencial revogada
        assertEquals("Expiração definitiva deve remover o participante exatamente uma vez", 1, finalDisconnectCount.get())
        assertNull(
            "Credencial deve estar revogada após expiração da janela",
            LocalRoomSyncEngine.getAuthRegistryForTesting()
                .authenticate(guest.token, room.roomInstanceId, room.roomCode)
        )

        // Cenário 9: Qualquer tentativa de reconexão após expiração é rejeitada com 401
        val (lateStateCode, _) = getState(guest.baseUrl, guest.token)
        assertEquals("GET /api/state após expiração deve retornar 401", 401, lateStateCode)
        assertEquals("POST /api/ready após expiração deve retornar 401", 401, postReady(guest))

        val lateJoinCode = client.newCall(
            Request.Builder()
                .url("${guest.baseUrl}/api/join")
                .header("Authorization", "Bearer ${guest.token}")
                .post(
                    JSONObject()
                        .put("pin", room.roomCode)
                        .put("name", "Lucas Expirado")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute().use { it.code }
        assertEquals("POST /api/join com token expirado/revogado deve retornar 401", 401, lateJoinCode)
        assertEquals("Expiração não pode disparar segunda remoção após tentativas tardias", 1, finalDisconnectCount.get())
    }

    // =========================================================================
    // CENÁRIO 11:
    // Teste de concorrência/corrida entre reconexão simultânea e expiração da janela:
    // participante recuperado jamais é removido por job de expiração tardio.
    // =========================================================================
    @Test
    fun concurrencyRaceBetweenRecoveryAndGraceExpirationNeverEvictsRecoveredGuest() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 10_000L
        LocalRoomSyncEngine.webCleanupIntervalMs = 2_000L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 80L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião Race",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val executor = Executors.newFixedThreadPool(3)
        try {
            repeat(12) { iteration ->
                val guest = joinWebGuest(
                    pin = room.roomCode,
                    name = "Race_$iteration",
                    avatar = "🎯",
                    gender = "Outro",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
                )
                val removalCount = AtomicInteger(0)
                LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = { id ->
                    if (id == guest.deviceId) removalCount.incrementAndGet()
                }

                // Dispara queda transitória diretamente (janela de 80ms)
                LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(guest.deviceId)

                // Espera muito próximo da fronteira de expiração e dispara recuperação simultânea com callbacks redundantes
                val delayBeforeRace = (55L + (iteration % 5) * 10L)
                Thread.sleep(delayBeforeRace)

                val recoveryStatus = AtomicInteger(-1)
                val startGate = CountDownLatch(1)
                val doneLatch = CountDownLatch(2)

                executor.submit {
                    try {
                        startGate.await()
                        val (code, _) = getState(guest.baseUrl, guest.token)
                        recoveryStatus.set(code)
                    } finally {
                        doneLatch.countDown()
                    }
                }
                executor.submit {
                    try {
                        startGate.await()
                        // Simula callback tardio/duplicado concorrendo com recuperação
                        LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(guest.deviceId)
                    } finally {
                        doneLatch.countDown()
                    }
                }
                startGate.countDown()
                assertTrue("Corrida deve concluir rapidamente", doneLatch.await(3, TimeUnit.SECONDS))

                // Aguarda mais de 2x a janela antiga para garantir que nenhum timer obsoleto remova o guest recuperado
                Thread.sleep(200)

                val guestStillInRoom = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }
                val code = recoveryStatus.get()
                if (code == 200) {
                    // Recuperação venceu: participante DEVE continuar CONNECTED e nunca ser removido pelo job antigo!
                    // (Se o segundo thread disparou um novo transient após a recuperação, só validamos que nenhum
                    // job obsoleto removeu o guest durante o estado CONNECTED — para garantir determinismo completo,
                    // se o segundo thread entrou depois da recuperação, o guest teria sido expirado exatamente 1 vez.)
                    assertTrue(
                        "Invariante na iteração $iteration: ou permanece CONNECTED (0 remoções) ou expirou exatamente 1 vez de forma limpa",
                        (guestStillInRoom != null && removalCount.get() == 0) ||
                            (guestStillInRoom == null && removalCount.get() == 1 &&
                                LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(guest.token, room.roomInstanceId, room.roomCode) == null)
                    )
                } else {
                    // Expiração venceu: HTTP 401, removido exatamente uma vez, credencial revogada, jamais ressuscitado
                    assertEquals("Quando expiração vence corrida, HTTP deve ser 401", 401, code)
                    assertNull("Convidado expirado não pode permanecer na sala", guestStillInRoom)
                    assertEquals("Remoção definitiva deve ocorrer exatamente uma vez", 1, removalCount.get())
                    assertNull(
                        LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(guest.token, room.roomInstanceId, room.roomCode)
                    )
                }

                // Limpa convidado antes da próxima iteração
                if (LocalRoomSyncEngine.currentRoom.value?.devices?.any { it.id == guest.deviceId } == true) {
                    LocalRoomSyncEngine.kickDevice(guest.deviceId)
                }
            }

            // Garantia explícita: recuperação clara antes da expiração NUNCA sofre remoção posterior por timer antigo
            LocalRoomSyncEngine.reconnectionGraceWindowMs = 180L
            val stableGuest = joinWebGuest(room.roomCode, name = "Estável Pós-Recuperação")
            val staleRemovalCount = AtomicInteger(0)
            LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = { id ->
                if (id == stableGuest.deviceId) staleRemovalCount.incrementAndGet()
            }
            LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(stableGuest.deviceId)
            Thread.sleep(60)
            val (okCode, _) = getState(stableGuest.baseUrl, stableGuest.token)
            assertEquals(200, okCode)
            // Espera 3x a janela antiga (540ms) -> timer antigo cancelado/geração anterior NÃO pode remover!
            Thread.sleep(450)
            val stillConnected = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == stableGuest.deviceId }
            assertNotNull("Participante recuperado nunca pode ser removido por job de expiração anterior", stillConnected)
            assertEquals(ParticipantConnectionStatus.CONNECTED, stillConnected!!.connectionStatus)
            assertEquals("Nenhuma remoção pode ter sido disparada", 0, staleRemovalCount.get())
        } finally {
            executor.shutdownNow()
        }
    }

    // =========================================================================
    // CENÁRIO 12:
    // Polling atrasado que chega antes do timeout renova lastSeen e evita
    // desconexão transitória ou remoção indevida.
    // =========================================================================
    @Test
    fun delayedPollingBeforeTimeoutRefreshesLastSeenAndPreventsPrematureTransientDisconnect() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 300L
        LocalRoomSyncEngine.webCleanupIntervalMs = 50L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 500L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião Polling",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = joinWebGuest(room.roomCode, name = "Polling Atrasado")
        assertEquals(200, postReady(guest))

        // Envia polling atrasado (~160ms < 300ms) por > 2.5x o timeout total -> jamais deve cair
        repeat(5) {
            Thread.sleep(160)
            val (code, _) = getState(guest.baseUrl, guest.token)
            assertEquals("Polling antes do timeout deve continuar retornando 200", 200, code)
            val dev = LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guest.deviceId }
            assertEquals("Convidado ativo com polling antes do timeout não pode entrar em RECONNECTING", ParticipantConnectionStatus.CONNECTED, dev.connectionStatus)
            assertTrue("Convidado sem queda não deve perder isReady", dev.isReady)
        }
    }

    // =========================================================================
    // CENÁRIO 15:
    // Regressão TCP — simetria completa entre Android TCP e Web (queda transitória,
    // janela de reconexão, preservação de perfil sem auto-ready, rejeição de token
    // inválido/expirado e remoção exatamente uma vez).
    // =========================================================================
    @Test
    fun tcpRegressionMatchesWebSymmetryForTransientDropRecoveryAndInvalidTokenRejection() {
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 1_500L
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião TCP",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort

        val rawSocket = Socket("127.0.0.1", tcpPort)
        val writer = PrintWriter(rawSocket.getOutputStream(), true)
        val reader = rawSocket.getInputStream().bufferedReader()

        writer.println(
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.HELLO,
                senderId = "TEMP_TCP",
                roomCode = room.roomCode,
                payloadJson = JSONObject()
                    .put("guestName", "Bruno TCP")
                    .put("avatar", "⚡")
                    .put("gender", "Masculino")
                    .put("physicalPreference", InteractionPreferenceContract.WOMEN_ONLY)
                    .toString()
            ).toJson()
        )
        val ackMsg = RoomSyncProtocol.NetMessage.parse(reader.readLine()!!)!!
        val ackJson = JSONObject(ackMsg.payloadJson)
        val tcpDeviceId = ackJson.getString("deviceId")
        val tcpToken = ackJson.getString("sessionToken")

        assertTrue(waitUntil(1_000L) { LocalRoomSyncEngine.currentRoom.value?.devices?.any { it.id == tcpDeviceId } == true })
        assertTrue(LocalRoomSyncEngine.toggleReadyState(tcpDeviceId))

        // Queda abrupta de socket TCP -> RECONNECTING, isReady = false, bloqueia início
        rawSocket.close()
        assertTrue(
            waitUntil(1_500L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == tcpDeviceId }
                    ?.connectionStatus == ParticipantConnectionStatus.RECONNECTING
            }
        )
        assertFalse(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == tcpDeviceId }.isReady)
        assertFalse(LocalRoomSyncEngine.validateRoomStart().canStart)

        // Tentativa de reconexão TCP com token forjado -> JOIN_REJECTED
        val forgedClient = GuestClient(onSessionSynced = {}, onConnectionStatusChanged = { _, _ -> })
        val (forgedAccepted, _) = forgedClient.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = tcpDeviceId,
            guestName = "Impostor TCP",
            initialSessionToken = "forged_tcp_token_9999999999"
        )
        assertFalse("Reconexão TCP com token forjado deve ser rejeitada", forgedAccepted)
        forgedClient.disconnect()

        // Reconexão TCP legítima dentro da janela -> recupera identidade e perfil, SEM restaurar isReady
        val legitClient = GuestClient(onSessionSynced = {}, onConnectionStatusChanged = { _, _ -> })
        val (reconnected, _) = legitClient.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = tcpDeviceId,
            guestName = "Bruno TCP",
            avatar = "⚡",
            gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.WOMEN_ONLY,
            initialSessionToken = tcpToken
        )
        assertTrue("Reconexão TCP com token válido na janela deve ser aceita", reconnected)
        assertEquals(tcpDeviceId, legitClient.assignedDeviceId)

        assertTrue(
            waitUntil(1_000L) {
                LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == tcpDeviceId }
                    ?.connectionStatus == ParticipantConnectionStatus.CONNECTED
            }
        )
        val restoredTcp = LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == tcpDeviceId }
        assertFalse("Reconexão TCP não pode restaurar isReady automaticamente", restoredTcp.isReady)
        assertEquals("Bruno TCP", restoredTcp.name)
        assertEquals(InteractionPreferenceContract.WOMEN_ONLY, restoredTcp.physicalPreference)
        assertEquals(2, LocalRoomSyncEngine.currentRoom.value!!.devices.size)

        // Reconfirmar pronto libera o início
        assertTrue(LocalRoomSyncEngine.toggleReadyState(tcpDeviceId))
        assertTrue(LocalRoomSyncEngine.validateRoomStart().canStart)
        legitClient.disconnect()
    }

    // =========================================================================
    // CENÁRIO 16:
    // Encerramento voluntário da sala revoga imediatamente todas as credenciais
    // (Web e TCP) sem janela de reconexão e sinaliza 410/fechamento.
    // =========================================================================
    @Test
    fun voluntaryRoomCloseImmediatelyRevokesAllWebAndTcpCredentialsWithoutGraceWindow() {
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 5_000L
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião Close",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webGuest = joinWebGuest(room.roomCode, name = "Web Close")
        val tcpClient = GuestClient(onSessionSynced = {}, onConnectionStatusChanged = { _, _ -> })
        val (tcpOk, _) = tcpClient.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = LocalNetworkEngine.currentPort,
            pin = room.roomCode,
            guestDeviceId = "DEV_TCP_CLOSE",
            guestName = "TCP Close",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        assertTrue(tcpOk)
        val tcpToken = tcpClient.sessionToken

        // Simula resposta HTTP 410 explícita quando o servidor Web marca a sala encerrada
        LocalNetworkEngine.webServer?.markRoomEnded(room.copy(roomState = RoomState.ENDED))
        val (goneCode, goneBody) = getState(webGuest.baseUrl, webGuest.token)
        assertEquals("Sala marcada como encerrada deve responder HTTP 410 Gone", 410, goneCode)
        assertTrue(goneBody.contains("ENDED"))

        // Encerramento voluntário completo pelo Host -> revogação imediata de Web e TCP
        LocalRoomSyncEngine.leaveRoom()
        assertNull("Credencial Web deve ser revogada imediatamente no leaveRoom", LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(webGuest.token, room.roomInstanceId, room.roomCode))
        assertNull("Credencial TCP deve ser revogada imediatamente no leaveRoom", LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(tcpToken, room.roomInstanceId, room.roomCode))
        assertNull("currentRoom deve ser nulo após leaveRoom", LocalRoomSyncEngine.currentRoom.value)
        tcpClient.disconnect()
    }

    // =========================================================================
    // CENÁRIO 17:
    // Expulsão voluntária pelo Host (kickDevice) revoga credencial Web e remove
    // imediatamente (tanto para convidado CONNECTED quanto RECONNECTING), sem janela.
    // =========================================================================
    @Test
    fun voluntaryHostKickImmediatelyRevokesWebCredentialAndRemovesWithoutGraceWindow() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 150L
        LocalRoomSyncEngine.webCleanupIntervalMs = 40L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 5_000L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião Kick",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val connectedGuest = joinWebGuest(room.roomCode, name = "Web Conectado")
        val reconnectingGuest = joinWebGuest(room.roomCode, name = "Web Reconectando")

        // Coloca o segundo convidado em RECONNECTING
        LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(reconnectingGuest.deviceId)
        assertEquals(
            ParticipantConnectionStatus.RECONNECTING,
            LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == reconnectingGuest.deviceId }.connectionStatus
        )

        // Kick imediato do convidado CONNECTED -> sem janela de reconexão
        assertTrue(LocalRoomSyncEngine.kickDevice(connectedGuest.deviceId))
        assertFalse(LocalRoomSyncEngine.currentRoom.value!!.devices.any { it.id == connectedGuest.deviceId })
        assertNull(
            LocalRoomSyncEngine.getAuthRegistryForTesting()
                .authenticate(connectedGuest.token, room.roomInstanceId, room.roomCode)
        )
        val (kickedCode1, _) = getState(connectedGuest.baseUrl, connectedGuest.token)
        assertEquals("Convidado expulso deve receber HTTP 401 imediatamente", 401, kickedCode1)

        // Kick imediato do convidado que já estava em RECONNECTING -> cancela janela e revoga imediatamente
        assertTrue(LocalRoomSyncEngine.kickDevice(reconnectingGuest.deviceId))
        assertFalse(LocalRoomSyncEngine.currentRoom.value!!.devices.any { it.id == reconnectingGuest.deviceId })
        assertNull(
            LocalRoomSyncEngine.getAuthRegistryForTesting()
                .authenticate(reconnectingGuest.token, room.roomInstanceId, room.roomCode)
        )
        val (kickedCode2, _) = getState(reconnectingGuest.baseUrl, reconnectingGuest.token)
        assertEquals("Convidado em RECONNECTING expulso deve receber HTTP 401 imediatamente", 401, kickedCode2)
    }

    // =========================================================================
    // CENÁRIO 18:
    // Isolamento cross-room e cross-instance (roomInstanceId): credencial de
    // Sala A / Instância 1 é rejeitada em Sala B / Instância 2 mesmo com mesmo PIN.
    // =========================================================================
    @Test
    fun crossRoomAndCrossInstanceIsolationRejectsOldCredentialsEvenIfSamePinReused() {
        // 1. Isolamento ponta-a-ponta HTTP entre Sala 1 e Sala 2
        val room1 = LocalRoomSyncEngine.createRoom(
            hostName = "Host Sala 1",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest1 = joinWebGuest(room1.roomCode, name = "Convidado Sala 1")
        assertEquals(200, getState(guest1.baseUrl, guest1.token).first)

        // Encerra Sala 1 e abre Sala 2 (novo roomInstanceId)
        LocalRoomSyncEngine.leaveRoom()
        val room2 = LocalRoomSyncEngine.createRoom(
            hostName = "Host Sala 2",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        assertNotEquals("Nova sala deve possuir novo roomInstanceId", room1.roomInstanceId, room2.roomInstanceId)
        val baseUrl2 = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"

        // Token da Sala 1 deve ser rejeitado em todos os endpoints da Sala 2 (401)
        assertEquals("GET /api/state cross-room deve retornar 401", 401, getState(baseUrl2, guest1.token).first)
        val crossJoinCode = client.newCall(
            Request.Builder()
                .url("$baseUrl2/api/join")
                .header("Authorization", "Bearer ${guest1.token}")
                .post(
                    JSONObject()
                        .put("pin", room2.roomCode)
                        .put("name", "Convidado Sala 1")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute().use { it.code }
        assertEquals("POST /api/join cross-room com token antigo deve retornar 401", 401, crossJoinCode)

        // 2. Isolamento cross-instance com MESMO PIN reutilizado no RoomAuthRegistry
        val registry = RoomAuthRegistry()
        val credInst1 = registry.issueCredential(
            deviceId = "WEB_INST1",
            role = DeviceRole.GUEST,
            roomInstanceId = "instance-uuid-1",
            roomCode = "4829"
        )
        assertNotNull(registry.authenticate(credInst1.token, "instance-uuid-1", "4829"))
        assertNull(
            "Credencial emitida para instance-uuid-1 deve ser rejeitada em instance-uuid-2 mesmo com o mesmo PIN 4829",
            registry.authenticate(credInst1.token, "instance-uuid-2", "4829")
        )
    }
}
