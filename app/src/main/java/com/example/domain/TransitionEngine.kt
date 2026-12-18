package com.example.domain

object TransitionEngine {

    data class TransitionPrompt(
        val title: String,
        val message: String,
        val actionText: String = "Continuar"
    )

    /**
     * Determines if a transition prompt is needed between two modules and generates a comforting custom prompt.
     */
    fun getTransitionPrompt(
        currentModule: ExperienceModule?,
        nextModule: ExperienceModule,
        curveType: ExperienceCurveType
    ): TransitionPrompt? {
        if (currentModule == null) return null // No transition before first module

        val currentIntensity = currentModule.maxIntensity
        val nextIntensity = nextModule.initialIntensity

        // Case 1: High intensity drop (e.g. after an intense challenge to relaxation or aftercare)
        if (currentIntensity >= 4 && nextIntensity <= 2) {
            return TransitionPrompt(
                title = "Respirem um pouco...",
                message = "Uau, as coisas ficaram intensas! Agora, vamos desacelerar e sintonizar os batimentos. Deitem de ladinho por 30 segundos antes de avançar.",
                actionText = "Desacelerar e Avançar"
            )
        }

        // Case 2: Climbing intensity (moving into sensual, challenge, BDSM peaks)
        if (nextIntensity >= 4 && currentIntensity < 4) {
            return TransitionPrompt(
                title = "O clima está mudando...",
                message = "Vocês estão prestes a entrar em uma fase mais ousada. Olhem-se nos olhos por 10 segundos. O consentimento e a diversão são nossa prioridade.",
                actionText = "Estamos Prontos 🔥"
            )
        }

        // Case 3: Transition from intellectual/deep dialogue to physical or play
        if (currentModule.title.contains("Deep", ignoreCase = true) || currentModule.title.contains("Papo", ignoreCase = true)) {
            return TransitionPrompt(
                title = "Sintonia de Mentes Concluída",
                message = "Que conversa linda! Agora que suas mentes estão conectadas, vamos trazer um pouco de corpo e leveza para a experiência.",
                actionText = "Iniciar Próxima Etapa 🕊️"
            )
        }

        // Case 4: General transition to avoid abrupt jumps
        if (curveType == ExperienceCurveType.BDSM && nextModule.title.contains("Aftercare", ignoreCase = true)) {
            return TransitionPrompt(
                title = "Retorno Seguro & Acolhimento",
                message = "A dinâmica principal terminou com muito respeito. Entrando no Aftercare: cubram-se com um cobertor confortável, ofereçam carinho físico mútuo e bebam um gole de água.",
                actionText = "Entrar no Aconchego ❤️"
            )
        }

        // Default soft transitions to smooth the flow
        return TransitionPrompt(
            title = "Próxima Etapa do Maestro",
            message = "Vamos mudar o ritmo para manter a sintonia em perfeito equilíbrio.",
            actionText = "Seguir em Frente"
        )
    }
}
