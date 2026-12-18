package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import java.util.UUID

// =========================================================================
// 1. PRODUCTION STAGES & STATUS DECLARATIONS
// =========================================================================

/**
 * Official phases of the Game Production Pipeline as specified by the platform standard (Etapa 17).
 */
enum class ProductionPhase(val id: String, val title: String, val description: String) {
    IDENTIDADE(
        "identidade", 
        "Identidade do Jogo", 
        "Definição de ID, nome exclusivo, objetivo final e público-alvo apropriado."
    ),
    JORNADA_EMOCIONAL(
        "jornada_emocional", 
        "Jornada Emocional", 
        "Projeto da transição de sentimentos e curva emocional recomendada da sessão."
    ),
    LOOP_PRINCIPAL(
        "loop_principal", 
        "Loop Principal", 
        "Mapeamento sequencial detalhado de cada rodada e etapas do fluxo de jogo."
    ),
    MECANICAS_EXCLUSIVAS(
        "mecanicas_exclusivas", 
        "Mecânicas Exclusivas", 
        "Inovação mecânica, incluindo eventos, poderes e cartas especiais exclusivas."
    ),
    BIBLIOTECAS_UTILIZADAS(
        "bibliotecas_utilizadas", 
        "Bibliotecas de Conteúdo", 
        "Coleções locais exclusivas e mapeamento com a Universal Content Library."
    ),
    CURVA_INTENSIDADE(
        "curva_intensidade", 
        "Curva de Intensidade", 
        "Configuração dos níveis de progressão lúdica (1 a 5) de engajamento."
    ),
    ECONOMIA(
        "economia", 
        "Economia do Jogo", 
        "Atribuição justa de XP, moedas virtuais, e penalidades lúdicas do Mestre."
    ),
    ESTATISTICAS(
        "estatisticas", 
        "Estatísticas & Conquistas", 
        "Mapeamento de conquistas desbloqueáveis e métricas de desempenho final."
    ),
    CHECKLIST_QUALIDADE(
        "checklist_qualidade", 
        "Checklist de Qualidade", 
        "Validação de design, consentimento do usuário e conformidade de UX."
    ),
    PACOTES_EXPANSAO(
        "pacotes_expansao", 
        "Expansões & Sazonalidade", 
        "Integração com pacotes sazonais ou de expansão ativos no ExperiencePackManager."
    )
}

/**
 * Game Production Progression Status.
 */
enum class ProductionStatus(val displayName: String, val colorHex: String) {
    RASCUNHO("Rascunho", "#9E9E9E"),
    EM_DESENVOLVIMENTO("Em Desenvolvimento", "F3"),
    VALIDADO("Validado", "#4CAF50"),
    PUBLICADO("Publicado", "#9C27B0")
}

// =========================================================================
// 2. VALIDATION CRITERIA & REPORT STRUCTURE
// =========================================================================

data class ValidationResult(
    val criterion: String,
    val isSuccess: Boolean,
    val feedback: String
)

data class ValidationReport(
    val blueprintId: String,
    val gameName: String,
    val results: List<ValidationResult>,
    val overallScore: Float, // percentage of compliance (0.0 to 100.0)
    val isFullyValidated: Boolean
)

data class GameProductionMetadata(
    val blueprintId: String,
    val status: ProductionStatus,
    val currentPhase: ProductionPhase,
    val qualityChecklist: Map<String, Boolean>, // checklist ID -> isChecked
    val lastValidationReport: ValidationReport?
)

// =========================================================================
// 3. PIPELINE MANAGER & CONTROLLER
// =========================================================================

object GameProductionPipeline {

    private val metadataMap = mutableStateMapOf<String, GameProductionMetadata>()

