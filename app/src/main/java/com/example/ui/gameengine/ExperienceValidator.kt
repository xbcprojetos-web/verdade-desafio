package com.example.ui.gameengine

import android.util.Log

/**
 * SPRINT 9.5 & 10.0 — EXPERIENCE VALIDATOR
 * Verifies that a game experience blueprint and its associated resources (card banks, themes, layouts)
 * are fully intact and safe to execute.
 */
data class ExperienceValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

object ExperienceValidator {

    private const val TAG = "ExperienceValidator"

    fun validate(blueprint: GameExperienceBlueprint?): ExperienceValidationResult {
        if (blueprint == null) {
            val nullError = "Blueprint de Experiência é nulo."
            Log.e(TAG, "❌ $nullError")
            return ExperienceValidationResult(isValid = false, errors = listOf(nullError))
        }

        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 1. Basic Metadata Validation
        if (blueprint.id.isBlank()) {
            errors.add("ID da experiência não pode estar em branco.")
        }

        // 2. Card Bank Integrity Check
        if (blueprint.cardBankId.isBlank()) {
            errors.add("ID do banco de cartas (cardBankId) não foi especificado.")
        } else {
            val packs = ExperiencePackManager.getAllPacks()
            val packExists = packs.any { it.id.equals(blueprint.cardBankId, ignoreCase = true) || it.nome.equals(blueprint.cardBankId, ignoreCase = true) }
            if (!packExists) {
                // Warning/error depending on dynamic fallback
                warnings.add("Banco de cartas [${blueprint.cardBankId}] não registrado diretamente no ExperiencePackManager. Usando fallback dinâmico de cartas.")
            }
        }

        // 3. Player Counts
        if (blueprint.minPlayers > blueprint.maxPlayers) {
            errors.add("Número mínimo de jogadores (${blueprint.minPlayers}) não pode ser maior que o máximo (${blueprint.maxPlayers}).")
        }

        // 4. Theme and Layout Verification
        if (blueprint.theme.id.isBlank()) {
            warnings.add("Tema não possui ID próprio, usando fallback.")
        }
        if (blueprint.layoutType.isBlank()) {
            errors.add("Layout não definido para a experiência [${blueprint.id}].")
        }

        // 5. Navigation Integrity Check
        val validModes = listOf("Casal", "Grupo", "Festa", "Hot", "Universal", "Eu Nunca", "Leilão")
        if (!validModes.any { it.equals(blueprint.compatibleMode, ignoreCase = true) }) {
            warnings.add("Modo compatível [${blueprint.compatibleMode}] pode causar rota órfã se não mapeado no Router.")
        }

        val result = ExperienceValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )

        // Log results
        if (!result.isValid) {
            result.errors.forEach { err -> Log.e(TAG, "❌ Audit Error [${blueprint.id}]: $err") }
        }
        result.warnings.forEach { warn -> Log.w(TAG, "⚠️ Audit Warning [${blueprint.id}]: $warn") }

        return result
    }
}

