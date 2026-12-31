package com.example.ui.gameengine

/**
 * SPRINT 9.0 / RECONSTRUÇÃO EDITORIAL — MINI DESAFIOS (BIBLIOTECA AMPLIADA: 78 DESAFIOS)
 * Desafios rápidos de apenas uma rodada, independentes do banco principal,
 * com suporte a anti-repetição de categoria/grupo semântico e compatibilidade remota.
 */
data class MiniChallenge(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val durationSeconds: Int = 30,
    val xpReward: Int = 50,
    val category: String = "Rápido",
    val remoteCompatible: Boolean = true,
    val requiresPhysicalContact: Boolean = false,
    val semanticGroup: String = "mc_general"
)

object MiniChallengeLibrary {
    val challenges = listOf(
        // ==================== 12 ORIGINAIS PRESERVADOS ====================
        MiniChallenge("mc_blink", "Duelo de Piscadelas", "👀 Quem piscar primeiro perde!", "👀", 30, 40, "Competitivo", true, false, "mc_eye_duel"),
        MiniChallenge("mc_laugh", "Desafio do Riso", "😂 Quem fizer o outro rir primeiro vence!", "😂", 40, 50, "Humor", true, false, "mc_laugh_duel"),
        MiniChallenge("mc_silence", "Silêncio Absoluto", "🤫 Fiquem 30 segundos em silêncio olhando um para o outro.", "🤫", 30, 40, "Casal", true, false, "mc_silence"),
        MiniChallenge("mc_jokenpo", "Jokenpô Rápido", "✋ Pedra, Papel e Tesoura! Quem perder cumpre um microrritual.", "✋", 15, 30, "Competitivo", true, false, "mc_hand_game"),
        MiniChallenge("mc_par_impar", "Par ou Ímpar", "🎲 Quem ganhar escolhe uma prenda leve para o outro.", "🎲", 15, 30, "Competitivo", true, false, "mc_number_luck"),
        MiniChallenge("mc_coin", "Cara ou Coroa", "🪙 Sorteie na moeda virtual! Cara dá +30 XP, Coroa cumpre desafio.", "🪙", 15, 35, "Rápido", true, false, "mc_coin_luck"),
        MiniChallenge("mc_stare", "Duelo de Olhares", "👁 Sustentem o olho no olho sem desviar o olhar por 20 segundos.", "👁", 20, 45, "Casal", true, false, "mc_eye_duel"),
        MiniChallenge("mc_count10", "Contagem Cega", "⏱ Conte exatamente 10 segundos mentalmente de olhos fechados e diga 'Já!'.", "⏱", 15, 40, "Habilidade", true, false, "mc_time_sense"),
        MiniChallenge("mc_no_no", "Proibido Dizer 'Não'", "🤐 Não fale a palavra 'não' durante a próxima rodada inteira!", "🤐", 60, 60, "Regra", true, false, "mc_forbidden_word"),
        MiniChallenge("mc_point", "Apontamento Coletivo", "🎯 Aponte para alguém ao mesmo tempo no 3, 2, 1! Quem receber mais apontamentos perde.", "🎯", 15, 40, "Social", true, false, "mc_group_vote"),
        MiniChallenge("mc_statue", "Estátua Humana", "💃 Fiquem totalmente imóveis na posição atual por 20 segundos sem mexer um músculo.", "💃", 20, 45, "Físico Leve", true, false, "mc_freeze"),
        MiniChallenge("mc_secret_shake", "Aperto de Mão Secreto", "🤝 Inventem um aperto de mão secreto de 3 movimentos em 15 segundos.", "🤝", 20, 50, "Social", false, true, "mc_handshake"),

        // ==================== 66 NOVOS MINI-DESAFIOS EDITORIAIS ====================
        // RÁPIDO & VELOCIDADE
        MiniChallenge("mc_5fruits", "5 Frutas em 7s", "🍓 Cite 5 frutas que não sejam banana, maçã ou laranja em 7 segundos!", "🍓", 10, 35, "Rápido", true, false, "mc_speed_list"),
        MiniChallenge("mc_5countries", "Passaporte Relâmpago", "🌍 Diga 5 países com a mesma letra inicial em 10 segundos!", "🌍", 15, 45, "Rápido", true, false, "mc_speed_list"),
        MiniChallenge("mc_alphabet_back", "Alfabeto Reverso", "🔤 Diga as letras de M até A de trás para frente sem errar!", "🔤", 20, 50, "Habilidade", true, false, "mc_word_skill"),
        MiniChallenge("mc_three_colors", "Caça às Cores", "🎨 Aponte 3 objetos azuis ao seu redor em menos de 8 segundos!", "🎨", 10, 35, "Rápido", true, false, "mc_env_scan"),
        MiniChallenge("mc_rhymes_5", "Rima Turbinada", "🎤 Diga 5 palavras que rimam com 'paixão' em 10 segundos!", "🎤", 15, 40, "Criativo", true, false, "mc_rhyme"),
        MiniChallenge("mc_reverse_name", "Nome Invertido", "🔄 Fale o nome completo do outro jogador de trás para frente em 15 segundos.", "🔄", 15, 45, "Habilidade", true, false, "mc_word_skill"),
        MiniChallenge("mc_tongue_twister", "Trava-Língua Express", "👅 Repita 'três pratos de trigo para três tigres tristes' 3 vezes rápido!", "👅", 15, 45, "Habilidade", true, false, "mc_speech_skill"),
        MiniChallenge("mc_word_chain", "Corrente de Palavras", "⛓️ Alternem palavras onde cada uma começa com a última letra da anterior por 20s!", "⛓️", 20, 50, "Competitivo", true, false, "mc_word_chain"),
        MiniChallenge("mc_no_vowels", "Sem Usar 'Sim'", "🚫 Responda 4 perguntas rápidas sem poder dizer 'sim', 'não' nem 'talvez'.", "🚫", 25, 55, "Regra", true, false, "mc_forbidden_word"),
        MiniChallenge("mc_count20_pair", "Contagem Sincronizada", "🔢 Tentem contar juntos de 1 a 10 sem combinar quem fala o próximo número!", "🔢", 25, 50, "Social", true, false, "mc_sync_count"),

        // CRIATIVO & IMPROVISO
        MiniChallenge("mc_movie_pitch", "Sinopse em 15s", "🎬 Crie a sinopse de um filme estrelado pela mesa em apenas 15 segundos.", "🎬", 20, 45, "Criativo", true, false, "mc_storytelling"),
        MiniChallenge("mc_commercial", "Comercial Relâmpago", "📺 Venda uma caneta ou copo como se fosse a invenção do século em 20s!", "📺", 20, 50, "Improviso", true, false, "mc_improv_pitch"),
        MiniChallenge("mc_headline", "Manchete do Dia", "📰 Invente a capa de jornal perfeita para resumir o encontro de hoje.", "📰", 20, 40, "Criativo", true, false, "mc_headline"),
        MiniChallenge("mc_superpower", "Superpoder Absurdo", "🦸 Invente um superpoder completamente inútil e defenda por que ele é genial.", "🦸", 25, 45, "Humor", true, false, "mc_comedy_improv"),
        MiniChallenge("mc_cocktail_name", "Drink da Casa", "🍹 Invente um nome chique e 3 ingredientes secretos para um drink oficial da noite.", "🍹", 20, 40, "Criativo", true, false, "mc_naming"),
        MiniChallenge("mc_villain_laugh", "Risada de Vilão", "😈 Faça sua melhor risada dramática de vilão de cinema por 5 segundos.", "😈", 10, 35, "Humor", true, false, "mc_acting"),
        MiniChallenge("mc_slow_mo", "Cena em Câmera Lenta", "🎥 Pegue um objeto e beba um gole d'água em câmera lenta dramática por 15s.", "🎥", 20, 40, "Improviso", true, false, "mc_physical_comedy"),
        MiniChallenge("mc_news_anchor", "Plantão Urgente", "🎙️ Narre o que está acontecendo na sala como âncora de telejornal sério.", "🎙️", 25, 50, "Improviso", true, false, "mc_acting"),
        MiniChallenge("mc_alien_explain", "Explicando para um ET", "👽 Explique o que é um celular em 15 segundos como se falasse com um alienígena.", "👽", 20, 45, "Criativo", true, false, "mc_comedy_improv"),
        MiniChallenge("mc_weather_mood", "Previsão do Clima", "☀️ Faça a previsão do tempo do astral desta partida em 15 segundos.", "☀️", 20, 40, "Criativo", true, false, "mc_improv_pitch"),

        // MUSICAL & RITMO
        MiniChallenge("mc_hum_song", "Adivinhe no Hum-Hum", "🎵 Cantarole uma música famosa de boca fechada até alguém acertar em 20s!", "🎵", 25, 50, "Musical", true, false, "mc_music_guess"),
        MiniChallenge("mc_drum_beat", "Batucada Secreta", "🥁 Faça o ritmo de um hit famoso batendo palmas até adivinharem.", "🥁", 20, 45, "Musical", true, false, "mc_music_guess"),
        MiniChallenge("mc_lyric_finish", "Complete a Letra", "🎶 O outro canta um verso famoso e você precisa continuar os próximos 5 segundos!", "🎶", 20, 45, "Musical", true, false, "mc_singing"),
        MiniChallenge("mc_opera_msg", "Ópera Instantânea", "🎼 Cante em estilo ópera a frase 'eu amo ganhar esse jogo' com emoção!", "🎼", 15, 45, "Musical", true, false, "mc_singing"),
        MiniChallenge("mc_soundtrack", "Trilha da Cena", "🎧 Em 10 segundos, diga qual música tocaria agora se isso fosse um filme.", "🎧", 15, 35, "Musical", true, false, "mc_music_pick"),
        MiniChallenge("mc_one_word_song", "Música por Palavra", "🎹 Alguém fala uma palavra ('amor', 'noite', 'festa') e você canta um trecho que a tenha!", "🎹", 15, 45, "Musical", true, false, "mc_singing"),
        MiniChallenge("mc_air_guitar", "Solo Invisível", "🎸 Faça um solo de guitarra ou bateria invisível de 10 segundos com cara de rockstar!", "🎸", 15, 40, "Musical", true, false, "mc_physical_comedy"),
        MiniChallenge("mc_whistle_tune", "Assobio Misterioso", "😗 Assobie (ou batuce) a abertura de uma série ou desenho clássico em 15s.", "😗", 20, 40, "Musical", true, false, "mc_music_guess"),

        // COMPETITIVO & TELEPATIA
        MiniChallenge("mc_same_word", "Telepatia 3-2-1", "🧠 No 3, 2, 1, digam uma comida favorita ao mesmo tempo. Se bater, +60 XP!", "🧠", 15, 60, "Competitivo", true, false, "mc_telepathy"),
        MiniChallenge("mc_same_city", "Destino Sincronizado", "✈️ No 3, 2, 1, falem um lugar de viagem ao mesmo tempo!", "✈️", 15, 55, "Competitivo", true, false, "mc_telepathy"),
        MiniChallenge("mc_rock_3", "Melhor de 3 Jokenpô", "✌️ Jokenpô melhor de 3! Quem vencer escolhe a próxima categoria.", "✌️", 25, 50, "Competitivo", true, false, "mc_hand_game"),
        MiniChallenge("mc_odds_1_5", "Número Secreto 1 a 5", "🎯 Escolham um número de 1 a 5 no 3, 2, 1. Se for igual, brindem juntos!", "🎯", 15, 45, "Competitivo", true, false, "mc_number_luck"),
        MiniChallenge("mc_last_letter", "Batalha de Categorias", "⚡ Alternem nomes de filmes sem repetir — quem travar por 4 segundos perde!", "⚡", 30, 55, "Competitivo", true, false, "mc_word_chain"),
        MiniChallenge("mc_memory_5", "Memória Relâmpago", "🧩 Ouça 5 palavras ditas pelo outro e repita na ordem exata após 5 segundos.", "🧩", 20, 55, "Memória", true, false, "mc_memory"),
        MiniChallenge("mc_guess_age_song", "Adivinhe o Ano", "📅 Tente acertar qual foi o melhor ano da vida do outro jogador em 2 tentativas!", "📅", 20, 40, "Memória", true, false, "mc_guessing"),
        MiniChallenge("mc_truth_lie", "1 Verdade e 1 Mentira", "🕵️ Fale uma verdade e uma mentira rápida; o outro tem 10s para decifrar!", "🕵️", 25, 50, "Competitivo", true, false, "mc_bluff"),
        MiniChallenge("mc_balance", "Equilíbrio de Flamingo", "🦩 Fique equilibrado(a) em um pé só por 15 segundos de braços abertos!", "🦩", 20, 45, "Físico Leve", true, false, "mc_balance"),
        MiniChallenge("mc_thumb_war", "Guerra de Polegares", "👍 Disputa relâmpago de guerra de polegares de 15 segundos!", "👍", 20, 45, "Competitivo", false, true, "mc_thumb_war"),

        // REMOTO & DIGITAL NATIVOS
        MiniChallenge("mc_emoji_movie", "Filme em 3 Emojis", "📱 Envie 3 emojis no chat representando um filme até o outro acertar!", "📱", 25, 50, "Remoto", true, false, "mc_emoji_puzzle"),
        MiniChallenge("mc_emoji_mood", "Resumo em Emojis", "😎 Descreva seu dia inteiro usando exatamente 4 emojis sem texto.", "😎", 20, 40, "Remoto", true, false, "mc_emoji_puzzle"),
        MiniChallenge("mc_fast_typing", "Corrida de Digitação", "⌨️ Quem digitar no chat uma frase de 6 palavras sem erros primeiro vence!", "⌨️", 15, 50, "Remoto", true, false, "mc_digital_speed"),
        MiniChallenge("mc_voice_whisper", "Áudio Misterioso", "🎧 Mande um áudio de 5 segundos dizendo um elogio com voz de locutor de suspense.", "🎧", 20, 45, "Remoto", true, false, "mc_voice_note"),
        MiniChallenge("mc_battery_bet", "Duelo de Bateria", "🔋 Quem estiver com menos porcentagem de bateria no celular agora ganha +40 XP de consolo!", "🔋", 10, 40, "Remoto", true, false, "mc_phone_check"),
        MiniChallenge("mc_last_emoji", "Último Emoji Recente", "😂 Revele o 3º emoji mais recente do seu teclado e explique quando usou!", "😂", 20, 40, "Remoto", true, false, "mc_digital_reveal"),
        MiniChallenge("mc_gif_battle", "Reação Perfeita", "📲 Escolha um meme ou figurinha que descreva sua reação ao ganhar o jogo.", "📲", 20, 40, "Remoto", true, false, "mc_digital_reveal"),
        MiniChallenge("mc_link_swap", "Troca de Recomendação", "🔗 Recomende uma série, vídeo ou música excelente em 10 segundos.", "🔗", 15, 35, "Remoto", true, false, "mc_recommendation"),

        // SOCIAL & FESTA
        MiniChallenge("mc_toast_fast", "Brinde em 5 Palavras", "🥂 Crie um brinde memorável usando exatamente 5 palavras!", "🥂", 15, 40, "Social", true, false, "mc_toast"),
        MiniChallenge("mc_compliment_chain", "Elogio em 5 Segundos", "✨ Faça um elogio sincero e inesperado para o jogador à sua escolha em 5s!", "✨", 10, 40, "Social", true, false, "mc_praise"),
        MiniChallenge("mc_accent_10s", "Sotaque Express", "🗣️ Fale uma frase qualquer num sotaque diferente escolhido pela mesa!", "🗣️", 15, 45, "Social", true, false, "mc_accent"),
        MiniChallenge("mc_mime_job", "Mímica de Profissão", "💼 Faça mímica de uma profissão por 15 segundos sem som até acertarem.", "💼", 20, 45, "Social", true, false, "mc_mime"),
        MiniChallenge("mc_most_likely", "Quem Mais Combina", "👉 No 3, 2, 1, apontem quem tem mais chance de ficar famoso(a) sem querer!", "👉", 15, 40, "Social", true, false, "mc_group_vote"),
        MiniChallenge("mc_pose_magazine", "Capa de Revista", "📸 Faça sua melhor pose de capa de revista e segure por 5 segundos!", "📸", 10, 35, "Social", true, false, "mc_pose"),
        MiniChallenge("mc_nick_round", "Apelido Relâmpago", "🏷️ Crie um apelido épico de super-herói para o próximo jogador!", "🏷️", 15, 40, "Social", true, false, "mc_naming"),
        MiniChallenge("mc_claps_sync", "Palma Sincronizada", "👏 Contem até 3 e deem uma única palma perfeitamente ao mesmo tempo!", "👏", 10, 35, "Social", true, false, "mc_sync_action"),
        MiniChallenge("mc_three_facts", "3 Fatos em 12s", "⚡ Fale 3 curiosidades verdadeiras sobre você em menos de 12 segundos!", "⚡", 15, 45, "Social", true, false, "mc_speed_facts"),
        MiniChallenge("mc_oscar_5s", "Agradecimento Relâmpago", "🏆 Faça um discurso de agradecimento do Oscar de 10 segundos para a mesa!", "🏆", 15, 45, "Social", true, false, "mc_acting"),

        // CASAL, CONEXÃO & QUÍMICA
        MiniChallenge("mc_3_things_love", "3 Detalhes em 15s", "❤️ Diga 3 detalhes que você ama no seu par em menos de 15 segundos!", "❤️", 15, 50, "Casal", true, false, "mc_praise"),
        MiniChallenge("mc_breathe_sync", "Respiração em Sintonia", "🌬️ Respirem fundo sincronizados 3 vezes seguidas olhando um para o outro.", "🌬️", 20, 45, "Casal", true, false, "mc_breath_sync"),
        MiniChallenge("mc_first_word", "Primeira Palavra", "💭 Diga sem pensar a primeira palavra que define o olhar do seu par hoje.", "💭", 10, 40, "Casal", true, false, "mc_first_thought"),
        MiniChallenge("mc_guess_fav_color", "Teste de Sintonia", "🎯 Adivinhe de primeira qual seria o programa ideal do seu par hoje à noite.", "🎯", 15, 45, "Casal", true, false, "mc_guessing"),
        MiniChallenge("mc_flirt_1line", "Cantada de 1 Frase", "😏 Solte a cantada mais charmosa e direta que você conseguir inventar na hora!", "😏", 15, 50, "Casal", true, false, "mc_flirt"),
        MiniChallenge("mc_memory_flash", "Flashback Rápido", "✨ Cite em 10 segundos uma memória feliz de vocês dois que sempre te faz sorrir.", "✨", 15, 45, "Casal", true, false, "mc_memory_couple"),
        MiniChallenge("mc_promise_mini", "Mini Promessa", "🤝 Faça uma pequena promessa fofa ou divertida para cumprir ainda esta semana.", "🤝", 15, 45, "Casal", true, false, "mc_promise"),
        MiniChallenge("mc_whisper_word", "Palavra Secreta", "🤫 Sussurre (ou mande no privado) uma palavra provocante que defina seu clima agora.", "🤫", 15, 50, "Casal", true, false, "mc_whisper"),
        MiniChallenge("mc_slow_smile", "Desafio do Sorriso", "😊 Olhem um para o outro tentando ficar sérios — quem sorrir primeiro faz um elogio!", "😊", 20, 45, "Casal", true, false, "mc_laugh_duel"),
        MiniChallenge("mc_future_toast", "Brinde ao Futuro", "🥂 Digam em 1 frase um sonho que querem realizar juntos nos próximos 12 meses.", "🥂", 20, 50, "Casal", true, false, "mc_future_couple")
    )

