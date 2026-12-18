package com.example.ui.gameengine

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

/**
 * SPRINT 10.0 — GAME EXPERIENCE ROUTER
 * Single official navigation controller ensuring every game session follows the mandatory platform lifecycle:
 * Splash -> Setup -> Home -> Universal Lobby -> GameExperienceController -> MechanicsEngine -> SessionSummary -> Home.
 */
object GameExperienceRouter {

    private val _currentScreenState = mutableStateOf("HOME")
    val currentScreenState: State<String> = _currentScreenState

    fun navigateToHome() {
        _currentScreenState.value = "HOME"
    }

    fun navigateToLobby(mode: String = "Casal", pack: String? = null) {
        GameExperienceController.prepareExperience(mode, pack)
        _currentScreenState.value = "LOBBY"
    }

    fun launchMatch(preparedExperience: PreparedExperience) {
        _currentScreenState.value = "JOGOS"
    }

    fun finishMatchToSummary() {
        GameExperienceController.clear()
        _currentScreenState.value = "SUMMARY"
    }
}
