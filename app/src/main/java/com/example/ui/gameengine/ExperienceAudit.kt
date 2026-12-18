package com.example.ui.gameengine

import android.util.Log

/**
 * SPRINT 9.5 & 10.0 — EXPERIENCE AUDIT
 * Internal automated audit tool verifying platform integrity on demand or startup.
 * Detects empty card banks, unassigned themes/layouts, orphan navigation flows, and logs errors/warnings.
 */
data class AuditReport(
    val totalExperiencesChecked: Int,
    val healthyExperiences: Int,
    val issuesFound: List<String>,
    val status: String
)

object ExperienceAudit {

    private const val TAG = "ExperienceAudit"

    fun runAudit(): AuditReport {
        Log.i(TAG, "🔍 Iniciando Varredura e Auditoria da Plataforma de Jogos...")

        val experiences = GameExperienceRegistry.getAllExperiences()
        val issues = mutableListOf<String>()

        if (experiences.isEmpty()) {
            val emptyRegMsg = "[Registry] ERRO CRÍTICO: Nenhuma experiência registrada no GameExperienceRegistry!"
            Log.e(TAG, emptyRegMsg)
            issues.add(emptyRegMsg)
        }

        experiences.forEach { exp ->
            // 1. Core Validator Checks
            val valRes = ExperienceValidator.validate(exp)
            if (!valRes.isValid) {
                valRes.errors.forEach { err ->
                    val issueMsg = "[${exp.id}] ERRO DE BLUEPRINT: $err"
                    issues.add(issueMsg)
                    Log.e(TAG, issueMsg)
                }
            }
            if (valRes.warnings.isNotEmpty()) {
                valRes.warnings.forEach { warn ->
                    val warnMsg = "[${exp.id}] AVISO DE CONFIGURAÇÃO: $warn"
                    issues.add(warnMsg)
                    Log.w(TAG, warnMsg)
                }
            }

            // 2. Specific Card Bank Empty/Missing Verification
            val packList = ExperiencePackManager.getAllPacks()
            val associatedPack = packList.find { 
                it.id.equals(exp.cardBankId, ignoreCase = true) || 
                it.nome.equals(exp.cardBankId, ignoreCase = true) ||
                it.nome.equals(exp.title, ignoreCase = true)
            }

            if (associatedPack == null) {
                val orphanBankMsg = "[${exp.id}] AVISO: Banco de cartas '${exp.cardBankId}' não vinculado explicitamente a um ExperiencePack."
                Log.w(TAG, orphanBankMsg)
                issues.add(orphanBankMsg)
            } else if (associatedPack.objetivos.isEmpty() && associatedPack.descricao.isBlank()) {
                val emptyContentMsg = "[${exp.id}] ERRO: Pacote/Banco '${associatedPack.nome}' encontrado porém com metadados/conteúdo vazio!"
                Log.e(TAG, emptyContentMsg)
                issues.add(emptyContentMsg)
            }

            // 3. Theme & Layout Consistency Audit
            if (exp.theme.name.isBlank()) {
                val noThemeMsg = "[${exp.id}] ERRO: Tema sem nome definido!"
                Log.e(TAG, noThemeMsg)
                issues.add(noThemeMsg)
            }

            // 4. Orphan Navigation Checks
            if (exp.compatibleMode.isBlank()) {
                val orphanNavMsg = "[${exp.id}] ERRO: Modo compatível em branco, risco de rota de navegação órfã!"
                Log.e(TAG, orphanNavMsg)
                issues.add(orphanNavMsg)
            }
        }

        val total = experiences.size
        val errorCount = issues.count { it.contains("ERRO") }
        val healthy = if (total >= errorCount) total - errorCount else 0
        val status = if (errorCount == 0) "ALL_SYSTEMS_GO" else "ATTENTION_REQUIRED"

        val report = AuditReport(
            totalExperiencesChecked = total,
            healthyExperiences = healthy,
            issuesFound = issues,
            status = status
        )

        Log.i(TAG, "✅ Auditoria Concluída: ${report.healthyExperiences}/${report.totalExperiencesChecked} Experiências Saudáveis. Status: ${report.status}")
        return report
    }
}

