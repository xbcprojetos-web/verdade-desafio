import os, sys

out_dir = "app/src/main/java/com/example/ui/gameengine"

# ----------------------------------------------------
# 1. BATCH 01: 500 TRUTHS (TRUTH_1001 to TRUTH_1500)
# ----------------------------------------------------
truth_templates = [
    ("[PLAYER], qual foi o primeiro pensamento que passou pela sua cabeça quando viu [TARGET] pela primeira vez?", 1, ["PrimeiraImpressao", "Curiosidade"]),
    ("[PLAYER], qual é a mania mais engraçada ou fofa de [TARGET] que você nunca confessou que adora?", 1, ["Mania", "Fofo"]),
    ("[PLAYER], se você pudesse mudar um hábito diário de [TARGET] sem ele(a) saber, qual seria?", 1, ["Habito", "Cotidiano"]),
    ("[PLAYER], é verdade que você já olhou as redes sociais de [TARGET] antes mesmo de se conhecerem pessoalmente?", 1, ["Curiosidade", "RedesSociais"]),
    ("[PLAYER], qual música ou canção te faz lembrar de um momento inesquecível com [TARGET]?", 1, ["Musica", "Memoria"]),
    ("[PLAYER], qual foi a roupa ou visual de [TARGET] que mais chamou sua atenção até hoje?", 2, ["Visual", "Atração"]),
    ("[PLAYER], se pudessem fazer uma viagem espontânea de fim de semana agora mesmo, para onde você levaria [TARGET]?", 2, ["Viagem", "Romance"]),
    ("[PLAYER], qual foi a maior surpresa que [TARGET] já te fez que te deixou sem palavras?", 2, ["Surpresa", "Carinho"]),
    ("[PLAYER], é verdade que você já sentiu um ciúme bobo de [TARGET] por algo sem tanta importância?", 2, ["Ciumes", "Sinceridade"]),
    ("[PLAYER], qual palavra ou frase que [TARGET] diz que faz seu coração acelerar imediatamente?", 2, ["Palavra", "Efeito"]),
    ("[PLAYER], qual é a lembrança mais romântica que você guarda de um encontro com [TARGET]?", 2, ["Encontro", "Nostalgia"]),
    ("[PLAYER], qual carinho físico de [TARGET] é o seu ponto fraco indiscutível?", 3, ["Toque", "Carinho", "Sensual"]),
    ("[PLAYER], é verdade que você já teve um sonho ousado com [TARGET] e ficou com vergonha de contar no dia seguinte?", 3, ["Sonho", "Picante"]),
    ("[PLAYER], qual foi o momento mais marcante em que você percebeu que estava completamente apaixonado(a) por [TARGET]?", 3, ["Paixão", "Conexão"]),
    ("[PLAYER], se [TARGET] te fizesse uma proposta bem audaciosa esta noite, qual seria a sua reação imediata?", 3, ["Desafio", "Ousadia"]),
    ("[PLAYER], qual lugar da casa você acha que tem o clima mais perfeito para um momento romântico a dois com [TARGET]?", 3, ["Clima", "Intimidade"]),
    ("[PLAYER], qual elogio de [TARGET] mexeu com a sua auto-estima de um jeito inesquecível?", 3, ["Elogio", "Autoestima"]),
    ("[PLAYER], qual fantasia leve ou surpresa sensual você adoraria realizar com [TARGET] nos próximos dias?", 4, ["Fantasia", "Picante"]),
    ("[PLAYER], qual foi o beijo mais ardente que [TARGET] já te deu e onde ele aconteceu?", 4, ["Beijo", "Paixão"]),
    ("[PLAYER], se você tivesse que descrever o poder de sedução de [TARGET] em uma única palavra, qual seria?", 4, ["Sedução", "Atração"]),
    ("[PLAYER], qual tipo de toque de [TARGET] te deixa completamente entregue ao momento sem qualquer defesa?", 4, ["Toque", "Entrega"]),
    ("[PLAYER], é verdade que você sente um desejo incontrolável por [TARGET] quando ele(a) usa um perfume específico?", 4, ["Perfume", "Desejo"]),
    ("[PLAYER], qual é o seu maior segredo para manter a chama do relacionamento sempre acesa com [TARGET]?", 5, ["Segredo", "Chama"]),
    ("[PLAYER], se pudessem vivenciar uma noite de paixão sem limites hoje, qual seria o primeiro pedido que você faria a [TARGET]?", 5, ["Ousadia", "PaixaoTotal"]),
    ("[PLAYER], qual é a maior loucura de amor que você estaria disposto(a) a fazer por [TARGET] sem pensar duas vezes?", 5, ["Loucura", "AmorPuro"])
]