    // Standard steps for the quality checklist
    val standardQualityChecklist = listOf(
        "fluxo_completo" to "Fluxo de jogabilidade completo definido e testado sem loops infinitos.",
        "curva_intensidade" to "Curva de intensidade (1 a 5) completamente calibrada.",
        "integracao_mestre" to "Integração confirmada com o Game Master AI para narração e intervenções.",
        "integracao_director" to "Alinhamento com o Experience Director AI para ajuste dinâmico de humor.",
        "integracao_content" to "Integração com o Content Director AI para consulta de templates e tags.",
        "bibliotecas_conteudo" to "Bibliotecas de perguntas/desafios exclusivas associadas no Blueprint.",
        "compatibilidade_modos" to "Total compatibilidade confirmada com os modos Casal e Grupo.",
        "funcionamento_offline" to "Funcionamento offline garantido através de fallback de dados locais.",
        "desacoplamento_ui" to "Ausência total de dependências diretas de interface no conteúdo técnico do jogo."
    )

    init {
        // Auto-initialize metadata for all existing built-in blueprints
        GameBlueprintRegistry.getAllBlueprints().forEach { bp ->
            initializeMetadataForBlueprint(bp, ProductionStatus.PUBLICADO)
        }
    }

    /**
     * Initializes production pipeline metadata for a given blueprint.
     */
    fun initializeMetadataForBlueprint(blueprint: GameBlueprint, initialStatus: ProductionStatus = ProductionStatus.RASCUNHO) {
        val defaultChecklist = standardQualityChecklist.associate { it.first to (initialStatus == ProductionStatus.PUBLICADO) }
        
        val initialReport = runValidation(blueprint)
        
        metadataMap[blueprint.identity.id] = GameProductionMetadata(
            blueprintId = blueprint.identity.id,
            status = if (initialStatus == ProductionStatus.PUBLICADO) ProductionStatus.PUBLICADO else if (initialReport.isFullyValidated) ProductionStatus.VALIDADO else initialStatus,
            currentPhase = if (initialStatus == ProductionStatus.PUBLICADO) ProductionPhase.PACOTES_EXPANSAO else ProductionPhase.IDENTIDADE,
            qualityChecklist = defaultChecklist,
            lastValidationReport = initialReport
        )
    }

    /**
     * Returns the production metadata for a specific blueprint.
     */
    fun getMetadata(blueprintId: String): GameProductionMetadata? {
        val meta = metadataMap[blueprintId]
        if (meta == null) {
            // Lazy initialization if a blueprint was added dynamically but not yet indexed in production
            val bp = GameBlueprintRegistry.getBlueprint(blueprintId)
            if (bp != null) {
                initializeMetadataForBlueprint(bp)
                return metadataMap[blueprintId]
            }
        }
        return meta
    }

    /**
     * Returns all registered metadata items.
     */
    fun getAllMetadata(): List<GameProductionMetadata> {
        return metadataMap.values.toList()
    }

    /**
     * Updates the active production status.
     */
    fun updateStatus(blueprintId: String, status: ProductionStatus) {
        val current = metadataMap[blueprintId] ?: return
        metadataMap[blueprintId] = current.copy(status = status)
    }

    /**
     * Updates the current development phase of the pipeline.
     */
    fun updatePhase(blueprintId: String, phase: ProductionPhase) {
        val current = metadataMap[blueprintId] ?: return
        metadataMap[blueprintId] = current.copy(currentPhase = phase)
    }

    /**
     * Toggles a checklist item and triggers re-validation.
     */
    fun toggleChecklistStep(blueprintId: String, stepId: String) {
        val current = metadataMap[blueprintId] ?: return
        val currentChecklist = current.qualityChecklist.toMutableMap()
        val currentVal = currentChecklist[stepId] ?: false
        currentChecklist[stepId] = !currentVal
        
        val bp = GameBlueprintRegistry.getBlueprint(blueprintId)
        val report = bp?.let { runValidation(it, currentChecklist) } ?: current.lastValidationReport
        
        var nextStatus = current.status
        if (report != null && report.isFullyValidated) {
            if (current.status == ProductionStatus.RASCUNHO || current.status == ProductionStatus.EM_DESENVOLVIMENTO) {
                nextStatus = ProductionStatus.VALIDADO
            }
        } else if (current.status == ProductionStatus.VALIDADO) {
            nextStatus = ProductionStatus.EM_DESENVOLVIMENTO
        }

        metadataMap[blueprintId] = current.copy(
            qualityChecklist = currentChecklist,
            lastValidationReport = report,
            status = nextStatus
        )
    }

