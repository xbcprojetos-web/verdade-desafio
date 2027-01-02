package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch Pack Equilibrium: 107 Truths and Dares across Levels 1 to 5
 * Balances the distribution of questions and physical challenges.
 */
object BatchPackEquilibrium {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // ==========================================
            // PERGUNTAS DE EQUILÍBRIO (NÍVEIS 2 A 5)
            // ==========================================

            // --- NÍVEL 2 (Conexão & Afeto) ---
            UniversalContentLibrary.createTruth("TRUTH_0205", "[PLAYER], qual é a lembrança mais engraçada de um perrengue que você e [TARGET] já passaram juntos?", 2, listOf("Humor", "Memórias")),
            UniversalContentLibrary.createTruth("TRUTH_0206", "[PLAYER], qual gesto simples de [TARGET] faz o seu dia melhorar instantaneamente?", 2, listOf("Afeto", "Cotidiano")),
            UniversalContentLibrary.createTruth("TRUTH_0207", "[PLAYER], se você pudesse descrever [TARGET] em apenas 3 palavras para um desconhecido, quais seriam?", 2, listOf("Sintonia", "Opinião")),
            UniversalContentLibrary.createTruth("TRUTH_0208", "[PLAYER], qual é a música que sempre faz você lembrar automaticamente de [TARGET]?", 2, listOf("Música", "Romance")),
            UniversalContentLibrary.createTruth("TRUTH_0209", "[PLAYER], qual hábito de [TARGET] você acha mais fofo quando ele(a) está concentrado(a) em algo?", 2, listOf("Cuidado", "Observação")),
            UniversalContentLibrary.createTruth("TRUTH_0210", "[PLAYER], qual foi a primeira impressão que você teve de [TARGET] e que mudou completamente depois?", 2, listOf("PrimeiraImpressão", "Evolução")),
            UniversalContentLibrary.createTruth("TRUTH_0211", "[PLAYER], se vocês fossem viajar juntos amanhã sem destino fixo, para onde você levaria [TARGET]?", 2, listOf("Viagem", "Futuro")),
            UniversalContentLibrary.createTruth("TRUTH_0212", "[PLAYER], qual é a comida ou prato que mais te lembra momentos aconchegantes com [TARGET]?", 2, listOf("Aconchego", "Cotidiano")),

