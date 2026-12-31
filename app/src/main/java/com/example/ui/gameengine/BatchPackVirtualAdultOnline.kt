package com.example.ui.gameengine

import com.example.domain.DigitalMediaRequirement
import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem
import com.example.ui.gameengine.UniversalContentLibrary.createVirtualAdultDare
import com.example.ui.gameengine.UniversalContentLibrary.createVirtualAdultTruth

/**
 * SPRINT DEFINITIVO — CONSOLIDAÇÃO DA LIVRARIA E EXPERIÊNCIA ADULTA ONLINE
 *
 * Catálogo editorial interno "Adulto Virtual" (Níveis 4 e 5) desenvolvido especificamente
 * para partidas Online à distância entre adultos (18+) com consentimento digital individual.
 *
 * Diretrizes editoriais e de segurança:
 * - 100% compatível com partidas à distância (remoteCompatible = true, requiresPhysicalContact = false).
 * - Conteúdo adulto maduro, envolvente, sensual, romântico e ousado, SEM grafismo explícito.
 * - Interações que mencionam texto, áudio, foto, vídeo gravado ou chamada de vídeo ocorrem
 *   EXCLUSIVAMENTE em canais externos escolhidos pelos participantes e são bloqueadas por padrão
 *   (fail-closed) até autorização bilateral explícita.
 * - Ampla reserva puramente verbal (DigitalMediaRequirement.NONE) para garantir fluidez completa
 *   da partida mesmo quando todos os canais de mídia externa estiverem desativados.
 */
object BatchPackVirtualAdultOnline {

