package com.example.ui.screens

/**
 * Catálogo Editorial Ampliado do Leilão de Desejos (95 cartas: 19 originais + 76 novas).
 * Preserva integralmente os 19 IDs originais (c1..c4, u1..u4, r1..r4, e1..e4, l1..l3)
 * e distribui recompensas, privilégios, mimos, poderes estratégicos, experiências digitais,
 * desafios divertidos e desejos românticos/sensuais pelas 5 raridades sem repetição.
 */
object DesireAuctionEditorialCatalog {
    val allCards: List<AuctionItemCard> = listOf(
        // ==================== COMUM ⭐ (NÍVEL 1 — 20 CARTAS) ====================
        // 4 originais preservadas
        AuctionItemCard("c1", "💋 Beijo Apaixonado", "Um beijo doce de 30 segundos sem pressa.", AuctionRarity.COMUM, 1, semanticGroup = "auction_kiss", remoteCompatible = false),
        AuctionItemCard("c2", "🤗 Abraço Aconchegante", "Um abraço apertado de 1 minuto mantendo o olhar.", AuctionRarity.COMUM, 1, semanticGroup = "auction_hug", remoteCompatible = false),
        AuctionItemCard("c3", "💆 Cafuné Relaxante", "Carinho suave nos cabelos por 3 minutos.", AuctionRarity.COMUM, 1, semanticGroup = "auction_cafune", remoteCompatible = false),
        AuctionItemCard("c4", "💬 Elogio Sincero", "Diga 3 qualidades que te encantaram hoje.", AuctionRarity.COMUM, 1, semanticGroup = "auction_compliment", remoteCompatible = true),
        // 16 novas
        AuctionItemCard("c5", "☕ Café ou Bebida na Mão", "O perdedor prepara e serve sua bebida favorita ainda hoje.", AuctionRarity.COMUM, 1, semanticGroup = "auction_drink_service", remoteCompatible = false),
        AuctionItemCard("c6", "🎵 Música Dedicada", "Receba uma música escolhida especialmente para você com explicação sincera.", AuctionRarity.COMUM, 1, semanticGroup = "auction_music_gift", remoteCompatible = true),
        AuctionItemCard("c7", "📸 Foto Favorita do Dia", "Direito a dirigir uma foto criativa do casal ou dupla para guardar de lembrança.", AuctionRarity.COMUM, 1, semanticGroup = "auction_photo", remoteCompatible = true),
        AuctionItemCard("c8", "🎙️ Áudio de Bom Dia VIP", "Garante um áudio carinhoso ou divertido gravado sob medida para ouvir amanhã.", AuctionRarity.COMUM, 1, semanticGroup = "auction_voice_note", remoteCompatible = true),
        AuctionItemCard("c9", "🍫 Direito à Primeira Mordida", "Você tem prioridade absoluta na primeira mordida da próxima sobremesa ou lanche.", AuctionRarity.COMUM, 1, semanticGroup = "auction_food_treat", remoteCompatible = false),
        AuctionItemCard("c10", "🛋️ Melhor Lugar do Sofá", "Reserva o melhor canto do sofá ou cama na próxima maratona de séries.", AuctionRarity.COMUM, 1, semanticGroup = "auction_comfort_privilege", remoteCompatible = false),
        AuctionItemCard("c11", "🃏 Escolher o Próximo Tema", "Você decide o assunto ou atmosfera das próximas 3 rodadas do jogo.", AuctionRarity.COMUM, 1, semanticGroup = "auction_game_control", remoteCompatible = true),
        AuctionItemCard("c12", "✍️ Bilhete Surpresa", "Receba um bilhete escrito à mão (ou mensagem longa criativa) escondido para achar depois.", AuctionRarity.COMUM, 1, semanticGroup = "auction_love_note", remoteCompatible = true),
        AuctionItemCard("c13", "🎭 Imitação Sob Demanda", "O perdedor precisa imitar um personagem ou celebridade à sua escolha por 20 segundos.", AuctionRarity.COMUM, 1, semanticGroup = "auction_comedy_act", remoteCompatible = true),
        AuctionItemCard("c14", "🦶 Escalda-Pés ou Relaxamento", "Cinco minutos de descanso absoluto enquanto o outro cuida do ambiente.", AuctionRarity.COMUM, 1, semanticGroup = "auction_relax", remoteCompatible = false),
        AuctionItemCard("c15", "📱 Papel de Parede por 24h", "Você escolhe uma foto divertida ou romântica para o outro usar de fundo de tela por um dia.", AuctionRarity.COMUM, 1, semanticGroup = "auction_digital_fun", remoteCompatible = true),
        AuctionItemCard("c16", "🎶 Serenata Improvisada", "O perdedor canta um refrão escolhido por você com total dramaticidade.", AuctionRarity.COMUM, 1, semanticGroup = "auction_serenade", remoteCompatible = true),
        AuctionItemCard("c17", "🧊 Livre de uma Tarefa Chata", "Transfere uma pequena tarefa doméstica do dia para o perdedor cumprir sorrindo.", AuctionRarity.COMUM, 1, semanticGroup = "auction_chore_pass", remoteCompatible = false),
        AuctionItemCard("c18", "🌟 Apelido Real da Noite", "Cria um título honorário divertido pelo qual o outro deve te chamar até o fim da partida.", AuctionRarity.COMUM, 1, semanticGroup = "auction_nickname", remoteCompatible = true),
        AuctionItemCard("c19", "🎧 Sessão DJ de 3 Faixas", "Escolhe as próximas três músicas que vão tocar sem direito a pular.", AuctionRarity.COMUM, 1, semanticGroup = "auction_playlist", remoteCompatible = true),
        AuctionItemCard("c20", "💌 Verdade Garantida", "Direito a fazer uma pergunta curiosa fora do baralho que precisa ser respondida com sinceridade.", AuctionRarity.COMUM, 1, semanticGroup = "auction_bonus_truth", remoteCompatible = true),

        // ==================== INCOMUM ⭐⭐ (NÍVEL 2 — 20 CARTAS) ====================
        // 4 originais preservadas
        AuctionItemCard("u1", "🔥 Massagem nos Ombros", "Massagem de 10 minutos com óleo ou creme.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_massage_shoulders", remoteCompatible = false),
        AuctionItemCard("u2", "🎵 Escolher a Playlist", "Controla as músicas do ambiente durante toda a noite.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_playlist", remoteCompatible = true),
        AuctionItemCard("u3", "🍿 Escolher o Filme", "Direito sagrado de escolher o filme/série sem reclamações.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_movie_pick", remoteCompatible = true),
        AuctionItemCard("u4", "🎁 Vale Mimo", "Garante uma sobremesa ou agrado especial no dia.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_food_treat", remoteCompatible = false),
        // 16 novas
        AuctionItemCard("u5", "🥞 Café da Manhã Caprichado", "O perdedor prepara ou encomenda seu café da manhã favorito no próximo fim de semana.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_breakfast", remoteCompatible = false),
        AuctionItemCard("u6", "🎲 Poder de Trocar a Carta", "Direito a vetar um lote futuro do leilão e puxar uma nova carta imediatamente.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_veto_power", remoteCompatible = true),
        AuctionItemCard("u7", "💃 Dança Lenta Exclusiva", "Uma música inteira dançando bem perto sob iluminação baixa.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_slow_dance", remoteCompatible = false),
        AuctionItemCard("u8", "🍕 Delivery Livre de Culpa", "Você escolhe o restaurante e o pedido completo da próxima noite preguiçosa.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_delivery", remoteCompatible = true),
        AuctionItemCard("u9", "🎬 Sessão Cinema em Casa", "Direito a pipoca pronta, luz apagada e zero celular durante o filme escolhido.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_home_cinema", remoteCompatible = false),
        AuctionItemCard("u10", "🗣️ Elogio Sussurrado", "Um minuto de elogios sinceros sussurrados ao pé do ouvido ou em áudio exclusivo.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_whisper_praise", remoteCompatible = true),
        AuctionItemCard("u11", "🚗 Motorista da Rodada", "Você escolhe o destino do próximo passeio curto e vai de passageiro VIP.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_ride_vip", remoteCompatible = false),
        AuctionItemCard("u12", "🎨 Retrato Improvisado", "O perdedor desenha um retrato seu em 60 segundos e assina como obra de arte.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_creative_art", remoteCompatible = true),
        AuctionItemCard("u13", "📚 Noite Sem Notificações", "Garante 2 horas de atenção total com celulares no modo avião.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_offline_time", remoteCompatible = false),
        AuctionItemCard("u14", "🍹 Drink Assinado", "O perdedor prepara um drink (com ou sem álcool) batizado com o seu nome.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_signature_drink", remoteCompatible = false),
        AuctionItemCard("u15", "🎙️ Podcast do Casal", "Cinco minutos de entrevista divertida gravada em áudio sobre as melhores histórias de vocês.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_audio_story", remoteCompatible = true),
        AuctionItemCard("u16", "🦶 Massagem nos Pés", "Massagem relaxante de 8 minutos nos pés enquanto você descansa.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_massage_feet", remoteCompatible = false),
        AuctionItemCard("u17", "👗 Consultoria de Visual", "Você escolhe o look ou uma peça específica que o outro vai usar no próximo encontro.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_outfit_pick", remoteCompatible = true),
        AuctionItemCard("u18", "🏆 Troféu de Razão Instantânea", "Vale 1 uso para encerrar uma discussão boba com risada e abraço.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_truce_card", remoteCompatible = true),
        AuctionItemCard("u19", "🌙 Chamada da Madrugada", "Uma conversa especial por voz ou vídeo sem pressa na noite que você escolher.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_remote_call", remoteCompatible = true),
        AuctionItemCard("u20", "🧩 Desafio Criativo Sob Medida", "Você inventa um mini-desafio engraçado de 30 segundos para o outro cumprir agora.", AuctionRarity.INCOMUM, 2, semanticGroup = "auction_custom_fun", remoteCompatible = true),

        // ==================== RARA ⭐⭐⭐ (NÍVEL 3 — 20 CARTAS) ====================
        // 4 originais preservadas
        AuctionItemCard("r1", "🍝 Preparar Jantar VIP", "O perdedor prepara um prato especial ou pedido surpresa.", AuctionRarity.RARA, 3, semanticGroup = "auction_vip_dinner", remoteCompatible = false),
        AuctionItemCard("r2", "🕯️ Noite Especial", "Uma noite romântica sem telas ou celulares por perto.", AuctionRarity.RARA, 3, semanticGroup = "auction_romantic_night", remoteCompatible = false),
        AuctionItemCard("r3", "🚗 Passeio Surpresa", "Decide o roteiro do próximo fim de semana juntos.", AuctionRarity.RARA, 3, semanticGroup = "auction_weekend_trip", remoteCompatible = false),
        AuctionItemCard("r4", "📦 Vale Presente Secreto", "Um pequeno mimo surpresa a ser entregue esta semana.", AuctionRarity.RARA, 3, semanticGroup = "auction_secret_gift", remoteCompatible = true),
        // 16 novas
        AuctionItemCard("r5", "🕯️ Spa Caseiro Aromático", "Banho quente ou ambiente com velas, música suave e 15 minutos de massagem relaxante.", AuctionRarity.RARA, 3, semanticGroup = "auction_home_spa", remoteCompatible = false),
        AuctionItemCard("r6", "🎭 Encontro Temático Surpresa", "O perdedor organiza um encontro criativo temático (piquenique, noite italiana ou cinema retrô).", AuctionRarity.RARA, 3, semanticGroup = "auction_themed_date", remoteCompatible = false),
        AuctionItemCard("r7", "🔥 Sessão Sensorial Vendada", "Cinco minutos de descoberta sensorial com olhos vendados usando aromas, música e toques leves.", AuctionRarity.RARA, 3, semanticGroup = "auction_sensory_blindfold", remoteCompatible = false),
        AuctionItemCard("r8", "💌 Carta de Admiração Completa", "Uma carta sincera de uma página contando seus momentos favoritos ao lado do vencedor.", AuctionRarity.RARA, 3, semanticGroup = "auction_full_letter", remoteCompatible = true),
        AuctionItemCard("r9", "🍷 Noite de Degustação", "Degustação às cegas de chocolates, queijos, vinhos ou bebidas especiais preparada pelo perdedor.", AuctionRarity.RARA, 3, semanticGroup = "auction_tasting", remoteCompatible = false),
        AuctionItemCard("r10", "🌅 Programa ao Nascer ou Pôr do Sol", "Compromisso marcado para assistir juntos a um pôr do sol em um lugar especial.", AuctionRarity.RARA, 3, semanticGroup = "auction_sunset_date", remoteCompatible = false),
        AuctionItemCard("r11", "🎧 Playlist + Áudio Provocante", "Uma playlist personalizada acompanhada de 3 áudios de voz feitos exclusivamente para você.", AuctionRarity.RARA, 3, semanticGroup = "auction_remote_sensory", remoteCompatible = true),
        AuctionItemCard("r12", "💰 Bônus do Tesouro (+35 Moedas)", "Reembolso estratégico: devolve 35 moedas ao vencedor ao conquistar este lote.", AuctionRarity.RARA, 3, semanticGroup = "auction_economy_bonus", remoteCompatible = true),
        AuctionItemCard("r13", "📸 Ensaio Fotográfico a Dois", "Uma sessão divertida de fotos criativas escolhida e editada pelo perdedor.", AuctionRarity.RARA, 3, semanticGroup = "auction_photo_shoot", remoteCompatible = false),
        AuctionItemCard("r14", "🎲 Direito a 2 Verdades Sem Filtro", "O vencedor pode fazer duas perguntas profundas ou ousadas sem direito a pular.", AuctionRarity.RARA, 3, semanticGroup = "auction_deep_truths", remoteCompatible = true),
        AuctionItemCard("r15", "🌶️ Provocação Guiada por 2 Minutos", "Dois minutos de beijos lentos e provocações no ritmo que o vencedor ditar.", AuctionRarity.RARA, 3, semanticGroup = "auction_guided_tease", remoteCompatible = false),
        AuctionItemCard("r16", "🏖️ Dia de Folga Total", "Um sábado ou domingo inteiro com roteiro 100% escolhido pelo vencedor.", AuctionRarity.RARA, 3, semanticGroup = "auction_day_off", remoteCompatible = false),
        AuctionItemCard("r17", "🎬 Noite de Roleplay Criativo", "Escolhe um cenário de encontro fictício para encenarem juntos como se fossem estranhos.", AuctionRarity.RARA, 3, semanticGroup = "auction_roleplay", remoteCompatible = true),
        AuctionItemCard("r18", "💎 Pedido Secreto na Caixa", "Escreva um desejo para ser cumprido na próxima semana dentro dos limites do casal.", AuctionRarity.RARA, 3, semanticGroup = "auction_sealed_wish", remoteCompatible = true),
        AuctionItemCard("r19", "🛌 Manhã Preguiçosa Oficial", "Direito a ficar na cama até tarde com café, música baixa e zero obrigações matinais.", AuctionRarity.RARA, 3, semanticGroup = "auction_lazy_morning", remoteCompatible = false),
        AuctionItemCard("r20", "🗺️ Roteiro Gastronômico", "O perdedor escolhe e organiza um passeio passando por entrada, prato principal e sobremesa.", AuctionRarity.RARA, 3, semanticGroup = "auction_food_tour", remoteCompatible = false),

        // ==================== ÉPICA ⭐⭐⭐⭐ (NÍVEL 4 — 19 CARTAS) ====================
        // 4 originais preservadas
        AuctionItemCard("e1", "🎭 Escolha Qualquer Desafio", "O vencedor cria um desafio feito sob medida para o outro.", AuctionRarity.EPICA, 4, semanticGroup = "auction_custom_dare", remoteCompatible = true),
        AuctionItemCard("e2", "🃏 Roubar uma Carta", "Rouba uma carta já arrematada pelo parceiro no leilão.", AuctionRarity.EPICA, 4, semanticGroup = "auction_steal_card", remoteCompatible = true),
        AuctionItemCard("e3", "✨ Dobrar Recompensa", "Aumenta o XP e o valor da próxima rodada.", AuctionRarity.EPICA, 4, semanticGroup = "auction_double_reward", remoteCompatible = true),
        AuctionItemCard("e4", "🔨 Cancelar Leilão", "Cancela a rodada atual e reinicia a disputa.", AuctionRarity.EPICA, 4, semanticGroup = "auction_cancel_round", remoteCompatible = true),
        // 15 novas
        AuctionItemCard("e5", "🔥 Massagem Sensual Completa", "Vinte minutos de massagem demorada com óleo aquecido, luz baixa e música escolhida por você.", AuctionRarity.EPICA, 4, semanticGroup = "auction_sensual_massage", remoteCompatible = false),
        AuctionItemCard("e6", "🏨 Escapada de Uma Noite", "Planejamento conjunto de uma noite fora da rotina em hotel, pousada ou chalé.", AuctionRarity.EPICA, 4, semanticGroup = "auction_getaway_night", remoteCompatible = false),
        AuctionItemCard("e7", "🔐 Cofre de Fantasia", "O vencedor escolhe uma fantasia consensual do casal para ser preparada com capricho.", AuctionRarity.EPICA, 4, semanticGroup = "auction_fantasy_vault", remoteCompatible = true),
        AuctionItemCard("e8", "👑 Comando da Trilha e do Clima", "O vencedor define iluminação, trilha sonora, figurino e ritmo completo da próxima noite a sós.", AuctionRarity.EPICA, 4, semanticGroup = "auction_director_night", remoteCompatible = false),
        AuctionItemCard("e9", "🧊 Experiência Quente e Frio", "Sessão sensorial de 10 minutos alternando gelo, sopros mornos e toques lentos.", AuctionRarity.EPICA, 4, semanticGroup = "auction_temp_sensory", remoteCompatible = false),
        AuctionItemCard("e10", "⚡ Poder de Trocar Lotes", "Troca qualquer carta sua por uma carta de raridade igual ou inferior do adversário.", AuctionRarity.EPICA, 4, semanticGroup = "auction_swap_lot", remoteCompatible = true),
        AuctionItemCard("e11", "🎟️ Vale Reencontro Inesquecível", "Para casais à distância ou rotina corrida: garante um roteiro de 6 horas focado 100% no vencedor.", AuctionRarity.EPICA, 4, semanticGroup = "auction_reunion_pass", remoteCompatible = true),
        AuctionItemCard("e12", "💃 Show Particular de Sedução", "Uma dança provocante exclusiva ao som da música escolhida pelo vencedor.", AuctionRarity.EPICA, 4, semanticGroup = "auction_private_dance", remoteCompatible = false),
        AuctionItemCard("e13", "🎙️ Noite Remota Sem Filtro", "Uma sessão exclusiva por voz/chat com 3 desafios ousados à distância desenhados pelo vencedor.", AuctionRarity.EPICA, 4, semanticGroup = "auction_remote_bold", remoteCompatible = true),
        AuctionItemCard("e14", "🛁 Banho a Dois VIP", "Banho relaxante e demorado com espuma ou aroma especial preparado pelo perdedor.", AuctionRarity.EPICA, 4, semanticGroup = "auction_bath_vip", remoteCompatible = false),
        AuctionItemCard("e15", "🕶️ Noite do Mistério", "O vencedor conduz 15 minutos de surpresas sensoriais enquanto o parceiro fica de olhos vendados.", AuctionRarity.EPICA, 4, semanticGroup = "auction_mystery_night", remoteCompatible = false),
        AuctionItemCard("e16", "🛡️ Imunidade Estratégica Total", "Bloqueia qualquer ataque de carta especial adversária até o final do leilão.", AuctionRarity.EPICA, 4, semanticGroup = "auction_full_shield", remoteCompatible = true),
        AuctionItemCard("e17", "🌶️ Menu de 3 Desejos Rápidos", "O vencedor escolhe três pequenos desejos sensuais ou românticos para cobrar na mesma noite.", AuctionRarity.EPICA, 4, semanticGroup = "auction_three_wishes", remoteCompatible = true),
        AuctionItemCard("e18", "🍾 Jantar à Luz de Velas + Sobremesa Secreta", "Noite completa preparada do zero pelo perdedor com dress code caprichado.", AuctionRarity.EPICA, 4, semanticGroup = "auction_candle_dinner", remoteCompatible = false),
        AuctionItemCard("e19", "🎬 Direção de Cena Íntima", "Você dirige cada detalhe de um roleplay provocante de 10 minutos dentro dos limites combinados.", AuctionRarity.EPICA, 4, semanticGroup = "auction_intimate_scene", remoteCompatible = true),

        // ==================== LENDÁRIA ⭐⭐⭐⭐⭐ (NÍVEL 5 — 16 CARTAS) ====================
        // 3 originais preservadas
        AuctionItemCard("l1", "👑 Carta Coringa Vale Tudo", "Direito a pedir 1 desejo sem restrições dentro do combinado.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_wildcard", remoteCompatible = true),
        AuctionItemCard("l2", "👸 Rainha da Noite", "Garante mimos absolutos e massagem completa durante toda a noite.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_queen_night", remoteCompatible = false),
        AuctionItemCard("l3", "🤴 Rei da Noite", "Tem o poder de comando romântico pelo restante do jogo.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_king_night", remoteCompatible = false),
        // 13 novas
        AuctionItemCard("l4", "🌌 Fim de Semana dos Sonhos", "Você escolhe o destino, a hospedagem e o clima da próxima escapada especial do casal.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_dream_weekend", remoteCompatible = false),
        AuctionItemCard("l5", "🔥 Soberania do Clímax", "Você dita o ritmo, o começo, o meio e o encerramento completo da próxima noite íntima.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_climax_control", remoteCompatible = false),
        AuctionItemCard("l6", "💎 Passaporte de Desejo Anual", "Um desejo grande e memorável válido para ser resgatado em qualquer data especial do ano.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_annual_wish", remoteCompatible = true),
        AuctionItemCard("l7", "🗝️ Chave da Fantasia Suprema", "Libera o planejamento completo da fantasia número um da lista secreta do vencedor.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_supreme_fantasy", remoteCompatible = true),
        AuctionItemCard("l8", "🥂 Experiência Cinco Estrelas", "Noite completa sem pressa: jantar especial, spa relaxante, música e entrega total.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_five_star", remoteCompatible = false),
        AuctionItemCard("l9", "⚡ Trono do Leilão", "Dobra o valor de todas as cartas Comuns e Incomuns já arrematadas por você nesta partida.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_throne_multiplier", remoteCompatible = true),
        AuctionItemCard("l10", "🌹 Dia Inteiro de Devoção", "Um dia inteiro dedicado exclusivamente às vontades, comidas, programas e mimos do vencedor.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_devotion_day", remoteCompatible = false),
        AuctionItemCard("l11", "🎭 Roteiro Secreto 24h", "O perdedor prepara uma sequência de 5 surpresas ao longo de 24 horas para encantar o vencedor.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_24h_surprises", remoteCompatible = true),
        AuctionItemCard("l12", "💫 Pacto do Reencontro Épico", "Experiência lendária à distância: garante uma noite completa de surpresas planejadas para o próximo encontro presencial.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_epic_reunion", remoteCompatible = true),
        AuctionItemCard("l13", "🕯️ Ritual Sensorial Completo", "Uma hora inteira dedicada aos cinco sentidos — aromas, sabores, música, vendas e carícias sem pressa.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_five_senses", remoteCompatible = false),
        AuctionItemCard("l14", "🃏 Carta Suprema de Inversão", "Permite trocar toda a ordem de comando da noite e criar uma regra personalizada do jogo.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_supreme_rule", remoteCompatible = true),
        AuctionItemCard("l15", "🌟 Noite Sem Relógio", "Zero celular, zero pressa e dedicação integral ao prazer e conexão de vocês dois até amanhecer.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_timeless_night", remoteCompatible = false),
        AuctionItemCard("l16", "🏆 Grande Prêmio da Cumplicidade", "O vencedor escolhe um sonho a dois (viagem, jantar ou experiência inédita) para colocarem na agenda oficial.", AuctionRarity.LENDARIA, 5, semanticGroup = "auction_bucket_list", remoteCompatible = true)
    )
}