            // --- NÍVEL 3 (Provocação & Sedução) ---
            UniversalContentLibrary.createTruth("TRUTH_0301", "[PLAYER], qual é a peça de roupa de [TARGET] que mais desperta seus pensamentos maliciosos quando ele(a) veste?", 3, listOf("Visual", "Provocação")),
            UniversalContentLibrary.createTruth("TRUTH_0302", "[PLAYER], qual foi o beijo mais marcante que você e [TARGET] já deram em um lugar público?", 3, listOf("Beijo", "Ousadia")),
            UniversalContentLibrary.createTruth("TRUTH_0303", "[PLAYER], qual é o tipo de carícia de [TARGET] que imediatamente te deixa com segundas intenções?", 3, listOf("Toque", "Atração")),
            UniversalContentLibrary.createTruth("TRUTH_0304", "[PLAYER], você prefere quando a iniciativa de [TARGET] vem de forma sutil ou quando ele(a) é totalmente direto(a)?", 3, listOf("Sedução", "Iniciativa")),
            UniversalContentLibrary.createTruth("TRUTH_0305", "[PLAYER], qual olhada de [TARGET] é o seu sinal claro de que a noite vai ser quente?", 3, listOf("Olhar", "Sedução")),
            UniversalContentLibrary.createTruth("TRUTH_0306", "[PLAYER], se você e [TARGET] pudessem tirar um fim de semana inteiro isolados num chalé, o que não poderia faltar?", 3, listOf("Fantasias", "Viagem")),
            UniversalContentLibrary.createTruth("TRUTH_0307", "[PLAYER], qual perfume ou cheiro de [TARGET] te deixa mais vulnerável ao charme dele(a)?", 3, listOf("Cheiro", "Atração")),
            UniversalContentLibrary.createTruth("TRUTH_0308", "[PLAYER], qual foi a situação mais arriscada em que você e [TARGET] quase foram pegos no flagra?", 3, listOf("Adrenalina", "Ousadia")),
            UniversalContentLibrary.createTruth("TRUTH_0309", "[PLAYER], você se considera mais romântico(a) ou mais safado(a) quando está a sós com [TARGET] no quarto?", 3, listOf("Perfil", "Intimidade")),
            UniversalContentLibrary.createTruth("TRUTH_0310", "[PLAYER], qual é a sua foto favorita de [TARGET] salva no seu celular e por quê?", 3, listOf("Visual", "Cuidado")),
            UniversalContentLibrary.createTruth("TRUTH_0311", "[PLAYER], qual mordida ou beijo de [TARGET] te dá mais arrepio na espinha?", 3, listOf("Mordida", "Sensações")),
            UniversalContentLibrary.createTruth("TRUTH_0312", "[PLAYER], qual é a sua opinião sobre massagens com óleos quentes antes de ir para a cama?", 3, listOf("Massagem", "Preliminares")),
            UniversalContentLibrary.createTruth("TRUTH_0313", "[PLAYER], qual é a parte do corpo de [TARGET] que você mais gosta de admirar enquanto ele(a) está de costas?", 3, listOf("Visual", "Atração")),
            UniversalContentLibrary.createTruth("TRUTH_0314", "[PLAYER], se você pudesse fazer uma pergunta sem filtros agora para [TARGET] sobre a vida íntima de vocês, qual seria?", 3, listOf("Sinceridade", "Curiosidade")),
            UniversalContentLibrary.createTruth("TRUTH_0315", "[PLAYER], qual elogio ousado você teve vontade de fazer para [TARGET] hoje e guardou para si?", 3, listOf("Elogio", "Provocação")),
            UniversalContentLibrary.createTruth("TRUTH_0316", "[PLAYER], qual é a trilha sonora ideal para um momento a dois com [TARGET]?", 3, listOf("Música", "Clima")),
            UniversalContentLibrary.createTruth("TRUTH_0317", "[PLAYER], qual tipo de lingerie ou roupa íntima você acha mais provocante em [TARGET]?", 3, listOf("Visual", "Fetiche")),
            UniversalContentLibrary.createTruth("TRUTH_0318", "[PLAYER], qual foi a mensagem de texto mais provocante que [TARGET] já te enviou?", 3, listOf("Mensagens", "Sedução")),
            UniversalContentLibrary.createTruth("TRUTH_0319", "[PLAYER], você gosta quando [TARGET] sussurra coisas no seu ouvido durante um abraço longo?", 3, listOf("Sussurro", "Afeto")),

