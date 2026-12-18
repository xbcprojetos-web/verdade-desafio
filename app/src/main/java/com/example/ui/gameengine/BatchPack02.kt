package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 02: Physical Dare Cards (BP02_DARE_001 to BP02_DARE_011)
 */
object BatchPack02 {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // Level 3 (3 items)
            UniversalContentLibrary.createDare("BP02_DARE_001", "[PLAYER], dê um beijo apaixonado na boca de [TARGET] que dure pelo menos 15 segundos.", 3, listOf("Beijo", "Paixão"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_002", "[PLAYER], sente-se bem perto de [TARGET] e faça carinho na coxa dele(a) por 1 minuto.", 3, listOf("Carinho", "Sensual"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_003", "[PLAYER], passe o dedo suavemente pelos lábios de [TARGET] e depois dê um selinho demorado.", 3, listOf("Lábios", "Sedução"), casal = true, grupo = false),

            // Level 4 (5 items)
            UniversalContentLibrary.createDare("BP02_DARE_004", "[PLAYER], faça uma massagem sensual nas mãos e braços de [TARGET] usando um creme ou óleo.", 4, listOf("MassagemSensual", "Óleo"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_005", "[PLAYER], dê um beijo demorado no pescoço de [TARGET] e depois dê uma leve mordidinha fofa na orelha.", 4, listOf("BeijoQuente", "Mordidinha"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_006", "[PLAYER], tire uma peça de roupa leve (como sapato, casaco ou acessório) escolhida por [TARGET].", 4, listOf("Ousadia", "Desafio"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_007", "[PLAYER], sente-se no colo de [TARGET] ou puxe-o(a) para perto por 1 rodada inteira.", 4, listOf("Proximidade", "Intimidade"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_008", "[PLAYER], faça um carinho arrepiante descendo as mãos pelas costas de [TARGET].", 4, listOf("Toque", "Arrepio"), casal = true, grupo = false),

            // Level 5 (3 items)
            UniversalContentLibrary.createDare("BP02_DARE_009", "[PLAYER], sussurre no ouvido de [TARGET] exatamente qual desejo secreto você quer realizar juntos hoje.", 5, listOf("Desejo", "Segredo"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_010", "[PLAYER], dê um beijo de tirar o fôlego em [TARGET] segurando firme sua cintura.", 5, listOf("BeijoArdente", "Entrega"), casal = true, grupo = false),
            UniversalContentLibrary.createDare("BP02_DARE_011", "[PLAYER], faça um convite irrecusável para uma noite de paixão sem limites olhando nos olhos de [TARGET].", 5, listOf("Convite", "Sedutora"), casal = true, grupo = false)
        )
    }
}
