package com.example.domain.premium

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gerenciador Central de Assinatura e Limitações Freemium / Premium.
 * Controla os acessos a modos restritos, limite de rodadas e intensidade.
 */
object PremiumManager {

    private const val PREFS_NAME = "vd_premium_prefs"
    private const val KEY_IS_PREMIUM = "is_premium_user"
    private const val KEY_PURCHASED_PLAN = "purchased_plan_id"

    // Micro-Sprint 2.1: Partidas são contínuas sem teto artificial de rodadas (0 = ilimitado/contínuo).
    // O plano VIP controla exclusivamente acesso a modos, packs e intensidades 4-5, sem interromper partidas ativas.
    const val FREE_ROUNDS_LIMIT = 0

    private var prefs: SharedPreferences? = null

    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _selectedPlan = MutableStateFlow("monthly")
    val selectedPlan: StateFlow<String> = _selectedPlan.asStateFlow()

    fun getPlanDisplayName(planId: String = _selectedPlan.value): String {
        return when (planId.lowercase()) {
            "weekly" -> "VIP Semanal"
            "monthly" -> "VIP Mensal"
            "annual", "yearly", "lifetime" -> "VIP Anual"
            else -> "VIP Ilimitado"
        }
    }

    fun init(context: Context) {
        if (prefs == null) {
            val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = p
            _isPremium.value = p.getBoolean(KEY_IS_PREMIUM, false)
            _selectedPlan.value = p.getString(KEY_PURCHASED_PLAN, "monthly") ?: "monthly"
        }
    }

    fun isPremiumUser(): Boolean = _isPremium.value

    fun unlockPremium(planId: String = "monthly") {
        _isPremium.value = true
        _selectedPlan.value = planId
        prefs?.edit()
            ?.putBoolean(KEY_IS_PREMIUM, true)
            ?.putString(KEY_PURCHASED_PLAN, planId)
            ?.apply()
    }

    fun setPremiumStatus(active: Boolean) {
        _isPremium.value = active
        prefs?.edit()
            ?.putBoolean(KEY_IS_PREMIUM, active)
            ?.apply()
    }

    fun isModeLocked(modeName: String): Boolean {
        if (_isPremium.value) return false
        val lower = modeName.lowercase()
        return lower.contains("hot") || lower.contains("leilão") || lower.contains("leilao")
    }

    fun isIntensityLocked(intensity: Int): Boolean {
        if (_isPremium.value) return false
        return intensity >= 4
    }

    fun isPackLocked(packName: String, isPackPremiumFlag: Boolean): Boolean {
        if (_isPremium.value) return false
        if (isPackPremiumFlag) return true
        val lower = packName.lowercase()
        return lower.contains("hot") || lower.contains("premium") || lower.contains("vip")
    }

    /**
     * Partidas ativas nunca são interrompidas por limite de rodadas (Micro-Sprint 2.1).
     * Benefícios comerciais VIP aplicam-se na seleção de modos, packs e intensidades 4-5.
     */
    fun hasReachedFreeLimit(roundNumber: Int): Boolean = false
}