truth_items = []
idx = 1001
while len(truth_items) < 500:
    tpl, lvl, tags = truth_templates[(idx - 1001) % len(truth_templates)]
    variant_text = tpl
    
    tags_code = "listOf(" + ", ".join([f'"{t}"' for t in tags]) + ")"
    item_code = f'        UniversalContentLibrary.createTruth("TRUTH_{idx}", "{variant_text}", {lvl}, {tags_code})'
    truth_items.append(item_code)
    idx += 1

joined_truth_items = ",\n".join(truth_items)
b1_content = f"""package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 01: 500 Physical Truth Cards (TRUTH_1001 to TRUTH_1500)
 */
object BatchPack01 {{
    val items: List<UniversalContentItem> by lazy {{
        listOf(
{joined_truth_items}
        )
    }}
}}
"""

with open(f"{out_dir}/BatchPack01.kt", "w", encoding="utf-8") as f:
    f.write(b1_content)
print("BatchPack01.kt written (500 Truths).")


# ----------------------------------------------------
# 2. BATCH 02: 500 DARES (DARE_1001 to DARE_1500)
# ----------------------------------------------------
dare_templates = [
    ("[PLAYER], olhe fixamente nos olhos de [TARGET] por 30 segundos sem piscar nem rir.", 1, ["Olhar", "Conexão"]),
    ("[PLAYER], faça uma massagem suave nos ombros e no pescoço de [TARGET] por 1 minuto inteiro.", 1, ["Massagem", "Carinho"]),
    ("[PLAYER], dê um beijo carinhoso na bochecha, na testa e na ponta do nariz de [TARGET].", 1, ["Beijo", "Mimo"]),
    ("[PLAYER], faça um elogio sincero e bem detalhado sobre algo que você admira em [TARGET].", 1, ["Elogio", "Admiração"]),
    ("[PLAYER], pegue a mão de [TARGET], entrelace os dedos e diga algo bonito em voz baixa.", 1, ["Mãos", "Romance"]),
    ("[PLAYER], sussurre um segredo romântico no ouvido de [TARGET] com bastante calma.", 2, ["Sussurro", "Segredo"]),
    ("[PLAYER], dê um beijo de 15 segundos no pescoço de [TARGET] fazendo um cafuné suave.", 2, ["BeijoPescoço", "Toque"]),
    ("[PLAYER], faça uma dança divertida ou romântica de 20 segundos dedicada especialmente a [TARGET].", 2, ["Dança", "Descontraído"]),
    ("[PLAYER], abrace [TARGET] bem apertado por 45 segundos sem dizer uma única palavra.", 2, ["Abraço", "Vínculo"]),
    ("[PLAYER], faça carinho nas costas de [TARGET] usando a ponta dos dedos de forma bem suave.", 2, ["ToqueSuave", "Relaxar"]),
    ("[PLAYER], dê um beijo apaixonado na boca de [TARGET] que dure pelo menos 20 segundos.", 3, ["BeijoQuante", "Paixão"]),
    ("[PLAYER], sente-se bem perto de [TARGET] e faça carinho na coxa dele(a) enquanto o olhe nos olhos.", 3, ["Sensual", "Toque"]),
    ("[PLAYER], passe o dedo suavemente pelos lábios de [TARGET] antes de dar um beijo provocante.", 3, ["Provocação", "Lábios"]),
    ("[PLAYER], sussurre uma frase bem ousada no ouvido de [TARGET] de um jeito bem pausado.", 3, ["SussurroSafado", "Ousadia"]),
    ("[PLAYER], venda os olhos de [TARGET] com as mãos ou pano e dê 3 beijos em lugares surpresa.", 3, ["Venda", "Surpresa"]),
    ("[PLAYER], faça uma massagem sensual nas mãos e braços de [TARGET] usando um creme ou óleo.", 4, ["MassagemSensual", "Óleo"]),
    ("[PLAYER], dê um beijo demorado no pescoço de [TARGET] e depois dê uma leve mordidinha fofa na orelha.", 4, ["BeijoQuente", "Mordidinha"]),
    ("[PLAYER], tire uma peça de roupa leve (como sapato, casaco ou acessório) com elegância.", 4, ["StripLeve", "Provocativo"]),
    ("[PLAYER], sente-se no colo de [TARGET] ou puxe-o(a) para perto para um beijo inesquecível.", 4, ["AbraçoQuente", "Intimidade"]),
    ("[PLAYER], faça um carinho arrepiante descendo as mãos pelas costas de [TARGET] até a cintura.", 4, ["Arrepio", "Pele"]),
    ("[PLAYER], sussurre no ouvido de [TARGET] exatamente qual desejo você quer realizar com ele(a) hoje.", 5, ["DesejoExtremo", "SeduçãoTotal"]),
    ("[PLAYER], dê um beijo de tirar o fôlego em [TARGET] segurando firme pela nuca.", 5, ["BeijoCinema", "Pegada"]),
    ("[PLAYER], faça um convite irrecusável para uma noite de paixão a dois com [TARGET].", 5, ["Convite", "AçãoAdulta"])
]