            // --- NÍVEL 4 (Ousadia & Intimidade) ---
            UniversalContentLibrary.createTruth("TRUTH_0411", "[PLAYER], qual é o horário do dia em que seu tesão por [TARGET] fica mais aflorado?", 4, listOf("Libido", "Timing")),
            UniversalContentLibrary.createTruth("TRUTH_0412", "[PLAYER], qual foi a provocação mais audaciosa que [TARGET] fez e que te pegou totalmente de surpresa?", 4, listOf("Surpresa", "Provocação")),
            UniversalContentLibrary.createTruth("TRUTH_0413", "[PLAYER], se você e [TARGET] fossem escolher uma lingerie ou cueca nova juntos hoje, qual modelo você escolheria para ele(a)?", 4, listOf("Visual", "Escolha")),
            UniversalContentLibrary.createTruth("TRUTH_0414", "[PLAYER], qual é a sua preliminar favorita sem a qual uma transa não é completa?", 4, listOf("Preliminares", "Preferência")),
            UniversalContentLibrary.createTruth("TRUTH_0415", "[PLAYER], qual é a sensação de ser encarado(a) fixamente por [TARGET] enquanto você recebe carícias?", 4, listOf("ContatoVisual", "Sensação")),
            UniversalContentLibrary.createTruth("TRUTH_0416", "[PLAYER], você já teve algum sonho erótico com [TARGET] que nunca contou em detalhes?", 4, listOf("Sonho", "Confissão")),
            UniversalContentLibrary.createTruth("TRUTH_0417", "[PLAYER], qual é o toque leve que [TARGET] faz na sua pele que faz sua vontade disparar na hora?", 4, listOf("Gatilho", "Toque")),
            UniversalContentLibrary.createTruth("TRUTH_0418", "[PLAYER], qual é a posição que te exige mais ritmo físico mas que te dá um prazer absurdo?", 4, listOf("Posições", "Prazer")),
            UniversalContentLibrary.createTruth("TRUTH_0419", "[PLAYER], você prefere luz acesa para ver tudo ou meia-luz/penumbra para focar nas sensações?", 4, listOf("Clima", "Visual")),
            UniversalContentLibrary.createTruth("TRUTH_0420", "[PLAYER], qual carícia com os lábios você mais gosta de receber no pescoço e ombros?", 4, listOf("Beijo", "Pescoço")),
            UniversalContentLibrary.createTruth("TRUTH_0421", "[PLAYER], qual é a fantasia com espelhos que você acharia interessante experimentar com [TARGET]?", 4, listOf("Visual", "Fantasia")),
            UniversalContentLibrary.createTruth("TRUTH_0422", "[PLAYER], qual é o lugar do corpo de [TARGET] que você tem mais vontade de encher de beijos morde-e-assopra agora?", 4, listOf("Beijo", "Sensações")),
            UniversalContentLibrary.createTruth("TRUTH_0423", "[PLAYER], qual palavra provocante dita no meio do ato faz você perder completamente o controle?", 4, listOf("DirtyTalk", "Controle")),
            UniversalContentLibrary.createTruth("TRUTH_0424", "[PLAYER], qual é o ritmo de movimento que mais te dá prazer: lento e profundo ou rápido e intenso?", 4, listOf("Ritmo", "Orgasmo")),
            UniversalContentLibrary.createTruth("TRUTH_0425", "[PLAYER], se você pudesse pedir para [TARGET] fazer qualquer provocação sensual agora sem tocar, qual seria?", 4, listOf("Comando", "Visual")),
            UniversalContentLibrary.createTruth("TRUTH_0426", "[PLAYER], qual é o efeito que o calor do corpo de [TARGET] tem sobre você quando dormem abraçados sem roupa?", 4, listOf("PeleComPele", "Intimidade")),
            UniversalContentLibrary.createTruth("TRUTH_0427", "[PLAYER], qual é a preliminar oral que você mais gosta de fazer em [TARGET]?", 4, listOf("Oral", "Prazer")),
            UniversalContentLibrary.createTruth("TRUTH_0428", "[PLAYER], qual foi a vez em que você mais sentiu orgulho do desempenho entre você e [TARGET] na cama?", 4, listOf("Desempenho", "Orgulho")),

            // --- NÍVEL 5 (Extremo & Paixão) ---
            UniversalContentLibrary.createTruth("TRUTH_0521", "[PLAYER], se você e [TARGET] pudessem criar uma regra totalmente sem limites para o quarto por uma noite, qual seria?", 5, listOf("RegraSemLimites", "Fantasia")),
            UniversalContentLibrary.createTruth("TRUTH_0522", "[PLAYER], qual é o fetiche com restrição ou amarração que você tem mais vontade de praticar com [TARGET]?", 5, listOf("BDSM", "Bondage")),
            UniversalContentLibrary.createTruth("TRUTH_0523", "[PLAYER], qual é a confissão erótica mais profunda sobre seu próprio corpo que você só teria coragem de dizer sob penumbra?", 5, listOf("Confissão", "Tabu")),
            UniversalContentLibrary.createTruth("TRUTH_0524", "[PLAYER], qual é o comando mais dominador que você gostaria de ouvir da boca de [TARGET] enquanto está preso(a)?", 5, listOf("Dominação", "Comando")),
            UniversalContentLibrary.createTruth("TRUTH_0525", "[PLAYER], qual é a sensação de ver [TARGET] totalmente desarmado(a) e entregue ao prazer nas suas mãos?", 5, listOf("Entrega", "Poder")),
            UniversalContentLibrary.createTruth("TRUTH_0526", "[PLAYER], qual brinquedo erótico ou acessório você gostaria de estrear com [TARGET] ainda esta semana?", 5, listOf("Acessórios", "Fetiche")),
            UniversalContentLibrary.createTruth("TRUTH_0527", "[PLAYER], qual é o limite de tempo máximo que você aguentaria em um jogo de negação de orgasmo (edging) comandado por [TARGET]?", 5, listOf("Edging", "Controle")),
            UniversalContentLibrary.createTruth("TRUTH_0528", "[PLAYER], se [TARGET] te desafiasse a um strip-tease completo agora com os olhos vendados, qual seria sua reação?", 5, listOf("StripTease", "Venda")),
            UniversalContentLibrary.createTruth("TRUTH_0529", "[PLAYER], qual é a posição mais ousada que você e [TARGET] já realizaram e que você quer repetir hoje mesmo?", 5, listOf("Posições", "Intensidade")),

