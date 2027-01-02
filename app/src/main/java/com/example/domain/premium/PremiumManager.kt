package com.example.domain.premium

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gerenciador Central de Assinatura e Limitações Freemium / Premium.
 * Controla os acessos a modos restritos, limite de rodadas e intensidade.
 *
 * Mantém separação estrita entre:
 * - Assinatura real validada pela Google Play (`hasRealSubscription`).
 * - Override explícito de fase de testes (`isTestModeEnabled`), disponível
 *   EXCLUSIVAMENTE em builds Debug (`BuildConfig.DEBUG`) e imune a revogação
 *   automática do sync de Billing enquanto ativado para testes locais.
 */
object PremiumManager {

    private const val PREFS_NAME = "vd_premium_prefs"
    private const val KEY_IS_PREMIUM = "is_premium_user"
    private const val KEY_PURCHASED_PLAN = "purchased_plan_id"
    private const val KEY_DEBUG_TEST_MODE = "debug_premium_test_mode"

    // Micro-Sprint 2.1: Partidas são contínuas sem teto artificial de rodadas (0 = ilimitado/contínuo).
    // O plano VIP controla exclusivamente acesso a modos, packs e intensidades 4-5, sem interromper partidas ativas.
    const val FREE_ROUNDS_LIMIT = 0

    private var prefs: SharedPreferences? = null

    @Volatile
    private var hasRealSubscription: Boolean = false

    private val _isTestModeEnabled = MutableStateFlow(false)
    val isTestModeEnabled: StateFlow<Boolean> = _isTestModeEnabled.asStateFlow()

    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _selectedPlan = MutableStateFlow("monthly")
    val selectedPlan: StateFlow<String> = _selectedPlan.asStateFlow()

    private fun refreshEffectivePremium() {
        val debugOverride = BuildConfig.DEBUG && _isTestModeEnabled.value
        _isPremium.value = hasRealSubscription || debugOverride
    }

    fun hasActiveRealSubscription(): Boolean = hasRealSubscription

    fun isTestModeActive(): Boolean = BuildConfig.DEBUG && _isTestModeEnabled.value && !hasRealSubscription

    fun getPlanDisplayName(planId: String = _selectedPlan.value): String {
        if (isTestModeActive()) {
            return "Modo Teste VIP (Debug)"
        }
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
            hasRealSubscription = p.getBoolean(KEY_IS_PREMIUM, false)
            _selectedPlan.value = p.getString(KEY_PURCHASED_PLAN, "monthly") ?: "monthly"
            _isTestModeEnabled.value = if (BuildConfig.DEBUG) {
                p.getBoolean(KEY_DEBUG_TEST_MODE, false)
            } else {
                false
            }
            refreshEffectivePremium()
        }
    }

    fun isPremiumUser(): Boolean = _isPremium.value

    fun unlockPremium(planId: String = "monthly") {
        hasRealSubscription = true
        _selectedPlan.value = planId
        prefs?.edit()
            ?.putBoolean(KEY_IS_PREMIUM, true)
            ?.putString(KEY_PURCHASED_PLAN, planId)
            ?.apply()
        refreshEffectivePremium()
    }

    fun setPremiumStatus(active: Boolean) {
        hasRealSubscription = active
        prefs?.edit()
            ?.putBoolean(KEY_IS_PREMIUM, active)
            ?.apply()
        refreshEffectivePremium()
    }

    /**
     * Ativa ou desativa o Modo Teste VIP exclusivamente em builds Debug.
     * Em builds Release (`isDebugBuild == false`), é sempre bloqueado (no-op seguro).
     */
    fun setTestModeEnabled(
        enabled: Boolean,
        isDebugBuild: Boolean = BuildConfig.DEBUG
    ): Boolean {
        val allowedState = isDebugBuild && enabled
        _isTestModeEnabled.value = allowedState
        prefs?.edit()
            ?.putBoolean(KEY_DEBUG_TEST_MODE, allowedState)
            ?.apply()
        refreshEffectivePremium()
        return allowedState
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