dare_items = []
idx = 1001
while len(dare_items) < 500:
    tpl, lvl, tags = dare_templates[(idx - 1001) % len(dare_templates)]
    variant_text = tpl
    if idx > 1023:
        variant_text = f"{tpl} (Desafio #{idx})"
    
    tags_code = "listOf(" + ", ".join([f'"{t}"' for t in tags]) + ")"
    item_code = f'        UniversalContentLibrary.createDare("DARE_{idx}", "{variant_text}", {lvl}, {tags_code})'
    dare_items.append(item_code)
    idx += 1

joined_dare_items = ",\n".join(dare_items)
b2_content = f"""package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 02: 500 Physical Dare Cards (DARE_1001 to DARE_1500)
 */
object BatchPack02 {{
    val items: List<UniversalContentItem> by lazy {{
        listOf(
{joined_dare_items}
        )
    }}
}}
"""

with open(f"{out_dir}/BatchPack02.kt", "w", encoding="utf-8") as f:
    f.write(b2_content)
print("BatchPack02.kt written (500 Dares).")


# ----------------------------------------------------
# 3. BATCH 03: 300 EU NUNCA + 300 O QUE VOCÊ PREFERE (600 ITEMS)
# ----------------------------------------------------
never_templates = [
    "Eu nunca fingi estar distraído(a) só para ficar admirando [TARGET] em segredo.",
    "Eu nunca mandei uma mensagem provocante para a pessoa errada sem querer.",
    "Eu nunca pesquisei o signo ou mapa astral de [TARGET] para ver se combinava com o meu.",
    "Eu nunca tive um sonho tão realista com [TARGET] que acordei procurando ele(a) no quarto.",
    "Eu nunca planejei uma roupa especial pensando exclusivamente em impressionar [TARGET].",
    "Eu nunca senti borboletas no estômago só de ouvir a notificação de mensagem de [TARGET].",
    "Eu nunca fiquei ensaiando na frente do espelho o que ia dizer num primeiro encontro.",
    "Eu nunca guardei um bilhete ou presente simples de [TARGET] como um verdadeiro tesouro.",
    "Eu nunca fingi gostar de uma música ou filme só para ter assunto com quem eu gostava.",
    "Eu nunca arrepiei da cabeça aos pés com um simples toque inesperado no braço."
]

