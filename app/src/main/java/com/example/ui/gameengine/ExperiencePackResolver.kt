package com.example.ui.gameengine

/**
 * SPRINT 9.5 — EXPERIENCE PACK RESOLVER
 * Combines Mode + Pack into a coherent PreparedExperience.
 */
data class PreparedExperience(
    val blueprint: GameExperienceBlueprint,
    val activePackName: String,
    val effectiveTheme: ExperienceTheme,
    val effectiveAtmosphere: ExperienceAtmosphere,
    val effectiveRules: ExperienceRules
)

object ExperiencePackResolver {

    fun resolve(modeId: String, packName: String?): PreparedExperience {
        val registeredBlueprints = GameExperienceRegistry.getAllExperiences()
        val normalizedKey = modeId.trim().lowercase()

        // Find matching blueprint by canonical game ID, mode, or explicit alias without accidental fallback
        val baseBlueprint = when {
            normalizedKey == com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER ||
                normalizedKey.contains("eu nunca") ->
                registeredBlueprints.find { it.id == com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER }

            normalizedKey == com.example.domain.CanonicalGameId.DESIRE_AUCTION ||
                normalizedKey.contains("leilão") || normalizedKey.contains("leilao") ->
                registeredBlueprints.find { it.id == com.example.domain.CanonicalGameId.DESIRE_AUCTION }

            else -> registeredBlueprints.find {
                it.compatibleMode.equals(modeId, ignoreCase = true) || it.id.equals(modeId, ignoreCase = true)
            }
        } ?: registeredBlueprints.first()

        // Check if pack implies a seasonal or custom theme
        val packLower = packName?.lowercase() ?: ""
        val customTheme = when {
            packLower.contains("halloween") -> ExperienceTheme.Halloween
            packLower.contains("natal") -> ExperienceTheme.Christmas
            packLower.contains("carnaval") -> ExperienceTheme.Carnival
            packLower.contains("hot") || packLower.contains("pimenta") -> ExperienceTheme.Hot
            packLower.contains("casal") || packLower.contains("romance") -> ExperienceTheme.Couple
            packLower.contains("festa") -> ExperienceTheme.Party
            packLower.contains("galera") || packLower.contains("grupo") -> ExperienceTheme.Group
            else -> baseBlueprint.theme
        }

        val customAtmosphere = when {
            packLower.contains("halloween") -> ExperienceAtmosphere.Halloween
            packLower.contains("hot") -> ExperienceAtmosphere.Hot
            packLower.contains("festa") -> ExperienceAtmosphere.Party
            packLower.contains("casal") -> ExperienceAtmosphere.Couple
            else -> baseBlueprint.atmosphere
        }

        return PreparedExperience(
            blueprint = baseBlueprint,
            activePackName = packName ?: baseBlueprint.title,
            effectiveTheme = customTheme,
            effectiveAtmosphere = customAtmosphere,
            effectiveRules = baseBlueprint.rules
        )
    }
}