    private val sessionUsedIds = mutableSetOf<String>()
    private val crossMatchUsedIds = LinkedHashSet<String>()
    private val recentSemanticGroups = ArrayDeque<String>()
    private val recentCategories = ArrayDeque<String>()
    private var lastDrawnId: String? = null
    var reshuffleCount: Int = 0
        private set

    fun resetCycle() {
        sessionUsedIds.clear()
        recentSemanticGroups.clear()
        recentCategories.clear()
        // Preserva histórico entre partidas
    }

    fun clearAllHistory() {
        sessionUsedIds.clear()
        crossMatchUsedIds.clear()
        recentSemanticGroups.clear()
        recentCategories.clear()
        lastDrawnId = null
        reshuffleCount = 0
    }

    fun getRandomChallenge(
        remoteOnly: Boolean = false,
        allowPhysicalContact: Boolean = true
    ): MiniChallenge {
        val basePool = challenges.filter { ch ->
            (!remoteOnly || ch.remoteCompatible) &&
                (allowPhysicalContact || !ch.requiresPhysicalContact)
        }.ifEmpty { challenges }

        val poolIds = basePool.map { it.id }.toSet()
        var cyclePool = basePool.filter { it.id !in sessionUsedIds }
        if (cyclePool.isEmpty()) {
            sessionUsedIds.removeAll(poolIds)
            reshuffleCount++
            cyclePool = basePool.filter { it.id != lastDrawnId }.ifEmpty { basePool }.shuffled()
        }

        val unseenAcrossMatches = cyclePool.filter { it.id !in crossMatchUsedIds }
        val eligible = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            crossMatchUsedIds.removeAll(poolIds)
            cyclePool
        }

        // Anti-repetição semântica e de categoria
        val freshSemanticAndCategory = eligible.filter {
            it.semanticGroup !in recentSemanticGroups && it.category != recentCategories.lastOrNull()
        }
        val finalEligible = freshSemanticAndCategory.ifEmpty {
            eligible.filter { it.semanticGroup != recentSemanticGroups.lastOrNull() }.ifEmpty { eligible }
        }

        val chosen = finalEligible.random()
        sessionUsedIds.add(chosen.id)
        crossMatchUsedIds.add(chosen.id)
        lastDrawnId = chosen.id
        recentSemanticGroups.addLast(chosen.semanticGroup)
        if (recentSemanticGroups.size > 4) recentSemanticGroups.removeFirst()
        recentCategories.addLast(chosen.category)
        if (recentCategories.size > 3) recentCategories.removeFirst()
        return chosen
    }
}
