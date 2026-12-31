package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem
import com.example.ui.gameengine.UniversalContentLibrary.createTruth
import com.example.ui.gameengine.UniversalContentLibrary.createWouldYouRather

/**
 * Reconstrução Editorial — Verdades e Você Prefere para Casal e Partidas à Distância (Níveis 1 a 5).
 * Equilibra romance, humor a dois, memórias, conexão emocional profunda, comunicação,
 * experiências digitais, sedução elegante e ousadia adulta sem clichês repetitivos.
 */
object BatchPackEditorialTruthsCoupleAndWyr {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // ======================== NÍVEL 1 — LEVE, MEMÓRIAS E HUMOR A DOIS ========================
            createTruth("ED_TC_101", "[PLAYER], qual pequeno detalhe da rotina de [TARGET] faz você sorrir mesmo num dia cansativo?", 1, listOf("Romance", "Cotidiano", "Afeto"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_102", "[PLAYER], qual comida caseira ou pedido de delivery você sempre associa imediatamente a estar com [TARGET]?", 1, listOf("Memória", "Cotidiano", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_103", "[PLAYER], qual foi a cena mais engraçada que já aconteceu entre vocês dois e quase ninguém mais viu?", 1, listOf("Humor", "Memória", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_104", "[PLAYER], qual apelido interno ou piada de vocês dois nunca perde a graça para você?", 1, listOf("Humor", "Cumplicidade", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_105", "[PLAYER], qual música você colocaria na abertura de um filme sobre o dia em que vocês se conheceram?", 1, listOf("Música", "Memória", "Romance"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_106", "[PLAYER], o que [TARGET] faz quando está concentrado(a) que você acha irresistivelmente fofo ou curioso?", 1, listOf("Observação", "Romance", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_107", "[PLAYER], qual programa simples de domingo com [TARGET] ganha facilmente de qualquer evento caro?", 1, listOf("Preferências", "Cumplicidade", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_108", "[PLAYER], qual mensagem antiga de [TARGET] você já releu mais de uma vez só porque aqueceu seu coração?", 1, listOf("Digital", "Memória", "Romance"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_109", "[PLAYER], qual hábito seu você acabou pegando de [TARGET] sem nem perceber?", 1, listOf("Cumplicidade", "Humor", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_110", "[PLAYER], se vocês fossem abrir um negócio inusitado juntos amanhã, o que cada um faria melhor?", 1, listOf("Criatividade", "Futuro", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_111", "[PLAYER], qual foto de vocês dois você colocaria num porta-retrato sem pensar duas vezes?", 1, listOf("Memória", "Digital", "Romance"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_112", "[PLAYER], qual gesto discreto de [TARGET] te faz sentir cuidado(a) mesmo quando ele(a) não diz nada?", 1, listOf("Conexão", "Afeto", "Romance"), casal = true, grupo = false, festa = false),

            // ======================== NÍVEL 2 — CONEXÃO, CUMPLICIDADE E FLERTE ========================
            createTruth("ED_TC_201", "[PLAYER], qual foi o primeiro sinal claro de que a sintonia com [TARGET] era diferente de tudo que você já viveu?", 2, listOf("Conexão", "Memória", "Romance"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_202", "[PLAYER], qual tipo de elogio vindo de [TARGET] te deixa instantaneamente sem graça — no bom sentido?", 2, listOf("Flerte", "Romance", "Emoção"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_203", "[PLAYER], qual destino dos sonhos você imagina explorando de mãos livres e sem pressa ao lado de [TARGET]?", 2, listOf("Viagem", "Futuro", "Romance"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_204", "[PLAYER], quando vocês estão longe um do outro, em que horário do dia a saudade de [TARGET] bate mais forte?", 2, listOf("Remoto", "Saudade", "Conexão"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_205", "[PLAYER], qual detalhe da voz de [TARGET] em um áudio ou ligação muda completamente o seu humor?", 2, listOf("Remoto", "Digital", "Flerte"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_206", "[PLAYER], qual atividade nova você morre de vontade de experimentar pela primeira vez com [TARGET] este ano?", 2, listOf("Aventura", "Futuro", "Cumplicidade"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_207", "[PLAYER], qual foi a vez em que [TARGET] te surpreendeu com uma maturidade ou sensibilidade que você não esperava?", 2, listOf("Conexão", "Admiração", "Profundo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_208", "[PLAYER], se pudesse recriar um encontro de cinema sob medida para [TARGET], qual seria o cenário e a trilha sonora?", 2, listOf("Criatividade", "Romance", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_209", "[PLAYER], qual roupa ou cor que [TARGET] usa faz você perder o foco da conversa por alguns segundos?", 2, listOf("Flerte", "Visual", "Atração"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_210", "[PLAYER], o que você acha que vocês dois fazem melhor como dupla do que a maioria dos casais?", 2, listOf("Cumplicidade", "Conexão", "Casal"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_211", "[PLAYER], qual é a melhor forma de [TARGET] te acalmar quando você está estressado(a) depois de um dia puxado?", 2, listOf("Conexão", "Cuidado", "Comunicação"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_212", "[PLAYER], qual gesto de flerte antigo vocês deveriam trazer de volta para o dia a dia?", 2, listOf("Flerte", "Romance", "Cumplicidade"), casal = true, grupo = false, festa = false),

            // ======================== NÍVEL 3 — PROFUNDIDADE, TENSÃO E SEDUÇÃO ELEGANTE ========================
            createTruth("ED_TC_301", "[PLAYER], qual conversa sincera que vocês tiveram fortaleceu mais a confiança entre vocês?", 3, listOf("Conexão", "Profundo", "Confiança"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_302", "[PLAYER], qual olhar ou expressão específica de [TARGET] te avisa na hora que o clima mudou para provocação?", 3, listOf("Sedução", "Olhar", "Química"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_303", "[PLAYER], o que [TARGET] poderia sussurrar ou mandar por mensagem no meio da tarde para deixar você contando os minutos até a noite?", 3, listOf("Remoto", "Sedução", "Provocação"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_304", "[PLAYER], qual parte do corpo de [TARGET] você mais gosta de observar de longe antes mesmo de tocar?", 3, listOf("Sedução", "Visual", "Desejo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_305", "[PLAYER], qual insegurança pequena sua diminuiu bastante desde que você passou a dividir a vida com [TARGET]?", 3, listOf("Vulnerabilidade", "Conexão", "Profundo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_306", "[PLAYER], qual ambiente fora da rotina — hotel, praia à noite, chalé ou carro estacionado — mais acende sua imaginação com [TARGET]?", 3, listOf("Sedução", "Fantasia", "Cenário"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_307", "[PLAYER], qual é a maneira mais irresistível de [TARGET] quebrar o gelo quando quer te seduzir de surpresa?", 3, listOf("Sedução", "Iniciativa", "Química"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_308", "[PLAYER], qual sonho a dois você ainda tem um pouco de frio na barriga de compartilhar em voz alta?", 3, listOf("Conexão", "Futuro", "Vulnerabilidade"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_309", "[PLAYER], você prefere quando a tensão entre vocês cresce ao longo do dia por mensagens ou quando explode de surpresa ao se encontrarem?", 3, listOf("Remoto", "Sedução", "Ritmo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_310", "[PLAYER], qual gesto de carinho durante uma discussão já desarmou você na hora?", 3, listOf("Conexão", "Comunicação", "Romance"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_311", "[PLAYER], qual detalhe da personalidade de [TARGET] desperta mais admiração e desejo ao mesmo tempo?", 3, listOf("Sedução", "Conexão", "Admiração"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_312", "[PLAYER], qual trilha sonora ou ritmo musical combina exatamente com a química de vocês a sós?", 3, listOf("Música", "Sedução", "Sensorial"), casal = true, grupo = false, festa = false),

            // ======================== NÍVEL 4 — OUSADIA, INTIMIDADE E SINCERIDADE SEM FILTRO ========================
            createTruth("ED_TC_401", "[PLAYER], qual cenário de roleplay criativo você acha que faria vocês dois entrarem totalmente no personagem?", 4, listOf("Ousadia", "Roleplay", "Sedução"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_402", "[PLAYER], qual tipo de elogio mais direto e ousado vindo de [TARGET] aumenta instantaneamente sua confiança na intimidade?", 4, listOf("Intimidade", "Comunicação", "Sedução"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_403", "[PLAYER], qual novidade sensorial — venda, gelo, óleos aromáticos ou música específica — você quer priorizar na próxima noite especial?", 4, listOf("Sensorial", "Sedução", "Intimidade"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_404", "[PLAYER], qual é o ritmo ideal de preliminar para você quando não existe pressa nenhuma no relógio?", 4, listOf("Intimidade", "Comunicação", "Ritmo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_405", "[PLAYER], em que momento você mais gosta de assumir o comando total com [TARGET] — e quando prefere apenas se entregar?", 4, listOf("Ousadia", "Controle", "Intimidade"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_406", "[PLAYER], qual lembrança de uma noite inesquecível com [TARGET] ainda volta à sua mente nos momentos mais aleatórios?", 4, listOf("Memória", "Sedução", "Desejo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_407", "[PLAYER], qual tabu ou vergonha boba você gostaria de deixar de lado para aproveitar ainda mais a cumplicidade de vocês?", 4, listOf("Vulnerabilidade", "Intimidade", "Confiança"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_408", "[PLAYER], se [TARGET] te desse um cheque em branco de 2 horas a sós com controle total do roteiro, por onde você começaria?", 4, listOf("Ousadia", "Fantasia", "Sedução"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_409", "[PLAYER], qual frase ou tom de voz de [TARGET] durante um momento à distância consegue acender o clima imediatamente?", 4, listOf("Remoto", "Sedução", "Digital"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_410", "[PLAYER], o que você gostaria que [TARGET] soubesse sobre o que mais te dá prazer e que talvez nunca tenha dito com todas as letras?", 4, listOf("Intimidade", "Comunicação", "Sinceridade"), casal = true, grupo = false, festa = false),

            // ======================== NÍVEL 5 — CLÍMAX EMOCIONAL, ENTREGA E DESEJO ADULTO ========================
            createTruth("ED_TC_501", "[PLAYER], qual desejo guardado a sete chaves você sente segurança suficiente para revelar a [TARGET] hoje?", 5, listOf("Confissão", "Intimidade", "Ousadia"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_502", "[PLAYER], o que transforma uma noite boa em uma experiência absolutamente inesquecível na sua visão com [TARGET]?", 5, listOf("Intimidade", "Conexão", "Clímax"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_503", "[PLAYER], se vocês criassem um 'cardápio secreto do casal' com três experiências novas para testar este mês, quais entrariam no topo?", 5, listOf("Ousadia", "Fantasia", "Criatividade"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_504", "[PLAYER], qual foi a vez em que você sentiu a conexão emocional e física com [TARGET] mais sincronizada do que nunca?", 5, listOf("Conexão", "Intimidade", "Memória"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_505", "[PLAYER], qual promessa de cumplicidade você faz para [TARGET] quando imagina vocês dois daqui a muitos anos?", 5, listOf("Conexão", "Romance", "Profundo"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_506", "[PLAYER], qual desafio de autocontrole ou provocação lenta você adoraria propor a [TARGET] hoje à noite?", 5, listOf("Ousadia", "Sedução", "Provocação"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_507", "[PLAYER], se vocês pudessem viver uma escapada secreta de 48 horas sem celular nem obrigações, qual seria a regra número um da viagem?", 5, listOf("Fantasia", "Aventura", "Sedução"), casal = true, grupo = false, festa = false),
            createTruth("ED_TC_508", "[PLAYER], qual é a confissão mais intensa e verdadeira que você sente vontade de dizer olhando fundo para [TARGET] agora?", 5, listOf("Conexão", "Vulnerabilidade", "Clímax"), casal = true, grupo = false, festa = false),

            // ======================== VOCÊ PREFERE — CASAL (ROMANCE, ROTINA, REMOTO, SEDUÇÃO) ========================
            createWouldYouRather("ED_WYR_C_01", "[PLAYER], você prefere cozinhar uma receita nova rindo da bagunça com [TARGET] ou pedir o prato favorito e maratonar filmes sem sair do sofá?", 1, listOf("Cotidiano", "Romance", "Preferências"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_02", "[PLAYER], você prefere receber um bilhete surpresa escondido na mochila ou um áudio carinhoso inesperado no meio da tarde?", 1, listOf("Romance", "Remoto", "Carinho"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_03", "[PLAYER], você prefere uma viagem de estrada sem roteiro fixo com [TARGET] ou um hotel impecável com tudo planejado?", 1, listOf("Viagem", "Preferências", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_04", "[PLAYER], você prefere passar um pôr do sol em silêncio abraçado(a) a [TARGET] ou conversar madrugada adentro tomando vinho ou café?", 2, listOf("Romance", "Conexão", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_05", "[PLAYER], você prefere que [TARGET] planeje um encontro surpresa completo ou escolherem cada detalhe juntos na hora?", 2, listOf("Romance", "Surpresa", "Preferências"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_06", "[PLAYER], estando à distância, você prefere assistir ao mesmo filme em chamada de voz com [TARGET] ou trocar mensagens provocantes a noite toda?", 2, listOf("Remoto", "Digital", "Flerte"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_07", "[PLAYER], você prefere uma noite com luz baixa e música lenta ou uma madrugada espontânea cheia de risadas e improvisos?", 2, listOf("Clima", "Preferências", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_08", "[PLAYER], você prefere descobrir instantaneamente o próximo presente de [TARGET] ou ganhar uma noite inteira de mimos surpresa?", 1, listOf("Surpresa", "Carinho", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_09", "[PLAYER], você prefere que [TARGET] assuma o comando total de uma noite romântica ou ditar você cada passo da noite?", 3, listOf("Sedução", "Controle", "Preferências"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_10", "[PLAYER], você prefere uma provocação lenta que dura horas antes do primeiro beijo ou uma iniciativa arrebatadora de surpresa?", 3, listOf("Sedução", "Ritmo", "Química"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_11", "[PLAYER], você prefere uma massagem aromática com música suave ou uma brincadeira sensorial com olhos vendados?", 3, listOf("Sensorial", "Sedução", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_12", "[PLAYER], você prefere reviver o primeiro beijo de vocês com a memória de hoje ou criar um encontro inédito fingindo que acabaram de se conhecer?", 3, listOf("Roleplay", "Romance", "Memória"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_13", "[PLAYER], você prefere receber três elogios ousados sussurrados no ouvido ou uma carta picante para abrir só quando chegar em casa?", 3, listOf("Sedução", "Criatividade", "Remoto"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_14", "[PLAYER], você prefere passar a noite inteira sob luz de velas num chalé ou acordar tarde num quarto de hotel com vista para o mar?", 2, listOf("Romance", "Viagem", "Clima"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_15", "[PLAYER], você prefere testar uma fantasia nova combinada antes ou deixar [TARGET] surpreender você dentro dos limites acordados?", 4, listOf("Ousadia", "Fantasia", "Confiança"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_16", "[PLAYER], você prefere uma noite de jogos competitivos valendo desejos ou um encontro 100% focado em conexão lenta e carinho?", 2, listOf("Competição", "Romance", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_17", "[PLAYER], você prefere que [TARGET] sempre saiba exatamente quando você quer um abraço ou quando você quer provocação?", 3, listOf("Conexão", "Sedução", "Casal"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_18", "[PLAYER], você prefere uma madrugada intensa de paixão sem pausa ou uma manhã preguiçosa cheia de carícias demoradas?", 4, listOf("Intimidade", "Ritmo", "Sedução"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_19", "[PLAYER], você prefere fazer um pacto de 1 semana trocando elogios diários inesperados ou 1 semana planejando pequenas surpresas?", 2, listOf("Romance", "Cumplicidade", "Remoto"), casal = true, grupo = false, festa = false),
            createWouldYouRather("ED_WYR_C_20", "[PLAYER], você prefere que o clímax da noite aconteça em total silêncio trocando olhares ou com provocações sussurradas no ouvido?", 4, listOf("Sensorial", "Intimidade", "Sedução"), casal = true, grupo = false, festa = false)
        )
    }
}
