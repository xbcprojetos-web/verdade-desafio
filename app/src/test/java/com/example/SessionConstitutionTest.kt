package com.example

import com.example.ui.gameengine.*
import org.junit.Assert.*
import org.junit.Test

class SessionConstitutionTest {

    @Test
    fun test1_Nivel5_PackBDSM_HighEnergy() {
        // Nível 5 (base 90%) + BDSM (+10%) = 100%
        val initialEnergy = calculateInitialEnergy(
            baseIntensity = 5,
            activePackIds = listOf("pack_bdsm"),
            sessionProfile = "Safada",
            gameplayMode = GameplayMode.BDSM
        )
        assertTrue("Energia inicial deve ser superior a 90% (obteve $initialEnergy)", initialEnergy >= 90f)
    }

    @Test
    fun test2_Nivel5_PackRomance_Energy() {
        // Nível 5 (base 90%) + Romance (-10%) = 80%
        val initialEnergy = calculateInitialEnergy(
            baseIntensity = 5,
            activePackIds = listOf("pack_romantic"),
            sessionProfile = "Romântico",
            gameplayMode = GameplayMode.CASUAL
        )
        assertTrue("Energia inicial deve ser superior a 75% (obteve $initialEnergy)", initialEnergy >= 75f)
    }

    @Test
    fun test3_Nivel1_PackRomance_LowEnergy() {
        // Nível 1 (base 20%) + Romance (-10%) = 10%
        val initialEnergy = calculateInitialEnergy(
            baseIntensity = 1,
            activePackIds = listOf("pack_romantic"),
            sessionProfile = "Romântico",
            gameplayMode = GameplayMode.CASUAL
        )
        assertTrue("Energia inicial deve ser inferior a 20% (obteve $initialEnergy)", initialEnergy <= 20f)
    }

    @Test
    fun test4_AlterAtmosfera_ChangesInitialEnergy() {
        // Romance decreases energy, Spicy increases it
        val energyRomance = calculateInitialEnergy(
            baseIntensity = 3,
            activePackIds = emptyList(),
            sessionProfile = "Romântico",
            gameplayMode = GameplayMode.CASUAL
        )
        val energySpicy = calculateInitialEnergy(
            baseIntensity = 3,
            activePackIds = emptyList(),
            sessionProfile = "Safada",
            gameplayMode = GameplayMode.CASUAL
        )
        assertNotEquals("Alterar a atmosfera deve mudar a energia inicial", energyRomance, energySpicy)
    }

    @Test
    fun test5_AlterPack_OnlyPackAdjustmentChanges() {
        val energyNoPack = calculateInitialEnergy(
            baseIntensity = 3,
            activePackIds = emptyList(),
            sessionProfile = "Equilibrado",
            gameplayMode = GameplayMode.CASUAL
        )
        val energyBDSM = calculateInitialEnergy(
            baseIntensity = 3,
            activePackIds = listOf("pack_bdsm"),
            sessionProfile = "Equilibrado",
            gameplayMode = GameplayMode.CASUAL
        )
        assertEquals("BDSM pack should add exactly +10f to the same base setup", energyNoPack + 10f, energyBDSM, 0.01f)
    }

    @Test
    fun test6_InitialEnergyConstant_CurrentEnergyEvolves() {
        // Setup a mock GameSession
        val config = GameSessionConfig(
            players = listOf(PlayerConfig("p1", "Player 1", "P1", "Masculino", avatarColor = "#FF0000")),
            playerOrder = listOf("p1"),
            whoStarts = "p1",
            baseIntensity = 4,
            sessionProfile = "Equilibrado",
            gameplayMode = GameplayMode.CASUAL,
            activePackIds = listOf("pack_party")
        )
        val session = GameSession(
            gameId = "test_game",
            config = config
        )

        val initial = session.sessionInitialEnergy
        assertEquals(initial, session.sessionCurrentEnergy, 0.01f)

        // Simulate some game progress that mutates sessionCurrentEnergy
        SessionConstitution.activeSession = session
        ExperienceDesignSystem.resetEDS(4.0f)
        
        // Assert initial was used in reset
        assertEquals(initial / 100f, ExperienceDesignSystem.experienceState.value.emotionalMap["Tensão"] ?: 0f, 0.01f)

        // Update state on accept: decreases tension slightly (by 0.03f -> 3%)
        ExperienceDesignSystem.updateState(
            accepted = true,
            hasLaughter = false,
            usedSpecialCard = false,
            usedPower = false,
            wasPunished = false,
            contentType = "Pergunta"
        )

        // Check if sessionInitialEnergy remains absolutely constant
        assertEquals("sessionInitialEnergy deve permanecer imutável", initial, session.sessionInitialEnergy, 0.01f)

        // Check if sessionCurrentEnergy evolved (decreased by 3%)
        val expectedCurrent = (initial - 3f).coerceIn(0f, 100f)
        assertEquals("sessionCurrentEnergy deve evoluir conforme ações do jogo", expectedCurrent, session.sessionCurrentEnergy, 0.01f)
        
        // Clean up
        SessionConstitution.activeSession = null
    }
}