            // ==========================================
            // DESAFIOS DE EQUILÍBRIO (NÍVEIS 1 A 4)
            // ==========================================

            // --- NÍVEL 1 (Suave / Quebra-Gelo) ---
            UniversalContentLibrary.createDare("DARE_0104", "[PLAYER], dê uma risada exagerada de vilão de cinema enquanto olha para [TARGET] por 15 segundos.", 1, listOf("Humor", "Brincadeira")),
            UniversalContentLibrary.createDare("DARE_0105", "[PLAYER], faça um cafuné de 1 minuto na cabeça de [TARGET] mantendo um sorriso carinhoso.", 1, listOf("Carinho", "Achego")),
            UniversalContentLibrary.createDare("DARE_0106", "[PLAYER], invente em 20 segundos a abertura de um podcast fictício apresentando [TARGET] como convidado(a) celebridade.", 1, listOf("Criatividade", "Improviso", "SemContato")),
            UniversalContentLibrary.createDare("DARE_0107", "[PLAYER], faça uma imitação rápida de um trejeito engraçado de [TARGET] até ele(a) rir.", 1, listOf("Imitação", "Humor", "SemContato")),
            UniversalContentLibrary.createDare("DARE_0108", "[PLAYER], deite a cabeça no ombro de [TARGET] e dê dois suspiros profundos de relaxamento.", 1, listOf("Achego", "Relaxamento")),
            UniversalContentLibrary.createDare("DARE_0109", "[PLAYER], invente um apelido carinhoso totalmente novo e ridículo para [TARGET] e use-o pelas próximas 3 rodadas.", 1, listOf("Apelido", "Brincadeira", "SemContato")),
            UniversalContentLibrary.createDare("DARE_0110", "[PLAYER], descreva [TARGET] como se fosse protagonista de um filme romântico premiado, narrando o trailer em 20 segundos.", 1, listOf("Romance", "Criatividade", "SemContato")),
            UniversalContentLibrary.createDare("DARE_0111", "[PLAYER], dê três beijinhos estalados no nariz de [TARGET].", 1, listOf("Fofo", "Beijo")),
            UniversalContentLibrary.createDare("DARE_0112", "[PLAYER], faça uma massagem rápida de 30 segundos nas mãos de [TARGET] usando os polegares.", 1, listOf("Massagem", "Toque")),
            UniversalContentLibrary.createDare("DARE_0113", "[PLAYER], pisque o olho de forma charmosa para [TARGET] e mande um beijo no ar.", 1, listOf("Charme", "Gestos")),
            UniversalContentLibrary.createDare("DARE_0114", "[PLAYER], conte até 20 em outro idioma (ou num sotaque engraçado) encarando [TARGET].", 1, listOf("Humor", "Desafio")),
            UniversalContentLibrary.createDare("DARE_0115", "[PLAYER], faça um carinho suave no queixo de [TARGET] e diga 'você é meu dengo'.", 1, listOf("Afeto", "Carinho")),
            UniversalContentLibrary.createDare("DARE_0116", "[PLAYER], abra os braços e peça um abraço de urso apertado em [TARGET] por 20 segundos.", 1, listOf("Abraço", "Conexão")),
            UniversalContentLibrary.createDare("DARE_0117", "[PLAYER], faça uma pose de modelo fotográfico para [TARGET] tirar uma foto mental sua.", 1, listOf("Pose", "Brincadeira")),