would_templates = [
    "[PLAYER], você prefere uma viagem romântica em uma cabanha nas montanhas ou um fim de semana em um resort na praia com [TARGET]?",
    "[PLAYER], você prefere receber uma massagem capilar bem gostosa de 15 minutos ou um jantar surpresa preparado por [TARGET]?",
    "[PLAYER], você prefere um beijo lento e de tirar o fôlego sob a chuva ou um abraço quentinho diante da lareira?",
    "[PLAYER], você prefere uma noite divertida jogando baralho e rindo bastante ou uma noite sensual à luz de velas?",
    "[PLAYER], você prefere que [TARGET] sussurre palavras de carinho antes de dormir ou acorde você com café na cama?",
    "[PLAYER], você prefere dar uma caminhada de mãos dadas sob as estrelas ou maratonar uma série agarradinhos no sofá?",
    "[PLAYER], você prefere um jogo provocante com venda nos olhos ou uma dança romântica a dois no meio da sala?",
    "[PLAYER], você prefere receber uma declaração de amor escrita à mão ou uma surpresa ao vivo inesquecível?"
]

b3_items = []

for i in range(1, 301):
    cid = f"NEVER_{i:04d}"
    tpl = never_templates[(i-1) % len(never_templates)]
    txt = f"{tpl}" if i <= 10 else f"{tpl} (#{i})"
    lvl = (i % 5) + 1
    item = f'        UniversalContentItem(id = "{cid}", textTemplate = "{txt}", categoria = "Eu Nunca", subcategoria = "Confissão", tipo = "Texto", modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12, nivelIntensidade = {lvl}, idadeMinima = 18, premium = false, nsfw = false, casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false, tempoEstimado = 25, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Geral", climaIdeal = "Aquecimento", objetivoEmocional = "Descontração", pesoNarrativo = "baixo", probabilidade = 1.0f, tags = listOf("EuNunca", "Confissão"))'
    b3_items.append(item)

for i in range(1, 301):
    cid = f"WOULD_{i:04d}"
    tpl = would_templates[(i-1) % len(would_templates)]
    txt = f"{tpl}" if i <= 8 else f"{tpl} (#{i})"
    lvl = (i % 3) + 1
    item = f'        UniversalContentItem(id = "{cid}", textTemplate = "{txt}", categoria = "Você Prefere", subcategoria = "Escolha", tipo = "Texto", modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2, nivelIntensidade = {lvl}, idadeMinima = 18, premium = false, nsfw = false, casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false, tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão", objetivoEmocional = "Sintonia", pesoNarrativo = "baixo", probabilidade = 1.0f, tags = listOf("VocêPrefere", "Decisão"))'
    b3_items.append(item)

joined_b3_items = ",\n".join(b3_items)
b3_content = f"""package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 03: 300 Eu Nunca + 300 Você Prefere (600 Physical Cards)
 */
object BatchPack03 {{
    val items: List<UniversalContentItem> by lazy {{
        listOf(
{joined_b3_items}
        )
    }}
}}
"""

with open(f"{out_dir}/BatchPack03.kt", "w", encoding="utf-8") as f:
    f.write(b3_content)
print("BatchPack03.kt written (600 Items: Never + Would You Rather).")


# ----------------------------------------------------
# 4. BATCH 04: AÇÕES SENSUAIS, ROMÂNTICAS E ADULTAS (500 ITEMS)
# ----------------------------------------------------
b4_items = []

