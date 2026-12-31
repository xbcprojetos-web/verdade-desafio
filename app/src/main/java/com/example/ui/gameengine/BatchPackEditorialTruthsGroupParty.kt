package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem
import com.example.ui.gameengine.UniversalContentLibrary.createTruth
import com.example.ui.gameengine.UniversalContentLibrary.createWouldYouRather

/**
 * Reconstrução Editorial — Verdades e Você Prefere para Grupo e Festa (Níveis 1 a 5).
 * Diferencia explicitamente partidas de Grupo/Amigos (festa = false) e Festa (festa = true),
 * cobrindo humor, confissões, memória, conexão emocional, ousadia não-sexual e dilemas sociais.
 */
object BatchPackEditorialTruthsGroupParty {
    val items: List<UniversalContentItem> by lazy {
        listOf(
            // ======================== NÍVEL 1 — GRUPO (festa = false) ========================
            createTruth("ED_TG_101", "[PLAYER], qual hábito seu de madrugada ninguém imaginaria só de olhar para você de dia?", 1, listOf("Curiosidade", "Humor", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_102", "[PLAYER], qual foi a compra por impulso mais absurda que você já fez e ainda tenta justificar?", 1, listOf("Humor", "Cotidiano", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_103", "[PLAYER], se sua vida virasse uma série, qual seria o título da temporada atual?", 1, listOf("Criatividade", "Humor", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_104", "[PLAYER], qual comida que quase todo mundo ama você finge que tolera para não gerar polêmica?", 1, listOf("Preferências", "Humor", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_105", "[PLAYER], qual aplicativo no seu celular você teria mais vergonha se mostrasse o tempo de uso semanal?", 1, listOf("Digital", "Confissão", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_106", "[PLAYER], qual foi a desculpa mais criativa que você já inventou para cancelar um compromisso de última hora?", 1, listOf("Confissão", "Humor", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_107", "[PLAYER], qual talento totalmente inútil você domina com um orgulho desproporcional?", 1, listOf("Humor", "Talento", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_108", "[PLAYER], se você precisasse trocar de rotina com [TARGET] por uma semana, qual parte seria mais difícil?", 1, listOf("Amizade", "Observação", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_109", "[PLAYER], qual música antiga você canta com a alma inteira quando acha que está sozinho(a)?", 1, listOf("Música", "Memória", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_110", "[PLAYER], qual mania de organização ou bagunça sua já rendeu boas risadas entre amigos?", 1, listOf("Manias", "Humor", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_111", "[PLAYER], qual conselho simples que você recebeu anos atrás ainda guia suas decisões hoje?", 1, listOf("Conexão", "Memória", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_112", "[PLAYER], qual viagem ou passeio simples você repetiria exatamente do mesmo jeito se pudesse?", 1, listOf("Memória", "Viagem", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_113", "[PLAYER], qual personagem de filme ou desenho animado combina assustadoramente com a personalidade de [TARGET]?", 1, listOf("Humor", "Amizade", "Amigos"), casal = false, grupo = true, festa = false),
            createTruth("ED_TG_114", "[PLAYER], o que você sempre observa primeiro quando entra na casa de alguém pela primeira vez?", 1, listOf("Curiosidade", "Observação", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_115", "[PLAYER], qual filme ou série todo mundo elogia mas você nunca conseguiu terminar?", 1, listOf("Preferências", "Cultura", "Amigos"), casal = true, grupo = true, festa = false),

            // ======================== NÍVEL 1 — FESTA (festa = true) ========================
            createTruth("ED_TF_101", "[PLAYER], qual foi o mico mais lendário que você já pagou numa festa ou evento lotado?", 1, listOf("Festa", "Mico", "Humor"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_102", "[PLAYER], qual é o seu papel oficial em qualquer rolê: DJ, animador(a), conselheiro(a) ou quem some sem avisar?", 1, listOf("Festa", "Social", "Humor"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_103", "[PLAYER], qual música basta começar a tocar para mudar seu humor instantaneamente numa festa?", 1, listOf("Festa", "Música", "Energia"), casal = true, grupo = true, festa = true),
            createTruth("ED_TF_104", "[PLAYER], qual foi o lugar mais aleatório onde você já fez amizade com desconhecidos?", 1, listOf("Festa", "Social", "História"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_105", "[PLAYER], quem aqui você escolheria como dupla se tivesse que organizar uma festa inesquecível em 24 horas?", 1, listOf("Festa", "Social", "Amizade"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_106", "[PLAYER], qual bebida ou petisco nunca pode faltar para você considerar um encontro um sucesso?", 1, listOf("Festa", "Preferências"), casal = true, grupo = true, festa = true),
            createTruth("ED_TF_107", "[PLAYER], qual foi a coisa mais engraçada que você já ouviu alguém falar achando que estava cochichando?", 1, listOf("Festa", "Humor", "História"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_108", "[PLAYER], qual passo de dança você jura que manda bem quando está animado(a)?", 1, listOf("Festa", "Dança", "Humor"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_109", "[PLAYER], se esta noite ganhasse uma manchete de jornal amanhã, qual seria o título mais provável?", 1, listOf("Festa", "Criatividade", "Humor"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_110", "[PLAYER], qual foi o horário mais improvável em que você voltou para casa depois de dizer 'só vou passar rapidinho'?", 1, listOf("Festa", "Confissão", "Humor"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 2 — GRUPO (festa = false) ========================
            createTruth("ED_TG_201", "[PLAYER], qual foi a maior gafe que você já cometeu enviando uma mensagem ou áudio no grupo errado?", 2, listOf("Digital", "Mico", "Confissão"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_202", "[PLAYER], qual qualidade de [TARGET] você admira de verdade mas raramente fala em voz alta?", 2, listOf("Conexão", "Amizade", "Sinceridade"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_203", "[PLAYER], qual foi a vez em que você julgou alguém pela primeira impressão e depois percebeu que estava totalmente errado(a)?", 2, listOf("Confissão", "Reflexão", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_204", "[PLAYER], qual mentira inocente você contou quando era mais jovem e sustentou por tempo demais?", 2, listOf("Memória", "Humor", "Confissão"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_205", "[PLAYER], o que costuma te tirar do sério em menos de dez segundos numa conversa cotidiana?", 2, listOf("Sinceridade", "Personalidade", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_206", "[PLAYER], qual foi a pior tentativa de flerte que você já presenciou ou recebeu na vida?", 2, listOf("Humor", "Flerte", "História"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_207", "[PLAYER], se você pudesse apagar da memória apenas uma vergonha pública do passado, qual escolheria?", 2, listOf("Mico", "Confissão", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_208", "[PLAYER], qual amigo ou familiar conhece o seu lado mais caótico que pouca gente vê?", 2, listOf("Confissão", "Personalidade", "Amigos"), casal = false, grupo = true, festa = false),
            createTruth("ED_TG_209", "[PLAYER], qual promessa de ano novo você repete quase todo ano sabendo que vai adiar em fevereiro?", 2, listOf("Humor", "Cotidiano", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_210", "[PLAYER], qual foi o momento mais inesperado em que você precisou fingir calma enquanto entrava em pânico por dentro?", 2, listOf("História", "Humor", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_211", "[PLAYER], qual é o tipo de elogio que realmente te desmonta quando vem de alguém sincero?", 2, listOf("Conexão", "Emoção", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_212", "[PLAYER], se você fosse jurado(a) de um reality show sobre convivência, o que te faria eliminar alguém na primeira semana?", 2, listOf("Humor", "Preferências", "Amigos"), casal = false, grupo = true, festa = false),

            // ======================== NÍVEL 2 — FESTA (festa = true) ========================
            createTruth("ED_TF_201", "[PLAYER], qual foi a história mais caótica que começou com a frase 'vamos só beber uma e ir embora'?", 2, listOf("Festa", "História", "Humor"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_202", "[PLAYER], qual característica de alguém numa festa te faz querer puxar assunto na mesma hora?", 2, listOf("Festa", "Social", "Flerte"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_203", "[PLAYER], quem aqui tem mais chance de sobreviver a um reality show de estratégia sem fazer inimigos?", 2, listOf("Festa", "Estratégia", "Social"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_204", "[PLAYER], qual foi o date mais desastroso ou cômico que rendeu uma boa história para contar depois?", 2, listOf("Festa", "Humor", "Confissão"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_205", "[PLAYER], qual segredo engraçado sobre como você se prepara antes de sair quase ninguém sabe?", 2, listOf("Festa", "Humor", "Confissão"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_206", "[PLAYER], se você pudesse dar um prêmio inusitado para [TARGET] hoje, qual categoria criaria?", 2, listOf("Festa", "Criatividade", "Social"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_207", "[PLAYER], qual foi o pedido mais inusitado que já te fizeram durante uma noite animada?", 2, listOf("Festa", "História", "Ousadia"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_208", "[PLAYER], você já fingiu que conhecia uma música inteira só para não perder o embalo da pista?", 2, listOf("Festa", "Música", "Humor"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 3 — GRUPO (festa = false) ========================
            createTruth("ED_TG_301", "[PLAYER], qual foi a decisão mais corajosa que você tomou mesmo morrendo de medo de dar errado?", 3, listOf("Conexão", "Coragem", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_302", "[PLAYER], qual opinião impopular sua sobre relacionamentos ou amizades você defende até o fim?", 3, listOf("Sinceridade", "Debate", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_303", "[PLAYER], qual foi a maior lição que um erro seu no passado te ensinou na prática?", 3, listOf("Conexão", "Vulnerabilidade", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_304", "[PLAYER], existe alguma conversa pendente com alguém do passado que você ainda gostaria de ter?", 3, listOf("Confissão", "Profundo", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_305", "[PLAYER], qual defeito seu você demorou anos para admitir que realmente tinha?", 3, listOf("Vulnerabilidade", "Confissão", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_306", "[PLAYER], qual foi a vez em que você deu uma chance para alguém e se surpreendeu positivamente?", 3, listOf("Conexão", "Memória", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_307", "[PLAYER], qual sinal discreto indica imediatamente para você que não existe química com alguém?", 3, listOf("Flerte", "Sinceridade", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_308", "[PLAYER], se você pudesse ler uma única mensagem enviada sobre você nas suas costas, teria coragem de abrir?", 3, listOf("Confissão", "Dilema", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_309", "[PLAYER], qual sonho antigo você deixou na gaveta mas ainda sente vontade de tirar do papel?", 3, listOf("Conexão", "Futuro", "Amigos"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_310", "[PLAYER], em que momento da sua vida você sentiu que realmente se tornou adulto(a) de verdade?", 3, listOf("Reflexão", "Memória", "Amigos"), casal = true, grupo = true, festa = false),

            // ======================== NÍVEL 3 — FESTA (festa = true) ========================
            createTruth("ED_TF_301", "[PLAYER], qual foi o flerte mais ousado que você já puxou ou recebeu em um lugar inesperado?", 3, listOf("Festa", "Flerte", "Ousadia"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_302", "[PLAYER], qual é a maior 'bandeira vermelha' em um encontro que você já ignorou só porque a pessoa era encantadora?", 3, listOf("Festa", "Confissão", "Humor"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_303", "[PLAYER], se você tivesse que revelar a última busca inusitada que fez no celular, ficaria tranquilo(a) ou em apuros?", 3, listOf("Festa", "Digital", "Ousadia"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_304", "[PLAYER], qual foi a situação mais inesperada em que você sentiu atração por alguém totalmente fora do seu 'tipo'?", 3, listOf("Festa", "Atração", "Confissão"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_305", "[PLAYER], qual é o segredo que você costuma soltar só quando o clima do encontro fica bem descontraído?", 3, listOf("Festa", "Confissão", "Social"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_306", "[PLAYER], qual foi a maior loucura espontânea que você topou fazer com amigos sem planejar nada?", 3, listOf("Festa", "Aventura", "Ousadia"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_307", "[PLAYER], quem aqui você acha que guarda as histórias mais surpreendentes que ainda não contou?", 3, listOf("Festa", "Social", "Mistério"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_308", "[PLAYER], qual foi o maior fora ou mal-entendido romântico que hoje você consegue contar dando risada?", 3, listOf("Festa", "Humor", "Confissão"), casal = false, grupo = true, festa = true),

            // ======================== NÍVEL 4 — GRUPO (ALTA EXPOSIÇÃO EMOCIONAL/OUSADIA, NÃO SEXUAL!) ========================
            createTruth("ED_TG_401", "[PLAYER], qual verdade sobre você mesmo(a) você evita admitir até quando está pensando sozinho(a)?", 4, listOf("Vulnerabilidade", "Profundo", "Confissão"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_402", "[PLAYER], qual foi a maior decepção que mudou definitivamente a forma como você confia nas pessoas?", 4, listOf("Conexão", "Profundo", "Emoção"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_403", "[PLAYER], existe algo de que você se arrepende profundamente por ter falado — ou por ter se calado — na hora errada?", 4, listOf("Confissão", "Vulnerabilidade", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_404", "[PLAYER], qual medo silencioso sobre o futuro você raramente divide mesmo com pessoas próximas?", 4, listOf("Conexão", "Vulnerabilidade", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_405", "[PLAYER], qual foi o momento em que você sentiu mais orgulho de quem se tornou e quase ninguém presenciou?", 4, listOf("Conexão", "Emoção", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_406", "[PLAYER], se pudesse voltar 5 anos no tempo e dar um aviso honesto para si mesmo(a), o que diria sem rodeios?", 4, listOf("Reflexão", "Profundo", "Memória"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_407", "[PLAYER], qual limite pessoal você aprendeu a defender só depois de deixarem ultrapassá-lo?", 4, listOf("Conexão", "Profundo", "Sinceridade"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_408", "[PLAYER], qual amizade ou vínculo mudou sua vida de um jeito que você nunca agradeceu como gostaria?", 4, listOf("Conexão", "Gratidão", "Profundo"), casal = true, grupo = true, festa = false),

            // ======================== NÍVEL 4 — FESTA (OUSADIA SOCIAL / SEM FILTRO) ========================
            createTruth("ED_TF_401", "[PLAYER], qual foi a situação mais perto de virar confusão épica que você já viveu numa viagem ou balada?", 4, listOf("Festa", "Aventura", "SemFiltro"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_402", "[PLAYER], qual foi o maior segredo que já confiaram a você e que quase escapou sem querer?", 4, listOf("Festa", "Confissão", "SemFiltro"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_403", "[PLAYER], já houve alguém por quem você sentiu um interesse secreto e nunca teve coragem de dar o primeiro passo?", 4, listOf("Festa", "Confissão", "Coragem"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_404", "[PLAYER], qual foi a mensagem que você escreveu, releu cinco vezes e apagou antes de mandar por puro medo da reação?", 4, listOf("Festa", "Digital", "Confissão"), casal = true, grupo = true, festa = true),
            createTruth("ED_TF_405", "[PLAYER], qual é o seu maior 'ponto fraco' quando alguém quer te convencer a entrar numa loucura divertida?", 4, listOf("Festa", "Personalidade", "Coragem"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_406", "[PLAYER], qual história da sua vida você só conta para quem já conquistou sua confiança de verdade?", 4, listOf("Festa", "Confissão", "Profundo"), casal = true, grupo = true, festa = true),

            // ======================== NÍVEL 5 — GRUPO & FESTA (MÁXIMA SINCERIDADE / CORAGEM SEM PRECISO SER EXPLÍCITO) ========================
            createTruth("ED_TG_501", "[PLAYER], se hoje fosse o último encontro desta turma antes de cada um morar em um país diferente, o que você faria questão de dizer para [TARGET]?", 5, listOf("Conexão", "Emoção", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_502", "[PLAYER], qual máscara social você sente que ainda usa no dia a dia para esconder quem você realmente é?", 5, listOf("Vulnerabilidade", "Profundo", "Sinceridade"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_503", "[PLAYER], qual escolha difícil você sabe que precisa fazer nos próximos meses mas ainda está adiando?", 5, listOf("Coragem", "Profundo", "Confissão"), casal = true, grupo = true, festa = false),
            createTruth("ED_TG_504", "[PLAYER], qual foi o pedido de desculpas que você mais gostaria de ouvir — ou de finalmente fazer — a alguém?", 5, listOf("Vulnerabilidade", "Conexão", "Profundo"), casal = true, grupo = true, festa = false),
            createTruth("ED_TF_501", "[PLAYER], qual é a confissão mais sincera e inesperada que você tem coragem de compartilhar agora sem editar nenhum detalhe?", 5, listOf("Festa", "Coragem", "SemFiltro"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_502", "[PLAYER], se pudesse saber a verdade absoluta sobre uma única dúvida da sua vida amorosa ou social, qual pergunta faria?", 5, listOf("Festa", "Confissão", "Coragem"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_503", "[PLAYER], qual regra social que todo mundo finge seguir você já quebrou e repetiria sem arrependimento?", 5, listOf("Festa", "Coragem", "SemFiltro"), casal = false, grupo = true, festa = true),
            createTruth("ED_TF_504", "[PLAYER], qual foi o momento mais marcante em que você saiu completamente da sua zona de conforto e amou o resultado?", 5, listOf("Festa", "Coragem", "Aventura"), casal = true, grupo = true, festa = true),

            // ======================== VOCÊ PREFERE — GRUPO & FESTA (DIVERSOS E INÉDITOS) ========================
            createWouldYouRather("ED_WYR_GP_01", "[PLAYER], você prefere nunca mais poder mandar áudios ou só poder se comunicar por áudio por um mês inteiro?", 1, listOf("Digital", "Humor", "Dilema"), casal = true, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_02", "[PLAYER], você prefere viajar de graça pelo mundo sem poder tirar fotos ou ganhar um salário extra sem poder sair da sua cidade por dois anos?", 1, listOf("Viagem", "Dilema", "Preferências"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_03", "[PLAYER], você prefere cantar karaokê desafinando num bar lotado ou fazer um discurso improvisado no casamento de um desconhecido?", 1, listOf("Festa", "Humor", "Mico"), casal = false, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_04", "[PLAYER], você prefere descobrir todos os pensamentos de alguém por 10 minutos ou poder voltar 10 minutos no tempo sempre que quiser?", 2, listOf("Estratégia", "Dilema", "Curiosidade"), casal = true, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_05", "[PLAYER], você prefere ter um chefe que lê seus pensamentos ou um grupo de amigos que vê todo o seu histórico de pesquisas?", 2, listOf("Digital", "Humor", "Festa"), casal = false, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_06", "[PLAYER], você prefere passar um fim de semana sem internet numa casa incrível ou ter internet infinita preso(a) num aeroporto?", 1, listOf("Cotidiano", "Dilema", "Amigos"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_07", "[PLAYER], você prefere sempre falar exatamente o que pensa sem filtro ou nunca mais poder recusar um convite de amigos?", 2, listOf("Social", "Dilema", "Festa"), casal = false, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_08", "[PLAYER], você prefere ganhar uma festa surpresa gigante cheia de gente ou uma viagem secreta só com duas pessoas escolhidas a dedo?", 1, listOf("Preferências", "Festa", "Social"), casal = true, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_09", "[PLAYER], você prefere ter memória fotográfica de cada vergonha que passou ou esquecer todas as piadas internas dos seus amigos?", 2, listOf("Memória", "Humor", "Amigos"), casal = false, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_10", "[PLAYER], você prefere nunca mais poder mentir nem por educação ou sempre perceber instantaneamente quando alguém mente para você?", 3, listOf("Sinceridade", "Dilema", "Profundo"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_11", "[PLAYER], você prefere encarar um encontro às cegas escolhido por [TARGET] ou deixar [TARGET] escolher sua roupa para uma festa inteira?", 2, listOf("Festa", "Humor", "Social"), casal = false, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_12", "[PLAYER], você prefere viver um ano inteiro sem música ou um ano inteiro sem filmes e séries?", 1, listOf("Cultura", "Preferências", "Amigos"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_13", "[PLAYER], você prefere dominar qualquer idioma na hora ou tocar perfeitamente qualquer instrumento que pegar?", 1, listOf("Criatividade", "Preferências", "Amigos"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_14", "[PLAYER], você prefere chegar sempre 30 minutos atrasado(a) em tudo ou 1 hora adiantado(a) em cada compromisso?", 1, listOf("Cotidiano", "Humor", "Amigos"), casal = true, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_15", "[PLAYER], você prefere descobrir a data exata do dia mais feliz da sua vida ou manter tudo em surpresa total?", 3, listOf("Reflexão", "Dilema", "Profundo"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_16", "[PLAYER], você prefere que todas as suas conversas antigas fiquem públicas por 5 minutos ou perder todas as fotos do celular de hoje para trás?", 3, listOf("Digital", "Confissão", "Festa"), casal = false, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_17", "[PLAYER], você prefere participar de um reality de sobrevivência na selva com [TARGET] ou de um programa de culinária ao vivo sem receita?", 2, listOf("Competição", "Humor", "Festa"), casal = true, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_18", "[PLAYER], você prefere ter o poder de pausar o tempo por 10 minutos por dia ou teletransportar-se uma vez por semana?", 2, listOf("Criatividade", "Dilema", "Amigos"), casal = true, grupo = true, festa = true),
            createWouldYouRather("ED_WYR_GP_19", "[PLAYER], você prefere reviver o melhor dia da sua adolescência ou visitar seu eu do futuro daqui a 10 anos por uma hora?", 3, listOf("Memória", "Futuro", "Profundo"), casal = true, grupo = true, festa = false),
            createWouldYouRather("ED_WYR_GP_20", "[PLAYER], você prefere encarar uma rodada inteira só de verdades difíceis ou só de desafios criativos valendo o dobro de pontos?", 3, listOf("Estratégia", "Festa", "Competição"), casal = true, grupo = true, festa = true)
        )
    }
}