    /**
     * Publicly accessible method to run a validation report for a blueprint, sintonized with the current checklist state.
     */
    fun validateBlueprint(blueprint: GameBlueprint): ValidationReport {
        val meta = getMetadata(blueprint.identity.id)
        val activeChecklist = meta?.qualityChecklist ?: standardQualityChecklist.associate { it.first to false }
        val report = runValidation(blueprint, activeChecklist)
        
        // Save the report in the pipeline state
        if (meta != null) {
            var nextStatus = meta.status
            if (report.isFullyValidated && (meta.status == ProductionStatus.RASCUNHO || meta.status == ProductionStatus.EM_DESENVOLVIMENTO)) {
                nextStatus = ProductionStatus.VALIDADO
            } else if (!report.isFullyValidated && meta.status == ProductionStatus.VALIDADO) {
                nextStatus = ProductionStatus.EM_DESENVOLVIMENTO
            }
            metadataMap[blueprint.identity.id] = meta.copy(
                lastValidationReport = report,
                status = nextStatus
            )
        }
        return report
    }

    /**
     * Internal implementation of the validation engine.
     */
    private fun runValidation(blueprint: GameBlueprint, activeChecklist: Map<String, Boolean> = emptyMap()): ValidationReport {
        val results = mutableListOf<ValidationResult>()
        val doc = blueprint.internalDocumentation.lowercase()

        // 1. Identidade do Jogo
        val isIdentityOk = blueprint.identity.id.isNotEmpty() && 
                           blueprint.identity.nome.isNotEmpty() && 
                           blueprint.identity.descricao.length >= 15 && 
                           blueprint.identity.modosSuportados.isNotEmpty()
        results.add(
            ValidationResult(
                criterion = "Identidade do Jogo",
                isSuccess = isIdentityOk,
                feedback = if (isIdentityOk) {
                    "Identidade perfeitamente configurada (${blueprint.identity.nome})."
                } else {
                    "Erro: ID/Nome vazio, descrição curta (<15 caracteres) ou nenhum modo suportado configurado."
                }
            )
        )

        // 2. Jornada Emocional
        val isEmotionOk = blueprint.psychology.emocaoInicial.isNotEmpty() && 
                          blueprint.psychology.emocaoFinal.isNotEmpty() && 
                          blueprint.psychology.curvaEmocionalRecomendada.size >= 2
        results.add(
            ValidationResult(
                criterion = "Jornada Emocional",
                isSuccess = isEmotionOk,
                feedback = if (isEmotionOk) {
                    "Curva emocional mapeada com ${blueprint.psychology.curvaEmocionalRecomendada.size} fases da experiência."
                } else {
                    "Erro: Ausência de sentimento de entrada, saída ou curva recomendada curta (<2 etapas)."
                }
            )
        )

        // 3. Loop Principal
        val isLoopOk = blueprint.gameplay.loopPrincipalDesc.isNotEmpty() && 
                       blueprint.gameplay.fluxoRodadaEtapas.size >= 3
        results.add(
            ValidationResult(
                criterion = "Loop Principal",
                isSuccess = isLoopOk,
                feedback = if (isLoopOk) {
                    "Loop estruturado com ${blueprint.gameplay.fluxoRodadaEtapas.size} etapas sequenciais detalhadas."
                } else {
                    "Erro: Descrição do loop vazia ou fluxo de rodada com menos de 3 etapas básicas."
                }
            )
        )

        // 4. Mecânicas Exclusivas
        val isMechanicsOk = blueprint.gameplay.mecanicasExclusivas.isNotEmpty()
        results.add(
            ValidationResult(
                criterion = "Mecânicas Exclusivas",
                isSuccess = isMechanicsOk,
                feedback = if (isMechanicsOk) {
                    "Identificadas ${blueprint.gameplay.mecanicasExclusivas.size} mecânicas autorais e exclusivas."
                } else {
                    "Alerta: O Blueprint não declara mecânicas exclusivas de jogabilidade."
                }
            )
        )

        // 5. Bibliotecas Utilizadas
        val hasLocalContent = blueprint.proprietaryLibrary.perguntasTemplates.isNotEmpty() || 
                             blueprint.proprietaryLibrary.desafiosTemplates.isNotEmpty()
        results.add(
            ValidationResult(
                criterion = "Bibliotecas de Conteúdo",
                isSuccess = hasLocalContent,
                feedback = if (hasLocalContent) {
                    "Vínculo de conteúdo estabelecido (${blueprint.proprietaryLibrary.perguntasTemplates.size} perguntas / ${blueprint.proprietaryLibrary.desafiosTemplates.size} desafios locais)."
                } else {
                    "Erro: Nenhuma pergunta ou desafio local foi associado à biblioteca proprietária do jogo."
                }
            )
        )

        // 6. Curva de Intensidade (Progression levels 1 to 5)
        val isProgressionOk = blueprint.progression.level1Desc.isNotEmpty() &&
                              blueprint.progression.level2Desc.isNotEmpty() &&
                              blueprint.progression.level3Desc.isNotEmpty() &&
                              blueprint.progression.level4Desc.isNotEmpty() &&
                              blueprint.progression.level5Desc.isNotEmpty()
        results.add(
            ValidationResult(
                criterion = "Curva de Intensidade",
                isSuccess = isProgressionOk,
                feedback = if (isProgressionOk) {
                    "Níveis de calibração de intensidade (1 a 5) totalmente preenchidos."
                } else {
                    "Erro: Existem níveis de progressão lúdica (1 a 5) com descrição vazia."
                }
            )
        )

        // 7. Economia do Jogo
        val isEconomyOk = doc.contains("xp") || doc.contains("moeda") || doc.contains("ponto") || doc.contains("score") || doc.contains("recompensa")
        results.add(
            ValidationResult(
                criterion = "Economia do Jogo",
                isSuccess = isEconomyOk,
                feedback = if (isEconomyOk) {
                    "Mapeamento econômico presente na documentação interna (XP, moedas ou pontuações)."
                } else {
                    "Erro: O Blueprint não documenta regras de economia, distribuição de XP ou moedas fictícias."
                }
            )
        )

        // 8. Estatísticas & Conquistas
        val isStatsOk = blueprint.statistics.conquistasDesbloqueaveis.isNotEmpty()
        results.add(
            ValidationResult(
                criterion = "Estatísticas & Conquistas",
                isSuccess = isStatsOk,
                feedback = if (isStatsOk) {
                    "Estatísticas configuradas com ${blueprint.statistics.conquistasDesbloqueaveis.size} conquistas desbloqueáveis mapeadas."
                } else {
                    "Erro: Nenhuma conquista desbloqueável foi definida para incentivar a retenção."
                }
            )
        )

        // 9. Integrações com o Mestre / Game Master AI
        val isGmOk = doc.contains("mestre") || doc.contains("game master") || doc.contains("narrador")
        results.add(
            ValidationResult(
                criterion = "Integração com Game Master",
                isSuccess = isGmOk,
                feedback = if (isGmOk) {
                    "Acoplamento de narração com o Game Master AI documentado com sucesso."
                } else {
                    "Alerta: O Blueprint não especifica de que forma o Mestre de Jogo irá intervir e narrar as partidas."
                }
            )
        )

        // 10. Alinhamento com Experience Director
        val isEdOk = doc.contains("experience director") || doc.contains("curva") || doc.contains("diretor") || blueprint.psychology.perfilRecomendado.isNotEmpty()
        results.add(
            ValidationResult(
                criterion = "Integração com Experience Director",
                isSuccess = isEdOk,
                feedback = if (isEdOk) {
                    "Alinhamento psicológico estruturado para orquestração automática do Experience Director AI."
                } else {
                    "Erro: Perfil psicológico recomendado não mapeado para ajuste dinâmico do Diretor."
                }
            )
        )

        // 11. Conectividade com Content Director
        val isCdOk = doc.contains("contentdirector") || doc.contains("content") || hasLocalContent
        results.add(
            ValidationResult(
                criterion = "Integração com Content Director",
                isSuccess = isCdOk,
                feedback = if (isCdOk) {
                    "Interlocução com Content Director AI mapeada com sucesso para consulta de templates e tags."
                } else {
                    "Erro: Acoplamento do provedor de conteúdo do jogo não foi validado."
                }
            )
        )

        // 12. Compatibilidade com Modos de Jogo
        val isModeCompatible = blueprint.identity.modosSuportados.contains("Casal") || blueprint.identity.modosSuportados.contains("Grupo")
        results.add(
            ValidationResult(
                criterion = "Compatibilidade de Modos",
                isSuccess = isModeCompatible,
                feedback = if (isModeCompatible) {
                    "Total compatibilidade com os modos estruturais da plataforma (Casal ou Grupo)."
                } else {
                    "Erro: O jogo deve suportar ao menos o modo 'Casal' ou 'Grupo' para ser publicável."
                }
            )
        )

        // 13. Funcionamento Offline Garantido
        val isOfflineOk = doc.contains("offline") || hasLocalContent
        results.add(
            ValidationResult(
                criterion = "Funcionamento Offline",
                isSuccess = isOfflineOk,
                feedback = if (isOfflineOk) {
                    "Funcionamento offline certificado através de repositórios locais e offline templates."
                } else {
                    "Erro: O Blueprint não especifica garantias de funcionamento resiliente em ambiente offline."
                }
            )
        )

        // 14. Ausência de Dependências Diretas de Interface
        val isDecoupledOk = !doc.contains("compose") && !doc.contains("screen") && !doc.contains("ui") && !doc.contains("view")
        results.add(
            ValidationResult(
                criterion = "Ausência de Acoplamento de UI",
                isSuccess = isDecoupledOk,
                feedback = if (isDecoupledOk) {
                    "Ausência total de código ou referências diretas de interface visual no motor lógico."
                } else {
                    "Aviso: Foram detectadas menções a componentes visuais na especificação lógica do Blueprint."
                }
            )
        )

        // 15. Manual Checklist State (Checklist de Qualidade)
        val checklistSuccessCount = activeChecklist.values.count { it }
        val checklistTotalCount = standardQualityChecklist.size
        val checklistScore = if (checklistTotalCount > 0) (checklistSuccessCount.toFloat() / checklistTotalCount) * 100f else 100f
        val isChecklistOk = checklistSuccessCount >= (checklistTotalCount - 2) // allow 2 optional checks
        results.add(
            ValidationResult(
                criterion = "Checklist de Qualidade (Manual)",
                isSuccess = isChecklistOk,
                feedback = "Checklist de qualidade preenchido: $checklistSuccessCount de $checklistTotalCount requisitos validados manualmente."
            )
        )

        // Compute overall scores
        val successCount = results.count { it.isSuccess }
        val totalCount = results.size
        val overallScore = (successCount.toFloat() / totalCount) * 100f
        
        // Fully validated if score >= 85% and checklist is OK
        val isFullyValidated = overallScore >= 85f && isChecklistOk

        return ValidationReport(
            blueprintId = blueprint.identity.id,
            gameName = blueprint.identity.nome,
            results = results,
            overallScore = overallScore,
            isFullyValidated = isFullyValidated
        )
    }

