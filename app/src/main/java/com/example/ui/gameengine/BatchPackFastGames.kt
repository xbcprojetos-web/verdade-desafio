package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch Pack Fast Games: Eu Nunca & Você Prefere (Levels 1 to 5)
 */
object BatchPackFastGames {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // --- NÍVEL 1 (Suave / Quebra-Gelo) ---
            UniversalContentItem(
                id = "NEVER_0101", 
                textTemplate = "[PLAYER], eu nunca fingi que esqueci algo só para [TARGET] fazer para mim.", 
                categoria = "Eu Nunca", 
                subcategoria = "Confissão", 
                nivelIntensidade = 1, 
                tags = listOf("Migue", "Cotidiano")
            ),
            UniversalContentItem(
                id = "NEVER_0102", 
                textTemplate = "[PLAYER], eu nunca pesquisei as redes sociais de [TARGET] em segredo antes de termos o primeiro encontro.", 
                categoria = "Eu Nunca", 
                subcategoria = "Confissão", 
                nivelIntensidade = 1, 
                tags = listOf("Stalking", "Início")
            ),
            UniversalContentItem(
                id = "WOULD_0101", 
                textTemplate = "[PLAYER], você prefere passar o fim de semana inteiro vendo filmes debaixo do cobertor com [TARGET] ou ir para uma festa animada juntos?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 1, 
                tags = listOf("EstiloDeVida", "Casal")
            ),
            UniversalContentItem(
                id = "WOULD_0102", 
                textTemplate = "[PLAYER], você prefere receber uma massagem nos pés ou um cafuné demorado na cabeça de [TARGET] após um dia cansativo?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 1, 
                tags = listOf("Aconchego", "Carinho")
            ),

            // --- NÍVEL 2 (Conexão & Afeto) ---
            UniversalContentItem(
                id = "NEVER_0201", 
                textTemplate = "[PLAYER], eu nunca guardei uma peça de roupa com o cheiro de [TARGET] só para matar a saudade.", 
                categoria = "Eu Nunca", 
                subcategoria = "Romance", 
                nivelIntensidade = 2, 
                tags = listOf("Cheiro", "Saudade")
            ),
            UniversalContentItem(
                id = "NEVER_0202", 
                textTemplate = "[PLAYER], eu nunca ensaiei uma frase bonitinha na frente do espelho antes de dizer para [TARGET].", 
                categoria = "Eu Nunca", 
                subcategoria = "Confissão", 
                nivelIntensidade = 2, 
                tags = listOf("Timidez", "Romance")
            ),
            UniversalContentItem(
                id = "WOULD_0201", 
                textTemplate = "[PLAYER], você prefere que [TARGET] te acorde com beijos lentos no pescoço ou com um café da manhã na cama?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 2, 
                tags = listOf("Manhã", "Mimo")
            ),
            UniversalContentItem(
                id = "WOULD_0202", 
                textTemplate = "[PLAYER], você prefere um abraço apertado de 2 minutos em silêncio ou ouvir uma declaração apaixonada de [TARGET]?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 2, 
                tags = listOf("Afeto", "Conexão")
            ),

            // --- NÍVEL 3 (Provocação & Sedução) ---
            UniversalContentItem(
                id = "NEVER_0301", 
                textTemplate = "[PLAYER], eu nunca mandei uma foto provocante para [TARGET] enquanto estávamos em um compromisso chato.", 
                categoria = "Eu Nunca", 
                subcategoria = "Sedução", 
                nivelIntensidade = 3, 
                tags = listOf("Nudes", "Provocação")
            ),
            UniversalContentItem(
                id = "NEVER_0302", 
                textTemplate = "[PLAYER], eu nunca provoquei [TARGET] com toques discretos por baixo da mesa durante um jantar.", 
                categoria = "Eu Nunca", 
                subcategoria = "Sedução", 
                nivelIntensidade = 3, 
                tags = listOf("Ousadia", "Discreta")
            ),
            UniversalContentItem(
                id = "WOULD_0301", 
                textTemplate = "[PLAYER], você prefere que [TARGET] sussurre sacanagens no seu ouvido em um lugar público ou receba olhares maliciosos de longe?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 3, 
                tags = listOf("Sussurro", "Provocação")
            ),
            UniversalContentItem(
                id = "WOULD_0302", 
                textTemplate = "[PLAYER], você prefere dar um beijo cinematográfico de língua em [TARGET] na chuva ou sob a luz da lua em uma praia deserta?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 3, 
                tags = listOf("Beijo", "Clima")
            ),

