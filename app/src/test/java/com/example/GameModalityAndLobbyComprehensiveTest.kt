package com.example

import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import com.example.domain.billing.PlayBillingManager
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.*
import com.example.ui.screens.DynamicPromptEngine
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Teste Abrangente e Automatizado de Todas as Modalidades do Jogo,
 * Tarefas de Verdade e Desafio, Sala do Lobby e Configuração de Pagamento.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameModalityAndLobbyComprehensiveTest {

    @Before
    fun setUp() {
        LocalRoomSyncEngine.leaveRoom()
        UniversalContentLibrary.clearAllCaches()
        ContentDirectorAI.resetDirector()
        ContentDirectorAI.populateDefaultLibrary()
        ExperienceDirectorAI.resetDirector()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        shadowOf(Looper.getMainLooper()).idle()
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idle()
    }

    // =========================================================================
    // 1. TESTES DE TODAS AS MODALIDADES DO JOGO (MODES & EXPERIENCE PACKS)
    // =========================================================================

    @Test
    fun testAllGameModalitiesInRegistry() {
        val registeredModes = ExperienceModeRegistry.modes
        assertTrue("Deve haver modalidades cadastradas no ExperienceModeRegistry", registeredModes.isNotEmpty())

        val expectedModeIds = listOf(
            "pack_romantic",
            "pack_honeymoon",
            "pack_spicy",
            "pack_bdsm",
            "pack_fantasy",
            "pack_party",
            "pack_swing",
            "pack_trisal"
        )

        for (modeId in expectedModeIds) {
            val modeConfig = registeredModes.find { it.id == modeId }
            assertNotNull("Modalidade '$modeId' deve existir no registro", modeConfig)
            assertTrue("Modalidade '${modeConfig?.name}' deve ter nome válido", modeConfig!!.name.isNotBlank())
            assertTrue("Modalidade '${modeConfig.name}' deve ter categorias habilitadas", modeConfig.enabledCategories.isNotEmpty())
            assertTrue("Modalidade '${modeConfig.name}' deve ter objetivos narrativos", modeConfig.narrativeGoals.isNotEmpty())
            assertTrue("Modalidade '${modeConfig.name}' deve ter vocabulário permitido", modeConfig.allowedVocabulary.isNotEmpty())
        }
    }

    @Test
    fun testLobbyPacksAndDynamicExperiencePreparation() {
        val lobbyPacks = listOf(
            "🎲 Clássico",
            "❤️ Casal",
            "👥 Amigos",
            "🎉 Festa",
            "🔥 Hot",
            "🎄 Evento",
            "👑 Premium"
        )

        val testModes = listOf("Clássico", "Casal", "Amigos", "Festa", "Hot", "BDSM", "Fantasia")

        for (mode in testModes) {
            for (pack in lobbyPacks) {
                val prepared = GameExperienceController.prepareExperience(mode, pack)
                assertNotNull("Experiência preparada para modo=$mode e pack=$pack não deve ser nula", prepared)
                assertNotNull("Tema efetivo deve ser gerado para modo=$mode", prepared.effectiveTheme)
                assertTrue("Nome da experiência deve ser válido", prepared.effectiveTheme.name.isNotBlank())
            }
        }
    }

    // =========================================================================
    // 2. TESTES DAS TAREFAS DE VERDADE E DESAFIO (TRUTH & DARE PIPELINE)
    // =========================================================================

    @Test
    fun testUniversalContentLibraryIntegrity() {
        val allItems = UniversalContentLibrary.getAllItems()
        assertTrue("A biblioteca universal deve conter mais de 100 cartas cadastradas", allItems.size >= 100)

        // Verificar que não existem itens nulos ou textos em branco
        for (item in allItems) {
            assertNotNull("ID do item não pode ser nulo", item.id)
            assertTrue("ID do item não pode ser vazio", item.id.isNotBlank())
            assertTrue("Texto da carta não pode ser vazio (ID=${item.id})", item.textTemplate.isNotBlank())
            assertTrue("Nível de intensidade deve estar entre 1 e 5 (ID=${item.id})", item.nivelIntensidade in 1..5)
            assertTrue("Categoria deve ser informada (ID=${item.id})", item.categoria.isNotBlank())
        }
    }

    @Test
    fun testTruthGenerationAcrossAllIntensitiesAndAtmospheres() {
        val player1 = "Lucas"
        val player2 = "Mariana"
        val atmospheres = listOf("Festa 🥂", "Romântico 💞", "Safado 🔥", "Caótico 🌀", "Equilibrado ✨")

        for (intensity in 1..5) {
            for (atmos in atmospheres) {
                val result = ContentDirectorAI.selectAndFormatChallenge(
                    requestedCategory = "VERDADE",
                    activePlayer = player1,
                    targetPlayer = player2,
                    currentLevel = intensity,
                    style = atmos
                )

                val selectedItem = result.first
                val formattedText = result.second

                assertNotNull("Item selecionado não pode ser nulo para intensidade $intensity e estilo $atmos", selectedItem)
                assertTrue("Texto formatado da Verdade não pode ser vazio", formattedText.isNotBlank())

                // Validar que os placeholders [PLAYER] e [TARGET] foram devidamente substituídos
                assertFalse("Placeholder [PLAYER] não pode restar no texto final: '$formattedText'", formattedText.contains("[PLAYER]"))
                assertFalse("Placeholder [TARGET] não pode restar no texto final: '$formattedText'", formattedText.contains("[TARGET]"))
                assertFalse("Placeholder [POINTS] não pode restar no texto final: '$formattedText'", formattedText.contains("[POINTS]"))

                // Validar que o nome do jogador ativo aparece na chamada da verdade
                assertTrue("Nome do jogador ativo ($player1) deve aparecer na pergunta: '$formattedText'", formattedText.contains(player1))
            }
        }
    }

    @Test
    fun testDareGenerationAcrossAllIntensitiesAndAtmospheres() {
        val player1 = "Carlos"
        val player2 = "Beatriz"
        val atmospheres = listOf("Festa 🥂", "Romântico 💞", "Safado 🔥", "Caótico 🌀", "Equilibrado ✨")

        for (intensity in 1..5) {
            for (atmos in atmospheres) {
                val result = ContentDirectorAI.selectAndFormatChallenge(
                    requestedCategory = "DESAFIO",
                    activePlayer = player1,
                    targetPlayer = player2,
                    currentLevel = intensity,
                    style = atmos
                )

                val selectedItem = result.first
                val formattedText = result.second

                assertNotNull("Desafio selecionado não pode ser nulo para intensidade $intensity e estilo $atmos", selectedItem)
                assertTrue("Texto do desafio não pode ser vazio", formattedText.isNotBlank())

                // Validar substituição de placeholders
                assertFalse("Placeholder [PLAYER] não deve restar no desafio: '$formattedText'", formattedText.contains("[PLAYER]"))
                assertFalse("Placeholder [TARGET] não deve restar no desafio: '$formattedText'", formattedText.contains("[TARGET]"))
                assertFalse("Placeholder [POINTS] não deve restar no desafio: '$formattedText'", formattedText.contains("[POINTS]"))
            }
        }
    }

    @Test
    fun testMechanicsEngineTruthAndDareConvenienceMethods() {
        val active = "Juliana"
        val target = "Rafael"

        for (lvl in 1..5) {
            val truthText = DynamicPromptEngine.generateTruth(style = "Romântico", intensity = lvl, activePlayer = active, targetPlayer = target)
            val dareText = DynamicPromptEngine.generateDare(style = "Safado", intensity = lvl, activePlayer = active, targetPlayer = target)
            val chaosText = DynamicPromptEngine.generateChaos(style = "Caótico", intensity = lvl, activePlayer = active, targetPlayer = target)

            assertTrue("generateTruth não pode ser vazio para nível $lvl", truthText.isNotBlank())
            assertTrue("generateDare não pode ser vazio para nível $lvl", dareText.isNotBlank())
            assertTrue("generateChaos não pode ser vazio para nível $lvl", chaosText.isNotBlank())

            assertFalse(truthText.contains("[PLAYER]"))
            assertFalse(dareText.contains("[PLAYER]"))
            assertFalse(chaosText.contains("[PLAYER]"))
        }
    }

    @Test
    fun testGrammarAndPhrasingEnsureVerdadeFormat() {
        val directQuestion = ContentDirectorAI.ensureVerdadeFormat("Qual é a sua fantasia mais secreta?", "Rodrigo")
        assertEquals("Rodrigo, Qual é a sua fantasia mais secreta?", directQuestion)

        val statementPrompt = ContentDirectorAI.ensureVerdadeFormat("você já fingiu estar dormindo para não conversar?", "Ana")
        assertTrue("Declaração direta deve ser prefixada com pergunta elegante", statementPrompt.startsWith("Ana,"))

        val alreadyFormatted = ContentDirectorAI.ensureVerdadeFormat("É verdade que você já beijou mais de duas pessoas em uma noite?", "Pedro")
        assertEquals("Frase com 'É verdade que' deve ser preservada", "É verdade que você já beijou mais de duas pessoas em uma noite?", alreadyFormatted)
    }

    // =========================================================================
    // 3. TESTES DA SALA DO LOBBY (SALA DE ESPERA, SYNC & MULTIPLAYER LOCAL)
    // =========================================================================

    @Test
    fun testLocalRoomSyncEngineCreationAndPIN() {
        val hostName = "Anfitrião Teste"
        val room = LocalRoomSyncEngine.createRoom(hostName = hostName, isTvMode = false)

        assertNotNull("Sala criada não pode ser nula", room)
        assertTrue("PIN da sala deve ter 4 dígitos", room.roomCode.length == 4)
        assertTrue("PIN da sala deve ser numérico", room.roomCode.all { it.isDigit() })
        assertEquals("Estado inicial da sala deve ser LOBBY_WAITING", RoomState.LOBBY_WAITING, room.roomState)

        val hostDevice = room.devices.find { it.role == DeviceRole.HOST }
        assertNotNull("Sala deve conter um dispositivo HOST", hostDevice)
        assertEquals("Nome do anfitrião deve bater", hostName, hostDevice?.name)
        assertTrue("Anfitrião deve iniciar como pronto", hostDevice!!.isReady)
    }

    @Test
    fun testLobbyGuestJoinAndReadyStateToggle() {
        val hostName = "Host Master"
        val room = LocalRoomSyncEngine.createRoom(hostName = hostName)

        val myId = LocalRoomSyncEngine.getMyDeviceId()
        val isHost = LocalRoomSyncEngine.isMyDeviceHost()
        assertTrue("Criador da sala deve ser o Host", isHost)

        // Adicionar convidado simulado
        val guestDevice = ConnectedDevice(
            id = "DEV_GUEST_99",
            name = "Convidado VIP",
            role = DeviceRole.GUEST,
            avatarEmoji = "😎",
            isReady = false
        )
        val updatedDevices = room.devices + guestDevice
        val updatedRoom = room.copy(devices = updatedDevices)

        assertEquals("Sala deve ter 2 jogadores", 2, updatedRoom.devices.size)
        val guest = updatedRoom.devices.find { it.id == "DEV_GUEST_99" }
        assertNotNull(guest)
        assertFalse("Convidado deve iniciar não-pronto", guest!!.isReady)

        // Alternar para pronto
        val readyGuest = guest.copy(isReady = true)
        val allReadyRoom = updatedRoom.copy(devices = listOf(room.devices.first(), readyGuest))
        assertTrue("Todos os jogadores estão prontos", allReadyRoom.devices.all { it.isReady })
    }

    @Test
    fun testLobbySettingsUpdateSync() {
        LocalRoomSyncEngine.createRoom(hostName = "Admin")

        val rules = mapOf(
            "Punir recusas" to true,
            "Permitir pular" to false,
            "Cronômetro de resposta" to true,
            "Votação da galera" to true
        )

        LocalRoomSyncEngine.updateLobbyConfig(
            packName = "🔥 Hot",
            intensity = 4,
            atmosphere = "Safado 🔥",
            rules = rules,
            timerSeconds = 45
        )

        val currentRoom = LocalRoomSyncEngine.currentRoom.value
        assertNotNull(currentRoom)
        assertEquals("Pack deve ser atualizado", "🔥 Hot", currentRoom?.snapshot?.selectedPack)
        assertEquals("Intensidade deve ser atualizada", 4, currentRoom?.snapshot?.intensityLevel)
        assertEquals("Atmosfera deve ser atualizada", "Safado 🔥", currentRoom?.snapshot?.atmosphereTheme)
        assertEquals("Cronômetro deve ser atualizado", 45, currentRoom?.snapshot?.timeLimitSeconds)
        assertEquals(true, currentRoom?.snapshot?.gameRules?.get("Punir recusas"))
        assertEquals(false, currentRoom?.snapshot?.gameRules?.get("Permitir pular"))
    }

    @Test
    fun testLobbyQRPayloadFormat() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "QR Host")
        val qrPayload = LocalRoomSyncEngine.getRoomQrPayload()

        assertNotNull("Payload QR não pode ser nulo", qrPayload)
        assertTrue("Payload QR deve começar com protocolo vd://", qrPayload.startsWith("vd://"))
        assertTrue("Payload QR deve conter o PIN da sala", qrPayload.contains(room.roomCode))
    }

    // =========================================================================
    // 4. TESTES DE PAGAMENTO E BILLING (GOOGLE PLAY BILLING & PREMIUM MANAGER)
    // =========================================================================

    @Test
    fun testPlayBillingProductIdentifiers() {
        assertEquals("vip_weekly", PlayBillingManager.PRODUCT_WEEKLY)
        assertEquals("vip_monthly", PlayBillingManager.PRODUCT_MONTHLY)
        assertEquals("vip_annual", PlayBillingManager.PRODUCT_ANNUAL)

        val defaultWeekly = PlayBillingManager.getDisplayPrice(PlayBillingManager.PRODUCT_WEEKLY, "R$ 9,90/sem")
        assertEquals("R$ 9,90/sem", defaultWeekly)

        val defaultMonthly = PlayBillingManager.getDisplayPrice(PlayBillingManager.PRODUCT_MONTHLY, "R$ 19,90/mês")
        assertEquals("R$ 19,90/mês", defaultMonthly)

        val defaultAnnual = PlayBillingManager.getDisplayPrice(PlayBillingManager.PRODUCT_ANNUAL, "R$ 79,90/ano")
        assertEquals("R$ 79,90/ano", defaultAnnual)
    }

    @Test
    fun testPremiumManagerLockRules() {
        // Garantir estado não-premium para teste de bloqueio
        PremiumManager.setPremiumStatus(false)

        // Modo Hot e Leilão são VIP
        assertTrue("Modo Hot deve ser bloqueado para usuários gratuitos", PremiumManager.isModeLocked("Hot"))
        assertTrue("Modo Leilão deve ser bloqueado para usuários gratuitos", PremiumManager.isModeLocked("Leilão de Desejos"))

        // Modos livres
        assertFalse("Modo Clássico deve ser gratuito", PremiumManager.isModeLocked("Clássico"))
        assertFalse("Modo Casal deve ser gratuito", PremiumManager.isModeLocked("Casal"))
        assertFalse("Modo Amigos deve ser gratuito", PremiumManager.isModeLocked("Amigos"))

        // Intensidades 4 e 5 são VIP
        assertTrue("Nível 4 deve ser exclusivo VIP", PremiumManager.isIntensityLocked(4))
        assertTrue("Nível 5 deve ser exclusivo VIP", PremiumManager.isIntensityLocked(5))
        assertFalse("Níveis 1 a 3 são gratuitos", PremiumManager.isIntensityLocked(2))
        assertFalse("Níveis 1 a 3 são gratuitos", PremiumManager.isIntensityLocked(3))

        // Desbloqueio VIP
        PremiumManager.unlockPremium("monthly")
        assertTrue("Após desbloqueio, usuário deve ser VIP", PremiumManager.isPremium.value)

        // Agora nada deve estar bloqueado
        assertFalse("Modo Hot deve estar liberado para VIP", PremiumManager.isModeLocked("Hot"))
        assertFalse("Nível 5 deve estar liberado para VIP", PremiumManager.isIntensityLocked(5))
    }
}