    /**
     * Reusable blueprint template generator (Etapa 17 - Requisito 2).
     */
    fun generateNewGameTemplate(id: String, name: String): GameBlueprint {
        return GameBlueprint(
            identity = BlueprintIdentity(
                id = id,
                nome = name,
                descricao = "Insira aqui uma descrição rica do jogo com pelo menos 15 caracteres.",
                objetivo = "Incentivar a aproximação, risadas e aprofundamento das afinidades.",
                publicoAlvo = "Iniciante a Intermediário",
                tempoMedioMinutos = 20,
                jogadoresMin = 2,
                jogadoresMax = 6,
                modosSuportados = listOf("Casal", "Grupo")
            ),
            psychology = BlueprintPsychology(
                emocaoInicial = "Descontraído",
                emocaoFinal = "Conexão Profunda",
                curvaEmocionalRecomendada = listOf("Quebra-gelo", "Conexão", "Descompressão"),
                objetivoPsicologico = "Incentivar a sintonia fina e cumplicidade gradual através do diálogo estruturado.",
                perfilRecomendado = "Equilibrado"
            ),
            gameplay = BlueprintGameplay(
                loopPrincipalDesc = "Os participantes jogam alternadamente resolvendo quizzes de sintonia mútua sob a tutela das rodadas especiais do Mestre.",
                fluxoRodadaEtapas = listOf(
                    "1. Escolha do parceiro ativo na rodada",
                    "2. Revelação do tema ou desafio de sintonia",
                    "3. Resolução consensual e validação de pontos",
                    "4. Feedback carinhoso ou humorístico do Game Master AI"
                ),
                mecanicasExclusivas = listOf("Aposta de Sintonia", "Voto de Confiança"),
                eventosExclusivos = listOf("Momento Cúmplice"),
                cartasExclusivas = listOf("Carta do Abraço"),
                poderesExclusivos = listOf("Ajuda dos Astros")
            ),
            progression = BlueprintProgression(
                level1Desc = "Aquecimento leve com perguntas sobre hobbies e piadas internas.",
                level2Desc = "Curiosidades sobre o cotidiano e lembranças de viagens juntos.",
                level3Desc = "Descoberta de sonhos, conquistas e planos conjuntos para o futuro.",
                level4Desc = "Revelação de fetiches sutis e massagens de 30 segundos nos ombros.",
                level5Desc = "Clímax sensual com confissões íntimas e sussurros no ouvido."
            ),
            proprietaryLibrary = BlueprintProprietaryLibrary(
                perguntasTemplates = listOf(
                    "Qual é a melhor lembrança que você guarda do nosso primeiro mês juntos?",
                    "Se você pudesse me dar um presente sem limites de preço hoje, o que seria?"
                ),
                desafiosTemplates = listOf(
                    "Olhe nos olhos do seu amor por 20 segundos e sussurre o quanto ele é especial.",
                    "Dê um beijo de 5 segundos no pescoço do seu parceiro de forma romântica."
                )
            ),
            statistics = BlueprintStatistics(
                conquistasDesbloqueaveis = listOf("Mestre da Sintonia", "Parceiro de Ouro", "Romântico Incurável")
            ),
            endSummary = BlueprintEndSummary(
                resumoTexto = "Parabéns por completarem a jornada de sintonia! Vocês provaram ser incrivelmente cúmplices.",
                rankingDesc = "Prêmio de Sintonia Mútua de Ouro",
                perfilPsicologicoResultante = "Casal Conectado de Elite",
                recomendacaoAutomatica = "Que tal experimentar o 'Verdade ou Desafio Real' para apimentar a noite?",
                proximoJogoSugeridoId = "truth_or_dare_blueprint"
            ),
            dna = listOf(GameDNA.ROMANTICO, GameDNA.COOPERATIVO),
            internalDocumentation = """
                === DOCUMENTAÇÃO INTERNA: COMPACT TEMPLATE GAME ===
                
                1. REGRAS DE ECONOMIA:
                   - Cada resposta certa confere 150 moedas virtuais de cumplicidade e 25 XP para o casal.
                   - Desistências aplicam castigo do Mestre (-50 moedas).
                   
                2. INTEGRAÇÃO DE PLATAFORMA:
                   - Totalmente integrado ao Game Master AI para narração e interações de rodada.
                   - Conectado com o Experience Director AI para escalonamento automático de intensidade.
                   - Resiliente offline, funcionando inteiramente através de fallbacks locais sem APIs externas.
            """.trimIndent()
        )
    }
}
