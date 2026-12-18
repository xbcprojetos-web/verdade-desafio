package com.example.ui.gameengine

/**
 * Game Design Framework (Etapa 14)
 * Official game blueprint structure that decouples each game's mechanics, identity, psychology,
 * progression, proprietary libraries, and statistics into fully self-contained descriptors.
 * Avoids naming conflicts with existing engine definitions by using Blueprint prefixes.
 */
data class GameBlueprint(
    val identity: BlueprintIdentity,
    val psychology: BlueprintPsychology,
    val gameplay: BlueprintGameplay,
    val progression: BlueprintProgression,
    val proprietaryLibrary: BlueprintProprietaryLibrary,
    val statistics: BlueprintStatistics = BlueprintStatistics(),
    val endSummary: BlueprintEndSummary,
    val dna: List<GameDNA>,
    val internalDocumentation: String // Automatic internal documentation so developers can read rules and flows at a glance
)

/**
 * 1. Identidade (Identity)
 */
data class BlueprintIdentity(
    val id: String,
    val nome: String,
    val descricao: String,
    val objetivo: String,
    val publicoAlvo: String, // e.g. "Iniciante", "Intermediário", "Experiente", "Adulto"
    val tempoMedioMinutos: Int,
    val jogadoresMin: Int,
    val jogadoresMax: Int,
    val modosSuportados: List<String> // e.g. "Casal", "Grupo", "Festa", "Swing", "Poliamor"
)

/**
 * 2. Psicologia (Psychology)
 */
data class BlueprintPsychology(
    val emocaoInicial: String,
    val emocaoFinal: String,
    val curvaEmocionalRecomendada: List<String>, // e.g., ["Quebra-gelo", "Curiosidade", "Conexão", "Provocação", "Clímax", "Descompressão"]
    val objetivoPsicologico: String,
    val perfilRecomendado: String
)

/**
 * 3. Gameplay Mechanics (Separation of Mechanics)
 */
data class BlueprintGameplay(
    val loopPrincipalDesc: String,
    val fluxoRodadaEtapas: List<String>,
    val mecanicasExclusivas: List<String>,
    val eventosExclusivos: List<String>,
    val cartasExclusivas: List<String>,
    val poderesExclusivos: List<String>
)

/**
 * 4. Progressão (Progression Level 1 to 5)
 */
data class BlueprintProgression(
    val level1Desc: String,
    val level2Desc: String,
    val level3Desc: String,
    val level4Desc: String,
    val level5Desc: String
)

/**
 * 5. Biblioteca Própria (Proprietary Library Content mapping)
 */
data class BlueprintProprietaryLibrary(
    val perguntasTemplates: List<String> = emptyList(),
    val desafiosTemplates: List<String> = emptyList(),
    val eventosTemplates: List<String> = emptyList(),
    val cartasTemplates: List<String> = emptyList(),
    val punicoesTemplates: List<String> = emptyList(),
    val recompensasTemplates: List<String> = emptyList(),
    val narrativasTemplates: List<String> = emptyList(),
    val frasesMestreTemplates: List<String> = emptyList()
)

/**
 * 6. Estatísticas (Statistics)
 */
data class BlueprintStatistics(
    var vitorias: Int = 0,
    var recordes: Int = 0,
    val conquistasDesbloqueaveis: List<String> = emptyList(),
    var xpAcumulado: Int = 0,
    var moedasAcumuladas: Int = 0,
    var dnaGeradoPorcentagem: Map<GameDNA, Float> = emptyMap()
)

/**
 * 7. Encerramento (End of Game Summary & Recommendation)
 */
data class BlueprintEndSummary(
    val resumoTexto: String,
    val rankingDesc: String,
    val perfilPsicologicoResultante: String,
    val recomendacaoAutomatica: String,
    val proximoJogoSugeridoId: String
)

/**
 * DNA do Jogo (Game DNA attributes)
 */
enum class GameDNA(val displayName: String, val emoji: String) {
    ROMANTICO("Romântico", "💖"),
    COMPETITIVO("Competitivo", "⚔️"),
    SOCIAL("Social", "🤝"),
    SENSUAL("Sensual", "😏"),
    ESTRATEGICO("Estratégico", "🧠"),
    NARRATIVO("Narrativo", "📖"),
    CAOTICO("Caótico", "🎲"),
    COOPERATIVO("Cooperativo", "✊")
}