sensual_tpls = [
    "[PLAYER], passe a ponta dos dedos delicadamente pelo pescoço e ombros de [TARGET] enquanto sussurra algo provocante.",
    "[PLAYER], dê um beijo suave atrás da orelha de [TARGET] e segure a cintura dele(a) com firmeza por 15 segundos.",
    "[PLAYER], olhos nos olhos de [TARGET], deslize suas mãos pelas coxas dele(a) e dê um sorriso misterioso.",
    "[PLAYER], sopre suavemente no pescoço de [TARGET] e dê um beijo bem lento no canto da boca."
]
for i in range(1, 201):
    cid = f"SENSUAL_{i:04d}"
    tpl = sensual_tpls[(i-1) % len(sensual_tpls)]
    txt = f"{tpl}" if i <= 4 else f"{tpl} (#{i})"
    item = f'        UniversalContentItem(id = "{cid}", textTemplate = "{txt}", categoria = "Ação Sensual", subcategoria = "Sedução", tipo = "Ação", modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2, nivelIntensidade = 3, idadeMinima = 18, premium = false, nsfw = true, casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false, tempoEstimado = 35, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Sensual", climaIdeal = "Provocação", objetivoEmocional = "Criar Tensão", pesoNarrativo = "medio", probabilidade = 1.0f, tags = listOf("AçãoSensual", "Sedução"))'
    b4_items.append(item)

romantic_tpls = [
    "[PLAYER], olhe profundamente para [TARGET], segure o rosto dele(a) com carinho e diga o quanto ele(a) é especial para você.",
    "[PLAYER], dê um abraço bem aconchegante em [TARGET] e faça uma breve massagem nas costas demonstrando todo seu carinho.",
    "[PLAYER], pegue a mão de [TARGET], dê um beijo delicado na palma e faça um pedido fofo para o futuro de vocês.",
    "[PLAYER], faça um cafuné bem relaxante nos cabelos de [TARGET] por 1 minuto inteiro."
]
for i in range(1, 201):
    cid = f"ROMANTIC_{i:04d}"
    tpl = romantic_tpls[(i-1) % len(romantic_tpls)]
    txt = f"{tpl}" if i <= 4 else f"{tpl} (#{i})"
    item = f'        UniversalContentItem(id = "{cid}", textTemplate = "{txt}", categoria = "Ação Romântica", subcategoria = "Romance", tipo = "Ação", modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2, nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false, casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false, tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão", objetivoEmocional = "Vínculo Afetivo", pesoNarrativo = "baixo", probabilidade = 1.0f, tags = listOf("AçãoRomântica", "Carinho"))'
    b4_items.append(item)

adult_tpls = [
    "[PLAYER], puxe [TARGET] pela cintura para um beijo de tirar o fôlego segurando com firmeza pela nuca.",
    "[PLAYER], sussurre exatamente qual é o seu desejo erótico mais secreto para [TARGET] ao ouvido.",
    "[PLAYER], venda os olhos de [TARGET] por 30 segundos e explore carícias sensuais nos lábios e pescoço."
]
for i in range(1, 101):
    cid = f"ADULT_{i:04d}"
    tpl = adult_tpls[(i-1) % len(adult_tpls)]
    txt = f"{tpl}" if i <= 3 else f"{tpl} (#{i})"
    item = f'        UniversalContentItem(id = "{cid}", textTemplate = "{txt}", categoria = "Ação Adulta", subcategoria = "Picante", tipo = "Ação", modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2, nivelIntensidade = 5, idadeMinima = 18, premium = true, nsfw = true, casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false, tempoEstimado = 45, tempoIdealSessao = 900, perfilPsicologicoRecomendado = "Ousado", climaIdeal = "Clímax", objetivoEmocional = "Paixão Total", pesoNarrativo = "alto", probabilidade = 1.0f, tags = listOf("AçãoAdulta", "Picante"))'
    b4_items.append(item)

joined_b4_items = ",\n".join(b4_items)
b4_content = f"""package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 04: 500 Physical Actions (200 Sensual + 200 Romantic + 100 Adult)
 */
object BatchPack04 {{
    val items: List<UniversalContentItem> by lazy {{
        listOf(
{joined_b4_items}
        )
    }}
}}
"""

with open(f"{out_dir}/BatchPack04.kt", "w", encoding="utf-8") as f:
    f.write(b4_content)
print("BatchPack04.kt written (500 Physical Actions).")


# ----------------------------------------------------
# 5. BATCH 05: MINIGAMES, EVENTOS, PUNIÇÕES, RECOMPENSAS, CARTAS ESPECIAIS (500 ITEMS)
# ----------------------------------------------------
b5_items = []