            // --- NÍVEL 4 (Ousadia & Intimidade) ---
            UniversalContentItem(
                id = "NEVER_0401", 
                textTemplate = "[PLAYER], eu nunca fingi estar dormindo só para [TARGET] tomar a iniciativa e me provocar na cama.", 
                categoria = "Eu Nunca", 
                subcategoria = "Picante", 
                nivelIntensidade = 4, 
                tags = listOf("Iniciativa", "Provocação")
            ),
            UniversalContentItem(
                id = "NEVER_0402", 
                textTemplate = "[PLAYER], eu nunca tive uma fantasia explícita com [TARGET] usando uma lingerie/roupa específica que ele(a) nunca usou.", 
                categoria = "Eu Nunca", 
                subcategoria = "Fantasia", 
                nivelIntensidade = 4, 
                tags = listOf("Lingerie", "Visual")
            ),
            UniversalContentItem(
                id = "WOULD_0401", 
                textTemplate = "[PLAYER], você prefere ter uma sessão de preliminares de 1 hora inteira com [TARGET] ou ir direto para um sexo rápido e selvagem de 10 minutos?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 4, 
                tags = listOf("Preliminares", "Ritmo")
            ),
            UniversalContentItem(
                id = "WOULD_0402", 
                textTemplate = "[PLAYER], você prefere que [TARGET] tire sua roupa peça por peça bem devagar com os dentes ou rasgue/puxe com vontade de uma vez só?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 4, 
                tags = listOf("Despir", "Intensidade")
            ),

            // --- NÍVEL 5 (Extremo & Paixão) ---
            UniversalContentItem(
                id = "NEVER_0501", 
                textTemplate = "[PLAYER], eu nunca pesquisei ou comprei um brinquedo erótico ou acessório de BDSM pensando exclusivamente em usar com [TARGET].", 
                categoria = "Eu Nunca", 
                subcategoria = "Fetiche", 
                nivelIntensidade = 5, 
                tags = listOf("Acessórios", "Fetiche")
            ),
            UniversalContentItem(
                id = "NEVER_0502", 
                textTemplate = "[PLAYER], eu nunca pratiquei edging (controle de orgasmo) sozinho(a) pensando em uma transa específica que tive com [TARGET].", 
                categoria = "Eu Nunca", 
                subcategoria = "ConfissãoIntensa", 
                nivelIntensidade = 5, 
                tags = listOf("Edging", "Orgasmo")
            ),
            UniversalContentItem(
                id = "WOULD_0501", 
                textTemplate = "[PLAYER], você prefere passar uma noite inteira totalmente vendado(a) e algemado(a) sob o controle de [TARGET] ou ter o controle absoluto sobre ele(a)?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 5, 
                tags = listOf("BDSM", "Dominação")
            ),
            UniversalContentItem(
                id = "WOULD_0502", 
                textTemplate = "[PLAYER], você prefere realizar a sua maior fantasia tabu com [TARGET] hoje à noite ou testar um fetiche totalmente novo escolhido por ele(a)?", 
                categoria = "Você Prefere", 
                subcategoria = "Escolha", 
                nivelIntensidade = 5, 
                tags = listOf("FantasiaExtrema", "Fetiche")
            )
        ).map { item ->
            val casalOnlyWouldIds = setOf(
                "WOULD_0101", "WOULD_0102", "WOULD_0201", "WOULD_0202", "WOULD_0301", "WOULD_0302"
            )
            if (item.nivelIntensidade >= 4 || item.id in casalOnlyWouldIds) {
                item.copy(casal = true, grupo = false, festa = false, modoSuportado = listOf("Casal"), quantidadeMaxima = 2)
            } else {
                item
            }
        }
    }
}
