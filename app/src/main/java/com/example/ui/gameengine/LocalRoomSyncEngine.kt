package com.example.ui.gameengine

import android.content.Context
import android.util.Log
import androidx.compose.runtime.State
import com.example.firebase.MemberConsentDoc
import com.example.firebase.OnlineRoomSerializer
import com.example.firebase.OnlineRoomTransportController
import com.example.firebase.RoomActionDoc
import com.example.network.CloudRoomRelayEngine
import com.example.network.LocalLanDiscovery
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

/**
 * SPRINT 11.0 / MICRO-SPRINT 2.3-B — LOCAL ROOM SYNC ENGINE (NETWORK TRANSPARENT LAYER)
 * State coordinator managing local room creation, PIN/QR pairing, server-verified session tokens,
 * deterministic room lifecycle transitions, participant preferences propagation,
 * live reaction streams, party voting, and secret sabotage cards.
 */
object LocalRoomSyncEngine {

    private const val TAG = "LocalRoomSyncEngine"

    private val secureRandom = SecureRandom()
    private val roomScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val lifecycleLock = Any()
    private var countdownJob: Job? = null
    private val reconnectionGraceJobs = ConcurrentHashMap<String, Job>()
    private val deviceConnectionEpochs = ConcurrentHashMap<String, Long>()

    private val activeRoomsRegistry = ConcurrentHashMap<String, LocalRoomSession>()
    private val closedRoomCodes = ConcurrentHashMap.newKeySet<String>()
    private val authRegistry = RoomAuthRegistry()

    @Volatile
    internal var reconnectionGraceWindowMs: Long = com.example.network.HostServer.DEFAULT_CLIENT_TIMEOUT_MS

    @Volatile
    internal var webStaleGuestTimeoutMs: Long = com.example.network.WebGuestHttpServer.DEFAULT_STALE_GUEST_TIMEOUT_MS

    @Volatile
    internal var webCleanupIntervalMs: Long = com.example.network.WebGuestHttpServer.DEFAULT_CLEANUP_INTERVAL_MS

    @Volatile
    internal var webClosureDrainWindowMs: Long = com.example.network.WebGuestHttpServer.DEFAULT_CLOSURE_DRAIN_WINDOW_MS

    @Volatile
    internal var onGuestFinalDisconnectHookForTesting: ((String) -> Unit)? = null

    @Volatile
    internal var beforeHandleClientMessageHookForTesting: ((RoomSyncProtocol.NetMessage) -> Unit)? = null

    @Volatile
    private var isShuttingDownRoom: Boolean = false

    private val _currentRoom = MutableStateFlow<LocalRoomSession?>(null)
    val currentRoomFlow: StateFlow<LocalRoomSession?> = _currentRoom.asStateFlow()
    val currentRoom: State<LocalRoomSession?> = object : State<LocalRoomSession?> {
        override val value: LocalRoomSession?
            get() = _currentRoom.value
    }

