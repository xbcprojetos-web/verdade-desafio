package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem
import com.example.ui.gameengine.UniversalContentLibrary.createDare

/**
 * Reconstrução Editorial — Desafios para Grupo e Festa (Níveis 1 a 5).
 * Foco forte em desafios SEM CONTATO físico, criatividade, improvisação, humor,
 * competição, habilidade, dinâmica social e ousadia verbal/performática.
 * Diferencia Grupo (festa = false) e Festa (festa = true).
 */
object BatchPackEditorialDaresGroupParty {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // ======================== NÍVEL 1 — GRUPO (CRIATIVIDADE, HUMOR, HABILIDADE) ========================
            createDare("ED_DG_101", "[PLAYER], faça uma narração esportiva de 20 segundos descrevendo [TARGET] bebendo água ou mexendo no celular como se fosse a final da Copa.", 1, listOf("Humor", "Improviso", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_102", "[PLAYER], crie em 15 segundos um slogan publicitário convincente para vender o objeto mais próximo da sua mão.", 1, listOf("Criatividade", "Improviso", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_103", "[PLAYER], conte uma história de 3 frases que comece com 'Ninguém acreditou quando eu...' mantendo a cara mais séria possível.", 1, listOf("Criatividade", "Humor", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_104", "[PLAYER], diga 6 coisas que cabem dentro de uma geladeira em menos de 10 segundos sem gaguejar.", 1, listOf("Competição", "Velocidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_105", "[PLAYER], descreva o seu filme favorito usando apenas 5 palavras-chave até [TARGET] conseguir adivinhar qual é.", 1, listOf("Competição", "Criatividade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_106", "[PLAYER], fale com voz de locutor de rádio romântico dos anos 90 durante toda a sua próxima fala na rodada.", 1, listOf("Humor", "Atuação", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_107", "[PLAYER], faça um elogio completamente original para [TARGET] sem usar as palavras 'legal', 'bonito', 'incrível' ou 'especial'.", 1, listOf("Criatividade", "Social", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_108", "[PLAYER], repita um trava-língua rápido escolhido por [TARGET] três vezes seguidas sem tropeçar.", 1, listOf("Competição", "Habilidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_109", "[PLAYER], faça mímica de um animal improvável por 15 segundos até alguém acertar — sem emitir nenhum som.", 1, listOf("Humor", "Mímica", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_110", "[PLAYER], soletre o próprio sobrenome de trás para frente em voz alta sem olhar em lugar nenhum.", 1, listOf("Competição", "Memória", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_111", "[PLAYER], invente uma previsão do horóscopo dramática e engraçada para o dia de amanhã de [TARGET].", 1, listOf("Criatividade", "Humor", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_112", "[PLAYER], faça 3 expressões faciais em sequência (surpresa, vilão e galã de novela) enquanto [TARGET] dá notas de 0 a 10.", 1, listOf("Atuação", "Humor", "SemContato"), casal = true, grupo = true, festa = false),

            // ======================== NÍVEL 1 — FESTA (ENERGIA, RITMO, IMPROVISO SOCIAL) ========================
            createDare("ED_DF_101", "[PLAYER], faça uma entrada triunfal imaginária de tapete vermelho dando tchauzinho para a plateia por 15 segundos.", 1, listOf("Festa", "Humor", "Atuação", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_102", "[PLAYER], proponha um brinde exageradamente épico dedicando a rodada a um objeto aleatório do ambiente.", 1, listOf("Festa", "Humor", "Improviso", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_103", "[PLAYER], batuce na mesa ou nas pernas o ritmo de uma música famosa até alguém reconhecer qual é.", 1, listOf("Festa", "Música", "Competição", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_104", "[PLAYER], apresente [TARGET] como se fosse a atração principal de um festival de música gigante com microfone imaginário.", 1, listOf("Festa", "Criatividade", "Social", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_105", "[PLAYER], crie um passo de dança oficial batizado com o seu nome e execute por 10 segundos com total confiança.", 1, listOf("Festa", "Dança", "Humor", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_106", "[PLAYER], dê 5 nomes de cantores ou bandas que começam com a primeira letra do nome de [TARGET] em 12 segundos.", 1, listOf("Festa", "Competição", "Música", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_107", "[PLAYER], improvise uma entrevista de 20 segundos como se [TARGET] tivesse acabado de vencer uma medalha olímpica.", 1, listOf("Festa", "Atuação", "Humor", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_108", "[PLAYER], faça uma pose de estátua heroica escolhida por [TARGET] e mantenha sem rir por 15 segundos.", 1, listOf("Festa", "Humor", "Competição", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_109", "[PLAYER], dê a nota de estilo de hoje para três itens da roupa ou acessórios de [TARGET] como um comentarista de moda excêntrico.", 1, listOf("Festa", "Humor", "Criatividade", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_110", "[PLAYER], escolha uma música animada e faça 15 segundos de dublagem dramática (lip sync) sem quebrar o olhar.", 1, listOf("Festa", "Música", "Atuação", "SemContato"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 2 — GRUPO (DUELOS, ESTRATÉGIA, CRIATIVIDADE) ========================
            createDare("ED_DG_201", "[PLAYER], faça um duelo de rimas de 4 versos improvisados com [TARGET] sobre a noite de hoje.", 2, listOf("Criatividade", "Competição", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_202", "[PLAYER], conte duas verdades curiosas e uma mentira convincente sobre você; se [TARGET] acertar a mentira, você responde uma pergunta bônus.", 2, listOf("Estratégia", "Confissão", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_203", "[PLAYER], responda às próximas 3 perguntas rápidas de [TARGET] usando apenas palavras que NÃO contenham a letra 'A' ou 'S' — escolha qual letra proibir!", 2, listOf("Competição", "Habilidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_204", "[PLAYER], crie uma teoria da conspiração absurda de 20 segundos explicando por que gatos dominam a internet.", 2, listOf("Humor", "Improviso", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_205", "[PLAYER], faça uma lista falada de 5 qualidades escondidas de [TARGET] em apenas 15 segundos.", 2, listOf("Conexão", "Velocidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_206", "[PLAYER], aja como um detetive de filme investigando quem comeu o último pedaço de bolo da geladeira, interrogando [TARGET] por 25 segundos.", 2, listOf("Atuação", "Humor", "SemContato"), casal = false, grupo = true, festa = false),
            createDare("ED_DG_207", "[PLAYER], desenhe no ar com o dedo um objeto escolhido em segredo até [TARGET] decifrar o que é em 20 segundos.", 2, listOf("Criatividade", "Competição", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_208", "[PLAYER], tente convencer [TARGET] em 20 segundos de que abacaxi na pizza é patrimônio mundial — mesmo que você discorde.", 2, listOf("Humor", "Debate", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_209", "[PLAYER], cante 'Parabéns pra Você' em ritmo de ópera ou rock pesado dedicando a um personagem fictício.", 2, listOf("Música", "Humor", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_210", "[PLAYER], faça uma leitura dramática da última mensagem comum (não privada) de propaganda ou lembrete que você recebeu.", 2, listOf("Digital", "Humor", "SemContato"), casal = true, grupo = true, festa = false),

            // ======================== NÍVEL 2 — FESTA (DINÂMICAS SOCIAIS E PERFORMANCE) ========================
            createDare("ED_DF_201", "[PLAYER], conduza um leilão fictício super acelerado tentando vender um sapato seu por 1 milhão de reais.", 2, listOf("Festa", "Improviso", "Humor", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_202", "[PLAYER], faça uma cena de 20 segundos de novela mexicana descobrindo um segredo chocante sobre [TARGET].", 2, listOf("Festa", "Atuação", "Humor", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_203", "[PLAYER], escolha um sotaque diferente e mantenha-o firme até o fim da sua próxima rodada.", 2, listOf("Festa", "Atuação", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_204", "[PLAYER], desafie [TARGET] para um duelo de 'quem ri primeiro perde' usando apenas caretas por 20 segundos.", 2, listOf("Festa", "Competição", "Humor", "SemContato"), casal = true, grupo = true, festa = true),
            createDare("ED_DF_205", "[PLAYER], faça um tutorial sério de 20 segundos ensinando como conquistar alguém numa festa usando os piores conselhos possíveis.", 2, listOf("Festa", "Humor", "Criatividade", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_206", "[PLAYER], recite os últimos 5 emojis mais usados do seu teclado criando uma história épica que conecte todos eles.", 2, listOf("Festa", "Digital", "Criatividade", "SemContato"), casal = true, grupo = true, festa = true),
            createDare("ED_DF_207", "[PLAYER], improvise um discurso de agradecimento como se tivesse acabado de ser eleito(a) prefeito(a) da noite.", 2, listOf("Festa", "Humor", "Improviso", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_208", "[PLAYER], encare um desafio de memória: repita na ordem exata as 4 palavras aleatórias que [TARGET] escolher agora, depois de contar de 10 até 1.", 2, listOf("Festa", "Competição", "Memória", "SemContato"), casal = true, grupo = true, festa = true),
            createDare("ED_DF_209", "[PLAYER], crie uma vinheta cantada de 10 segundos com o nome de [TARGET] como se fosse um programa de rádio.", 2, listOf("Festa", "Música", "Criatividade", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_210", "[PLAYER], faça uma imitação de um vendedor de praia anunciando um produto completamente bizarro inventado por [TARGET].", 2, listOf("Festa", "Humor", "Improviso", "SemContato"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 3 — GRUPO & FESTA (CORAGEM SOCIAL, COMPETIÇÃO FORTE, SEM CONTATO) ========================
            createDare("ED_DG_301", "[PLAYER], defenda por 30 segundos uma opinião completamente contrária à sua sobre um tema polêmico escolhido por [TARGET], sem rir.", 3, listOf("Debate", "Competição", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_302", "[PLAYER], faça um elogio profundo e sem brincadeiras para [TARGET], olhando nos olhos, dizendo algo que você realmente valoriza nele(a).", 3, listOf("Conexão", "Sinceridade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_303", "[PLAYER], crie um mini-stand-up de 30 segundos contando uma situação embaraçosa real que você já viveu.", 3, listOf("Humor", "Coragem", "SemContato"), casal = false, grupo = true, festa = false),
            createDare("ED_DG_304", "[PLAYER], faça uma rodada de associação livre: [TARGET] diz 8 palavras seguidas e você precisa responder a primeira palavra que vier à mente sem pausar.", 3, listOf("Competição", "Velocidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_305", "[PLAYER], narre em 25 segundos o trailer dramático de um filme de ação em que você e [TARGET] precisam escapar de uma ilha deserta.", 3, listOf("Criatividade", "Improviso", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_306", "[PLAYER], mantenha uma conversa de 30 segundos com [TARGET] respondendo a TUDO apenas com perguntas — quem hesitar ou afirmar perde.", 3, listOf("Competição", "Habilidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_307", "[PLAYER], conte uma história inventada tão convincente que faça [TARGET] duvidar se é verdade ou mentira, e só revele no final.", 3, listOf("Estratégia", "Criatividade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DF_301", "[PLAYER], improvise uma batalha de rima de 20 segundos elogiando e provocando amigavelmente [TARGET] no ritmo de palmas.", 3, listOf("Festa", "Música", "Competição", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_302", "[PLAYER], faça uma apresentação de 20 segundos vendendo [TARGET] como o melhor partido da cidade num programa de namoro fictício.", 3, listOf("Festa", "Humor", "Flerte", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_303", "[PLAYER], dê uma entrevista coletiva de 30 segundos respondendo a 3 perguntas absurdas criadas na hora como se fosse uma celebridade envolvida numa polêmica.", 3, listOf("Festa", "Atuação", "Improviso", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_304", "[PLAYER], cante o refrão de uma música escolhida por [TARGET] em ritmo de funk ou sertanejo dramático sem olhar a letra.", 3, listOf("Festa", "Música", "Coragem", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_305", "[PLAYER], escolha uma música da sua playlist mais 'vergonha alheia' e deixe tocar 15 segundos explicando por que você gosta dela.", 3, listOf("Festa", "Música", "Confissão", "SemContato"), casal = true, grupo = true, festa = true),
            createDare("ED_DF_306", "[PLAYER], faça um discurso motivacional épico de 25 segundos em pé (ou erguendo a voz) para animar a próxima fase do jogo.", 3, listOf("Festa", "Energia", "Atuação", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_307", "[PLAYER], encene uma ligação telefônica falsa de 20 segundos tentando cancelar um plano de celular com a paciência chegando ao limite.", 3, listOf("Festa", "Atuação", "Humor", "SemContato"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 4 — ALTA OUSADIA CRIATIVA, SOCIAL E VERBAL (NÃO SEXUAL!) ========================
            createDare("ED_DG_401", "[PLAYER], faça um monólogo de 30 segundos dizendo algo sincero que você sempre quis dizer em voz alta mas normalmente guarda para si.", 4, listOf("Conexão", "Coragem", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_402", "[PLAYER], aceite o desafio do 'Detector de Blefe': responda a 3 perguntas rápidas de [TARGET] escolhendo em segredo mentir em apenas uma; se ele(a) não descobrir, você vence a rodada.", 4, listOf("Estratégia", "Competição", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_403", "[PLAYER], improvise um discurso de 30 segundos defendendo qual foi o maior aprendizado da sua vida até aqui sem usar clichês.", 4, listOf("Conexão", "Profundo", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_404", "[PLAYER], mande uma mensagem positiva e inesperada para um amigo ou familiar querido que faz tempo que você não chama (você escolhe quem!).", 4, listOf("Digital", "Coragem", "Conexão", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_405", "[PLAYER], enfrente um duelo de 30 segundos de 'Proibido dizer SIM, NÃO ou É' respondendo às perguntas rápidas de [TARGET].", 4, listOf("Competição", "Habilidade", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DF_401", "[PLAYER], deixe [TARGET] escolher um gênero musical e faça uma performance improvisada de 25 segundos incorporando o cantor do começo ao fim.", 4, listOf("Festa", "Música", "Coragem", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_402", "[PLAYER], encare o desafio do 'Sem Filtro': dê sua opinião sincera (e respeitosa) sobre 3 temas sorteados por [TARGET] sem ficar em cima do muro.", 4, listOf("Festa", "Coragem", "Debate", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_403", "[PLAYER], faça uma cantada cinematográfica cheia de charme para [TARGET] usando 3 palavras aleatórias que ele(a) acabou de escolher.", 4, listOf("Festa", "Flerte", "Criatividade", "SemContato"), casal = true, grupo = true, festa = true),
            createDare("ED_DF_404", "[PLAYER], recrie em 25 segundos a cena mais dramática de um filme famoso escolhida por [TARGET], dando tudo na interpretação.", 4, listOf("Festa", "Atuação", "Coragem", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_405", "[PLAYER], narre em 20 segundos uma fofoca completamente inventada de revista de celebridades estrelada por você e [TARGET].", 4, listOf("Festa", "Humor", "Criatividade", "SemContato"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 5 — CLÍMAX DE CORAGEM, ESTRATÉGIA E IMPROVISO (NÃO SEXUAL!) ========================
            createDare("ED_DG_501", "[PLAYER], crie um discurso de 40 segundos agradecendo e reconhecendo uma virtude real de [TARGET] que poucas pessoas percebem.", 5, listOf("Conexão", "Coragem", "Emoção", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_502", "[PLAYER], enfrente o Desafio do Improviso Extremo: [TARGET] escolhe um lugar, um problema e uma emoção, e você interpreta a cena por 35 segundos sem travar.", 5, listOf("Criatividade", "Coragem", "Atuação", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DG_503", "[PLAYER], revele um objetivo ousado que você quer realizar nos próximos 12 meses e assuma o compromisso simbólico diante de [TARGET].", 5, listOf("Conexão", "Coragem", "Futuro", "SemContato"), casal = true, grupo = true, festa = false),
            createDare("ED_DF_501", "[PLAYER], assuma o papel de apresentador(a) do jogo por 1 minuto inteiro, criando vinhetas, comentários e torcida animada para a próxima rodada.", 5, listOf("Festa", "Liderança", "Energia", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_502", "[PLAYER], faça uma batalha de 30 segundos de mímica acelerada: [TARGET] diz 5 situações malucas e você precisa encenar todas em sequência sem falar.", 5, listOf("Festa", "Competição", "Mímica", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_503", "[PLAYER], componha e cante em 30 segundos um refrão improvisado resumindo os melhores momentos da noite até agora.", 5, listOf("Festa", "Música", "Criatividade", "SemContato"), casal = false, grupo = true, festa = true),
            createDare("ED_DF_504", "[PLAYER], proponha uma regra divertida (não invasiva) que passa a valer pelas próximas 2 rodadas — quem esquecer paga um desafio leve!", 5, listOf("Festa", "Estratégia", "Criatividade", "SemContato"), casal = false, grupo = true, festa = true)
        )
    }
}
