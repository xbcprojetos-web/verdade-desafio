package com.example.ui.screens

/**
 * Catálogo Editorial Ampliado de Eventos do Modo Caos (60 eventos: 30 Grupo + 30 Casal).
 * Preserva integralmente os 14 eventos originais e adiciona 46 eventos variados,
 * marcados com compatibilidade remota, exigência de contato físico e grupo semântico.
 */
object ChaosEventsEditorialCatalog {

    val groupEvents: List<ChaosEvent> = listOf(
        // 7 eventos originais preservados integralmente
        ChaosEvent("RODADA DUPLA ⚔️", "Dois participantes devem realizar um desafio de toque mútuo imediato!", multiPlayerCount = 2, requiresPhysicalContact = true, remoteCompatible = false, semanticGroup = "chaos_double_touch"),
        ChaosEvent("RODADA INVERSA 🔄", "A mesa de jogo ou grupo cria em segredo e estabelece o desafio que você deve cumprir!", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_reverse_challenge"),
        ChaosEvent("RODADA SECRETA 🔒", "O desafio deve ser respondido no sigilo por mensagem enviada temporariamente.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_secret_message"),
        ChaosEvent("RODADA SILENCIOSA 🤫", "Sem proferir uma única sílaba, represente um gesto picante até que te decifrem.", requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_mime_silent"),
        ChaosEvent("RODADA COLETIVA 🥂", "Todos na dinâmica tomam uma dose ou recebem um toque ao mesmo tempo!", multiPlayerCount = 99, requiresPhysicalContact = true, remoteCompatible = false, semanticGroup = "chaos_collective_toast"),
        ChaosEvent("RODADA DOMINADOR 👑", "O participante sorteado assume as rédeas e dita uma ordem para qualquer outro cumprir.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_commander"),
        ChaosEvent("RODADA ELIMINAÇÃO 🚨", "Responda sinceramente se você tem coragem de tirar um item específico. Se recusar, perderá metade do seu XP.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_elimination_xp"),

        // 23 novos eventos editoriais de Grupo/Festa (diversificados e sem repetição)
        ChaosEvent("TROCA DE ALVOS 🎯", "O jogador da vez troca o alvo do desafio com quem escolher antes de ler a carta.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_target_swap"),
        ChaosEvent("RODADA RELÂMPAGO ⚡", "O próximo desafio ou verdade precisa ser cumprido em no máximo 15 segundos, valendo pontos em dobro!", penaltyDouble = true, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_speed_timer"),
        ChaosEvent("TRIBUNAL DA RODA ⚖️", "O grupo vota se a resposta da rodada foi sincera de verdade; se a maioria duvidar, o jogador responde mais uma.", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_group_jury"),
        ChaosEvent("SOTAQUE OBRIGATÓRIO 🎭", "O jogador da vez precisa conduzir toda a rodada usando um sotaque escolhido pelo grupo sem sair do personagem.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_accent_role"),
        ChaosEvent("PALAVRA PROIBIDA 🚫", "O grupo escolhe uma palavra comum que ninguém pode dizer até a próxima rodada. Quem falar paga uma prenda leve!", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_forbidden_word"),
        ChaosEvent("VETO RELÂMPAGO 🛡️", "Um jogador escolhido no sorteio ganha 1 direito de veto para cancelar qualquer desafio desta rodada.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_veto_shield"),
        ChaosEvent("PERGUNTA EM CORO 📣", "Todos têm 5 segundos para apontar quem da roda mais combina com a próxima verdade.", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_collective_point"),
        ChaosEvent("APOSTAS ABERTAS 🎲", "Antes do desafio, cada jogador aposta se o participante da vez vai cumprir ou pular. Quem acertar ganha destaque na rodada!", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_betting"),
        ChaosEvent("ESPELHO DE HUMOR 🪞", "O alvo da rodada precisa repetir cada gesto e expressão facial do jogador ativo enquanto ele cumpre o desafio.", multiPlayerCount = 2, requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_mirror"),
        ChaosEvent("TRILHA SONORA AO VIVO 🎵", "Outro jogador escolhe uma música no celular que precisa tocar de fundo enquanto o desafio acontece.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_soundtrack"),
        ChaosEvent("ÁUDIO NO MODO DRAMA 🎙️", "O jogador da vez responde à rodada narrando como se fosse o episódio final de uma novela mexicana.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_drama_narration"),
        ChaosEvent("DUELO DE SINCERIDADE 🔥", "Dois jogadores respondem à mesma pergunta ao mesmo tempo; o grupo escolhe a resposta mais corajosa.", multiPlayerCount = 2, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_truth_duel"),
        ChaosEvent("RODADA SEM MENTIRAS 👁️", "Quem tentar desconversar ou responder de forma genérica responde uma pergunta bônus escolhida por outro participante da roda.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_no_dodge"),
        ChaosEvent("REVERSÃO DE PAPEL 🔀", "Quem escolheu Verdade cumpre um Desafio leve; quem escolheu Desafio responde uma Verdade direta!", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_choice_flip"),
        ChaosEvent("BÔNUS EM DOBRO 💎", "Esta rodada vale o dobro de pontos e XP se o jogador cumprir sem hesitar nem pedir ajuda.", penaltyDouble = true, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_double_reward"),
        ChaosEvent("RODA DO ELOGIO RÁPIDO ✨", "Antes da carta principal, cada pessoa da roda solta um elogio relâmpago em 3 segundos para o jogador da vez.", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_rapid_praise"),
        ChaosEvent("MODO DETETIVE 🕵️", "O jogador da vez conta duas verdades e uma mentira rápida; quem errar a mentira cumpre o próximo desafio.", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_two_truths"),
        ChaosEvent("CONGELAMENTO TOTAL 🧊", "Ao sinal do anfitrião, ninguém pode rir por 20 segundos enquanto o jogador faz sua cena. Quem rir primeiro perde a vez!", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_no_laugh"),
        ChaosEvent("DESAFIO EM DUPLA 🤝", "O jogador ativo escolhe um cúmplice para dividir a execução do próximo desafio criativo.", multiPlayerCount = 2, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_partner_assist"),
        ChaosEvent("CÂMERA LENTA 🎬", "Todo o desafio desta rodada precisa ser executado em câmera lenta exagerada até o final.", requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_slow_motion"),
        ChaosEvent("TELEPATIA DA MESA 🧠", "Dois jogadores contam até 3 e falam a mesma categoria de resposta; se acertarem a palavra, ganham imunidade por 1 turno.", multiPlayerCount = 2, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_telepathy"),
        ChaosEvent("RODADA DO BRINDE TEMÁTICO 🍹", "Todos brindam com o que estiverem bebendo dedicando a rodada ao momento mais engraçado da noite até agora.", multiPlayerCount = 99, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_remote_toast"),
        ChaosEvent("CARTA CENSURADA 📝", "O jogador ativo precisa explicar sua resposta sem usar as 3 palavras mais óbvias do tema.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_taboo_words")
    )

    val coupleEvents: List<ChaosEvent> = listOf(
        // 7 eventos originais preservados integralmente
        ChaosEvent("RODADA DUPLA ⚔️", "Vocês dois devem realizar um desafio de toque mútuo imediato!", multiPlayerCount = 2, requiresPhysicalContact = true, remoteCompatible = false, semanticGroup = "chaos_double_touch"),
        ChaosEvent("RODADA INVERSA 🔄", "Seu parceiro cria em segredo o desafio que você deve cumprir!", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_reverse_challenge"),
        ChaosEvent("RODADA SECRETA 🔒", "O desafio deve ser respondido no sigilo por mensagem secreta.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_secret_message"),
        ChaosEvent("RODADA SILENCIOSA 🤫", "Sem proferir uma única sílaba, represente um gesto provocante até que seu parceiro adivinhe.", requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_mime_silent"),
        ChaosEvent("RODADA DUPLA ROMÂNTICA 🥂", "Vocês dois tomam uma dose ou trocam um carinho especial ao mesmo tempo!", requiresPhysicalContact = true, remoteCompatible = false, semanticGroup = "chaos_romantic_duo"),
        ChaosEvent("RODADA DOMINADOR 👑", "Seu parceiro assume as rédeas e dita uma ordem para você cumprir.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_commander"),
        ChaosEvent("RODADA ELIMINAÇÃO 🚨", "Responda sinceramente se você tem coragem de cumprir a tarefa sorteada. Se recusar, perderá metade do seu XP.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_elimination_xp"),

        // 23 novos eventos editoriais de Casal (variando romance, humor, estratégia, remoto e provocação)
        ChaosEvent("SUSSURRO OBRIGATÓRIO 🌬️", "Toda a rodada deve ser conduzida em tom de sussurro bem baixo, mesmo que seja uma pergunta divertida.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_whisper_round"),
        ChaosEvent("OLHO NO OLHO 👁️", "Nenhum dos dois pode desviar o olhar enquanto a resposta ou desafio estiver acontecendo.", requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_eye_lock"),
        ChaosEvent("VALE DESEJO FUTURO 🎟️", "Quem cumprir esta rodada sem hesitar ganha um vale-desejo para cobrar em qualquer momento da noite.", penaltyDouble = true, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_future_wish"),
        ChaosEvent("TRILHA DO CLIMA 🎶", "O parceiro escolhe uma música de fundo para ditar o ritmo exato desta rodada.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_couple_music"),
        ChaosEvent("SEM FILTRO POR 60s 🔓", "Por um minuto inteiro, perguntas de acompanhamento sobre a resposta atual não podem ser recusadas.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_no_filter_60s"),
        ChaosEvent("APAGAR AS LUZES 🕯️", "Diminuam a iluminação do ambiente (ou fechem os olhos) durante toda a execução desta rodada.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_dim_lights"),
        ChaosEvent("TROCA DE PAPÉIS 🎭", "Cada um responde esta rodada imitando o jeito de falar, expressões e manias do outro.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_role_swap"),
        ChaosEvent("CONTAGEM REGRESSIVA ⏱️", "A resposta precisa ser dada em 10 segundos sem pensar demais — vale o primeiro impulso verdadeiro!", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_impulse_10s"),
        ChaosEvent("RECOMPENSA EM DOBRO ✨", "Cumprir a carta desta rodada libera o dobro de pontos e garante o direito de escolher a próxima intensidade.", penaltyDouble = true, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_couple_double_xp"),
        ChaosEvent("PROIBIDO RIR 😏", "Façam a rodada inteira com expressão séria e intensa; quem quebrar o clima rindo primeiro paga um mimo escolhido pelo outro.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_serious_mood"),
        ChaosEvent("RESPOSTA EM ÁUDIO 🎙️", "Se ambos concordarem, a resposta desta rodada pode ser enviada por nota de voz no canal externo escolhido — ou respondida ao vivo com dramaticidade.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_voice_memo"),
        ChaosEvent("CARTA EM DUPLA 💞", "Os dois respondem à mesma verdade desta rodada — primeiro quem tirou a carta, depois o parceiro.", multiPlayerCount = 2, requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_both_answer"),
        ChaosEvent("DESAFIO EM CÂMERA LENTA 🎬", "Tudo nesta rodada precisa acontecer na metade da velocidade normal para aumentar a expectativa.", requiresPhysicalContact = false, remoteCompatible = false, semanticGroup = "chaos_slow_expectation"),
        ChaosEvent("ESCUDO ROMÂNTICO 🛡️", "O jogador ativo ganha uma imunidade especial para pular um desafio futuro sem perder pontos.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_romantic_shield"),
        ChaosEvent("TOQUE PROIBIDO 🔥", "Nesta rodada, provocação verbal está liberada, mas ninguém pode usar as mãos até o cronômetro zerar.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_hands_off"),
        ChaosEvent("PALAVRA-CHAVE SECRETA 🔑", "Escolham juntos uma palavra-chave divertida que precisa aparecer naturalmente na resposta desta rodada.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_secret_keyword"),
        ChaosEvent("SINTONIA DE 3 SEGUNDOS ⚡", "Antes da carta, contem até 3 e digam ao mesmo tempo um lugar onde adorariam estar agora. Se coincidir, ganham +50 pontos!", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_sync_3s"),
        ChaosEvent("CONVITE SURPRESA 💌", "Quem completar esta rodada escreve um mini convite para o próximo encontro e entrega (ou envia) no final do turno.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_date_invite"),
        ChaosEvent("INVERSÃO DE ESCOLHA 🔄", "Se você escolheu Verdade, recebe um Desafio equivalente; se escolheu Desafio, encara uma Verdade caprichada!", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_couple_flip"),
        ChaosEvent("CLIMA DE CINEMA 🍿", "Narrem a próxima ação como se fossem personagens de uma cena de romance ou suspense de filme.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_cinema_scene"),
        ChaosEvent("VERDADE OU COMPLEMENTO 🧩", "Depois de responder, o parceiro pode fazer uma única pergunta de aprofundamento com direito a resposta sincera.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_followup"),
        ChaosEvent("RITMO ACELERADO 💓", "Vocês têm 30 segundos para encerrar esta rodada e já emendar a próxima sem pausas.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_fast_pace"),
        ChaosEvent("MEMÓRIA INSTANTÂNEA 📸", "Antes de encerrar a rodada, compartilhem uma memória rápida que a carta de hoje fez vocês lembrarem.", requiresPhysicalContact = false, remoteCompatible = true, semanticGroup = "chaos_instant_memory")
    )
}
