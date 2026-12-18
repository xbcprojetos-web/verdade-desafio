package com.example.domain

data class GameMetadata(
    val id: String,
    val name: String,
    val description: String,
    val minPlayers: Int,
    val maxPlayers: Int,
    val averageTimeMinutes: Int,
    val compatibleModes: List<SessionMode>,
    val compatibleContexts: List<HumanContext>,
    val compatibleMoods: List<MoodType>,
    val targetGoals: List<ExperienceGoal>
)

object ExperienceRegistry {
    val games: List<GameMetadata> = listOf(
        GameMetadata(
            id = "verdade_ou_desafio",
            name = "Verdade ou Desafio",
            description = "O clássico jogo de revelações íntimas e desafios picantes ou românticos.",
            minPlayers = 2,
            maxPlayers = 12,
            averageTimeMinutes = 20,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.REMOTE, SessionMode.GROUP),
            compatibleContexts = listOf(
                HumanContext.LOCAL_COUPLE, HumanContext.REMOTE_COUPLE, 
                HumanContext.LOCAL_GROUP, HumanContext.REMOTE_GROUP, 
                HumanContext.LONG_DISTANCE, HumanContext.HONEYMOON, HumanContext.FRIENDS
            ),
            compatibleMoods = listOf(
                MoodType.Sensual, MoodType.BDSM, MoodType.Fantasy, 
                MoodType.Swing, MoodType.Funny, MoodType.Party, MoodType.Romance
            ),
            targetGoals = listOf(
                ExperienceGoal.Seduce, ExperienceGoal.Laugh, 
                ExperienceGoal.Reconnect, ExperienceGoal.Play, ExperienceGoal.Fantasy
            )
        ),
        GameMetadata(
            id = "sintonia_segredos",
            name = "Sintonia de Segredos",
            description = "Perguntas de conexão emocional profunda e intimidade vulnerável.",
            minPlayers = 2,
            maxPlayers = 2,
            averageTimeMinutes = 15,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.REMOTE),
            compatibleContexts = listOf(
                HumanContext.LOCAL_COUPLE, HumanContext.REMOTE_COUPLE, 
                HumanContext.LONG_DISTANCE, HumanContext.FIRST_DATE, HumanContext.HONEYMOON
            ),
            compatibleMoods = listOf(
                MoodType.Connect, MoodType.Romance, MoodType.DeepTalk, MoodType.Honeymoon
            ),
            targetGoals = listOf(
                ExperienceGoal.Reconnect, ExperienceGoal.Talk, 
                ExperienceGoal.Discover, ExperienceGoal.Learn
            )
        ),
        GameMetadata(
            id = "desejo_leilao",
            name = "Desejo em Leilão",
            description = "Aposte suas moedas do amor em mimos, favores e fantasias exclusivas.",
            minPlayers = 2,
            maxPlayers = 2,
            averageTimeMinutes = 25,
            compatibleModes = listOf(SessionMode.LOCAL),
            compatibleContexts = listOf(HumanContext.LOCAL_COUPLE, HumanContext.HONEYMOON),
            compatibleMoods = listOf(MoodType.Sensual, MoodType.Fantasy, MoodType.Swing),
            targetGoals = listOf(ExperienceGoal.Seduce, ExperienceGoal.Fantasy, ExperienceGoal.Play)
        ),
        GameMetadata(
            id = "quiz_amigos",
            name = "Quiz de Amigos",
            description = "Descubra quem conhece melhor a galera em perguntas divertidas de múltipla escolha.",
            minPlayers = 3,
            maxPlayers = 15,
            averageTimeMinutes = 15,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.GROUP, SessionMode.HYBRID),
            compatibleContexts = listOf(HumanContext.LOCAL_GROUP, HumanContext.REMOTE_GROUP, HumanContext.FRIENDS),
            compatibleMoods = listOf(MoodType.Funny, MoodType.Party),
            targetGoals = listOf(ExperienceGoal.Laugh, ExperienceGoal.Celebrate, ExperienceGoal.Play)
        ),
        GameMetadata(
            id = "mimica_coletiva",
            name = "Mímica Coletiva",
            description = "Gesticule contra o tempo para o seu parceiro ou equipe acertar os termos mais inusitados.",
            minPlayers = 2,
            maxPlayers = 20,
            averageTimeMinutes = 10,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.GROUP),
            compatibleContexts = listOf(HumanContext.LOCAL_COUPLE, HumanContext.LOCAL_GROUP, HumanContext.FRIENDS),
            compatibleMoods = listOf(MoodType.Funny, MoodType.Party),
            targetGoals = listOf(ExperienceGoal.Laugh, ExperienceGoal.Play, ExperienceGoal.Relax)
        ),
        GameMetadata(
            id = "capsula_tempo",
            name = "Cápsula do Tempo",
            description = "Guarde resoluções, metas e memórias afetivas para serem abertas no futuro.",
            minPlayers = 2,
            maxPlayers = 2,
            averageTimeMinutes = 10,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.REMOTE),
            compatibleContexts = listOf(
                HumanContext.LOCAL_COUPLE, HumanContext.REMOTE_COUPLE, 
                HumanContext.LONG_DISTANCE, HumanContext.HONEYMOON
            ),
            compatibleMoods = listOf(MoodType.Connect, MoodType.Romance, MoodType.DeepTalk),
            targetGoals = listOf(ExperienceGoal.Reconnect, ExperienceGoal.Talk, ExperienceGoal.Learn)
        ),
        GameMetadata(
            id = "quem_mais_provavel",
            name = "Quem é Mais Provável",
            description = "Votação rápida sobre situações hipotéticas ultra-divertidas no grupo ou casal.",
            minPlayers = 2,
            maxPlayers = 12,
            averageTimeMinutes = 12,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.REMOTE, SessionMode.GROUP),
            compatibleContexts = listOf(
                HumanContext.LOCAL_COUPLE, HumanContext.LOCAL_GROUP, 
                HumanContext.REMOTE_GROUP, HumanContext.FRIENDS
            ),
            compatibleMoods = listOf(MoodType.Funny, MoodType.Party, MoodType.Connect),
            targetGoals = listOf(ExperienceGoal.Laugh, ExperienceGoal.Discover, ExperienceGoal.Play)
        ),
        GameMetadata(
            id = "nunca_fui",
            name = "Eu Nunca",
            description = "Descubra segredos inusitados sobre os amigos ou parceiro neste clássico de honestidade.",
            minPlayers = 2,
            maxPlayers = 15,
            averageTimeMinutes = 20,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.REMOTE, SessionMode.GROUP),
            compatibleContexts = listOf(
                HumanContext.LOCAL_COUPLE, HumanContext.REMOTE_COUPLE, 
                HumanContext.LOCAL_GROUP, HumanContext.REMOTE_GROUP, HumanContext.FRIENDS
            ),
            compatibleMoods = listOf(MoodType.Funny, MoodType.Party, MoodType.Sensual),
            targetGoals = listOf(ExperienceGoal.Laugh, ExperienceGoal.Discover, ExperienceGoal.Seduce)
        ),
        GameMetadata(
            id = "roleplay_facilitator",
            name = "Teatro de Fantasias",
            description = "Guia facilitador para encenar fantasias e papéis sensuais com máxima segurança.",
            minPlayers = 2,
            maxPlayers = 2,
            averageTimeMinutes = 30,
            compatibleModes = listOf(SessionMode.LOCAL),
            compatibleContexts = listOf(HumanContext.LOCAL_COUPLE, HumanContext.HONEYMOON),
            compatibleMoods = listOf(MoodType.Sensual, MoodType.Fantasy, MoodType.BDSM),
            targetGoals = listOf(ExperienceGoal.Fantasy, ExperienceGoal.Seduce, ExperienceGoal.Play)
        ),
        GameMetadata(
            id = "trivia_amor",
            name = "Trivia do Amor",
            description = "Adivinhe as preferências, gostos e memórias do parceiro em um teste divertido de cumplicidade.",
            minPlayers = 2,
            maxPlayers = 2,
            averageTimeMinutes = 15,
            compatibleModes = listOf(SessionMode.LOCAL, SessionMode.REMOTE),
            compatibleContexts = listOf(
                HumanContext.LOCAL_COUPLE, HumanContext.REMOTE_COUPLE, 
                HumanContext.LONG_DISTANCE, HumanContext.FIRST_DATE, HumanContext.HONEYMOON
            ),
            compatibleMoods = listOf(MoodType.Connect, MoodType.Romance, MoodType.Funny, MoodType.Honeymoon),
            targetGoals = listOf(ExperienceGoal.Discover, ExperienceGoal.Learn, ExperienceGoal.Play)
        )
    )
}
