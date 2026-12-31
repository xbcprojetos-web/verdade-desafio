package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch Pack: Romantic, Sensual, Sensory & Control Dares and Truths (Levels 1 to 4)
 */
object BatchPackRomanticAndSensual {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // ==========================================
            // VERDADES - NÍVEIS 1 E 2 (ROMANCE & CONEXÃO)
            // ==========================================
            UniversalContentLibrary.createTruth(
                "TRUTH_0101", 
                "[PLAYER], qual foi o exato momento em que você percebeu que estava completamente apaixonado(a) por [TARGET]?", 
                1, 
                listOf("Memórias", "InícioDeTudo", "Romance")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0102", 
                "[PLAYER], qual é a mania engraçada ou fofa de [TARGET] que você finge que não liga, mas no fundo acha adorável?", 
                1, 
                listOf("Cotidiano", "Carinho", "Afeição")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0103", 
                "[PLAYER], se você pudesse reviver um único dia da história de vocês dois juntos, qual dia escolheria e por quê?", 
                1, 
                listOf("Nostalgia", "Marcante", "HistóriaDoCasal")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0104", 
                "[PLAYER], qual é a sua linguagem do amor principal no relacionamento com [TARGET]: palavras de afirmação, tempo de qualidade, presentes, atos de serviço ou toque físico?", 
                1, 
                listOf("LinguagemDoAmor", "Sintonia", "Conhecimento")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0201", 
                "[PLAYER], qual elogio vindo de [TARGET] faz você se sentir a pessoa mais especial do mundo?", 
                2, 
                listOf("Elogio", "Autoestima", "Afeto")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0202", 
                "[PLAYER], qual característica física ou de personalidade de [TARGET] fez você sentir aquela 'química instantânea' no primeiro encontro?", 
                2, 
                listOf("Atração", "PrimeiroEncontro", "Química")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0203", 
                "[PLAYER], qual é o sonho ou projeto de vida a dois com [TARGET] que mais te deixa ansioso(a) para realizar no futuro?", 
                2, 
                listOf("Futuro", "Planos", "ConexãoProfunda")
            ),
            UniversalContentLibrary.createTruth(
                "TRUTH_0204", 
                "[PLAYER], qual detalhe na rotina de vocês dois faz você ter a certeza de que escolheu a pessoa certa para estar ao seu lado?", 
                2, 
                listOf("Parceria", "Cotidiano", "Amor")
            ),

            // ==========================================
            // DESAFIOS - NÍVEIS 1 E 2 (ROMANCE & AFETO)
            // ==========================================
            UniversalContentLibrary.createDare(
                "DARE_0101", 
                "[PLAYER], olhe nos olhos de [TARGET] por 60 segundos sem desviar o olhar ou rir, finalizando com um abraço bem apertado de 30 segundos.", 
                1, 
                listOf("ContatoVisual", "Abraço", "Conexão")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0102", 
                "[PLAYER], crie um título de livro que resuma a história de vocês até hoje e explique para [TARGET] por que escolheu esse nome.", 
                1, 
                listOf("Romance", "Criatividade", "SemContato")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0103", 
                "[PLAYER], faça uma dança lenta coladinho(a) com [TARGET] por 1 minuto, mesmo que não haja música tocando no ambiente.", 
                1, 
                listOf("DançaLenta", "Carinho", "Achego")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0201", 
                "[PLAYER], faça uma massagem relaxante nos ombros e no pescoço de [TARGET] por 2 minutos, sussurrando algo carinhoso ao final.", 
                2, 
                listOf("Massagem", "Cuidado", "Relaxamento")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0202", 
                "[PLAYER], dê um beijo carinhoso na testa, nas duas bochechas e nas mãos de [TARGET], dedicando uma palavra de afeto a cada toque.", 
                2, 
                listOf("Carinho", "BeijoSuave", "Romance")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0203", 
                "[PLAYER], deite a cabeça no colo de [TARGET] por 90 segundos enquanto deixa ele(a) fazer carinho no seu cabelo e rosto.", 
                2, 
                listOf("Cafuné", "Achego", "IntimidadeLeve")
            ),