            // --- NÍVEL 2 (Conexão & Afeto) ---
            UniversalContentLibrary.createDare("DARE_0204", "[PLAYER], sussurre uma palavra carinhosa bem devagar no ouvido esquerdo e depois no direito de [TARGET].", 2, listOf("Sussurro", "Afeto")),
            UniversalContentLibrary.createDare("DARE_0205", "[PLAYER], faça um cafuné demorado na nuca de [TARGET] por 1 minuto inteiro.", 2, listOf("Cafuné", "Relaxamento")),
            UniversalContentLibrary.createDare("DARE_0206", "[PLAYER], cruze os seus dedos nos de [TARGET] e segure firmemente no colo por 90 segundos.", 2, listOf("MãosDadas", "Conexão")),
            UniversalContentLibrary.createDare("DARE_0207", "[PLAYER], passe suavemente as pontas dos dedos pelo rosto de [TARGET], contornando os lábios e sobrancelhas.", 2, listOf("ToqueSuave", "Rosto")),
            UniversalContentLibrary.createDare("DARE_0208", "[PLAYER], dê um beijo demorado e quente na bochecha de [TARGET], bem perto do canto da boca.", 2, listOf("Beijo", "Carinho")),
            UniversalContentLibrary.createDare("DARE_0209", "[PLAYER], abrace [TARGET] por trás, apoiando o queixo no ombro dele(a) por 1 minuto.", 2, listOf("AbraçoPorTrás", "Achego")),
            UniversalContentLibrary.createDare("DARE_0210", "[PLAYER], faça uma massagem leve na panturrilha ou pés de [TARGET] por 1 minuto e meio.", 2, listOf("Massagem", "Cuidado")),
            UniversalContentLibrary.createDare("DARE_0211", "[PLAYER], encoste sua testa na testa de [TARGET] e fiquem respirando no mesmo ritmo por 45 segundos.", 2, listOf("Respiração", "Sintonia")),
            UniversalContentLibrary.createDare("DARE_0212", "[PLAYER], dê um beijo suave no pescoço de [TARGET] e sopre suavemente no local em seguida.", 2, listOf("Pescoço", "Sopro")),
            UniversalContentLibrary.createDare("DARE_0213", "[PLAYER], passe a mão pelo cabelo de [TARGET] puxando levemente com carinho de baixo para cima.", 2, listOf("Cabelo", "Carinho")),
            UniversalContentLibrary.createDare("DARE_0214", "[PLAYER], tire um acessório ou peça leve (como relógio, anel ou calçado) de [TARGET] com cuidado.", 2, listOf("Cuidado", "Toque")),
            UniversalContentLibrary.createDare("DARE_0215", "[PLAYER], contemple [TARGET] em silêncio por 45 segundos e termine com um sorriso sincero.", 2, listOf("Olhar", "Conexão")),

            // --- NÍVEL 3 (Provocação & Sedução) ---
            UniversalContentLibrary.createDare("DARE_0307", "[PLAYER], passe a ponta da língua suavemente pelo lábio inferior de [TARGET] sem iniciar um beijo completo.", 3, listOf("Provocação", "Lábios")),
            UniversalContentLibrary.createDare("DARE_0308", "[PLAYER], deslize a mão pela cintura de [TARGET] e puxe-o(a) com vontade para perto do seu corpo por 45 segundos.", 3, listOf("Pegada", "Sedução")),
            UniversalContentLibrary.createDare("DARE_0309", "[PLAYER], dê uma mordidinha leve na orelha de [TARGET] seguida de um sussurro provocante.", 3, listOf("Mordida", "Sussurro")),
            UniversalContentLibrary.createDare("DARE_0310", "[PLAYER], sente-se de frente para [TARGET] e passe as pontas das unhas pelas coxas dele(a) subindo lentamente.", 3, listOf("Unhas", "Coxas")),
            UniversalContentLibrary.createDare("DARE_0311", "[PLAYER], dê um beijo de língua envolvente em [TARGET] que dure exatamente 30 segundos cronometrados.", 3, listOf("BeijoLíngua", "Tempo")),
            UniversalContentLibrary.createDare("DARE_0312", "[PLAYER], passe a mão por dentro da blusa/camisa de [TARGET] e faça carícias nas costas dele(a).", 3, listOf("ToquePele", "PeleComPele")),
            UniversalContentLibrary.createDare("DARE_0313", "[PLAYER], sopre o hálito quente bem na curva do pescoço de [TARGET] até ele(a) se arrepiar.", 3, listOf("HálitoQuente", "Pescoço")),
            UniversalContentLibrary.createDare("DARE_0314", "[PLAYER], segure o queixo de [TARGET] e dê beijos provocantes alternando entre o lábio superior e o inferior.", 3, listOf("BeijoSensual", "Lábios")),
            UniversalContentLibrary.createDare("DARE_0315", "[PLAYER], faça um cafuné com leve pressão na nuca de [TARGET] enquanto cola o quadril no dele(a).", 3, listOf("Pegada", "Provocação")),
            UniversalContentLibrary.createDare("DARE_0316", "[PLAYER], passe um cubo de gelo rapidamente no pulso de [TARGET] e encoste seus lábios quentes em seguida.", 3, listOf("Gelo", "Temperatura")),
            UniversalContentLibrary.createDare("DARE_0317", "[PLAYER], olhe fixamente para a boca de [TARGET], umedeça seus próprios lábios e dê um beijo travesso.", 3, listOf("Olhar", "Sedução")),
            UniversalContentLibrary.createDare("DARE_0318", "[PLAYER], amarre levemente as mãos de [TARGET] com as suas mãos e dê um beijo no pescoço dele(a).", 3, listOf("RestriçãoLeve", "Beijo")),