    data class RemoteTurnCommand(
        val commandId: String,
        val senderDeviceId: String,
        val senderName: String,
        val action: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    private val reactionSeq = AtomicLong(0L)
    private val turnCommandSeq = AtomicLong(0L)

    @Volatile
    internal var lanDiscoveryTimeoutMs: Long = 1_200L

    private val _recentReactions = CopyOnWriteArrayList<LiveReaction>()
    private val _recentReactionsFlow = MutableStateFlow<List<LiveReaction>>(emptyList())
    val recentReactionsFlow: StateFlow<List<LiveReaction>> = _recentReactionsFlow.asStateFlow()
    val recentReactions: List<LiveReaction> get() = _recentReactions.toList()

    private val _remoteTurnCommand = MutableStateFlow<RemoteTurnCommand?>(null)
    val remoteTurnCommandFlow: StateFlow<RemoteTurnCommand?> = _remoteTurnCommand.asStateFlow()

    fun consumeRemoteTurnCommand(commandId: String) {
        val current = _remoteTurnCommand.value
        if (current != null && current.commandId == commandId) {
            _remoteTurnCommand.value = null
        }
    }

    private val myDeviceId: String = "DEV_" + (1000 + secureRandom.nextInt(9000))

    @Volatile
    private var activeGuestDeviceId: String? = null

    @Volatile
    private var cloudRelayEnabledForCurrentRoom: Boolean = false

    enum class RoomTransportMode {
        LOCAL_LAN,
        CLOUD_FIREBASE
    }

    private val _transportMode = MutableStateFlow(RoomTransportMode.LOCAL_LAN)
    val transportModeFlow: StateFlow<RoomTransportMode> = _transportMode.asStateFlow()

    @Volatile
    private var hasSeenSelfInOnlineRoom: Boolean = false

    private val onlineGuestSessionGeneration = AtomicLong(0L)
    private val onlineSelfConsentRevision = AtomicLong(0L)

    @Volatile
    private var onlineConfirmedSelfDigitalPrefs: com.example.domain.DigitalInteractionPreferences =
        com.example.domain.DigitalInteractionPreferences.DEFAULT_DISABLED

    @Volatile
    private var onlineConfirmedSelfConsentRevision: Long = 0L

    @Volatile
    private var onlinePendingSelfDigitalPrefs: com.example.domain.DigitalInteractionPreferences? = null

    @Volatile
    private var onlinePendingSelfConsentRevision: Long = 0L

    private fun resetOnlineSelfConsentState() {
        onlineSelfConsentRevision.set(0L)
        onlineConfirmedSelfDigitalPrefs = com.example.domain.DigitalInteractionPreferences.DEFAULT_DISABLED
        onlineConfirmedSelfConsentRevision = 0L
        onlinePendingSelfDigitalPrefs = null
        onlinePendingSelfConsentRevision = 0L
    }

    /**
     * Fail-closed effective online self digital preferences:
     * - Enabling a flag ONLY takes effect once confirmed by the host (`confirmedRevision >= pendingRevision`).
     * - Revoking a flag (`false`) takes immediate restrictive effect locally while awaiting confirmation.
     */
    internal fun effectiveOnlineSelfDigitalPreferences(): com.example.domain.DigitalInteractionPreferences {
        val confirmed = onlineConfirmedSelfDigitalPrefs
        val pending = onlinePendingSelfDigitalPrefs
        if (pending == null || onlineConfirmedSelfConsentRevision >= onlinePendingSelfConsentRevision) {
            return confirmed
        }
        return confirmed.intersectRestrictive(pending)
    }

    internal fun isOnlineSelfConsentPendingConfirmation(): Boolean =
        onlinePendingSelfDigitalPrefs != null &&
            onlineConfirmedSelfConsentRevision < onlinePendingSelfConsentRevision

    private fun applyOnlineSelfConsentOverlay(
        session: LocalRoomSession,
        selfDeviceId: String
    ): LocalRoomSession {
        if (selfDeviceId.isBlank()) return session
        val effectiveSelfPrefs = effectiveOnlineSelfDigitalPreferences()
        val updatedDevices = session.devices.map { dev ->
            if (dev.id == selfDeviceId) {
                dev.copy(digitalPreferences = effectiveSelfPrefs)
            } else {
                // Shared online room docs never expose other participants' digital preferences
                dev.copy(digitalPreferences = com.example.domain.DigitalInteractionPreferences.DEFAULT_DISABLED)
            }
        }
        return session.copy(devices = updatedDevices)
    }

    fun isOnlineCloudRoom(): Boolean =
        _transportMode.value == RoomTransportMode.CLOUD_FIREBASE && _currentRoom.value != null

    @Volatile
    var connectionStatusMessage: String = "Pronto"
        private set

    fun getMyDeviceId(): String = activeGuestDeviceId ?: myDeviceId

    internal fun getAuthRegistryForTesting(): RoomAuthRegistry = authRegistry

    internal fun hasActiveGraceJobForTesting(deviceId: String): Boolean {
        return synchronized(lifecycleLock) {
            reconnectionGraceJobs[deviceId]?.isActive == true
        }
    }

    fun getMyDeviceName(): String {
        val room = _currentRoom.value ?: return "Anfitrião"
        val currentId = getMyDeviceId()
        return room.devices.find { it.id == currentId }?.name ?: "Anfitrião"
    }

    fun isMyDeviceHost(): Boolean {
        val room = _currentRoom.value ?: return false
        return room.hostDeviceId == myDeviceId && activeGuestDeviceId == null
    }

    /**
     * Return active Host room session from current room state or registry (excluding ended rooms).
     */
    fun getActiveHostRoom(): LocalRoomSession? {
        val current = _currentRoom.value
        if (current != null && !current.roomState.isTerminal() &&
            current.devices.any { it.role == DeviceRole.HOST || it.role == DeviceRole.TV_DISPLAY }
        ) {
            return current
        }
        return activeRoomsRegistry.values.lastOrNull { room ->
            !room.roomState.isTerminal() &&
                room.devices.any { it.role == DeviceRole.HOST || it.role == DeviceRole.TV_DISPLAY }
        }
    }

    fun getRoomQrPayload(): String {
        val room = getActiveHostRoom() ?: _currentRoom.value ?: return ""
        return LocalNetworkEngine.getQrPayload(room.roomCode)
    }

    fun getHostRoomQrPayload(): String {
        val hostRoom = getActiveHostRoom() ?: return ""
        return LocalNetworkEngine.getQrPayload(hostRoom.roomCode)
    }

    fun getQrPayloadForPin(pin: String): String {
        val cleanPin = if (pin.contains("/")) pin.substringAfterLast("/") else pin
        if (cleanPin.isBlank()) return ""
        return LocalNetworkEngine.getQrPayload(cleanPin)
    }

    fun getWebGuestUrl(): String {
        val room = getActiveHostRoom() ?: _currentRoom.value ?: return ""
        return LocalNetworkEngine.getWebGuestUrl(room.roomCode)
    }

    fun getOrCreateRoom(hostName: String, isTvMode: Boolean = false): LocalRoomSession {
        val existing = _currentRoom.value
        if (existing != null && !existing.roomState.isTerminal()) {
            return existing
        }
        return createRoom(hostName, isTvMode)
    }

    private fun generateUniqueRoomPin(): String {
        repeat(64) {
            val candidate = (1000 + secureRandom.nextInt(9000)).toString() // 1000..9999 inclusive
            if (!activeRoomsRegistry.containsKey(candidate) && candidate != "1234") {
                return candidate
            }
        }
        return (1000 + secureRandom.nextInt(9000)).toString()
    }

    /**
     * Create a new local room with a cryptographically random 4-digit PIN (1000..9999),
     * starting Host TCP Server (Android) and Embedded Web Guest HTTP Server (iPhone Safari / browsers).
     * Cloud Relay is disabled by default for local LAN rooms to prevent unauthenticated remote data exposure.
     */
    fun createRoom(
        hostName: String,
        isTvMode: Boolean = false,
        hostGender: String = "Não informado",
        hostPhysicalPreference: String = "",
        hostPlayerLevel: Int = 1,
        enableCloudRelay: Boolean = false,
        hostAvatar: String = ""
    ): LocalRoomSession {
        return createRoomInternal(
            hostName = hostName,
            isTvMode = isTvMode,
            hostGender = hostGender,
            hostPhysicalPreference = hostPhysicalPreference,
            hostPlayerLevel = hostPlayerLevel,
            enableCloudRelay = enableCloudRelay,
            hostAvatar = hostAvatar,
            fixedRoomCode = null,
            fixedRoomInstanceId = null
        )
    }

    internal fun createRoomWithFixedIdentityForTesting(
        roomCode: String,
        roomInstanceId: String,
        hostName: String = "Anfitrião",
        isTvMode: Boolean = false,
        hostGender: String = "Não informado",
        hostPhysicalPreference: String = "",
        hostPlayerLevel: Int = 1,
        hostAvatar: String = ""
    ): LocalRoomSession {
        return createRoomInternal(
            hostName = hostName,
            isTvMode = isTvMode,
            hostGender = hostGender,
            hostPhysicalPreference = hostPhysicalPreference,
            hostPlayerLevel = hostPlayerLevel,
            enableCloudRelay = false,
            hostAvatar = hostAvatar,
            fixedRoomCode = roomCode,
            fixedRoomInstanceId = roomInstanceId
        )
    }

    private fun createRoomInternal(
        hostName: String,
        isTvMode: Boolean,
        hostGender: String,
        hostPhysicalPreference: String,
        hostPlayerLevel: Int,
        enableCloudRelay: Boolean,
        hostAvatar: String,
        fixedRoomCode: String?,
        fixedRoomInstanceId: String?
    ): LocalRoomSession {
        if (_currentRoom.value != null) {
            leaveRoom()
        }

        val code = fixedRoomCode?.trim()?.takeIf { it.isNotBlank() } ?: generateUniqueRoomPin()
        val roomInstanceId = fixedRoomInstanceId?.trim()?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val resolvedAvatar = hostAvatar.trim().take(8).ifBlank { if (isTvMode) "📺" else "👑" }
        val hostDevice = ConnectedDevice(
            id = myDeviceId,
            name = hostName.trim().ifBlank { "Anfitrião" }.take(24),
            role = if (isTvMode) DeviceRole.TV_DISPLAY else DeviceRole.HOST,
            avatarEmoji = resolvedAvatar,
            isReady = true,
            gender = sanitizeGender(hostGender),
            physicalPreference = sanitizePhysicalPreference(hostPhysicalPreference),
            playerLevel = hostPlayerLevel.coerceAtLeast(1),
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )

        val newRoom = LocalRoomSession(
            roomCode = code,
            roomInstanceId = roomInstanceId,
            hostDeviceId = myDeviceId,
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(hostDevice),
            isTvModeEnabled = isTvMode
        )

        synchronized(lifecycleLock) {
            closedRoomCodes.remove(code)
            activeGuestDeviceId = null
            cloudRelayEnabledForCurrentRoom = enableCloudRelay
            _transportMode.value = RoomTransportMode.LOCAL_LAN
            hasSeenSelfInOnlineRoom = false
            isShuttingDownRoom = false

            authRegistry.issueCredential(
                deviceId = myDeviceId,
                role = hostDevice.role,
                roomInstanceId = roomInstanceId,
                roomCode = code
            )

            _currentRoom.value = newRoom
            activeRoomsRegistry[code] = newRoom
            _recentReactions.clear()
            _recentReactionsFlow.value = emptyList()
            connectionStatusMessage = "Sala #$code ativa"

            reconnectionGraceJobs.values.forEach { it.cancel() }
            reconnectionGraceJobs.clear()
            deviceConnectionEpochs.clear()
        }

        LocalNetworkEngine.startHostServer(
            roomCode = code,
            initialSession = newRoom,
            authRegistry = authRegistry,
            onClientMessage = { netMsg -> handleClientMessageOnHost(netMsg) },
            onGuestConnected = { guestDevice -> handleGuestConnectedOnHost(guestDevice) },
            onGuestDisconnected = { guestId -> handleGuestDisconnectedOnHost(guestId) },
            onGuestTransientDisconnect = { guestId -> handleGuestTransientDisconnectOnHost(guestId) },
            onGuestTransientDisconnectVersioned = { guestId, roomInstId, activitySeq ->
                handleGuestTransientDisconnectOnHost(
                    guestId = guestId,
                    expectedRoomInstanceId = roomInstId,
                    expectedWebActivitySeq = activitySeq
                )
            },
            onGuestAuthenticatedActivity = { guestId, roomInstId ->
                handleGuestAuthenticatedActivityOnHost(guestId, roomInstId)
            },
            onGuestConnectedScoped = { guestDevice, roomInstId, _ ->
                handleGuestConnectedOnHost(guestDevice, expectedRoomInstanceId = roomInstId)
            },
            onGuestDisconnectedScoped = { guestId, roomInstId, _ ->
                handleGuestDisconnectedOnHost(guestId, expectedRoomInstanceId = roomInstId)
            },
            onGuestTransientDisconnectScoped = { guestId, roomInstId, _ ->
                handleGuestTransientDisconnectOnHost(
                    guestId = guestId,
                    expectedRoomInstanceId = roomInstId
                )
            },
            webStaleGuestTimeoutMs = webStaleGuestTimeoutMs,
            webCleanupIntervalMs = webCleanupIntervalMs,
            webClosureDrainWindowMs = webClosureDrainWindowMs
        )

        if (enableCloudRelay) {
            CloudRoomRelayEngine.publishRoomSession(newRoom)
            CloudRoomRelayEngine.startHostCloudPolling(code) { netMsg ->
                handleClientMessageOnHost(netMsg)
            }
        }

        return newRoom
    }

    /**
     * Create an Internet-accessible Online Multiplayer Room synchronized via Firebase Firestore.
     * Requires an authenticated Google Sign-In session.
     */
    suspend fun createOnlineRoom(
        context: Context,
        hostName: String,
        isTvMode: Boolean = false,
        hostGender: String = "Não informado",
        hostPhysicalPreference: String = "",
        hostPlayerLevel: Int = 1,
        hostAvatar: String = ""
    ): Result<LocalRoomSession> {
        if (_currentRoom.value != null) {
            leaveRoomAndAwaitOnlineTeardown()
        }

        val codeResult = OnlineRoomTransportController.allocateAvailableRoomCode(context)
        if (codeResult.isFailure) {
            val err = codeResult.exceptionOrNull() ?: IllegalStateException("Falha ao gerar PIN online.")
            connectionStatusMessage = err.message ?: "Não foi possível criar a sala online."
            return Result.failure(err)
        }
        val roomInstanceId = UUID.randomUUID().toString()
        val safeHostName = hostName.trim().ifBlank { "Anfitrião" }.take(24)
        val resolvedAvatar = hostAvatar.trim().take(8).ifBlank { if (isTvMode) "📺" else "👑" }
        val hostDevice = ConnectedDevice(
            id = myDeviceId,
            name = safeHostName,
            role = if (isTvMode) DeviceRole.TV_DISPLAY else DeviceRole.HOST,
            avatarEmoji = resolvedAvatar,
            isReady = true,
            gender = sanitizeGender(hostGender),
            physicalPreference = sanitizePhysicalPreference(hostPhysicalPreference),
            playerLevel = hostPlayerLevel.coerceAtLeast(1),
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )

        var code = codeResult.getOrThrow()
        var newRoom = LocalRoomSession(
            roomCode = code,
            roomInstanceId = roomInstanceId,
            hostDeviceId = myDeviceId,
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(hostDevice),
            snapshot = RoomSessionSnapshot(
                roomName = "Sala Online #$code",
                hostName = safeHostName
            ),
            isTvModeEnabled = isTvMode
        )

        var startResult = OnlineRoomTransportController.startHostOnlineRoom(
            context = context,
            session = newRoom,
            hostProfile = hostDevice,
            onIncomingAction = { action -> handleOnlineActionOnHost(action) },
            onMemberConsentUpdated = { doc -> handleOnlineMemberConsentOnHost(doc) }
        )
        var retries = 0
        while (startResult.isFailure && retries < 4) {
            val cause = startResult.exceptionOrNull()
            val fsException = cause as? com.google.firebase.firestore.FirebaseFirestoreException
            val isCollision = fsException?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                fsException?.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.ALREADY_EXISTS
            if (!isCollision) break
            retries++
            code = OnlineRoomTransportController.generateCandidateRoomCode()
            newRoom = newRoom.copy(
                roomCode = code,
                snapshot = newRoom.snapshot.copy(roomName = "Sala Online #$code")
            )
            startResult = OnlineRoomTransportController.startHostOnlineRoom(
                context = context,
                session = newRoom,
                hostProfile = hostDevice,
                onIncomingAction = { action -> handleOnlineActionOnHost(action) },
                onMemberConsentUpdated = { doc -> handleOnlineMemberConsentOnHost(doc) }
            )
        }

        if (startResult.isFailure) {
            val err = startResult.exceptionOrNull() ?: IllegalStateException("Erro ao publicar sala online.")
            connectionStatusMessage = err.message ?: "Falha ao criar sala online."
            return Result.failure(err)
        }

        synchronized(lifecycleLock) {
            resetOnlineSelfConsentState()
            closedRoomCodes.remove(code)
            activeGuestDeviceId = null
            cloudRelayEnabledForCurrentRoom = false
            _transportMode.value = RoomTransportMode.CLOUD_FIREBASE
            hasSeenSelfInOnlineRoom = true
            isShuttingDownRoom = false

            authRegistry.issueCredential(
                deviceId = myDeviceId,
                role = hostDevice.role,
                roomInstanceId = roomInstanceId,
                roomCode = code
            )

            _currentRoom.value = newRoom
            activeRoomsRegistry[code] = newRoom
            _recentReactions.clear()
            _recentReactionsFlow.value = emptyList()
            connectionStatusMessage = "Sala Online #$code ativa 🌐"

            reconnectionGraceJobs.values.forEach { it.cancel() }
            reconnectionGraceJobs.clear()
            deviceConnectionEpochs.clear()
        }

        return Result.success(newRoom)
    }

    /**
     * Join an Internet-accessible Online Multiplayer Room by PIN via Firebase Firestore.
     * Requires an authenticated Google Sign-In session.
     */
    suspend fun joinOnlineRoom(
        context: Context,
        code: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1
    ): Result<LocalRoomSession> {
        val cleanPin = code.filter { it.isDigit() }.take(8)
        val safeName = guestName.trim().take(24)
        if (cleanPin.length < 4) {
            val msg = "Digite um PIN válido (4 a 6 dígitos)."
            connectionStatusMessage = msg
            return Result.failure(IllegalArgumentException(msg))
        }
        if (safeName.isBlank()) {
            val msg = "Informe seu apelido para entrar."
            connectionStatusMessage = msg
            return Result.failure(IllegalArgumentException(msg))
        }

        val uid = OnlineRoomTransportController.currentAuthenticatedUid()
        if (uid.isNullOrBlank()) {
            val msg = "Entre com sua conta Google para participar de salas online."
            connectionStatusMessage = msg
            return Result.failure(IllegalStateException(msg))
        }

        if (_currentRoom.value != null) {
            leaveRoomAndAwaitOnlineTeardown()
        }

        val guestDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(uid)
        val guestDevice = ConnectedDevice(
            id = guestDeviceId,
            name = safeName,
            role = DeviceRole.GUEST,
            avatarEmoji = avatar.trim().take(8).ifBlank { "😃" },
            isReady = false,
            gender = sanitizeGender(gender),
            physicalPreference = sanitizePhysicalPreference(physicalPreference),
            playerLevel = playerLevel.coerceAtLeast(1),
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )

        val joinGeneration = onlineGuestSessionGeneration.incrementAndGet()
        val terminatedDuringJoin = java.util.concurrent.atomic.AtomicBoolean(false)
        hasSeenSelfInOnlineRoom = false
        synchronized(lifecycleLock) {
            resetOnlineSelfConsentState()
        }
        val joinResult = OnlineRoomTransportController.joinGuestOnlineRoom(
            context = context,
            roomCode = cleanPin,
            guestDevice = guestDevice,
            onRoomUpdated = { doc ->
                synchronized(lifecycleLock) {
                    if (onlineGuestSessionGeneration.get() != joinGeneration || terminatedDuringJoin.get()) {
                        return@synchronized
                    }
                    if (doc.roomState == "ENDED" || doc.roomCode in closedRoomCodes) {
                        terminatedDuringJoin.set(true)
                        handleGuestRoomTerminated("Sala online encerrada pelo anfitrião.")
                        return@synchronized
                    }
                    val synced = OnlineRoomSerializer.toLocalRoomSession(doc)
                    val isSelfPresent = synced.devices.any { it.id == guestDeviceId }
                    if (isSelfPresent) {
                        hasSeenSelfInOnlineRoom = true
                    }
                    if (uid !in doc.memberUids || (hasSeenSelfInOnlineRoom && !isSelfPresent)) {
                        terminatedDuringJoin.set(true)
                        handleGuestRoomTerminated("Você foi removido da sala pelo anfitrião.")
                    } else {
                        val effectiveSession = if (!isSelfPresent && !hasSeenSelfInOnlineRoom) {
                            synced.copy(devices = synced.devices + guestDevice)
                        } else {
                            synced
                        }
                        handleGuestSyncedSession(applyOnlineSelfConsentOverlay(effectiveSession, guestDeviceId))
                    }
                }
            },
            onRoomEnded = { reason ->
                synchronized(lifecycleLock) {
                    terminatedDuringJoin.set(true)
                    if (onlineGuestSessionGeneration.get() == joinGeneration) {
                        closedRoomCodes.add(cleanPin)
                        handleGuestRoomTerminated(reason)
                    }
                }
            },
            onOwnConsentUpdated = { consentDoc ->
                handleOnlineOwnConsentSnapshot(
                    consentDoc = consentDoc,
                    expectedGeneration = joinGeneration,
                    selfDeviceId = guestDeviceId
                )
            }
        )

        if (joinResult.isFailure) {
            val err = joinResult.exceptionOrNull() ?: IllegalStateException("Sala online #$cleanPin não encontrada.")
            connectionStatusMessage = err.message ?: "Não foi possível entrar na sala online."
            return Result.failure(err)
        }

        val initialDoc = joinResult.getOrThrow()
        val initialSession = OnlineRoomSerializer.toLocalRoomSession(initialDoc)
        val seededSession = if (initialSession.devices.any { it.id == guestDeviceId }) {
            hasSeenSelfInOnlineRoom = true
            initialSession
        } else {
            initialSession.copy(devices = initialSession.devices + guestDevice)
        }

        val overlaidInitialSession = synchronized(lifecycleLock) {
            // Guard against closure arriving between joinRoom() completion and local session publication.
            if (terminatedDuringJoin.get() ||
                onlineGuestSessionGeneration.get() != joinGeneration ||
                initialDoc.roomState == "ENDED" ||
                uid !in initialDoc.memberUids
            ) {
                closedRoomCodes.add(cleanPin)
                OnlineRoomTransportController.stopTransportOnly()
                val msg = "Esta sala online já foi encerrada."
                connectionStatusMessage = msg
                return Result.failure(IllegalStateException(msg))
            }
            closedRoomCodes.remove(cleanPin)
            activeGuestDeviceId = guestDeviceId
            cloudRelayEnabledForCurrentRoom = false
            _transportMode.value = RoomTransportMode.CLOUD_FIREBASE
            isShuttingDownRoom = false
            val overlaid = applyOnlineSelfConsentOverlay(seededSession, guestDeviceId)
            _currentRoom.value = overlaid
            _recentReactionsFlow.value = overlaid.activeReactions
            connectionStatusMessage = "Conectado à sala online #$cleanPin 🌐"
            overlaid
        }

        return Result.success(overlaidInitialSession)
    }

    internal fun handleOnlineOwnConsentSnapshot(
        consentDoc: MemberConsentDoc?,
        expectedGeneration: Long,
        selfDeviceId: String
    ) {
        synchronized(lifecycleLock) {
            if (onlineGuestSessionGeneration.get() != expectedGeneration) return
            if (isMyDeviceHost()) return
            if (consentDoc == null) {
                // Fail-closed: no confirmed consent document exists yet
                onlineConfirmedSelfDigitalPrefs = com.example.domain.DigitalInteractionPreferences.DEFAULT_DISABLED
                onlineConfirmedSelfConsentRevision = 0L
            } else {
                val docRev = consentDoc.revision.coerceAtLeast(0L)
                val docConfirmedRev = consentDoc.confirmedRevision.coerceAtLeast(0L)
                if (docRev > onlineSelfConsentRevision.get()) {
                    onlineSelfConsentRevision.set(docRev)
                }
                if (docConfirmedRev >= docRev && docRev > 0L) {
                    // Individually confirmed by the room host for this revision
                    onlineConfirmedSelfDigitalPrefs = consentDoc.toDigitalPreferences()
                    onlineConfirmedSelfConsentRevision = docConfirmedRev
                    if (onlinePendingSelfConsentRevision <= docConfirmedRev) {
                        onlinePendingSelfDigitalPrefs = null
                        onlinePendingSelfConsentRevision = 0L
                    }
                } else if (docRev > 0L && docConfirmedRev < docRev) {
                    // Update submitted to Firestore but NOT yet confirmed by the host -> remain fail-closed
                    onlinePendingSelfDigitalPrefs = consentDoc.toDigitalPreferences()
                    onlinePendingSelfConsentRevision = maxOf(onlinePendingSelfConsentRevision, docRev)
                    if (docConfirmedRev > onlineConfirmedSelfConsentRevision) {
                        onlineConfirmedSelfConsentRevision = docConfirmedRev
                    }
                }
            }
            val current = _currentRoom.value ?: return
            if (!current.roomState.isTerminal()) {
                _currentRoom.value = applyOnlineSelfConsentOverlay(current, selfDeviceId)
            }
        }
    }

    internal fun handleOnlineMemberConsentOnHost(doc: MemberConsentDoc): Boolean {
        synchronized(lifecycleLock) {
            val room = _currentRoom.value ?: return false
            if (!isMyDeviceHost() || _transportMode.value != RoomTransportMode.CLOUD_FIREBASE) return false
            if (isShuttingDownRoom || room.roomState.isTerminal()) return false
            if (doc.roomCode != room.roomCode || doc.roomInstanceId != room.roomInstanceId) return false
            if (doc.memberUid.isBlank()) return false

            val boundDeviceId = OnlineRoomTransportController.resolveDeviceIdForUid(doc.memberUid)
                ?: OnlineRoomTransportController.canonicalCloudDeviceId(doc.memberUid)
            if (doc.deviceId.isNotBlank() && doc.deviceId != boundDeviceId) {
                Log.w(TAG, "Rejected member consent with mismatched deviceId=${doc.deviceId} for uid=${doc.memberUid}")
                return false
            }
            val existingDevice = room.devices.find { it.id == boundDeviceId } ?: return false
            if (existingDevice.role == DeviceRole.HOST) return false

            return applyAuthorizedProfileUpdate(
                actorDeviceId = boundDeviceId,
                targetDeviceId = boundDeviceId,
                digitalPreferences = doc.toDigitalPreferences()
            )
        }
    }

    internal fun handleOnlineActionOnHost(action: RoomActionDoc): Boolean {
        synchronized(lifecycleLock) {
            val room = _currentRoom.value ?: return false
            if (!isMyDeviceHost() || _transportMode.value != RoomTransportMode.CLOUD_FIREBASE) return false
            if (isShuttingDownRoom || room.roomState.isTerminal()) return false
            if (action.roomCode != room.roomCode || action.roomInstanceId != room.roomInstanceId) return false
            if (action.senderUid.isBlank()) return false

            val boundDeviceId = OnlineRoomTransportController.resolveDeviceIdForUid(action.senderUid)
                ?: OnlineRoomTransportController.canonicalCloudDeviceId(action.senderUid)

            return when (action.actionType) {
                "JOIN_ROOM" -> {
                    runCatching {
                        val payload = JSONObject(action.payloadJson)
                        val name = payload.optString("name", "Convidado").trim().take(24).ifBlank { "Convidado" }
                        val avatar = payload.optString("avatar", "😃").trim().take(8).ifBlank { "😃" }
                        val gender = sanitizeGender(payload.optString("gender", "Não informado"))
                        val pref = sanitizePhysicalPreference(payload.optString("physicalPreference", ""))
                        val level = payload.optInt("playerLevel", 1).coerceAtLeast(1)

                        OnlineRoomTransportController.registerGuestUid(boundDeviceId, action.senderUid)
                        authRegistry.issueCredential(
                            deviceId = boundDeviceId,
                            role = DeviceRole.GUEST,
                            roomInstanceId = room.roomInstanceId,
                            roomCode = room.roomCode
                        )
                        val guestDevice = ConnectedDevice(
                            id = boundDeviceId,
                            name = name,
                            role = DeviceRole.GUEST,
                            avatarEmoji = avatar,
                            isReady = false,
                            gender = gender,
                            physicalPreference = pref,
                            playerLevel = level,
                            connectionStatus = ParticipantConnectionStatus.CONNECTED
                        )
                        handleGuestConnectedOnHost(guestDevice, expectedRoomInstanceId = room.roomInstanceId)
                        true
                    }.getOrDefault(false)
                }

                "LEAVE_ROOM" -> {
                    OnlineRoomTransportController.kickGuestDeviceAsync(boundDeviceId)
                    handleGuestDisconnectedOnHost(boundDeviceId, expectedRoomInstanceId = room.roomInstanceId)
                }

                "TOGGLE_READY" -> {
                    toggleReadyStateForDeviceOnHost(boundDeviceId)
                }

                "UPDATE_PROFILE" -> {
                    runCatching {
                        val payload = JSONObject(action.payloadJson)
                        applyAuthorizedProfileUpdate(
                            actorDeviceId = boundDeviceId,
                            targetDeviceId = boundDeviceId,
                            name = if (payload.has("name")) payload.optString("name", "") else null,
                            avatar = if (payload.has("avatar")) payload.optString("avatar", "") else null,
                            gender = if (payload.has("gender")) payload.optString("gender", "") else null,
                            physicalPreference = if (payload.has("physicalPreference")) {
                                payload.optString("physicalPreference", "")
                            } else {
                                null
                            }
                        )
                    }.getOrDefault(false)
                }

                "SEND_REACTION" -> {
                    val senderDevice = room.devices.find { it.id == boundDeviceId } ?: return false
                    runCatching {
                        val payload = JSONObject(action.payloadJson)
                        val emoji = payload.optString("emoji", "🔥").trim().take(8).ifBlank { "🔥" }
                        sendReactionOnHost(emoji, senderDevice.name)
                        true
                    }.getOrDefault(false)
                }

                "TURN_ACTION" -> {
                    val senderDevice = room.devices.find { it.id == boundDeviceId } ?: return false
                    runCatching {
                        val payload = JSONObject(action.payloadJson)
                        val turnAct = payload.optString("action", "").trim().uppercase().take(32)
                        val allowedActions = setOf(
                            "SELECT_TRUTH",
                            "SELECT_DARE",
                            "SELECT_CHAOS",
                            "ACCEPT_CARD",
                            "COMPLETE_TURN",
                            "FORFEIT_TURN"
                        )
                        val isCallerTurn = room.currentTurnDeviceId == senderDevice.id ||
                            (room.currentTurnDeviceId.isBlank() &&
                                senderDevice.name.equals(room.currentTurnPlayerName, ignoreCase = true))
                        if (turnAct in allowedActions && isCallerTurn) {
                            _remoteTurnCommand.value = RemoteTurnCommand(
                                commandId = "TC_${turnCommandSeq.incrementAndGet()}",
                                senderDeviceId = senderDevice.id,
                                senderName = senderDevice.name,
                                action = turnAct
                            )
                            true
                        } else {
                            false
                        }
                    }.getOrDefault(false)
                }

                "CAST_VOTE" -> {
                    runCatching {
                        val payload = JSONObject(action.payloadJson)
                        val choice = payload.optString("chosenOption", "").trim().take(80)
                        if (choice.isNotBlank()) castSimultaneousVoteOnHost(boundDeviceId, choice) else false
                    }.getOrDefault(false)
                }

                "COMPLETE_SECRET" -> {
                    markSecretCardCompletedByActor(
                        actorDeviceId = boundDeviceId,
                        isActorHost = false,
                        cardId = action.payloadJson
                    )
                }

                "REVEAL_SECRET" -> {
                    revealSecretCardByActor(
                        actorDeviceId = boundDeviceId,
                        isActorHost = false,
                        cardId = action.payloadJson
                    )
                }

                else -> false
            }
        }
    }

    /**
     * Check if a room code refers to a genuinely active, non-terminal room.
     */
    fun isRoomActive(code: String): Boolean {
        val parsed = RoomSyncProtocol.parseRoomAddress(code)
        val cleanPin = parsed.pin.trim()
        if (cleanPin.isBlank() || cleanPin in closedRoomCodes) return false
        val fromRegistry = activeRoomsRegistry[cleanPin]
        if (fromRegistry != null && !fromRegistry.roomState.isTerminal()) return true
        val current = _currentRoom.value
        return current != null && current.roomCode == cleanPin && !current.roomState.isTerminal()
    }

    /**
     * Join an existing room using a verified QR URI (vd://IP:PORT/PIN or http://IP:PORT/?pin=PIN)
     * or an active in-memory room code.
     * NEVER creates a fictitious fallback room and NEVER returns true for nonexistent or closed rooms.
     */
    fun joinRoom(
        code: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1
    ): Boolean {
        val parsed = RoomSyncProtocol.parseRoomAddress(code)
        val targetPin = parsed.pin.trim()
        val targetIp = parsed.hostIp?.trim()?.takeIf { it.isNotBlank() }
        val safeName = guestName.trim().take(24)

        if (targetPin.length != 4 || !targetPin.all { it.isDigit() }) {
            connectionStatusMessage = "PIN inválido."
            return false
        }
        if (safeName.isBlank()) {
            connectionStatusMessage = "Informe seu apelido para entrar."
            return false
        }
        if (targetPin in closedRoomCodes) {
            connectionStatusMessage = "Esta sala já foi encerrada."
            return false
        }

        val resolvedTargetIp: String?
        val resolvedTargetPort: Int
        if (targetIp != null) {
            resolvedTargetIp = targetIp
            resolvedTargetPort = parsed.port
        } else if (activeRoomsRegistry[targetPin]?.takeIf { !it.roomState.isTerminal() } == null) {
            // No IP provided and room not in local RAM -> probe Wi-Fi LAN via UDP discovery for this PIN
            val discovered = LocalLanDiscovery.discoverRoomByPin(
                pin = targetPin,
                timeoutMs = lanDiscoveryTimeoutMs
            )
            resolvedTargetIp = discovered?.hostIp
            resolvedTargetPort = discovered?.tcpPort ?: parsed.port
        } else {
            resolvedTargetIp = null
            resolvedTargetPort = parsed.port
        }

        if (resolvedTargetIp != null) {
            val (connected, statusMsg) = LocalNetworkEngine.connectAsGuestBlocking(
                hostIp = resolvedTargetIp,
                port = resolvedTargetPort,
                pin = targetPin,
                guestDeviceId = myDeviceId,
                guestName = safeName,
                avatar = avatar.trim().take(8).ifBlank { "😃" },
                gender = sanitizeGender(gender),
                physicalPreference = sanitizePhysicalPreference(physicalPreference),
                playerLevel = playerLevel.coerceAtLeast(1),
                onSessionSynced = { updatedSession ->
                    handleGuestSyncedSession(updatedSession)
                },
                onStatusChanged = { _, msg ->
                    connectionStatusMessage = msg
                },
                onHostUnstable = {
                    val cur = _currentRoom.value
                    if (cur != null && !cur.roomState.isTerminal()) {
                        _currentRoom.value = cur.copy(roomState = RoomState.HOST_UNSTABLE)
                    }
                },
                onRoomTerminated = { reason ->
                    handleGuestRoomTerminated(reason)
                }
            )
            connectionStatusMessage = statusMsg
            if (!connected) {
                activeGuestDeviceId = null
                return false
            }

            val assignedId = LocalNetworkEngine.guestClient?.assignedDeviceId?.ifBlank { myDeviceId } ?: myDeviceId
            activeGuestDeviceId = assignedId

            if (_currentRoom.value == null) {
                val initialGuest = ConnectedDevice(
                    id = assignedId,
                    name = safeName,
                    role = DeviceRole.GUEST,
                    avatarEmoji = avatar.trim().take(8).ifBlank { "😃" },
                    isReady = false,
                    gender = sanitizeGender(gender),
                    physicalPreference = sanitizePhysicalPreference(physicalPreference),
                    playerLevel = playerLevel.coerceAtLeast(1),
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                )
                _currentRoom.value = LocalRoomSession(
                    roomCode = targetPin,
                    roomInstanceId = LocalNetworkEngine.guestClient?.roomInstanceId.orEmpty().ifBlank { "room_$targetPin" },
                    hostDeviceId = "HOST_$targetPin",
                    roomState = RoomState.LOBBY_WAITING,
                    devices = listOf(initialGuest)
                )
            }
            return true
        }

        // No IP provided & LAN discovery didn't find a remote host: check local in-memory registry (same device)
        val localRoom = activeRoomsRegistry[targetPin]?.takeIf { !it.roomState.isTerminal() }
        if (localRoom == null) {
            connectionStatusMessage = "Sala #$targetPin não encontrada na rede Wi-Fi. Verifique o PIN ou escaneie o QR Code."
            return false
        }

        val assignedGuestId = authRegistry.generateSecureDeviceId("LOCAL")
        authRegistry.issueCredential(
            deviceId = assignedGuestId,
            role = DeviceRole.GUEST,
            roomInstanceId = localRoom.roomInstanceId,
            roomCode = targetPin
        )
        val newGuest = ConnectedDevice(
            id = assignedGuestId,
            name = safeName,
            role = DeviceRole.GUEST,
            avatarEmoji = avatar.trim().take(8).ifBlank { "😃" },
            isReady = false,
            gender = sanitizeGender(gender),
            physicalPreference = sanitizePhysicalPreference(physicalPreference),
            playerLevel = playerLevel.coerceAtLeast(1),
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )
        handleGuestConnectedOnHost(newGuest)
        return true
    }

    private fun handleGuestSyncedSession(updatedSession: LocalRoomSession) {
        val current = _currentRoom.value
        if (current != null &&
            current.roomInstanceId.isNotBlank() &&
            updatedSession.roomInstanceId.isNotBlank() &&
            current.roomInstanceId != updatedSession.roomInstanceId
        ) {
            Log.w(
                TAG,
                "Ignored stale guest SYNC_SESSION for instance=${updatedSession.roomInstanceId} (active=${current.roomInstanceId})"
            )
            return
        }
        if (updatedSession.roomState == RoomState.ENDED) {
            handleGuestRoomTerminated("Sala encerrada pelo anfitrião.")
            return
        }
        val effectiveSession = if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE && !isMyDeviceHost()) {
            applyOnlineSelfConsentOverlay(updatedSession, getMyDeviceId())
        } else {
            updatedSession
        }
        _currentRoom.value = effectiveSession
        _recentReactionsFlow.value = effectiveSession.activeReactions
    }

