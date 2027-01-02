package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 01: Curated Truth Cards (BP01_TRUTH_001 to BP01_TRUTH_025)
 */
object BatchPack01 {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            UniversalContentLibrary.createTruth("BP01_TRUTH_001", "[PLAYER], qual foi o primeiro pensamento que passou pela sua cabeça quando viu [TARGET] pela primeira vez?", 1, listOf("PrimeiraImpressao", "Curiosidade"), casal = true, grupo = true),
            UniversalContentLibrary.createTruth("BP01_TRUTH_002", "[PLAYER], qual é a mania mais engraçada ou fofa de [TARGET] que você nunca confessou que adora?", 1, listOf("Mania", "Fofo"), casal = true, grupo = false, festa = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_003", "[PLAYER], se você pudesse mudar um hábito diário de [TARGET] sem ele(a) saber, qual seria?", 1, listOf("Habito", "Cotidiano"), casal = true, grupo = true),
            UniversalContentLibrary.createTruth("BP01_TRUTH_004", "[PLAYER], é verdade que você já olhou as redes sociais de [TARGET] antes mesmo de se conhecerem pessoalmente?", 1, listOf("Curiosidade", "RedesSociais"), casal = true, grupo = true),
            UniversalContentLibrary.createTruth("BP01_TRUTH_005", "[PLAYER], qual música ou canção te faz lembrar de um momento inesquecível com [TARGET]?", 1, listOf("Musica", "Memoria"), casal = true, grupo = true),
            UniversalContentLibrary.createTruth("BP01_TRUTH_006", "[PLAYER], qual foi a roupa ou visual de [TARGET] que mais chamou sua atenção até hoje?", 2, listOf("Visual", "Atração"), casal = true, grupo = false, festa = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_007", "[PLAYER], se pudessem fazer uma viagem espontânea de fim de semana agora mesmo, para onde você levaria [TARGET]?", 2, listOf("Viagem", "Romance"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_008", "[PLAYER], qual foi a maior surpresa que [TARGET] já te fez que te deixou sem palavras?", 2, listOf("Surpresa", "Carinho"), casal = true, grupo = true),
            UniversalContentLibrary.createTruth("BP01_TRUTH_009", "[PLAYER], é verdade que você já sentiu um ciúme bobo de [TARGET] por algo sem tanta importância?", 2, listOf("Ciumes", "Sinceridade"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_010", "[PLAYER], qual palavra ou frase que [TARGET] diz que faz seu coração acelerar imediatamente?", 2, listOf("Palavra", "Efeito"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_011", "[PLAYER], qual é a lembrança mais romântica que você guarda de um encontro com [TARGET]?", 2, listOf("Encontro", "Nostalgia"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_012", "[PLAYER], qual carinho físico de [TARGET] é o seu ponto fraco indiscutível?", 3, listOf("Toque", "Carinho", "Sensual"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_013", "[PLAYER], é verdade que você já teve um sonho ousado com [TARGET] e ficou com vergonha de contar no dia seguinte?", 3, listOf("Sonho", "Picante"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_014", "[PLAYER], qual foi a atitude inesperada de [TARGET] que aumentou sua confiança e mudou a forma como você enxerga a relação de vocês?", 3, listOf("Confiança", "Conexão", "Profundo"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_015", "[PLAYER], se [TARGET] te fizesse uma proposta bem audaciosa esta noite, qual seria a sua reação imediata?", 3, listOf("Desafio", "Ousadia"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_016", "[PLAYER], qual lugar da casa você acha que tem o clima mais perfeito para um momento romântico a dois com [TARGET]?", 3, listOf("Clima", "Intimidade"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_017", "[PLAYER], qual elogio de [TARGET] mexeu com a sua autoestima de um jeito inesquecível?", 3, listOf("Elogio", "Autoestima"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_018", "[PLAYER], qual fantasia leve ou surpresa sensual você adoraria realizar com [TARGET] nos próximos dias?", 4, listOf("Fantasia", "Picante"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_019", "[PLAYER], qual foi o beijo mais ardente que [TARGET] já te deu e onde ele aconteceu?", 4, listOf("Beijo", "Paixão"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_020", "[PLAYER], se você tivesse que descrever o poder de sedução de [TARGET] em uma única palavra, qual seria?", 4, listOf("Sedução", "Atração"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_021", "[PLAYER], qual tipo de toque de [TARGET] te deixa completamente entregue ao momento sem qualquer defesa?", 4, listOf("Toque", "Entrega"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_022", "[PLAYER], é verdade que você sente um desejo incontrolável por [TARGET] quando ele(a) usa um perfume específico?", 4, listOf("Perfume", "Desejo"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_023", "[PLAYER], qual é o seu maior segredo para manter a chama do relacionamento sempre acesa com [TARGET]?", 5, listOf("Segredo", "Chama"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_024", "[PLAYER], se pudessem vivenciar uma noite de paixão sem limites hoje, qual seria o primeiro pedido que você faria a [TARGET]?", 5, listOf("Ousadia", "PaixaoTotal"), casal = true, grupo = false),
            UniversalContentLibrary.createTruth("BP01_TRUTH_025", "[PLAYER], qual é a maior loucura de amor que você estaria disposto(a) a fazer por [TARGET] sem pensar duas vezes?", 5, listOf("Loucura", "AmorPuro"), casal = true, grupo = false)
        )
    }
}