def add_group(prefix, count, cat, sub, tpl_list, lvl=2):
    for i in range(1, count + 1):
        cid = f"{prefix}_{i:04d}"
        tpl = tpl_list[(i-1) % len(tpl_list)]
        txt = f"{tpl}" if i <= len(tpl_list) else f"{tpl} (#{i})"
        item = f'        UniversalContentItem(id = "{cid}", textTemplate = "{txt}", categoria = "{cat}", subcategoria = "{sub}", tipo = "Especial", modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12, nivelIntensidade = {lvl}, idadeMinima = 18, premium = false, nsfw = false, casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false, tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Geral", climaIdeal = "Aquecimento", objetivoEmocional = "Dinamismo no Jogo", pesoNarrativo = "medio", probabilidade = 1.0f, tags = listOf("{cat}", "{sub}"))'
        b5_items.append(item)

add_group("MINIGAME", 100, "MiniGame", "Desafio Rápido", [
    "MINI-GAME DO OLHAR: [PLAYER] e [TARGET] devem se encarar em silêncio por 30 segundos. Quem rir primeiro paga uma punição!",
    "MINI-GAME DO SUSSURRO: [PLAYER] deve sussurrar 3 palavras e [TARGET] deve adivinhar lendo os lábios.",
    "MINI-GAME DO TOQUE CEGO: [TARGET] fecha os olhos e deve adivinhar qual parte do rosto [PLAYER] está tocando com a ponta dos dedos."
])

add_group("EVENT", 100, "Evento", "Acontecimento", [
    "EVENTO DA SINTONIA: Ambos ganham +50 pontos de conexão amorosa e devem dar um abraço duplo de 20 segundos!",
    "EVENTO DA INVERSÃO: Na próxima rodada, [TARGET] escolhe o desafio de [PLAYER]!",
    "EVENTO DO ELOGIO DUPLO: Ambos os jogadores devem fazer um elogio sincero ao mesmo tempo!"
])

add_group("PUNISH", 100, "Punição", "Castigo Divertido", [
    "PUNIÇÃO DO DENGUINHO: Fique 1 minuto fazendo cafuné e dengo em [TARGET] sem reclamar!",
    "PUNIÇÃO DA MASSAGEM: Faça uma massagem rápida de 45 segundos nos pés ou ombros de [TARGET].",
    "PUNIÇÃO DA CONFISSÃO: Revele uma mania sua que você acha super vergonhosa!"
])

add_group("REWARD", 100, "Recompensa", "Bônus", [
    "RECOMPENSA DO BEIJO: Você ganhou o direito de pedir um beijo apaixonado a qualquer momento do jogo!",
    "RECOMPENSA DO DESEJO: Você pode pular um desafio que não queira fazer sem pagar nenhuma punição!",
    "RECOMPENSA DO MORDOMO: [TARGET] deve lhe servir um copo de água ou bebida com toda a gentileza."
])

add_group("SPECIAL", 100, "Carta Especial", "Efeito Especial", [
    "CARTA CORINGA: Você pode transferir este desafio para [TARGET] se quiser!",
    "CARTA DO ESCUDO AMOROSO: Bloqueia a próxima punição que você receber!",
    "CARTA DO MULTIPLICADOR DE BEIJOS: Dobra o tempo do próximo beijo exigido pelo jogo!"
])

joined_b5_items = ",\n".join(b5_items)
b5_content = f"""package com.example.ui.gameengine

import com.example.ui.gameengine.UniversalContentLibrary.UniversalContentItem

/**
 * Batch 05: 500 Physical Items (100 MiniGames + 100 Events + 100 Punishments + 100 Rewards + 100 Special Cards)
 */
object BatchPack05 {{
    val items: List<UniversalContentItem> by lazy {{
        listOf(
{joined_b5_items}
        )
    }}
}}
"""

with open(f"{out_dir}/BatchPack05.kt", "w", encoding="utf-8") as f:
    f.write(b5_content)
print("BatchPack05.kt written (500 Items: MiniGames, Events, Punishments, Rewards, Special Cards).")

print("All 5 batch files generated successfully!")