            // ==========================================
            // DESAFIOS - NÍVEIS 3 E 4 (SENSORIAL & PRIVAÇÃO)
            // ==========================================
            UniversalContentLibrary.createDare(
                "DARE_0301", 
                "[PLAYER], venda os olhos de [TARGET] e passe três partes diferentes do seu corpo (ex: lábios, ponta do nariz, cabelos) no rosto e pescoço dele(a) para que adivinhe o que é.", 
                3, 
                listOf("Venda", "Tátil", "Mistério")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0302", 
                "[PLAYER], deslize uma pedrinha de gelo (ou a ponta dos dedos bem gelados) do pescoço até o umbigo de [TARGET], aquecendo a pele em seguida com sopros mornos e beijos sutis por 1 minuto.", 
                3, 
                listOf("Temperatura", "Contraste", "Sensação")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0303", 
                "[PLAYER], coloque a música mais sensual da sua playlist e use apenas a ponta das unhas para fazer arrepiar as costas e braços de [TARGET] no ritmo do som por 90 segundos.", 
                3, 
                listOf("Música", "ToqueLeve", "Arrepio", "Sensual")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0401", 
                "[PLAYER], com [TARGET] de olhos fechados, passe a língua suavemente no lóbulo da orelha dele(a) e faça uma trilha de beijos lentos descendo pelo pescoço e clavícula por 90 segundos sem pausa.", 
                4, 
                listOf("PrivaçãoSensorial", "Pescoço", "BeijoSensual")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0402", 
                "[PLAYER], passe um creme hidratante ou óleo nas mãos e faça uma massagem provocante na parte interna das coxas de [TARGET], parando a 2 centímetros da zona íntima por 2 minutos.", 
                4, 
                listOf("MassagemProibida", "Óleo", "Expectativa")
            ),

            // ==========================================
            // DESAFIOS - NÍVEIS 3 E 4 (INVERSÃO & CONTROLE)
            // ==========================================
            UniversalContentLibrary.createDare(
                "DARE_0304", 
                "[PLAYER], assuma a postura de liderança: determine exatamente como e onde [TARGET] deve sentar, e ordene que ele(a) te dê 3 beijos no ritmo que você ditar.", 
                3, 
                listOf("Controle", "Liderança", "Ordem")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0305", 
                "[PLAYER], inverta os papéis: se você costuma ser mais tímido(a), tome a iniciativa e dê um beijo provocante na boca de [TARGET] segurando firmemente na cintura/nuca dele(a) por 45 segundos.", 
                3, 
                listOf("Inversão", "Atitude", "BeijoFirme")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0306", 
                "[PLAYER], proíba [TARGET] de tocar em você com as mãos por 60 segundos. Durante esse tempo, provoque o corpo dele(a) usando apenas o seu rosto, boca e respiração.", 
                3, 
                listOf("LimiteDeTempo", "Provocação", "Autocontrole", "Sensual")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0403", 
                "[PLAYER], assuma o controle total por 2 minutos: conduza a mão de [TARGET] para que ele(a) toque o seu corpo exatamente no ritmo e intensidade que você pedir sussurrando no ouvido dele(a).", 
                4, 
                listOf("InversãoDeControle", "Sussurro", "Guiado")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0404", 
                "[PLAYER], sente-se no colo de [TARGET] e proíba-o(a) de se mover ou falar por 90 segundos, enquanto você faz movimentos lentos de quadril e distribui mordidinhas no pescoço dele(a).", 
                4, 
                listOf("LapDance", "ControleTotal", "Sedução")
            ),
            UniversalContentLibrary.createDare(
                "DARE_0405", 
                "[PLAYER], segure delicadamente as mãos de [TARGET] acima da cabeça dele(a) e faça uma sessão de beijos provocantes na virilha por cima da roupa por 1 minuto sem que ele(a) possa redefinir o ritmo.", 
                4, 
                listOf("RestriçãoLeve", "Inversão", "Provocação")
            )
        ).map { it.copy(casal = true, grupo = false, festa = false, modoSuportado = listOf("Casal"), quantidadeMaxima = 2) }
    }
}
