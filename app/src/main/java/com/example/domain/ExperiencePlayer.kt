package com.example.domain

class ExperiencePlayer(val plan: ExperiencePlan) {
    
    var currentModuleIndex: Int = 0
        private set
        
    var isTransitioning: Boolean = false
        private set
        
    var activeTransitionPrompt: TransitionEngine.TransitionPrompt? = null
        private set
        
    var isCompleted: Boolean = false
        private set

    val currentModule: ExperienceModule?
        get() = if (currentModuleIndex in plan.modules.indices) plan.modules[currentModuleIndex] else null

    /**
     * Advances the experience state machine.
     * If transitioning, exits transition and enters the next module.
     * If inside a module, checks if another module remains. If so, triggers transition or jumps directly.
     */
    fun next(): Boolean {
        if (isCompleted) return false

        if (isTransitioning) {
            // Leave transition state and proceed into the module
            isTransitioning = false
            activeTransitionPrompt = null
            return true
        }

        val current = currentModule
        val nextIndex = currentModuleIndex + 1

        if (nextIndex in plan.modules.indices) {
            val nextMod = plan.modules[nextIndex]
            val prompt = TransitionEngine.getTransitionPrompt(current, nextMod, plan.curveType)
            
            currentModuleIndex = nextIndex
            if (prompt != null) {
                isTransitioning = true
                activeTransitionPrompt = prompt
            } else {
                isTransitioning = false
                activeTransitionPrompt = null
            }
            return true
        } else {
            isCompleted = true
            return false
        }
    }

    /**
     * Completes the experience and generates the summary report.
     */
    fun finish(
        funRating: Int,
        connectionRating: Int,
        favoriteMoments: List<String>
    ): ExperienceResult {
        isCompleted = true
        val maxIntensity = plan.modules.maxOfOrNull { it.maxIntensity } ?: 1
        
        return ExperienceResult(
            planId = plan.id,
            planName = plan.name,
            actualDurationMinutes = plan.durationTotalMinutes,
            completedModulesCount = plan.modules.size,
            funRating = funRating,
            connectionRating = connectionRating,
            peakIntensityReached = maxIntensity,
            favoriteMoments = favoriteMoments
        )
    }
}