            // --- NÍVEL 4 (Ousadia & Intimidade) ---
            UniversalContentLibrary.createDare("DARE_0406", "[PLAYER], passe a língua suavemente desde a clavícula até o queixo de [TARGET] em um movimento lento.", 4, listOf("Língua", "Pescoço")),
            UniversalContentLibrary.createDare("DARE_0407", "[PLAYER], abra 2 botões ou levante a blusa de [TARGET] e dê beijos de sucção mornos na região do abdômen.", 4, listOf("Abdômen", "BeijoQuente")),
            UniversalContentLibrary.createDare("DARE_0408", "[PLAYER], deslize a mão por baixo da camisa ou blusa de [TARGET] e faça carícias lentas na pele quente das costas por 1 minuto.", 4, listOf("ToquePele", "Intimidade", "Sensual")),
            UniversalContentLibrary.createDare("DARE_0409", "[PLAYER], sente no colo de [TARGET] e faça rebolados lentos de quadril enquanto sussurra um desejo quente.", 4, listOf("LapDance", "Sussurro")),
            UniversalContentLibrary.createDare("DARE_0410", "[PLAYER], dê 3 tapinhas provocantes no bumbum de [TARGET] seguidos de um beijo demorado na boca.", 4, listOf("SpankingLeve", "Beijo")),
            UniversalContentLibrary.createDare("DARE_0411", "[PLAYER], use os dentes para puxar delicadamente a alça ou gola da roupa de [TARGET] para o lado.", 4, listOf("SemMãos", "Provocação")),
            UniversalContentLibrary.createDare("DARE_0412", "[PLAYER], deite [TARGET] e faça uma trilha de beijos na parte interna das coxas dele(a) por 1 minuto.", 4, listOf("Coxas", "TrilhaDeBeijos")),
            UniversalContentLibrary.createDare("DARE_0413", "[PLAYER], segure [TARGET] pela cintura e simule o movimento de uma dança sensual colada por 90 segundos.", 4, listOf("Dança", "ContatoFisico")),
            UniversalContentLibrary.createDare("DARE_0414", "[PLAYER], passe a língua na orelha de [TARGET] e dê uma leve mordida no lóbulo soltando um suspiro quente.", 4, listOf("Orelha", "Mordida")),
            UniversalContentLibrary.createDare("DARE_0415", "[PLAYER], comande [TARGET] a ficar imóvel enquanto você desabotoa ou tira uma peça de roupa dele(a).", 4, listOf("DespirLeve", "Controle")),
            UniversalContentLibrary.createDare("DARE_0416", "[PLAYER], deite-se sobre [TARGET] mantendo contato pele com pele na região do peito por 1 minuto.", 4, listOf("PeleComPele", "ContatoFisico")),
            UniversalContentLibrary.createDare("DARE_0417", "[PLAYER], passe as mãos firmes pela coxa de [TARGET] subindo até bem perto da lingerie/cueca.", 4, listOf("ToqueFirme", "Expectativa")),
            UniversalContentLibrary.createDare("DARE_0418", "[PLAYER], dê um beijo cinematográfico de 1 minuto em [TARGET] usando as mãos para puxar o cabelo dele(a) com vontade.", 4, listOf("BeijoIntenso", "Pegada")),
            UniversalContentLibrary.createDare("DARE_0419", "[PLAYER], passe a ponta do nariz pela virilha de [TARGET] por cima da roupa e solte o ar quente por 45s.", 4, listOf("Virilha", "Provocação")),
            UniversalContentLibrary.createDare("DARE_0420", "[PLAYER], conduza a mão de [TARGET] para dentro da sua roupa para que ele(a) sinta o calor da sua pele por 1 minuto.", 4, listOf("ToquePele", "Intimidade"))
        ).map { item ->
            val groupCompatibleIds = setOf(
                "DARE_0104", "DARE_0106", "DARE_0107", "DARE_0109",
                "DARE_0114", "DARE_0117"
            )
            if (item.id in groupCompatibleIds) {
                item
            } else {
                item.copy(casal = true, grupo = false, festa = false, modoSuportado = listOf("Casal"), quantidadeMaxima = 2)
            }
        }
    }
}