    private fun handleGuestRoomTerminated(reason: String) {
        synchronized(lifecycleLock) {
            onlineGuestSessionGeneration.incrementAndGet()
            resetOnlineSelfConsentState()
            val current = _currentRoom.value
            if (current != null) {
                closedRoomCodes.add(current.roomCode)
                activeRoomsRegistry.remove(current.roomCode)
            }
            connectionStatusMessage = reason
            activeGuestDeviceId = null
            hasSeenSelfInOnlineRoom = false
            _transportMode.value = RoomTransportMode.LOCAL_LAN
            _currentRoom.value = null
            _recentReactions.clear()
            _recentReactionsFlow.value = emptyList()
            _remoteTurnCommand.value = null
        }
        runCatching { LocalNetworkEngine.disconnectGuest() }
        runCatching { OnlineRoomTransportController.stopTransportOnly() }
    }

    private fun updateRoomState(updater: (LocalRoomSession) -> LocalRoomSession) {
        val current = _currentRoom.value ?: return
        if (current.roomState == RoomState.ENDED) return

        val candidate = updater(current)
        val validatedState = if (RoomLifecycleTransitions.canTransition(current.roomState, candidate.roomState)) {
            candidate.roomState
        } else {
            current.roomState
        }

        val updated = candidate.copy(roomState = validatedState)
        _currentRoom.value = updated
        if (updated.roomState == RoomState.ENDED) {
            activeRoomsRegistry.remove(updated.roomCode)
            closedRoomCodes.add(updated.roomCode)
        } else {
            activeRoomsRegistry[updated.roomCode] = updated
        }

        if (isMyDeviceHost()) {
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                OnlineRoomTransportController.publishHostSessionAsync(updated)
            } else {
                LocalNetworkEngine.broadcastSession(updated)
                if (cloudRelayEnabledForCurrentRoom) {
                    CloudRoomRelayEngine.publishRoomSession(updated)
                }
            }
        }
    }

    private fun computeLobbyReadinessState(room: LocalRoomSession): RoomState {
        if (room.roomState != RoomState.LOBBY_WAITING &&
            room.roomState != RoomState.CONFIGURING &&
            room.roomState != RoomState.READY_TO_START
        ) {
            return room.roomState
        }
        val hostComplete = room.devices.find { it.id == room.hostDeviceId }?.isProfileComplete() == true
        return if (hostComplete && room.areAllGuestsReady()) RoomState.READY_TO_START else RoomState.LOBBY_WAITING
    }

    /**
     * Validação autoritativa de prontidão e elegibilidade na camada de domínio antes de iniciar partida conectada.
     */
    fun validateRoomStart(ignoreActiveCountdown: Boolean = false): RoomStartValidationResult {
        val room = _currentRoom.value
            ?: return RoomStartValidationResult(
                canStart = false,
                totalParticipants = 0,
                isHostConnected = false,
                isHostProfileComplete = false,
                blockingReasons = listOf(RoomStartBlockReason.INVALID_ROOM_STATE),
                blockingMessages = listOf("Nenhuma sala ativa disponível.")
            )
        val isHost = isMyDeviceHost()
        val hostCredValid = isHost && authRegistry.getCredentialForDevice(myDeviceId)
            ?.isValidAt(System.currentTimeMillis(), room.roomInstanceId, room.roomCode) == true
        return room.validateStartReadiness(
            isHostAuthenticated = hostCredValid,
            hasConflictingCountdownOrShutdown = isShuttingDownRoom || (!ignoreActiveCountdown && isCountdownActive())
        )
    }

    // --- HOST & LOBBY CONFIGURATION SYNCHRONIZATION ---

    fun updateLobbyConfig(
        packName: String,
        intensity: Int,
        atmosphere: String,
        rules: Map<String, Boolean>,
        timerSeconds: Int
    ) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            val updatedSnapshot = room.snapshot.copy(
                selectedPack = packName,
                intensityLevel = intensity,
                atmosphereTheme = atmosphere,
                gameRules = rules,
                timeLimitSeconds = timerSeconds
            )
            room.copy(snapshot = updatedSnapshot)
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        val current = _currentRoom.value
        if (current != null && !current.roomState.isTerminal() && current.snapshot.countdownSeconds > 0 && isMyDeviceHost()) {
            updateRoomState { room ->
                room.copy(snapshot = room.snapshot.copy(countdownSeconds = 0))
            }
        }
    }

    fun isCountdownActive(): Boolean = countdownJob?.isActive == true

    /**
     * Cancelable Coroutine-based countdown with authoritative domain validation before start,
     * during each step, and right before transitioning to GAME_IN_PROGRESS.
     * Prevents duplicate starts and automatically aborts if any participant disconnects, un-readies, or edits profile.
     */
    fun startSynchronizedCountdown(
        onCountdownStep: (Int) -> Unit = {},
        onFinished: () -> Unit = {},
        stepDelayMs: Long = 1000L,
        callbackDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
        onCancelled: ((RoomStartValidationResult) -> Unit)? = null
    ): Boolean {
        val initialValidation = validateRoomStart(ignoreActiveCountdown = false)
        if (!initialValidation.canStart) {
            onCancelled?.invoke(initialValidation)
            return false
        }
        val activeRoomCode = _currentRoom.value?.roomCode ?: return false

        countdownJob = roomScope.launch {
            try {
                for (sec in 3 downTo 1) {
                    if (!isActive) return@launch
                    val current = _currentRoom.value
                    val stepValidation = validateRoomStart(ignoreActiveCountdown = true)
                    if (current == null || current.roomCode != activeRoomCode || !stepValidation.canStart) {
                        if (current != null && !current.roomState.isTerminal() && current.snapshot.countdownSeconds > 0) {
                            updateRoomState { r -> r.copy(snapshot = r.snapshot.copy(countdownSeconds = 0)) }
                        }
                        runCatching {
                            withContext(callbackDispatcher) { onCancelled?.invoke(stepValidation) }
                        }.onFailure { onCancelled?.invoke(stepValidation) }
                        return@launch
                    }
                    updateRoomState { room ->
                        room.copy(snapshot = room.snapshot.copy(countdownSeconds = sec))
                    }
                    runCatching {
                        withContext(callbackDispatcher) { onCountdownStep(sec) }
                    }.onFailure { onCountdownStep(sec) }
                    delay(stepDelayMs.coerceAtLeast(1L))
                }

                if (!isActive) return@launch
                val current = _currentRoom.value
                val finalValidation = validateRoomStart(ignoreActiveCountdown = true)
                if (current == null || current.roomCode != activeRoomCode || !finalValidation.canStart) {
                    if (current != null && !current.roomState.isTerminal() && current.snapshot.countdownSeconds > 0) {
                        updateRoomState { r -> r.copy(snapshot = r.snapshot.copy(countdownSeconds = 0)) }
                    }
                    runCatching {
                        withContext(callbackDispatcher) { onCancelled?.invoke(finalValidation) }
                    }.onFailure { onCancelled?.invoke(finalValidation) }
                    return@launch
                }

                updateRoomState { room ->
                    room.copy(
                        roomState = RoomState.GAME_IN_PROGRESS,
                        snapshot = room.snapshot.copy(countdownSeconds = 0)
                    )
                }
                runCatching {
                    withContext(callbackDispatcher) { onFinished() }
                }.onFailure { onFinished() }
            } finally {
                if (countdownJob === coroutineContext[Job]) {
                    countdownJob = null
                }
            }
        }
        return true
    }

    fun updateGameRound(
        roundNumber: Int,
        turnPlayerName: String,
        cardText: String,
        timeLimitSeconds: Int = 60,
        turnDeviceId: String = "",
        turnPhase: String = "",
        turnChoiceType: String = "",
        targetPlayerName: String = "",
        isTruthLocked: Boolean = false,
        isDareLocked: Boolean = false,
        chaosRemaining: Int = 2
    ) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            val resolvedTurnDeviceId = turnDeviceId.ifBlank {
                room.devices.find { it.name.equals(turnPlayerName, ignoreCase = true) }?.id.orEmpty()
            }
            val updatedSnap = room.snapshot.copy(
                currentRoundNumber = roundNumber,
                timeLimitSeconds = timeLimitSeconds
            )
            room.copy(
                snapshot = updatedSnap,
                currentCardText = cardText,
                currentTurnPlayerName = turnPlayerName,
                currentTurnDeviceId = resolvedTurnDeviceId,
                currentTurnPhase = turnPhase,
                currentTurnChoiceType = turnChoiceType,
                currentTargetPlayerName = targetPlayerName,
                isTruthLockedForTurn = isTruthLocked,
                isDareLockedForTurn = isDareLocked,
                chaosRemainingForTurn = chaosRemaining,
                activeVotes = emptyList()
            )
        }
    }

    /**
     * Envia ação de turno remota do convidado (Android TCP) para o Host.
     */
    fun sendRemoteTurnAction(action: String): Boolean {
        val room = _currentRoom.value ?: return false
        if (room.roomState.isTerminal()) return false
        val normalized = action.trim().uppercase()
        if (normalized.isBlank()) return false
        val selfId = getMyDeviceId()
        if (isMyDeviceHost()) {
            _remoteTurnCommand.value = RemoteTurnCommand(
                commandId = "TC_${turnCommandSeq.incrementAndGet()}",
                senderDeviceId = selfId,
                senderName = getMyDeviceName(),
                action = normalized
            )
            return true
        }
        val payload = JSONObject().put("action", normalized).toString()
        if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
            return OnlineRoomTransportController.sendGuestActionAsync(
                senderDeviceId = selfId,
                actionType = "TURN_ACTION",
                payloadJson = payload
            )
        }
        val netMsg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.TURN_ACTION,
            senderId = selfId,
            roomCode = room.roomCode,
            payloadJson = payload,
            roomInstanceId = room.roomInstanceId
        )
        LocalNetworkEngine.sendGuestAction(netMsg)
        return true
    }

    // --- HOST SOCKET NETWORK HANDLERS ---

    internal fun handleGuestConnectedOnHost(
        guestDevice: ConnectedDevice,
        expectedRoomInstanceId: String? = null
    ) {
        synchronized(lifecycleLock) {
            val current = _currentRoom.value ?: return
            if (isShuttingDownRoom || current.roomState.isTerminal()) return
            if (expectedRoomInstanceId != null && current.roomInstanceId != expectedRoomInstanceId) return
            // NEVER allow a guest connection to overwrite the HOST or TV_DISPLAY slot!
            if (guestDevice.id == current.hostDeviceId) return
            // Atomic guard against concurrent expiry/revocation: never re-add a revoked guest.
            val credValid = authRegistry.getCredentialForDevice(guestDevice.id)
                ?.isValidAt(System.currentTimeMillis(), current.roomInstanceId, current.roomCode) == true
            if (!credValid) return

            deviceConnectionEpochs[guestDevice.id] = (deviceConnectionEpochs[guestDevice.id] ?: 0L) + 1L
            reconnectionGraceJobs.remove(guestDevice.id)?.cancel()

            val existingBefore = current.devices.find { it.id == guestDevice.id && it.role == DeviceRole.GUEST }
            val wasExisting = existingBefore != null
            if (!wasExisting && isCountdownActive()) {
                cancelCountdown()
            }

            connectionStatusMessage = if (wasExisting) {
                "${existingBefore?.name?.ifBlank { guestDevice.name } ?: guestDevice.name} reconectou à sala"
            } else {
                "${guestDevice.name} entrou na sala"
            }

            updateRoomState { room ->
                // Match strictly by stable device ID (never overwrite another participant by name collision!)
                val existsById = room.devices.any { it.id == guestDevice.id && it.role == DeviceRole.GUEST }
                val updatedDevices = if (existsById) {
                    room.devices.map { existing ->
                        if (existing.id == guestDevice.id) {
                            val nextPref = guestDevice.physicalPreference.ifBlank { existing.physicalPreference }
                            val nextGender = if (guestDevice.gender != "Não informado") guestDevice.gender else existing.gender
                            // Recovery NEVER auto-restores isReady; guest must explicitly reconfirm readiness in lobby.
                            val nextReady = if (existing.connectionStatus != ParticipantConnectionStatus.CONNECTED ||
                                room.roomState != RoomState.GAME_IN_PROGRESS
                            ) {
                                false
                            } else {
                                existing.isReady
                            }
                            existing.copy(
                                name = guestDevice.name.ifBlank { existing.name },
                                avatarEmoji = guestDevice.avatarEmoji.ifBlank { existing.avatarEmoji },
                                gender = nextGender,
                                physicalPreference = nextPref,
                                playerLevel = guestDevice.playerLevel.coerceAtLeast(1),
                                isReady = nextReady,
                                connectionStatus = ParticipantConnectionStatus.CONNECTED
                            )
                        } else {
                            existing
                        }
                    }
                } else {
                    room.devices + guestDevice.copy(
                        role = DeviceRole.GUEST,
                        isReady = false,
                        connectionStatus = ParticipantConnectionStatus.CONNECTED
                    )
                }
                val next = room.copy(devices = updatedDevices)
                next.copy(roomState = computeLobbyReadinessState(next))
            }
        }
    }

    /**
     * Registra atividade autenticada (ex.: polling GET /api/state ou ação autenticada Web)
     * e recupera imediatamente o participante caso esteja na janela transitória [ParticipantConnectionStatus.RECONNECTING].
     * - Verifica atomicamente sob [lifecycleLock] que a sala não expirou e a credencial continua ativa.
     * - Cancela o timer da janela de tolerância e avança a geração do dispositivo para neutralizar callbacks tardios.
     * - Restaura [ParticipantConnectionStatus.CONNECTED], preserva perfil completo e NUNCA restaura [ConnectedDevice.isReady].
     * @return true se o participante permanece válido e ativo na sala; false se foi revogado/removido/encerrado.
     */
    internal fun handleGuestAuthenticatedActivityOnHost(guestId: String, roomInstanceId: String): Boolean {
        synchronized(lifecycleLock) {
            val current = _currentRoom.value ?: return false
            if (isShuttingDownRoom || current.roomState.isTerminal()) return false
            if (current.roomInstanceId != roomInstanceId) return false
            val existing = current.devices.find { it.id == guestId && it.role == DeviceRole.GUEST } ?: return false
            val credValid = authRegistry.getCredentialForDevice(guestId)
                ?.isValidAt(System.currentTimeMillis(), current.roomInstanceId, current.roomCode) == true
            if (!credValid) return false

            val needsRecovery = existing.connectionStatus != ParticipantConnectionStatus.CONNECTED ||
                reconnectionGraceJobs.containsKey(guestId)
            if (needsRecovery) {
                deviceConnectionEpochs[guestId] = (deviceConnectionEpochs[guestId] ?: 0L) + 1L
                reconnectionGraceJobs.remove(guestId)?.cancel()
                connectionStatusMessage = "${existing.name} reconectou à sala"
                updateRoomState { room ->
                    val updatedDevices = room.devices.map { dev ->
                        if (dev.id == guestId) {
                            dev.copy(
                                connectionStatus = ParticipantConnectionStatus.CONNECTED,
                                isReady = false
                            )
                        } else {
                            dev
                        }
                    }
                    val next = room.copy(devices = updatedDevices)
                    next.copy(roomState = computeLobbyReadinessState(next))
                }
            }
            return true
        }
    }

    /**
     * Queda transitória de rede de convidado (TCP ou Web):
     * - Valida [expectedRoomInstanceId] (se informado) sob [lifecycleLock], descartando eventos cross-instance.
     * - Para desconexões Web versionadas ([expectedWebActivitySeq] != null), revalida sob [lifecycleLock] ->
     *   [guestActivityLock] que a geração de atividade capturada na detecção de timeout ainda é a geração vigente.
     *   Callbacks obsoletos são descartados sem alterar estado, prontidão, countdown ou janela de tolerância.
     * - Idempotente: múltiplas notificações enquanto já está em RECONNECTING não duplicam timers.
     * - Marca RECONNECTING e isReady = false.
     * - Cancela contagem regressiva ativa imediatamente.
     * - Preserva credencial na RoomAuthRegistry durante a janela finita [reconnectionGraceWindowMs].
     * - Ao expirar a janela sem reconexão (validando roomInstanceId, epoch e job), revoga a credencial
     *   e remove o convidado exatamente uma vez de forma determinística.
     * @return true se a transição transitória foi aplicada; false se o callback foi descartado ou era no-op.
     */
    internal fun handleGuestTransientDisconnectOnHost(
        guestId: String,
        expectedRoomInstanceId: String? = null,
        expectedWebActivitySeq: Long? = null
    ): Boolean {
        synchronized(lifecycleLock) {
            val current = _currentRoom.value ?: return false
            if (isShuttingDownRoom || current.roomState.isTerminal() || guestId == current.hostDeviceId) {
                return false
            }
            if (expectedRoomInstanceId != null && current.roomInstanceId != expectedRoomInstanceId) {
                return false
            }
            val existing = current.devices.find { it.id == guestId && it.role == DeviceRole.GUEST }
                ?: return false

            if (expectedWebActivitySeq != null) {
                val roomInstanceToValidate = expectedRoomInstanceId ?: current.roomInstanceId
                if (!LocalNetworkEngine.isWebActivitySequenceCurrent(
                        deviceId = guestId,
                        expectedRoomInstanceId = roomInstanceToValidate,
                        expectedActivitySeq = expectedWebActivitySeq
                    )
                ) {
                    return false
                }
            }

            if (existing.connectionStatus == ParticipantConnectionStatus.RECONNECTING &&
                reconnectionGraceJobs[guestId]?.isActive == true
            ) {
                return false
            }

            if (isCountdownActive()) {
                cancelCountdown()
            }

            val targetRoomInstanceId = current.roomInstanceId
            val scheduledEpoch = (deviceConnectionEpochs[guestId] ?: 0L) + 1L
            deviceConnectionEpochs[guestId] = scheduledEpoch

            connectionStatusMessage = "${existing.name} está reconectando..."
            updateRoomState { room ->
                val updatedDevices = room.devices.map { dev ->
                    if (dev.id == guestId) {
                        dev.copy(
                            isReady = false,
                            connectionStatus = ParticipantConnectionStatus.RECONNECTING
                        )
                    } else {
                        dev
                    }
                }
                val next = room.copy(devices = updatedDevices)
                next.copy(roomState = computeLobbyReadinessState(next))
            }

            reconnectionGraceJobs.remove(guestId)?.cancel()
            lateinit var graceJob: Job
            graceJob = roomScope.launch {
                delay(reconnectionGraceWindowMs.coerceAtLeast(50L))
                synchronized(lifecycleLock) {
                    val latest = _currentRoom.value ?: return@synchronized
                    if (isShuttingDownRoom ||
                        latest.roomInstanceId != targetRoomInstanceId ||
                        latest.roomState.isTerminal()
                    ) {
                        return@synchronized
                    }
                    if (deviceConnectionEpochs[guestId] != scheduledEpoch) {
                        return@synchronized
                    }
                    if (reconnectionGraceJobs[guestId] !== graceJob) {
                        return@synchronized
                    }
                    val guestNow = latest.devices.find { it.id == guestId && it.role == DeviceRole.GUEST }
                        ?: return@synchronized
                    if (guestNow.connectionStatus == ParticipantConnectionStatus.RECONNECTING) {
                        reconnectionGraceJobs.remove(guestId, graceJob)
                        handleGuestDisconnectedOnHost(
                            guestId = guestId,
                            expectedRoomInstanceId = targetRoomInstanceId
                        )
                    }
                }
            }
            reconnectionGraceJobs[guestId] = graceJob
            return true
        }
    }

    internal fun handleGuestDisconnectedOnHost(
        guestId: String,
        expectedRoomInstanceId: String? = null
    ): Boolean {
        synchronized(lifecycleLock) {
            val current = _currentRoom.value
            if (expectedRoomInstanceId != null) {
                if (current == null || current.roomInstanceId != expectedRoomInstanceId) {
                    // Callback tardio de geração anterior: revoga apenas credencial daquela instância,
                    // sem tocar em graceJobs, epochs, credenciais ou participantes da sala vigente.
                    authRegistry.revokeDevice(
                        deviceId = guestId,
                        expectedRoomInstanceId = expectedRoomInstanceId
                    )
                    return false
                }
            }

            if (current != null && guestId == current.hostDeviceId) return false

            reconnectionGraceJobs.remove(guestId)?.cancel()
            deviceConnectionEpochs.remove(guestId)
            if (current != null) {
                authRegistry.revokeDevice(
                    deviceId = guestId,
                    expectedRoomInstanceId = current.roomInstanceId,
                    expectedRoomCode = current.roomCode
                )
            } else {
                authRegistry.revokeDevice(guestId)
            }
            LocalNetworkEngine.revokeGuestSession(guestId)

            if (current == null) return false
            val existing = current.devices.find { it.id == guestId } ?: return false

            if (isCountdownActive()) {
                cancelCountdown()
            }
            connectionStatusMessage = "${existing.name} saiu da sala"
            updateRoomState { room ->
                val updatedDevices = room.devices.filterNot { it.id == guestId }
                val next = room.copy(devices = updatedDevices)
                next.copy(roomState = computeLobbyReadinessState(next))
            }
            onGuestFinalDisconnectHookForTesting?.invoke(guestId)
            return true
        }
    }

    /**
     * Expulsa um convidado específico da sala (somente Host), revoga seu token e desconecta TCP/Web
     * imediatamente sem janela de reconexão.
     */
    fun kickDevice(targetDeviceId: String, reason: String = "Você foi removido da sala pelo anfitrião."): Boolean {
        synchronized(lifecycleLock) {
            if (!isMyDeviceHost()) return false
            val current = _currentRoom.value ?: return false
            if (targetDeviceId == current.hostDeviceId) return false
            if (current.devices.none { it.id == targetDeviceId }) return false

            reconnectionGraceJobs.remove(targetDeviceId)?.cancel()
            deviceConnectionEpochs.remove(targetDeviceId)
            if (isCountdownActive()) {
                cancelCountdown()
            }
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                OnlineRoomTransportController.kickGuestDeviceAsync(targetDeviceId)
            } else {
                LocalNetworkEngine.kickGuest(
                    deviceId = targetDeviceId,
                    reason = reason,
                    expectedRoomInstanceId = current.roomInstanceId,
                    expectedRoomCode = current.roomCode
                )
            }
            handleGuestDisconnectedOnHost(
                guestId = targetDeviceId,
                expectedRoomInstanceId = current.roomInstanceId
            )
            return true
        }
    }

    /**
     * Atualiza o perfil e preferências do PRÓPRIO participante.
     * - O Anfitrião só pode alterar o seu próprio perfil (nunca preferências pessoais de convidados).
     * - Um convidado conectado envia UPDATE_PROFILE autenticado para o servidor.
     */
    fun updateOwnProfile(
        displayName: String? = null,
        avatarEmoji: String? = null,
        gender: String? = null,
        physicalPreference: String? = null,
        digitalPreferences: com.example.domain.DigitalInteractionPreferences? = null
    ): Boolean {
        val room = _currentRoom.value ?: return false
        if (room.roomState.isTerminal()) return false
        val selfId = getMyDeviceId()

        if (!isMyDeviceHost()) {
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                var consentOk = true
                if (digitalPreferences != null) {
                    val nextRev = synchronized(lifecycleLock) {
                        val rev = onlineSelfConsentRevision.incrementAndGet()
                        onlinePendingSelfDigitalPrefs = digitalPreferences
                        onlinePendingSelfConsentRevision = rev
                        // Immediately apply fail-closed local overlay:
                        // revocations restrict immediately; enablements wait for host confirmation.
                        _currentRoom.value?.let { active ->
                            if (!active.roomState.isTerminal()) {
                                _currentRoom.value = applyOnlineSelfConsentOverlay(active, selfId)
                            }
                        }
                        rev
                    }
                    val generationSnapshot = onlineGuestSessionGeneration.get()
                    consentOk = OnlineRoomTransportController.submitOwnDigitalConsentAsync(
                        senderDeviceId = selfId,
                        preferences = digitalPreferences,
                        revision = nextRev,
                        onResult = { res ->
                            if (res.isFailure) {
                                synchronized(lifecycleLock) {
                                    if (onlineGuestSessionGeneration.get() == generationSnapshot &&
                                        onlinePendingSelfConsentRevision == nextRev
                                    ) {
                                        // Keep confirmed state safe (fail-closed) when submission fails
                                        onlinePendingSelfDigitalPrefs = null
                                        onlinePendingSelfConsentRevision = 0L
                                        _currentRoom.value?.let { active ->
                                            if (!active.roomState.isTerminal()) {
                                                _currentRoom.value = applyOnlineSelfConsentOverlay(active, selfId)
                                            }
                                        }
                                    }
                                }
                            } else {
                                res.getOrNull()?.let { savedDoc ->
                                    handleOnlineOwnConsentSnapshot(savedDoc, generationSnapshot, selfId)
                                }
                            }
                        }
                    )
                    if (!consentOk) {
                        synchronized(lifecycleLock) {
                            if (onlinePendingSelfConsentRevision == nextRev) {
                                onlinePendingSelfDigitalPrefs = null
                                onlinePendingSelfConsentRevision = 0L
                                _currentRoom.value?.let { active ->
                                    if (!active.roomState.isTerminal()) {
                                        _currentRoom.value = applyOnlineSelfConsentOverlay(active, selfId)
                                    }
                                }
                            }
                        }
                    }
                }
                val hasPublicProfileFields = displayName != null ||
                    avatarEmoji != null ||
                    gender != null ||
                    physicalPreference != null
                val profileOk = if (hasPublicProfileFields) {
                    val publicPayload = JSONObject().apply {
                        displayName?.trim()?.take(24)?.takeIf { it.isNotBlank() }?.let { put("name", it) }
                        avatarEmoji?.trim()?.take(8)?.takeIf { it.isNotBlank() }?.let { put("avatar", it) }
                        gender?.let { put("gender", sanitizeGender(it)) }
                        physicalPreference?.let { put("physicalPreference", sanitizePhysicalPreference(it)) }
                    }.toString()
                    OnlineRoomTransportController.sendGuestActionAsync(
                        senderDeviceId = selfId,
                        actionType = "UPDATE_PROFILE",
                        payloadJson = publicPayload
                    )
                } else {
                    true
                }
                return consentOk && profileOk
            }
            val payload = JSONObject().apply {
                displayName?.trim()?.take(24)?.takeIf { it.isNotBlank() }?.let { put("name", it) }
                avatarEmoji?.trim()?.take(8)?.takeIf { it.isNotBlank() }?.let { put("avatar", it) }
                gender?.let { put("gender", sanitizeGender(it)) }
                physicalPreference?.let { put("physicalPreference", sanitizePhysicalPreference(it)) }
                digitalPreferences?.let { put("digitalPreferences", it.toJson()) }
            }.toString()
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.UPDATE_PROFILE,
                senderId = selfId,
                roomCode = room.roomCode,
                payloadJson = payload,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return true
        }

        return applyAuthorizedProfileUpdate(
            actorDeviceId = selfId,
            targetDeviceId = selfId,
            name = displayName,
            avatar = avatarEmoji,
            gender = gender,
            physicalPreference = physicalPreference,
            digitalPreferences = digitalPreferences
        )
    }

    /**
     * Enforce strict self-only ownership of personal preferences: actorDeviceId MUST equal targetDeviceId.
     * Host CANNOT overwrite a guest's personal gender, physicalPreference, or digitalPreferences.
     * Editing relevant profile fields in the waiting room invalidates guest readiness (`isReady = false`)
     * and cancels any active countdown so readiness must be reconfirmed explicitly.
     */
    fun applyAuthorizedProfileUpdate(
        actorDeviceId: String,
        targetDeviceId: String,
        name: String? = null,
        avatar: String? = null,
        gender: String? = null,
        physicalPreference: String? = null,
        digitalPreferences: com.example.domain.DigitalInteractionPreferences? = null
    ): Boolean {
        if (actorDeviceId.isBlank() || actorDeviceId != targetDeviceId) {
            return false
        }
        val current = _currentRoom.value ?: return false
        if (current.roomState.isTerminal()) return false
        val existing = current.devices.find { it.id == targetDeviceId } ?: return false

        val safeName = name?.trim()?.take(24)?.takeIf { it.isNotBlank() } ?: existing.name
        val safeAvatar = avatar?.trim()?.take(8)?.takeIf { it.isNotBlank() } ?: existing.avatarEmoji
        val safeGender = gender?.let { sanitizeGender(it) } ?: existing.gender
        val safePref = physicalPreference?.let { sanitizePhysicalPreference(it) } ?: existing.physicalPreference
        val safeDigitalPrefs = digitalPreferences ?: existing.digitalPreferences

        val hasRelevantChange = safeName != existing.name ||
            safeAvatar != existing.avatarEmoji ||
            safeGender != existing.gender ||
            safePref != existing.physicalPreference ||
            safeDigitalPrefs != existing.digitalPreferences

        val shouldInvalidateReady = existing.role == DeviceRole.GUEST &&
            hasRelevantChange &&
            current.roomState != RoomState.GAME_IN_PROGRESS

        if (hasRelevantChange && isCountdownActive()) {
            cancelCountdown()
        }

        updateRoomState { room ->
            val updatedDevices = room.devices.map { dev ->
                if (dev.id == targetDeviceId) {
                    dev.copy(
                        name = safeName,
                        avatarEmoji = safeAvatar,
                        gender = safeGender,
                        physicalPreference = safePref,
                        digitalPreferences = safeDigitalPrefs,
                        isReady = if (shouldInvalidateReady) false else dev.isReady
                    )
                } else {
                    dev
                }
            }
            val next = room.copy(devices = updatedDevices)
            next.copy(roomState = computeLobbyReadinessState(next))
        }

        // Propagate live preference/gender/digital-consent change immediately to active GameSession
        propagateProfileChangeToActiveMatch(
            participantId = targetDeviceId,
            previousName = existing.name,
            newName = safeName,
            newGender = safeGender,
            newPhysicalPreference = safePref,
            newDigitalPreferences = safeDigitalPrefs
        )
        return true
    }

    internal fun propagateProfileChangeToActiveMatch(
        participantId: String,
        previousName: String,
        newName: String,
        newGender: String,
        newPhysicalPreference: String,
        newDigitalPreferences: com.example.domain.DigitalInteractionPreferences? = null
    ) {
        val activeSession = SessionConstitution.activeSession ?: return
        val cleanId = participantId.trim()
        // Strictly isolate participant preferences by unique authenticated participantId.
        // Never match by display name/nickname so duplicate nicknames cannot overwrite third parties.
        if (cleanId.isBlank()) return
        var matched = false
        val updatedPlayers = activeSession.config.players.map { player ->
            if (player.id == cleanId) {
                matched = true
                player.copy(
                    name = newName,
                    nickname = newName,
                    gender = newGender,
                    physicalPreference = newPhysicalPreference,
                    digitalPreferences = newDigitalPreferences ?: player.digitalPreferences
                )
            } else {
                player
            }
        }
        if (matched) {
            activeSession.config = activeSession.config.copy(players = updatedPlayers)
        }
    }

    internal fun handleClientMessageOnHost(msg: RoomSyncProtocol.NetMessage): Boolean {
        beforeHandleClientMessageHookForTesting?.invoke(msg)
        synchronized(lifecycleLock) {
            val room = _currentRoom.value ?: return false
            if (isShuttingDownRoom || room.roomState.isTerminal()) return false
            if (msg.senderId.isBlank() ||
                msg.roomCode.isBlank() ||
                msg.roomInstanceId.isBlank() ||
                msg.authToken.isBlank()
            ) {
                Log.w(
                    TAG,
                    "Rejected message ${msg.type} with incomplete identity " +
                        "(senderId=${msg.senderId.ifBlank { "<blank>" }}, " +
                        "roomCode=${msg.roomCode.ifBlank { "<blank>" }}, " +
                        "roomInstanceId=${msg.roomInstanceId.ifBlank { "<blank>" }}, " +
                        "hasAuthToken=${msg.authToken.isNotBlank()})"
                )
                return false
            }
            if (msg.roomCode != room.roomCode || msg.roomInstanceId != room.roomInstanceId) {
                Log.w(
                    TAG,
                    "Ignored cross-room or stale-generation message ${msg.type}: " +
                        "msg=(${msg.roomCode}/${msg.roomInstanceId}) != active=(${room.roomCode}/${room.roomInstanceId})"
                )
                return false
            }
            val authenticatedCred = authRegistry.authenticate(
                presentedToken = msg.authToken,
                expectedRoomInstanceId = room.roomInstanceId,
                expectedRoomCode = room.roomCode
            )
            if (authenticatedCred == null || authenticatedCred.deviceId != msg.senderId) {
                Log.w(
                    TAG,
                    "Rejected unauthorized message ${msg.type} from ${msg.senderId} " +
                        "for active room (${room.roomCode}/${room.roomInstanceId})"
                )
                return false
            }
            val senderDevice = room.devices.find { it.id == authenticatedCred.deviceId } ?: return false
            val isSenderHost = (authenticatedCred.role == DeviceRole.HOST || authenticatedCred.role == DeviceRole.TV_DISPLAY) &&
                (senderDevice.role == DeviceRole.HOST || senderDevice.role == DeviceRole.TV_DISPLAY)

            return when (msg.type) {
                RoomSyncProtocol.MessageType.TOGGLE_READY -> {
                    toggleReadyStateForDeviceOnHost(senderDevice.id)
                }

                RoomSyncProtocol.MessageType.UPDATE_PROFILE -> {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        applyAuthorizedProfileUpdate(
                            actorDeviceId = senderDevice.id,
                            targetDeviceId = senderDevice.id,
                            name = if (payload.has("name")) payload.optString("name", "") else null,
                            avatar = if (payload.has("avatar")) payload.optString("avatar", "") else null,
                            gender = if (payload.has("gender")) payload.optString("gender", "") else null,
                            physicalPreference = if (payload.has("physicalPreference")) {
                                payload.optString("physicalPreference", "")
                            } else {
                                null
                            },
                            digitalPreferences = if (payload.has("digitalPreferences")) {
                                com.example.domain.DigitalInteractionPreferences.fromJson(
                                    payload.optJSONObject("digitalPreferences")
                                )
                            } else {
                                null
                            }
                        )
                    }.getOrDefault(false)
                }

                RoomSyncProtocol.MessageType.SEND_REACTION -> {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val emoji = payload.optString("emoji", "🔥").trim().take(8).ifBlank { "🔥" }
                        // Always use server-known name of senderDevice (never trust client-claimed senderName)
                        sendReactionOnHost(emoji, senderDevice.name)
                        true
                    }.getOrDefault(false)
                }

                RoomSyncProtocol.MessageType.SUBMIT_VOTE -> {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val target = payload.optString("targetPlayerName", "").trim().take(48)
                        if (target.isNotBlank()) {
                            submitVoteOnHost(senderDevice.id, senderDevice.name, target)
                            true
                        } else {
                            false
                        }
                    }.getOrDefault(false)
                }

                RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE -> {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val choice = payload.optString("chosenOption", "").trim().take(80)
                        if (choice.isNotBlank()) {
                            castSimultaneousVoteOnHost(senderDevice.id, choice)
                        } else {
                            false
                        }
                    }.getOrDefault(false)
                }

                RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD -> {
                    // Strictly HOST-only operation
                    if (!isSenderHost) {
                        Log.w(TAG, "Blocked unauthorized DISPATCH_SECRET_CARD from ${msg.senderId}")
                        false
                    } else {
                        runCatching {
                            val payload = JSONObject(msg.payloadJson)
                            dispatchSecretCard(
                                senderName = senderDevice.name,
                                targetPlayerId = payload.optString("targetPlayerId", ""),
                                targetPlayerName = payload.optString("targetPlayerName", ""),
                                title = payload.optString("title", ""),
                                challengeText = payload.optString("challengeText", ""),
                                secretType = payload.optString("secretType", "DESAFIO_SECRETO")
                            )
                        }.getOrDefault(false)
                    }
                }

                RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED -> {
                    markSecretCardCompletedByActor(
                        actorDeviceId = senderDevice.id,
                        isActorHost = isSenderHost,
                        cardId = msg.payloadJson
                    )
                }

                RoomSyncProtocol.MessageType.REVEAL_SECRET -> {
                    revealSecretCardByActor(
                        actorDeviceId = senderDevice.id,
                        isActorHost = isSenderHost,
                        cardId = msg.payloadJson
                    )
                }

                RoomSyncProtocol.MessageType.TURN_ACTION -> {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val action = payload.optString("action", "").trim().uppercase().take(32)
                        val allowedActions = setOf(
                            "SELECT_TRUTH",
                            "SELECT_DARE",
                            "SELECT_CHAOS",
                            "ACCEPT_CARD",
                            "COMPLETE_TURN",
                            "FORFEIT_TURN"
                        )
                        val isCallerTurn = room.currentTurnDeviceId == senderDevice.id ||
                            (room.currentTurnDeviceId.isBlank() &&
                                senderDevice.name.equals(room.currentTurnPlayerName, ignoreCase = true))
                        if (action in allowedActions && (isCallerTurn || isSenderHost)) {
                            _remoteTurnCommand.value = RemoteTurnCommand(
                                commandId = "TC_${turnCommandSeq.incrementAndGet()}",
                                senderDeviceId = senderDevice.id,
                                senderName = senderDevice.name,
                                action = action
                            )
                            true
                        } else {
                            false
                        }
                    }.getOrDefault(false)
                }

                else -> false
            }
        }
    }

    // --- GAME ACTIONS ---

    private fun toggleReadyStateForDeviceOnHost(targetDeviceId: String): Boolean {
        val current = _currentRoom.value ?: return false
        val target = current.devices.find { it.id == targetDeviceId } ?: return false
        val nextReady = !target.isReady
        if (nextReady && (target.connectionStatus != ParticipantConnectionStatus.CONNECTED || !target.isProfileComplete())) {
            return false
        }
        if (!nextReady && isCountdownActive()) {
            cancelCountdown()
        }
        updateRoomState { room ->
            val updatedDevices = room.devices.map { device ->
                if (device.id == targetDeviceId) {
                    device.copy(isReady = nextReady)
                } else {
                    device
                }
            }
            val next = room.copy(devices = updatedDevices)
            next.copy(roomState = computeLobbyReadinessState(next))
        }
        return true
    }

    fun toggleReadyState(targetDeviceId: String = getMyDeviceId()): Boolean {
        val room = _currentRoom.value ?: return false
        if (!isMyDeviceHost()) {
            val me = room.devices.find { it.id == getMyDeviceId() }
            if (me != null && !me.isReady && !me.isProfileComplete()) {
                return false
            }
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                return OnlineRoomTransportController.sendGuestActionAsync(
                    senderDeviceId = getMyDeviceId(),
                    actionType = "TOGGLE_READY",
                    payloadJson = "{}"
                )
            }
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return true
        }
        return toggleReadyStateForDeviceOnHost(targetDeviceId)
    }

    fun nudgePlayer(targetDeviceId: String) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(
                latestNudgeDeviceId = targetDeviceId,
                latestNudgeTimestamp = System.currentTimeMillis()
            )
        }
    }

    fun clearNudge() {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(latestNudgeDeviceId = null)
        }
    }

    /**
     * Inicia a partida conectada somente se todas as 11 condições obrigatórias de validação forem satisfeitas.
     */
    fun startRoomMatch(): Boolean {
        val validation = validateRoomStart(ignoreActiveCountdown = false)
        if (!validation.canStart) {
            return false
        }
        updateRoomState { room ->
            room.copy(
                roomState = RoomState.GAME_IN_PROGRESS,
                snapshot = room.snapshot.copy(countdownSeconds = 0)
            )
        }
        return _currentRoom.value?.roomState == RoomState.GAME_IN_PROGRESS
    }

    fun nudgeUnreadyDevices() {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(latestNudgeTimestamp = System.currentTimeMillis())
        }
    }

    private fun sendReactionOnHost(emoji: String, senderName: String) {
        val now = System.currentTimeMillis()
        val reaction = LiveReaction(
            id = "${now}_${reactionSeq.incrementAndGet()}",
            senderName = senderName,
            emoji = emoji,
            timestamp = now
        )
        _recentReactions.add(0, reaction)
        while (_recentReactions.size > 20) {
            _recentReactions.removeAt(_recentReactions.lastIndex)
        }
        val snapshotReactions = _recentReactions.toList()
        _recentReactionsFlow.value = snapshotReactions

        updateRoomState { room ->
            room.copy(activeReactions = snapshotReactions)
        }
    }

    fun sendReaction(emoji: String, senderName: String = getMyDeviceName()) {
        val room = _currentRoom.value
        if (room == null) {
            sendReactionOnHost(emoji, senderName)
            return
        }
        if (!isMyDeviceHost()) {
            val payload = JSONObject().apply {
                put("emoji", emoji)
                put("senderName", senderName)
            }.toString()
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                OnlineRoomTransportController.sendGuestActionAsync(
                    senderDeviceId = getMyDeviceId(),
                    actionType = "SEND_REACTION",
                    payloadJson = payload
                )
                return
            }
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = payload,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        sendReactionOnHost(emoji, senderName)
    }

    private fun submitVoteOnHost(voterId: String, voterName: String, targetPlayerName: String) {
        val room = _currentRoom.value ?: return
        val newVote = LiveVote(voterId = voterId, voterName = voterName, targetPlayerName = targetPlayerName)
        val updatedVotes = room.activeVotes.filterNot { it.voterId == voterId } + newVote
        updateRoomState { it.copy(activeVotes = updatedVotes) }
    }

    fun submitVote(targetPlayerName: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val payload = JSONObject().put("targetPlayerName", targetPlayerName).toString()
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SUBMIT_VOTE,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = payload,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        submitVoteOnHost(getMyDeviceId(), getMyDeviceName(), targetPlayerName)
    }

    fun startVotingSession(question: String, options: List<String>) {
        if (!isMyDeviceHost()) return
        val session = VotingSessionPayload(
            sessionId = "VOTE_" + System.currentTimeMillis(),
            question = question,
            options = options
        )
        updateRoomState { it.copy(activeVotingSession = session) }
    }

    private fun castSimultaneousVoteOnHost(voterId: String, chosenOption: String): Boolean {
        val room = _currentRoom.value ?: return false
        val currentSession = room.activeVotingSession ?: return false
        if (currentSession.isClosed) return false
        if (currentSession.options.isNotEmpty() && chosenOption !in currentSession.options) return false

        val updatedVotes = currentSession.votes + (voterId to chosenOption)
        val updatedSession = currentSession.copy(votes = updatedVotes)
        updateRoomState { it.copy(activeVotingSession = updatedSession) }
        return true
    }

    fun castSimultaneousVote(voterId: String = getMyDeviceId(), chosenOption: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val payload = JSONObject().put("chosenOption", chosenOption).toString()
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                OnlineRoomTransportController.sendGuestActionAsync(
                    senderDeviceId = getMyDeviceId(),
                    actionType = "CAST_VOTE",
                    payloadJson = payload
                )
                return
            }
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = payload,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        castSimultaneousVoteOnHost(voterId, chosenOption)
    }

    fun closeVotingSession() {
        if (!isMyDeviceHost()) return
        val room = _currentRoom.value ?: return
        val session = room.activeVotingSession ?: return
        val tally = session.getOptionTally()
        val winningOption = tally.maxByOrNull { it.value }?.key

        updateRoomState {
            it.copy(
                activeVotingSession = session.copy(
                    isClosed = true,
                    winningOption = winningOption
                )
            )
        }
    }

    fun clearVotingSession() {
        if (!isMyDeviceHost()) return
        updateRoomState { it.copy(activeVotingSession = null) }
    }

    /**
     * Dispatch a secret card to a verified target participant in the current room.
     * Strictly HOST-only: guests are never allowed to dispatch secret cards.
     */
    fun dispatchSecretCard(
        senderName: String = getMyDeviceName(),
        targetPlayerId: String,
        targetPlayerName: String,
        title: String,
        challengeText: String,
        secretType: String = "DESAFIO_SECRETO"
    ): Boolean {
        if (!isMyDeviceHost()) {
            Log.w(TAG, "Guest attempted to invoke host-only dispatchSecretCard")
            return false
        }
        val room = _currentRoom.value ?: return false
        if (room.roomState.isTerminal()) return false

        val resolvedTarget = room.devices.find { it.id == targetPlayerId }
            ?: room.devices.find { it.name.equals(targetPlayerName, ignoreCase = true) }
            ?: return false

        val payload = SecretCardPayload(
            cardId = "SECRET_" + System.currentTimeMillis() + "_" + secureRandom.nextInt(1000, 9999),
            senderName = senderName,
            targetPlayerId = resolvedTarget.id,
            targetPlayerName = resolvedTarget.name,
            title = title,
            challengeText = challengeText,
            secretType = secretType
        )

        updateRoomState { r ->
            val updatedActions = r.activeSecretActions + payload
            r.copy(
                secretPayload = payload,
                activeSecretActions = updatedActions
            )
        }
        return true
    }

    private fun markSecretCardCompletedByActor(actorDeviceId: String, isActorHost: Boolean, cardId: String): Boolean {
        val room = _currentRoom.value ?: return false
        val targetCard = room.secretPayload?.takeIf { it.cardId == cardId }
            ?: room.activeSecretActions.find { it.cardId == cardId }
            ?: return false
        if (!isActorHost && targetCard.targetPlayerId != actorDeviceId) {
            return false
        }
        updateRoomState { r ->
            val updatedActions = r.activeSecretActions.map {
                if (it.cardId == cardId) it.copy(isCompleted = true) else it
            }
            val currentPayload = if (r.secretPayload?.cardId == cardId) r.secretPayload.copy(isCompleted = true) else r.secretPayload
            r.copy(
                secretPayload = currentPayload,
                activeSecretActions = updatedActions
            )
        }
        return true
    }

    fun markSecretCardCompleted(cardId: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                OnlineRoomTransportController.sendGuestActionAsync(
                    senderDeviceId = getMyDeviceId(),
                    actionType = "COMPLETE_SECRET",
                    payloadJson = cardId
                )
                return
            }
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = cardId,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        markSecretCardCompletedByActor(getMyDeviceId(), isActorHost = true, cardId = cardId)
    }

    private fun revealSecretCardByActor(actorDeviceId: String, isActorHost: Boolean, cardId: String): Boolean {
        val room = _currentRoom.value ?: return false
        val targetCard = room.secretPayload?.takeIf { it.cardId == cardId }
            ?: room.activeSecretActions.find { it.cardId == cardId }
            ?: return false
        if (!isActorHost && targetCard.targetPlayerId != actorDeviceId) {
            return false
        }
        updateRoomState { r ->
            val updatedActions = r.activeSecretActions.map {
                if (it.cardId == cardId) it.copy(isRevealed = true) else it
            }
            val currentPayload = if (r.secretPayload?.cardId == cardId) r.secretPayload.copy(isRevealed = true) else r.secretPayload
            r.copy(
                secretPayload = currentPayload,
                activeSecretActions = updatedActions
            )
        }
        return true
    }

    fun revealSecretCardToRoom(cardId: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            if (_transportMode.value == RoomTransportMode.CLOUD_FIREBASE) {
                OnlineRoomTransportController.sendGuestActionAsync(
                    senderDeviceId = getMyDeviceId(),
                    actionType = "REVEAL_SECRET",
                    payloadJson = cardId
                )
                return
            }
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = cardId,
                roomInstanceId = room.roomInstanceId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        revealSecretCardByActor(getMyDeviceId(), isActorHost = true, cardId = cardId)
    }

    fun clearSecretPayload() {
        if (!isMyDeviceHost()) return
        updateRoomState { it.copy(secretPayload = null) }
    }

    fun updateBroadcastCard(cardText: String, turnPlayerName: String) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(
                currentCardText = cardText,
                currentTurnPlayerName = turnPlayerName,
                activeVotes = emptyList()
            )
        }
    }

    /**
     * Idempotent room shutdown and resource cleanup:
     * - Cancels active countdown coroutine.
     * - Emits ENDED / ROOM_CLOSED to connected clients when Host leaves voluntarily.
     * - Revokes all room credentials.
     * - Stops TCP HostServer, HTTP WebGuestHttpServer, TCP GuestClient, and CloudRoomRelayEngine.
     * - Marks room code as closed to block reconnect attempts.
     */
    /**
     * Suspends until the remote Online Firebase room closure/departure completes before returning.
     * Essential before Google Sign-Out or account deletion so Firestore rules see an authenticated caller.
     */
    suspend fun leaveRoomAndAwaitOnlineTeardown(): Result<Unit> {
        val wasHost: Boolean
        val wasCloud: Boolean
        val leavingDeviceId: String
        synchronized(lifecycleLock) {
            onlineGuestSessionGeneration.incrementAndGet()
            val closingRoom = _currentRoom.value
            wasHost = closingRoom != null && closingRoom.hostDeviceId == myDeviceId && activeGuestDeviceId == null
            wasCloud = _transportMode.value == RoomTransportMode.CLOUD_FIREBASE
            leavingDeviceId = getMyDeviceId()
        }
        val remoteResult = if (wasCloud) {
            OnlineRoomTransportController.teardownOnLeaveAndAwait(wasHost, leavingDeviceId)
        } else {
            Result.success(Unit)
        }
        leaveRoom()
        return remoteResult
    }

    fun leaveRoom() {
        val closingRoom: LocalRoomSession?
        val wasHost: Boolean
        val wasCloud: Boolean
        val leavingDeviceId: String
        synchronized(lifecycleLock) {
            onlineGuestSessionGeneration.incrementAndGet()
            isShuttingDownRoom = true
            countdownJob?.cancel()
            countdownJob = null
            reconnectionGraceJobs.values.forEach { it.cancel() }
            reconnectionGraceJobs.clear()
            deviceConnectionEpochs.clear()

            closingRoom = _currentRoom.value
            wasHost = closingRoom != null && closingRoom.hostDeviceId == myDeviceId && activeGuestDeviceId == null
            wasCloud = _transportMode.value == RoomTransportMode.CLOUD_FIREBASE
            leavingDeviceId = getMyDeviceId()
        }
        val closingCode = closingRoom?.roomCode

        if (wasCloud) {
            runCatching { OnlineRoomTransportController.teardownOnLeave(wasHost, leavingDeviceId) }
        }

        var endedRoomForHostClosure: LocalRoomSession? = null
        if (closingRoom != null) {
            val endedRoom = closingRoom.copy(
                roomState = RoomState.ENDED,
                snapshot = closingRoom.snapshot.copy(countdownSeconds = 0)
            )
            closedRoomCodes.add(closingRoom.roomCode)
            activeRoomsRegistry.remove(closingRoom.roomCode)

            if (!wasCloud) {
                if (wasHost) {
                    endedRoomForHostClosure = endedRoom
                    runCatching { LocalNetworkEngine.broadcastRoomClosed(endedRoom) }
                    if (cloudRelayEnabledForCurrentRoom) {
                        runCatching { CloudRoomRelayEngine.publishRoomSession(endedRoom) }
                    }
                } else {
                    // Guest voluntarily leaving: flush LEAVE_ROOM synchronously before closing socket
                    runCatching {
                        LocalNetworkEngine.sendGuestActionImmediate(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                                senderId = leavingDeviceId,
                                roomCode = closingRoom.roomCode,
                                roomInstanceId = closingRoom.roomInstanceId
                            )
                        )
                    }
                }
            }
            authRegistry.revokeRoom(closingRoom.roomInstanceId)
        }

        if (!wasCloud) {
            if (endedRoomForHostClosure != null) {
                runCatching { LocalNetworkEngine.stopHostServerAfterRoomClosure(endedRoomForHostClosure) }
            } else {
                runCatching { LocalNetworkEngine.stopHostServer(forceImmediate = false) }
            }
            runCatching { LocalNetworkEngine.disconnectGuest() }
            runCatching { CloudRoomRelayEngine.stopAll(closingCode) }
        }

        synchronized(lifecycleLock) {
            resetOnlineSelfConsentState()
            cloudRelayEnabledForCurrentRoom = false
            _transportMode.value = RoomTransportMode.LOCAL_LAN
            hasSeenSelfInOnlineRoom = false
            activeGuestDeviceId = null
            _currentRoom.value = null
            _recentReactions.clear()
            _recentReactionsFlow.value = emptyList()
            _remoteTurnCommand.value = null
            connectionStatusMessage = "Sala encerrada"
            isShuttingDownRoom = false
        }
    }

    private fun sanitizeGender(raw: String): String {
        return when (raw.trim().lowercase()) {
            "feminino", "mulher" -> "Feminino"
            "masculino", "homem" -> "Masculino"
            "outro" -> "Outro"
            else -> "Não informado"
        }
    }

    private fun sanitizePhysicalPreference(raw: String): String {
        return when (raw.trim()) {
            "🟪", "🟦", "🟥", "⚪" -> raw.trim()
            else -> ""
        }
    }
}