    val items: List<UniversalContentItem> = listOf(
        // =====================================================================
        // VERDADES ADULTAS VIRTUAIS — NÍVEL 4 (27 CARTAS)
        // =====================================================================

        createVirtualAdultTruth(
            id = "VA_TRUTH_401",
            text = "[PLAYER], que tipo de frase, apelido ou provocação verbal desperta sua imaginação mais rápido durante uma conversa à distância com [TARGET]?",
            level = 4,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Sedução", "Verbal", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_gatilho_verbal_seducao",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_402",
            text = "[PLAYER], qual memória de um momento marcante com [TARGET] ainda faz seu coração acelerar quando você está sozinho(a) antes de dormir?",
            level = 4,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Memória", "Conexão", "Romântico", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_memoria_noturna_desejo",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_403",
            text = "[PLAYER], o que [TARGET] faz de forma quase imperceptível — no jeito de falar, olhar ou sorrir — que mexe profundamente com você?",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Intimidade", "Atração", "Descoberta", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_detalhe_atracao_sutil",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_404",
            text = "[PLAYER], existe um clima, cenário ou trilha sonora perfeita que você imagina para a próxima noite especial quando reencontrar [TARGET]?",
            level = 4,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "Cenário", "Reencontro", "Romântico", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_cenario_reencontro",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_405",
            text = "[PLAYER], você prefere conduzir a tensão de uma noite intensa aos poucos ou ser surpreendido(a) pela iniciativa decidida de [TARGET]?",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Dinâmica", "Iniciativa", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_ritmo_iniciativa",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_406",
            text = "[PLAYER], qual elogio ousado você sempre quis ouvir de [TARGET] em voz baixa, mas ainda não teve coragem de pedir diretamente?",
            level = 4,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Elogio", "Voz", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_elogio_ousado_pedido",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_407",
            text = "[PLAYER], em que momento da semana a saudade física e emocional de [TARGET] bate mais forte e muda seu humor no mesmo instante?",
            level = 4,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Saudade", "Rotina", "Conexão", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_saudade_rotina",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_408",
            text = "[PLAYER], qual perfume, textura ou sensação térmica você associa imediatamente a um clima irresistível ao lado de [TARGET]?",
            level = 4,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Sensorial", "Perfume", "Clima", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_sensorial_aroma_textura",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_409",
            text = "[PLAYER], qual peça de roupa ou visual em [TARGET] faz você perder a concentração na hora, mesmo vendo apenas por uma tela?",
            level = 4,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Visual", "Provocação", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.OUSADIA,
            semanticGroup = "va_visual_perde_foco",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_410",
            text = "[PLAYER], o que mais faz você sentir segurança e liberdade para se abrir completamente em jogos mais ousados com [TARGET]?",
            level = 4,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Confiança", "Limites", "Cumplicidade", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_confianca_liberdade",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_411",
            text = "[PLAYER], já houve alguma conversa comum do dia a dia com [TARGET] em que sua mente fugiu para um pensamento bem mais quente sem você admitir?",
            level = 4,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Confissão", "Pensamento", "Desejo", "Remoto"),
            experienceFamily = ExperienceFamily.CONFISSOES,
            semanticGroup = "va_pensamento_distraido",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_412",
            text = "[PLAYER], se vocês pudessem desaparecer juntos por 48 horas num lugar sem relógio nem notificações, qual seria o primeiro plano da chegada?",
            level = 4,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "Fuga", "Refúgio", "Romântico", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_fuga_48h",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_413",
            text = "[PLAYER], que tipo de suspense ou provocação ao longo do dia funciona melhor com você antes de uma conversa reservada à noite?",
            level = 4,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Suspense", "Antecipação", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_antecipacao_diurna",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_414",
            text = "[PLAYER], qual parte do jogo de conquista você acha ainda mais envolvente quando existe distância física entre vocês?",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Conquista", "Distância", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_conquista_distancia",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_415",
            text = "[PLAYER], se [TARGET] fizesse uma surpresa totalmente fora da rotina no próximo encontro, que elemento não poderia faltar para te desarmar?",
            level = 4,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Surpresa", "Encontro", "Desejo", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_surpresa_encontro",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_416",
            text = "[PLAYER], qual personagem de filme, série ou livro combina com a energia sedutora que você adoraria interpretar em uma brincadeira com [TARGET]?",
            level = 4,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Personagem", "Roleplay", "Criatividade", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_personagem_seducao",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_417",
            text = "[PLAYER], qual limite pessoal você faz questão de manter sempre claro em interações à distância para que o clima continue leve e prazeroso?",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Limites", "Respeito", "Consentimento", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_limites_clareza",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_418",
            text = "[PLAYER], o que te deixa com mais frio na barriga: receber uma declaração intensa de surpresa ou decifrar uma pista provocante deixada por [TARGET]?",
            level = 4,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Dilema", "Pista", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_declaracao_ou_pista",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_419",
            text = "[PLAYER], qual gesto de cuidado depois de um momento de alta intensidade faz você se sentir ainda mais conectado(a) a [TARGET]?",
            level = 4,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Acolhimento", "Pós-clima", "Conexão", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_cuidado_pos_clima",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_420",
            text = "[PLAYER], se você pudesse escolher um superpoder sensorial para usar apenas hoje à noite à distância com [TARGET], qual escolheria e por quê?",
            level = 4,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Imaginação", "Sensorial", "Criatividade", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_superpoder_sensorial",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_421",
            text = "[PLAYER], qual foi a primeira vez em que você percebeu que a química com [TARGET] ia muito além de uma simpatia comum?",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Química", "Origem", "Memória", "Remoto"),
            experienceFamily = ExperienceFamily.MEMORIAS_PREFERENCIAS,
            semanticGroup = "va_descoberta_quimica",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_422",
            text = "[PLAYER], em uma conversa adulta bem afinada, o que pesa mais para você: ritmo lento cheio de mistério ou sinceridade direta sem rodeios?",
            level = 4,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Estilo", "Sinceridade", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_misterio_vs_direto",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_423",
            text = "[PLAYER], se [TARGET] pedisse hoje uma ideia ousada que vocês ainda não experimentaram no relacionamento, qual sugestão você colocaria na mesa?",
            level = 4,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Novidade", "Desejo", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_novidade_relacionamento",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_424",
            text = "[PLAYER], qual música você escolheria para tocar ao fundo enquanto conversa com [TARGET] em um clima totalmente reservado?",
            level = 4,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Música", "Atmosfera", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_trilha_clima_reservado",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_425",
            text = "[PLAYER], pelo canal de mensagens externo de vocês, qual foi a mensagem mais inesquecível que [TARGET] já te enviou e por que ela te marcou?",
            level = 4,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Mensagem", "Texto", "Memória", "Remoto"),
            experienceFamily = ExperienceFamily.MEMORIAS_PREFERENCIAS,
            semanticGroup = "va_mensagem_inesquecivel",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_426",
            text = "[PLAYER], que tipo de texto curto recebido fora de hora por mensagem externa faz você sorrir com malícia na mesma hora?",
            level = 4,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Texto", "Flerte", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_texto_fora_de_hora",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_427",
            text = "[PLAYER], o que na voz de [TARGET] em uma nota de áudio externa — o timbre, as pausas ou a risada baixa — mais te envolve?",
            level = 4,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Voz", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_timbre_voz_audio",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),

        // =====================================================================
        // VERDADES ADULTAS VIRTUAIS — NÍVEL 5 (27 CARTAS)
        // =====================================================================

        createVirtualAdultTruth(
            id = "VA_TRUTH_501",
            text = "[PLAYER], qual fantasia romântica ou sensual você nunca descreveu em detalhes para [TARGET], mas sente curiosidade real de explorar quando estiverem juntos?",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Fantasia", "Desejo", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_fantasia_nao_revelada",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_502",
            text = "[PLAYER], o que você imagina acontecendo nos primeiros dez minutos do reencontro de vocês depois de dias acumulando saudade?",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Reencontro", "Tensão", "Desejo", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_dez_minutos_reencontro",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_503",
            text = "[PLAYER], qual confissão ousada sobre o que [TARGET] desperta em você ainda faz seu rosto esquentar só de pensar em dizer em voz alta?",
            level = 5,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Confissão", "Ousado", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.CONFISSOES,
            semanticGroup = "va_confissao_rosto_quente",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_504",
            text = "[PLAYER], se [TARGET] pudesse assumir o comando criativo de um encontro inteiro do início ao fim, que tipo de clima você torceria para ele(a) escolher?",
            level = 5,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Comando", "Entrega", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_comando_criativo",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_505",
            text = "[PLAYER], qual é o segredo que mais aumenta sua entrega emocional e física com alguém — e em que momento você sentiu isso com [TARGET]?",
            level = 5,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Entrega", "Vínculo", "Profundo", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_segredo_entrega",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_506",
            text = "[PLAYER], em uma escala de jogo de sedução, qual provocação sutil de [TARGET] tem mais poder de quebrar sua postura controlada?",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Controle", "Provocação", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_quebra_postura",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_507",
            text = "[PLAYER], existe algum lugar inusitado — fora da rotina comum — onde você já imaginou viver um momento intenso e reservado com [TARGET]?",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Lugar", "Aventura", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.OUSADIA,
            semanticGroup = "va_lugar_inusitado",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_508",
            text = "[PLAYER], qual pensamento sobre [TARGET] já voltou várias vezes na sua cabeça esta semana sem que você desse nenhum sinal?",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Segredo", "Semana", "Desejo", "Remoto"),
            experienceFamily = ExperienceFamily.CONFISSOES,
            semanticGroup = "va_pensamento_recorrente",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_509",
            text = "[PLAYER], qual tipo de elogio sobre sua própria presença, charme ou intensidade você ama receber quando o clima entre vocês esquenta?",
            level = 5,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Autoestima", "Charme", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_elogio_charme_intenso",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_510",
            text = "[PLAYER], se vocês fossem escrever juntos o roteiro de uma cena digna de cinema romântico e intenso, como seria a abertura dessa cena?",
            level = 5,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "Roteiro", "Cinema", "Criatividade", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_roteiro_cena_cinema",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_511",
            text = "[PLAYER], qual detalhe da personalidade de [TARGET] se torna ainda mais magnético para você quando vocês entram num clima adulto?",
            level = 5,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Magnetismo", "Personalidade", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_magnetismo_personalidade",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_512",
            text = "[PLAYER], você prefere quando [TARGET] prolonga o mistério fazendo você imaginar cada passo ou quando diz claramente tudo o que pretende fazer?",
            level = 5,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Preferência", "Mistério", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_imaginar_vs_ouvir",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_513",
            text = "[PLAYER], qual experiência sensorial à distância — voz, imaginação guiada, ritmo da respiração ou narrativa — mexe mais fundo com você?",
            level = 5,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Sensorial", "Narrativa", "Imersão", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_canal_sensorial_favorito",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_514",
            text = "[PLAYER], que pedido secreto você guardaria como 'carta coringa' para cobrar de [TARGET] assim que estiverem no mesmo ambiente?",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Coringa", "Reencontro", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_carta_coringa_reencontro",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_515",
            text = "[PLAYER], qual é a maior diferença entre o jeito que o mundo vê você no dia a dia e o seu lado mais intenso reservado só para [TARGET]?",
            level = 5,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "LadoOculto", "Vulnerabilidade", "Conexão", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_lado_reservado",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_516",
            text = "[PLAYER], se [TARGET] entrasse em um jogo de interpretação fingindo que vocês acabaram de se conhecer num hotel elegante, como você puxaria conversa?",
            level = 5,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Hotel", "Roleplay", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_roleplay_hotel_abertura",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_517",
            text = "[PLAYER], o que você considera mais irresistível: a cumplicidade silenciosa antes do beijo ou a conversa provocante que leva até ele?",
            level = 5,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Tensão", "Cumplicidade", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_silencio_vs_conversa",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_518",
            text = "[PLAYER], qual promessa ousada para o próximo encontro você toparia fazer agora e cumprir sem voltar atrás?",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Promessa", "Ousado", "Compromisso", "Remoto"),
            experienceFamily = ExperienceFamily.OUSADIA,
            semanticGroup = "va_promessa_ousada",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_519",
            text = "[PLAYER], qual parte da sua imaginação sobre vocês dois você sente que [TARGET] ainda subestima completamente?",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Imaginação", "Surpresa", "Confissão", "Remoto"),
            experienceFamily = ExperienceFamily.CONFISSOES,
            semanticGroup = "va_imaginacao_subestimada",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_520",
            text = "[PLAYER], se vocês combinassem uma palavra-código secreta para avisar no meio de um dia comum que o clima está pegando fogo, qual palavra você escolheria?",
            level = 5,
            subfamily = "Surpresas Digitais",
            tags = listOf("AdultoVirtual", "Código", "Cumplicidade", "Jogo", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_palavra_codigo",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_521",
            text = "[PLAYER], o que faz uma noite à distância com [TARGET] deixar a sensação de que vocês estiveram realmente muito próximos?",
            level = 5,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Presença", "Distância", "Conexão", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_presenca_a_distancia",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_522",
            text = "[PLAYER], qual hábito ou ritual de preparação — luz baixa, música, banho relaxante ou perfume — deixa você instantaneamente no clima certo?",
            level = 5,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Ritual", "Ambiente", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_ritual_preparacao",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_523",
            text = "[PLAYER], se você pudesse ler apenas um pensamento secreto de [TARGET] exatamente neste segundo, sobre qual assunto você torceria para ele ser?",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Curiosidade", "Mente", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_ler_pensamento",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_524",
            text = "[PLAYER], que tipo de mensagem inesperada enviada por texto em um canal externo no meio da tarde mais desperta sua ansiedade boa pelo fim do dia?",
            level = 5,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Texto", "Antecipação", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_mensagem_meio_tarde",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_525",
            text = "[PLAYER], se [TARGET] escrevesse hoje um bilhete secreto por texto externo descrevendo um desejo para o reencontro, o que você mais gostaria de ler ali?",
            level = 5,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Bilhete", "Texto", "Desejo", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_bilhete_desejo_texto",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_526",
            text = "[PLAYER], qual frase você adoraria receber de [TARGET] em um áudio curto e sussurrado pelo canal externo na hora de ir dormir?",
            level = 5,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Sussurro", "Noite", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_audio_boa_noite_desejo",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultTruth(
            id = "VA_TRUTH_527",
            text = "[PLAYER], em um áudio externo mais íntimo, o que mais prende sua atenção: ouvir [TARGET] narrar uma cena passo a passo ou confessar a saudade sem filtros?",
            level = 5,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Narrativa", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_audio_narrativa_vs_saudade",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),

        // =====================================================================
        // DESAFIOS ADULTOS VIRTUAIS — NÍVEL 4 (30 CARTAS)
        // =====================================================================

        // --- Puramente Verbais / Sensoriais à distância (NONE: 18 cartas L4) ---
        createVirtualAdultDare(
            id = "VA_DARE_401",
            text = "[PLAYER], faça uma sedução verbal de 25 segundos para [TARGET], usando apenas o tom de voz e três elogios marcantes sem repetir nenhuma palavra-chave.",
            level = 4,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Sedução", "Verbal", "Voz", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_desafio_seducao_25s",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_402",
            text = "[PLAYER], descreva em detalhes cinematográficos o cenário perfeito do próximo encontro com [TARGET]: iluminação, música, clima e o primeiro gesto ao fechar a porta.",
            level = 4,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "Cenário", "Cinema", "Romântico", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_desafio_cenario_encontro",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_403",
            text = "[PLAYER], interprete por 30 segundos um(a) desconhecido(a) cheio(a) de mistério que acabou de cruzar com [TARGET] no lobby de um hotel e quer convencê-lo(a) a esticar a noite.",
            level = 4,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Roleplay", "Personagem", "Hotel", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_desafio_roleplay_lobby",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_404",
            text = "[PLAYER], diga a [TARGET] três desejos seus para o próximo reencontro em ordem crescente de ousadia — começando pelo carinho e terminando no suspense.",
            level = 4,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Desejos", "Escalada", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_desafio_tres_desejos",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_405",
            text = "[PLAYER], conduza uma mini-experiência sensorial verbal: peça a [TARGET] para fechar os olhos por 20 segundos enquanto você descreve o som, o cheiro e a temperatura de um encontro perfeito.",
            level = 4,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Sensorial", "Imersão", "Voz", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_desafio_imersao_20s",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_406",
            text = "[PLAYER], lance uma provocação elegante e bem-humorada desafiando [TARGET] a não sorrir enquanto você conta, bem devagar, por que ele(a) mexe tanto com você.",
            level = 4,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Provocação", "Charme", "Verbal", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_desafio_nao_sorrir",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_407",
            text = "[PLAYER], faça uma declaração direta e sem ironia para [TARGET] revelando o que você mais admira na presença e na entrega dele(a).",
            level = 4,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Declaração", "Conexão", "Profundo", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_desafio_declaracao_direta",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_408",
            text = "[PLAYER], crie um 'contrato de cumplicidade' verbal com três cláusulas divertidas e ousadas para serem cumpridas no próximo fim de semana com [TARGET].",
            level = 4,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "Contrato", "Cumplicidade", "Criatividade", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_desafio_contrato_cumplicidade",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_409",
            text = "[PLAYER], faça três perguntas rápidas de 'sim ou não' sobre preferências de clima e intimidade para [TARGET] e, no fim, dê seu palpite sobre qual delas mais o(a) entregou.",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Descoberta", "Perguntas", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_desafio_pingpong_intimidade",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_410",
            text = "[PLAYER], comece uma história romântica e provocante em três frases e passe a vez para [TARGET] continuar exatamente do ponto de maior suspense.",
            level = 4,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "História", "Suspense", "Criatividade", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_desafio_historia_dupla",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_411",
            text = "[PLAYER], escolha um apelido secreto e sedutor para chamar [TARGET] até o final desta partida — e teste o apelido agora em uma frase bem convincente.",
            level = 4,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Apelido", "Sedução", "Jogo", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_desafio_apelido_secreto",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_412",
            text = "[PLAYER], narre como se fosse o trailer de um filme de romance proibido o próximo encontro de vocês dois, com direito a título e frase de impacto final.",
            level = 4,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Trailer", "Interpretação", "Romance", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_desafio_trailer_romance",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_413",
            text = "[PLAYER], dê a [TARGET] duas pistas misteriosas sobre uma surpresa que você adoraria preparar para ele(a), deixando-o(a) tentar adivinhar sem revelar tudo.",
            level = 4,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Mistério", "Pistas", "Surpresa", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_desafio_pistas_surpresa",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_414",
            text = "[PLAYER], descreva o ritmo ideal de uma noite perfeita a dois dividindo-a em três atos: abertura, tensão e clímax emocional — sem pular nenhum detalhe do clima.",
            level = 4,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Ritmo", "Atos", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_desafio_tres_atos",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_415",
            text = "[PLAYER], escolha uma música que represente a química de vocês dois, diga o nome dela para [TARGET] e explique qual trecho mais combina com o que você sente hoje.",
            level = 4,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Música", "Química", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_desafio_musica_quimica",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_416",
            text = "[PLAYER], conte para [TARGET] uma qualidade dele(a) que te dá segurança e outra que te tira do sério de um jeito irresistível.",
            level = 4,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Contraste", "Conexão", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_desafio_seguranca_e_fogo",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_417",
            text = "[PLAYER], interprete um(a) apresentador(a) de rádio da madrugada dedicando uma mensagem reservada e cheia de segundas intenções elegantes para [TARGET].",
            level = 4,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Rádio", "Voz", "Roleplay", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_desafio_radio_madrugada",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_418",
            text = "[PLAYER], revele um desejo que você gostaria de riscar da sua lista com [TARGET] este ano e pergunte qual item ele(a) adicionaria logo abaixo.",
            level = 4,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Lista", "Desejo", "Cumplicidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_desafio_lista_desejos",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),

        // --- Interações Voluntárias por Canais Externos (L4: 4 TEXT, 3 AUDIO, 2 PHOTO, 1 VIDEO_RECORDED, 2 VIDEO_CALL) ---
        createVirtualAdultDare(
            id = "VA_DARE_419",
            text = "[PLAYER], se ambos estiverem à vontade, envie agora pelo canal externo de mensagens um flerte original e envolvente de duas linhas para [TARGET] guardar para mais tarde.",
            level = 4,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Texto", "Flerte", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_ext_texto_flerte_duas_linhas",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_420",
            text = "[PLAYER], pelo mensageiro externo escolhido por vocês, escreva uma 'carta-convite' misteriosa marcando um encontro imaginário com [TARGET] hoje à noite.",
            level = 4,
            subfamily = "Surpresas Digitais",
            tags = listOf("AdultoVirtual", "Texto", "Convite", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_ext_texto_convite_misterioso",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_421",
            text = "[PLAYER], envie para [TARGET] pelo canal externo uma sequência de exatamente três emojis que resumam sua intenção para o próximo reencontro — e deixe-o(a) decifrar.",
            level = 4,
            subfamily = "Surpresas Digitais",
            tags = listOf("AdultoVirtual", "Texto", "Emojis", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_ext_texto_tres_emojis",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_422",
            text = "[PLAYER], mande pelo canal externo uma frase curta em estilo poético e ousado sobre o que a saudade de [TARGET] faz com a sua imaginação.",
            level = 4,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Texto", "Poesia", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_ext_texto_poetico_saudade",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_423",
            text = "[PLAYER], com consentimento mútuo, grave e envie pelo canal externo uma nota de voz de 15 segundos descrevendo em tom baixo o primeiro abraço e o clima do próximo encontro com [TARGET].",
            level = 4,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Voz", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_ext_audio_primeiro_abraco",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_424",
            text = "[PLAYER], envie pelo canal externo um áudio curto sussurrando o nome de [TARGET] seguido de um elogio irresistível que você nunca disse antes.",
            level = 4,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Sussurro", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_ext_audio_sussurro_nome",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_425",
            text = "[PLAYER], mande pelo canal externo um áudio de até 20 segundos narrando como seria uma dança lenta e colada com [TARGET] numa sala à meia-luz.",
            level = 4,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Dança", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_ext_audio_danca_meialuz",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_426",
            text = "[PLAYER], se ambos autorizarem, envie pelo canal externo uma fotografia voluntária e criativa — dentro dos seus limites — mostrando apenas um detalhe do seu visual ou ambiente que represente o clima desta noite.",
            level = 4,
            subfamily = "Interações Voluntárias por Fotografia",
            tags = listOf("AdultoVirtual", "Foto", "Detalhe", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_ext_foto_detalhe_clima",
            mediaRequirement = DigitalMediaRequirement.PHOTO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_427",
            text = "[PLAYER], de forma totalmente voluntária pelo canal externo, compartilhe com [TARGET] uma foto artística de meia-luz ou silhueta que transmita saudade e charme sem precisar mostrar demais.",
            level = 4,
            subfamily = "Interações Voluntárias por Fotografia",
            tags = listOf("AdultoVirtual", "Foto", "Silhueta", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_ext_foto_silhueta_meialuz",
            mediaRequirement = DigitalMediaRequirement.PHOTO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_428",
            text = "[PLAYER], se ambos concordarem, grave um vídeo curto de 10 segundos no canal externo olhando para a câmera com um sorriso provocante e enviando uma mensagem enigmática para [TARGET].",
            level = 4,
            subfamily = "Interações Voluntárias por Vídeo",
            tags = listOf("AdultoVirtual", "Vídeo", "Olhar", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_ext_video_sorriso_enigma",
            mediaRequirement = DigitalMediaRequirement.VIDEO_RECORDED
        ),
        createVirtualAdultDare(
            id = "VA_DARE_429",
            text = "[PLAYER], se vocês estiverem em chamada de vídeo externa por escolha mútua, sustente o olhar para [TARGET] por 15 segundos em silêncio e depois diga em uma frase o que passou pela sua cabeça.",
            level = 4,
            subfamily = "Interações Voluntárias por Chamada de Vídeo",
            tags = listOf("AdultoVirtual", "ChamadaVideo", "Olhar", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_ext_videocall_olhar_15s",
            mediaRequirement = DigitalMediaRequirement.VIDEO_CALL,
            requiresSymmetricMedia = true
        ),
        createVirtualAdultDare(
            id = "VA_DARE_430",
            text = "[PLAYER], na chamada de vídeo externa de vocês, faça um brinde olhando nos olhos de [TARGET] e dedique uma promessa romântica e provocante para o próximo encontro.",
            level = 4,
            subfamily = "Interações Voluntárias por Chamada de Vídeo",
            tags = listOf("AdultoVirtual", "ChamadaVideo", "Brinde", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_ext_videocall_brinde_promessa",
            mediaRequirement = DigitalMediaRequirement.VIDEO_CALL,
            requiresSymmetricMedia = true
        ),

        // =====================================================================
        // DESAFIOS ADULTOS VIRTUAIS — NÍVEL 5 (30 CARTAS)
        // =====================================================================

        // --- Puramente Verbais / Sensoriais à distância (NONE: 18 cartas L5) ---
        createVirtualAdultDare(
            id = "VA_DARE_501",
            text = "[PLAYER], faça uma provocação verbal lenta e confiante de 30 segundos contando a [TARGET] o que você gostaria de fazer para deixá-lo(a) completamente sem fôlego no próximo encontro.",
            level = 5,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Sedução", "Intenso", "Verbal", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_seducao_sem_folego",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_502",
            text = "[PLAYER], narre em segunda pessoa para [TARGET] uma fantasia elegante e envolvente de reencontro, focando na antecipação, na respiração e na cumplicidade entre vocês.",
            level = 5,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Narrativa", "Fantasia", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_l5_narrativa_segunda_pessoa",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_503",
            text = "[PLAYER], assuma o papel de 'diretor(a) da noite' por um minuto e dê a [TARGET] o roteiro completo de como ele(a) deverá te receber quando abrirem a porta no próximo encontro.",
            level = 5,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Direção", "Roleplay", "Ousado", "Remoto"),
            experienceFamily = ExperienceFamily.OUSADIA,
            semanticGroup = "va_l5_diretor_da_noite",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_504",
            text = "[PLAYER], escolha três palavras intensas que definam o desejo que você sente por [TARGET] hoje e construa com elas um convite impossível de recusar.",
            level = 5,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Palavras", "Convite", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_tres_palavras_convite",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_505",
            text = "[PLAYER], faça uma confissão sem rodeios a [TARGET]: conte qual parte do clima íntimo entre vocês você sente mais falta quando estão separados.",
            level = 5,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "Confissão", "Saudade", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_l5_falta_intimidade",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_506",
            text = "[PLAYER], crie um 'menu de desejos' verbal com três opções — uma romântica, uma misteriosa e uma ousada — e deixe [TARGET] escolher qual ficará reservada para a próxima vez.",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Menu", "Escolha", "Desejo", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_l5_menu_de_desejos",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_507",
            text = "[PLAYER], conduza um exercício de imaginação guiada de 30 segundos: descreva passo a passo um encontro sob luz baixa com [TARGET], sem usar clichês.",
            level = 5,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Imaginação", "LuzBaixa", "Sensorial", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_l5_imaginacao_guiada",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_508",
            text = "[PLAYER], encene um diálogo improvisado de 30 segundos como se você e [TARGET] fossem dois rivais apaixonados que finalmente admitiram a atração num elevador parado.",
            level = 5,
            subfamily = "Interpretação de Personagens",
            tags = listOf("AdultoVirtual", "Elevador", "Roleplay", "Tensão", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_l5_roleplay_elevador",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_509",
            text = "[PLAYER], dê a [TARGET] uma missão secreta elegante para cumprir antes do próximo encontro de vocês — algo que alimente a expectativa ao longo da semana.",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Missão", "Expectativa", "Provocação", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_l5_missao_semana",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_510",
            text = "[PLAYER], revele a [TARGET] em tom calmo e profundo o que faz você se sentir verdadeiramente desejado(a) e conectado(a) durante um momento de intimidade.",
            level = 5,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Conexão", "Desejado", "Profundo", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_l5_sentir_desejado",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_511",
            text = "[PLAYER], faça uma contagem regressiva de 5 até 1 dizendo, a cada número, um detalhe sobre [TARGET] que acelera seus pensamentos — deixando o mais intenso para o número 1.",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Contagem", "Escalada", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_contagem_cinco_detalhes",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_512",
            text = "[PLAYER], proponha agora uma 'regra de ouro' para a próxima noite especial de vocês dois e convença [TARGET] em 20 segundos a assinar esse acordo verbal.",
            level = 5,
            subfamily = "Revelação de Desejos",
            tags = listOf("AdultoVirtual", "Acordo", "Ousado", "Cumplicidade", "Remoto"),
            experienceFamily = ExperienceFamily.OUSADIA,
            semanticGroup = "va_l5_regra_de_ouro",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_513",
            text = "[PLAYER], improvise uma carta falada para o 'eu do futuro' de [TARGET], contando exatamente o que ele(a) vai sentir quando vocês finalmente matarem a saudade.",
            level = 5,
            subfamily = "Criatividade Romântica",
            tags = listOf("AdultoVirtual", "Carta", "Futuro", "Romântico", "Remoto"),
            experienceFamily = ExperienceFamily.ROMANCE_CUMPLICIDADE,
            semanticGroup = "va_l5_carta_futuro_saudade",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_514",
            text = "[PLAYER], crie um código de três sinais sutis que vocês poderão usar em público no próximo encontro para avisar um ao outro que está na hora de irem embora juntos.",
            level = 5,
            subfamily = "Provocação",
            tags = listOf("AdultoVirtual", "Sinais", "Público", "Cumplicidade", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_l5_sinais_em_publico",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_515",
            text = "[PLAYER], descreva sem pressa o ambiente perfeito para uma conversa proibida à meia-noite com [TARGET] e faça a primeira pergunta que abriria essa conversa.",
            level = 5,
            subfamily = "Descobertas sobre Intimidade",
            tags = listOf("AdultoVirtual", "MeiaNoite", "Diálogo", "Intimidade", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_l5_conversa_meia_noite",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_516",
            text = "[PLAYER], elogie três contrastes fascinantes de [TARGET] — por exemplo, doçura e ousadia — mostrando o quanto você presta atenção em cada camada dele(a).",
            level = 5,
            subfamily = "Conexão Emocional Intensa",
            tags = listOf("AdultoVirtual", "Camadas", "Elogio", "Conexão", "Remoto"),
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "va_l5_tres_contrastes",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_517",
            text = "[PLAYER], desafie [TARGET] em um duelo verbal de sedução: cada um tem uma única frase de impacto para deixar o outro sem resposta — você começa agora.",
            level = 5,
            subfamily = "Sedução Verbal",
            tags = listOf("AdultoVirtual", "Duelo", "Frase", "Sedução", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_duelo_seducao",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),
        createVirtualAdultDare(
            id = "VA_DARE_518",
            text = "[PLAYER], encerre os olhos por 10 segundos, respire fundo e descreva para [TARGET] a primeira sensação que você quer viver assim que estiverem frente a frente.",
            level = 5,
            subfamily = "Experiências Sensoriais à Distância",
            tags = listOf("AdultoVirtual", "Respiração", "Sensação", "Presença", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_l5_primeira_sensacao",
            mediaRequirement = DigitalMediaRequirement.NONE
        ),

        // --- Interações Voluntárias por Canais Externos (L5: 4 TEXT, 3 AUDIO, 2 PHOTO, 2 VIDEO_RECORDED, 1 VIDEO_CALL) ---
        createVirtualAdultDare(
            id = "VA_DARE_519",
            text = "[PLAYER], pelo canal de mensagens externo de vocês, escreva um microconto sensual e elegante de até cinco linhas protagonizado por você e [TARGET].",
            level = 5,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Texto", "Microconto", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.CRIATIVIDADE,
            semanticGroup = "va_l5_ext_texto_microconto",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_520",
            text = "[PLAYER], envie agora pelo canal externo um 'vale-desejo' por escrito para [TARGET] resgatar no próximo encontro, com título criativo e prazo de validade.",
            level = 5,
            subfamily = "Surpresas Digitais",
            tags = listOf("AdultoVirtual", "Texto", "ValeDesejo", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.ESTRATEGIA_SURPRESA,
            semanticGroup = "va_l5_ext_texto_vale_desejo",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_521",
            text = "[PLAYER], mande por mensagem externa uma confissão intensa que você quer que [TARGET] releia antes de dormir hoje à noite.",
            level = 5,
            subfamily = "Interações Voluntárias por Texto",
            tags = listOf("AdultoVirtual", "Texto", "Confissão", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_l5_ext_texto_confissao_noite",
            mediaRequirement = DigitalMediaRequirement.TEXT
        ),
        createVirtualAdultDare(
            id = "VA_DARE_522",
            text = "[PLAYER], inicie pelo canal externo um jogo de duas mensagens alternadas com [TARGET]: envie a primeira frase de um encontro cheio de química e aguarde a resposta dele(a).",
            level = 5,
            subfamily = "Surpresas Digitais",
            tags = listOf("AdultoVirtual", "Texto", "Alternado", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_ext_texto_historia_alternada",
            mediaRequirement = DigitalMediaRequirement.TEXT,
            requiresSymmetricMedia = true
        ),
        createVirtualAdultDare(
            id = "VA_DARE_523",
            text = "[PLAYER], se ambos autorizarem, envie pelo canal externo uma nota de voz de 20 segundos em tom íntimo e pausado contando uma fantasia que você quer realizar com [TARGET].",
            level = 5,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Fantasia", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_l5_ext_audio_fantasia_voz",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_524",
            text = "[PLAYER], grave pelo canal externo um áudio curto provocando [TARGET] com um convite irresistível para o próximo fim de semana, encerrando com uma pausa cheia de mistério.",
            level = 5,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Convite", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_ext_audio_convite_misterio",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_525",
            text = "[PLAYER], mande pelo canal externo um áudio de até 25 segundos guiando [TARGET] a imaginar um momento inesquecível entre vocês dois, usando apenas voz calma e intenção.",
            level = 5,
            subfamily = "Interações Voluntárias por Áudio",
            tags = listOf("AdultoVirtual", "Áudio", "Sensorial", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.EXPERIENCIAS_SENSORIAIS,
            semanticGroup = "va_l5_ext_audio_guia_sensorial",
            mediaRequirement = DigitalMediaRequirement.AUDIO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_526",
            text = "[PLAYER], de maneira estritamente voluntária e dentro dos seus limites, envie pelo canal externo uma foto sugestiva e elegante que deixe [TARGET] contando as horas para o reencontro.",
            level = 5,
            subfamily = "Interações Voluntárias por Fotografia",
            tags = listOf("AdultoVirtual", "Foto", "Elegante", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_ext_foto_elegante_reencontro",
            mediaRequirement = DigitalMediaRequirement.PHOTO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_527",
            text = "[PLAYER], se ambos estiverem confortáveis, envie pelo canal externo uma foto criativa do seu olhar ou sorriso acompanhada de uma legenda ousada só para [TARGET].",
            level = 5,
            subfamily = "Interações Voluntárias por Fotografia",
            tags = listOf("AdultoVirtual", "Foto", "Olhar", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.OUSADIA,
            semanticGroup = "va_l5_ext_foto_olhar_legenda",
            mediaRequirement = DigitalMediaRequirement.PHOTO
        ),
        createVirtualAdultDare(
            id = "VA_DARE_528",
            text = "[PLAYER], se ambos concordarem, envie pelo canal externo um vídeo breve de 10 segundos sussurrando para a câmera uma promessa reservada que só [TARGET] vai entender.",
            level = 5,
            subfamily = "Interações Voluntárias por Vídeo",
            tags = listOf("AdultoVirtual", "Vídeo", "Promessa", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
            semanticGroup = "va_l5_ext_video_promessa_sussurro",
            mediaRequirement = DigitalMediaRequirement.VIDEO_RECORDED
        ),
        createVirtualAdultDare(
            id = "VA_DARE_529",
            text = "[PLAYER], de forma totalmente voluntária pelo canal externo, grave um vídeo rápido mostrando o clima da sua noite e mandando um olhar desafiador para [TARGET].",
            level = 5,
            subfamily = "Interações Voluntárias por Vídeo",
            tags = listOf("AdultoVirtual", "Vídeo", "Clima", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_ext_video_clima_noite",
            mediaRequirement = DigitalMediaRequirement.VIDEO_RECORDED
        ),
        createVirtualAdultDare(
            id = "VA_DARE_530",
            text = "[PLAYER], se ambos escolheram estar em chamada de vídeo externa, faça uma cena rápida de sedução verbal olhando diretamente para [TARGET] por 20 segundos sem desviar o olhar.",
            level = 5,
            subfamily = "Interações Voluntárias por Chamada de Vídeo",
            tags = listOf("AdultoVirtual", "ChamadaVideo", "Sedução", "CanalExterno", "Remoto"),
            experienceFamily = ExperienceFamily.SEDUCAO,
            semanticGroup = "va_l5_ext_videocall_seducao_20s",
            mediaRequirement = DigitalMediaRequirement.VIDEO_CALL,
            requiresSymmetricMedia = true
        )
    )
}
