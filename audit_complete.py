import re
import random
from collections import Counter

def parse_library():
    # Use relative path since we are in /app/applet
    with open("app/src/main/java/com/example/ui/gameengine/UniversalContentLibrary.kt", "r", encoding="utf-8") as f:
        content = f.read()
    
    items_raw = content.split("UniversalContentItem(")
    items = []
    
    for block in items_raw[1:]:
        item_id_m = re.search(r'id\s*=\s*"([^"]+)"', block)
        if not item_id_m:
            continue
        item_id = item_id_m.group(1)
        
        text_m = re.search(r'textTemplate\s*=\s*"([^"]+)"', block)
        text = text_m.group(1) if text_m else ""
        
        cat_m = re.search(r'categoria\s*=\s*"([^"]+)"', block)
        cat = cat_m.group(1) if cat_m else ""
        
        subcat_m = re.search(r'subcategoria\s*=\s*"([^"]+)"', block)
        subcat = subcat_m.group(1) if subcat_m else ""
        
        tipo_m = re.search(r'tipo\s*=\s*"([^"]+)"', block)
        tipo = tipo_m.group(1) if tipo_m else ""
        
        intensity_m = re.search(r'nivelIntensidade\s*=\s*(\d+)', block)
        intensity = int(intensity_m.group(1)) if intensity_m else 1
        
        profile_m = re.search(r'perfilPsicologicoRecomendado\s*=\s*"([^"]+)"', block)
        profile = profile_m.group(1) if profile_m else "Qualquer"
        
        clima_m = re.search(r'climaIdeal\s*=\s*"([^"]+)"', block)
        clima = clima_m.group(1) if clima_m else "Aquecimento"
        
        casal_m = re.search(r'casal\s*=\s*(true|false)', block)
        casal = (casal_m.group(1) == "true") if casal_m else True
        
        grupo_m = re.search(r'grupo\s*=\s*(true|false)', block)
        grupo = (grupo_m.group(1) == "true") if grupo_m else False
        
        festa_m = re.search(r'festa\s*=\s*(true|false)', block)
        festa = (festa_m.group(1) == "true") if festa_m else False
        
        prob_m = re.search(r'probabilidade\s*=\s*([\d\.]+)f', block)
        prob = float(prob_m.group(1)) if prob_m else 1.0
        
        tags_m = re.search(r'tags\s*=\s*listOf\(([^)]+)\)', block)
        tags = []
        if tags_m:
            tags_str = tags_m.group(1)
            tags = [t.strip().strip('"') for t in tags_str.split(",") if t.strip()]
            
        items.append({
            "id": item_id,
            "text": text,
            "categoria": cat,
            "subcategoria": subcat,
            "tipo": tipo,
            "nivelIntensidade": intensity,
            "perfilPsicologicoRecomendado": profile,
            "climaIdeal": clima,
            "casal": casal,
            "grupo": grupo,
            "festa": festa,
            "probabilidade": prob,
            "tags": tags
        })
        
    return items

items = parse_library()

def map_cat_name(c):
    if c == "Pergunta": return "Verdade"
    if c == "Mini-Game": return "Mini Game"
    return c

print("=========================================================")
print("AUDITORIA TÉCNICA DO BANCO DE CONTEÚDO")
print("=========================================================")
print(f"Total de cartas parsed na biblioteca: {len(items)}\n")

# 1. Cobertura por intensidade
print("1. COBERTURA POR INTENSIDADE")
intensities = [1, 2, 3, 4, 5]
target_categories = [
    "Verdade", "Desafio", "Eu Nunca", "Você Prefere", 
    "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta",
    "Evento", "Castigo", "Recompensa", "Mini Game"
]

print(f"{'Categoria':<20} | {'Lvl 1':<6} | {'Lvl 2':<6} | {'Lvl 3':<6} | {'Lvl 4':<6} | {'Lvl 5':<6} | {'Total':<6}")
print("-" * 70)

for cat in target_categories:
    counts = []
    for lvl in intensities:
        cnt = sum(1 for x in items if map_cat_name(x["categoria"]) == cat and x["nivelIntensidade"] == lvl)
        counts.append(cnt)
    total_cat = sum(counts)
    print(f"{cat:<20} | {counts[0]:<6} | {counts[1]:<6} | {counts[2]:<6} | {counts[3]:<6} | {counts[4]:<6} | {total_cat:<6}")

outros_categories = ["Carta Especial", "Power-Up", "Narrativa", "Quebra-Gelo"]
for cat in outros_categories:
    counts = []
    for lvl in intensities:
        cnt = sum(1 for x in items if map_cat_name(x["categoria"]) == cat and x["nivelIntensidade"] == lvl)
        counts.append(cnt)
    total_cat = sum(counts)
    print(f"{cat:<20} (Outro)| {counts[0]:<6} | {counts[1]:<6} | {counts[2]:<6} | {counts[3]:<6} | {counts[4]:<6} | {total_cat:<6}")

print("-" * 70)
total_per_lvl = [sum(1 for x in items if x["nivelIntensidade"] == lvl) for lvl in intensities]
print(f"{'TOTAL GERAL':<20} | {total_per_lvl[0]:<6} | {total_per_lvl[1]:<6} | {total_per_lvl[2]:<6} | {total_per_lvl[3]:<6} | {total_per_lvl[4]:<6} | {len(items):<6}\n")

# 2. Cobertura por atmosfera
print("2. COBERTURA POR ATMOSFERA")
atmospheres = {
    "Romântico": lambda x: (
        "român" in "".join(x["tags"]).lower() or 
        "amor" in "".join(x["tags"]).lower() or 
        "conex" in "".join(x["tags"]).lower() or 
        x["perfilPsicologicoRecomendado"].lower() == "romântico" or 
        x["climaIdeal"].lower() == "conexão" or 
        x["categoria"] == "Ação Romântica"
    ),
    "Apimentado": lambda x: (
        "sensual" in "".join(x["tags"]).lower() or 
        "picante" in "".join(x["tags"]).lower() or 
        "ousad" in "".join(x["tags"]).lower() or 
        "seduç" in "".join(x["tags"]).lower() or 
        x["perfilPsicologicoRecomendado"].lower() == "sensual" or 
        x["categoria"] in ["Ação Sensual", "Ação Adulta"] or 
        x["climaIdeal"].lower() in ["clímax", "provocação"]
    ),
    "Festa": lambda x: (
        "festa" in "".join(x["tags"]).lower() or 
        x["festa"] or 
        x["perfilPsicologicoRecomendado"].lower() == "festa" or 
        x["categoria"] in ["Quebra-Gelo", "Você Prefere", "Eu Nunca"]
    ),
    "Amigos": lambda x: x["grupo"] == True,
    "Casal": lambda x: x["casal"] == True,
    "Caótico": lambda x: (
        x["categoria"] in ["Evento", "Carta Especial", "Power-Up", "Castigo", "Mini-Game", "Eu Nunca"] or 
        x["subcategoria"].lower() in ["punição", "caos"]
    ),
    "Engraçado": lambda x: (
        "humor" in "".join(x["tags"]).lower() or 
        "engraç" in "".join(x["tags"]).lower() or 
        "risad" in "".join(x["tags"]).lower() or 
        "divers" in "".join(x["tags"]).lower() or 
        x["perfilPsicologicoRecomendado"].lower() == "engraçado" or 
        x["subcategoria"].lower() == "humor"
    ),
    "Quebra-gelo": lambda x: (
        x["categoria"] == "Quebra-Gelo" or 
        "quebra-gelo" in "".join(x["tags"]).lower() or 
        "leve" in "".join(x["tags"]).lower() or 
        x["climaIdeal"].lower() == "aquecimento"
    )
}

for atm, filt in atmospheres.items():
    matching_cards = [x for x in items if filt(x)]
    cats_existing = sorted(list(set(map_cat_name(x["categoria"]) for x in matching_cards)))
    lvls_existing = sorted(list(set(x["nivelIntensidade"] for x in matching_cards)))
    print(f"- Atmosfera: {atm}")
    print(f"  Quantidade de cartas: {len(matching_cards)}")
    print(f"  Categorias existentes: {', '.join(cats_existing)}")
    print(f"  Níveis existentes: {', '.join(map(str, lvls_existing))}\n")

# 3. Distribuição por nível
print("3. DISTRIBUIÇÃO POR NÍVEL")
for lvl in intensities:
    lvl_cards = [x for x in items if x["nivelIntensidade"] == lvl]
    accumulated_cards = [x for x in items if x["nivelIntensidade"] <= lvl]
    print(f"- Nível {lvl}: {len(lvl_cards)} cartas de nível {lvl}.")
    print(f"  Acumulado (≤ {lvl}): {len(accumulated_cards)} cartas.")

# 4. Pool efetivo
print("\n4. POOL EFETIVO (Caso: Atmosfera = Romântico, Nível = 4, Desafio)")
desafio_cats = ["Desafio", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Evento", "Carta Especial", "Power-Up", "Castigo", "Recompensa", "Mini-Game"]

filtered_family = [x for x in items if x["categoria"] in desafio_cats]
filtered_intensity = [x for x in filtered_family if x["nivelIntensidade"] <= 4]
filtered_safety = []
for x in filtered_intensity:
    cat = x["categoria"]
    if cat == "Ação Sensual" and 4 < 3:
        continue
    if cat == "Ação Adulta" and 4 < 4:
        continue
    filtered_safety.append(x)

print(f"Biblioteca total: {len(items)} cartas")
print(f"↓ [Filtro Categoria/Família: 'Desafio'] -> {len(filtered_family)} cartas")
print(f"↓ [Filtro Intensidade Soberana: <= 4] -> {len(filtered_intensity)} cartas")
print(f"↓ [Filtro de Segurança (Sensual/Adulta)] -> {len(filtered_safety)} cartas")
print(f"↓ [Filtro Perfil (E scoring Atmosfera)] -> {len(filtered_safety)} cartas (Apenas pontuação é afetada, mantendo o pool inteiro disponível)")

# 5. Gargalos
print("\n5. GARGALOS")
gargalos = []
all_possible_cats = ["Pergunta", "Desafio", "Eu Nunca", "Você Prefere", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Evento", "Castigo", "Recompensa", "Mini-Game", "Carta Especial", "Power-Up", "Narrativa", "Quebra-Gelo"]

empty_cats = [cat for cat in all_possible_cats if sum(1 for x in items if x["categoria"] == cat) == 0]
if empty_cats:
    gargalos.append(f"Categorias totalmente vazias: {empty_cats}")
else:
    gargalos.append("Nenhuma categoria está totalmente vazia.")

for cat in all_possible_cats:
    for lvl in intensities:
        cnt = sum(1 for x in items if x["categoria"] == cat and x["nivelIntensidade"] == lvl)
        if cnt == 0:
            gargalos.append(f"Categoria '{cat}' tem zero cartas para Intensidade {lvl}")

for cat in all_possible_cats:
    cnt = sum(1 for x in items if x["categoria"] == cat)
    if cnt < 20:
        gargalos.append(f"Categoria '{cat}' tem apenas {cnt} cartas no total (menor que 20)")

for g in gargalos:
    print(f"- {g}")

# 6. Simulação de 10.000 jogadas
print("\n6. SIMULAÇÃO DE 10.000 PARTIDAS")
random.seed(42)
sim_atmospheres = ["Romântico 💖", "Safado 🔥", "Caótico 🌀", "Festa 🥂"]
sim_profiles = ["Grupo Tímido", "Grupo Competitivo", "Grupo Sensual", "Grupo Festa", "Qualquer"]
sim_emotional_states = ["AQUECIMENTO", "DESCOBERTA", "CLIMAX", "CONTATO", "PROVOCACAO", "CONEXAO", "COMPETICAO"]
sim_families = ["VERDADE", "DESAFIO", None]

utilization = Counter()
util_by_cat = Counter()
util_by_intensity = Counter()
util_by_atmosphere = Counter()

recent_history = []

for run in range(10000):
    atm = random.choice(sim_atmospheres)
    lvl = random.choice(intensities)
    family = random.choice(sim_families)
    profile = random.choice(sim_profiles)
    emo_state = random.choice(sim_emotional_states)
    
    pool = []
    for item in items:
        if family == "VERDADE" and item["categoria"] not in ["Pergunta", "Eu Nunca", "Você Prefere", "Quebra-Gelo", "Narrativa"]:
            continue
        if family == "DESAFIO" and item["categoria"] not in ["Desafio", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Evento", "Carta Especial", "Power-Up", "Castigo", "Recompensa", "Mini-Game"]:
            continue
            
        if item["nivelIntensidade"] > lvl:
            continue
            
        if item["categoria"] == "Ação Sensual" and lvl < 3:
            continue
        if item["categoria"] == "Ação Adulta" and lvl < 4:
            continue
            
        pool.append(item)
        
    if not pool:
        pool = [x for x in items if x["nivelIntensidade"] <= lvl]
        if not pool:
            pool = items
            
    scored = []
    isRomantic = "Romântico" in atm
    isApimentado = "Safado" in atm
    isChaos = "Caótico" in atm
    isFesta = "Festa" in atm
    
    for item in pool:
        cat = item["categoria"]
        raw_lvl = item["nivelIntensidade"]
        
        score = item["probabilidade"] * 100.0
        
        cat_weight = {
            "Pergunta": 45.0, "Eu Nunca": 25.0, "Você Prefere": 25.0, "Quebra-Gelo": 20.0, "Narrativa": 15.0,
            "Desafio": 45.0, "Ação Física": 30.0, "Ação Romântica": 25.0, "Ação Sensual": 25.0, "Ação Adulta": 25.0,
            "Evento": 15.0, "Carta Especial": 15.0, "Power-Up": 10.0, "Castigo": 10.0, "Recompensa": 10.0, "Mini-Game": 15.0
        }.get(cat, 10.0)
        score += cat_weight
        
        if isRomantic:
            if cat == "Ação Romântica": score += 80.0
            elif cat == "Ação Física": score += 30.0
            elif cat == "Pergunta": score += 40.0
            elif cat == "Ação Sensual": score -= 30.0
            elif cat == "Ação Adulta": score -= 50.0
            elif cat == "Castigo": score -= 25.0
            elif cat == "Power-Up": score -= 25.0
        elif isApimentado:
            if cat == "Ação Sensual": score += 80.0
            elif cat == "Ação Adulta": score += 80.0
            elif cat == "Ação Física": score += 40.0
            elif cat == "Castigo": score += 30.0
            elif cat == "Pergunta": score -= 30.0
            elif cat == "Quebra-Gelo": score -= 40.0
        elif isChaos:
            if cat == "Evento": score += 50.0
            elif cat == "Carta Especial": score += 50.0
            elif cat == "Power-Up": score += 50.0
            elif cat == "Castigo": score += 45.0
            elif cat == "Mini-Game": score += 40.0
            elif cat == "Eu Nunca": score += 30.0
        elif isFesta:
            if cat == "Quebra-Gelo": score += 70.0
            elif cat == "Pergunta": score += 40.0
            elif cat == "Você Prefere": score += 40.0
            elif cat == "Mini-Game": score += 40.0
            elif cat == "Eu Nunca": score += 35.0
            elif cat == "Ação Sensual": score -= 45.0
            elif cat == "Ação Adulta": score -= 60.0
            
        if emo_state in ["AQUECIMENTO", "DESCOBERTA"]:
            if cat == "Pergunta": score += 50.0
            elif cat == "Quebra-Gelo": score += 60.0
            elif cat == "Você Prefere": score += 40.0
            elif cat == "Ação Sensual": score -= 50.0
            elif cat == "Ação Adulta": score -= 70.0
            elif cat == "Castigo": score -= 30.0
        elif emo_state in ["CLIMAX", "CONTATO", "PROVOCACAO"]:
            if cat == "Desafio": score += 40.0
            elif cat == "Ação Sensual": score += 65.0
            elif cat == "Ação Adulta": score += 65.0
            elif cat == "Ação Romântica": score += 40.0
            elif cat == "Evento": score += 30.0
            elif cat == "Recompensa": score += 40.0
            elif cat == "Quebra-Gelo": score -= 40.0
        elif emo_state == "CONEXAO":
            if cat == "Ação Romântica": score += 65.0
            elif cat == "Pergunta": score += 30.0
            elif cat == "Narrativa": score += 30.0
        elif emo_state == "COMPETICAO":
            if cat == "Mini-Game": score += 50.0
            elif cat == "Power-Up": score += 45.0
            elif cat == "Castigo": score += 35.0
            
        profile_name = profile.lower()
        rec_profile = item["perfilPsicologicoRecomendado"].lower()
        if rec_profile != "qualquer" and (rec_profile in profile_name or profile_name in rec_profile):
            score += 45.0
            
        if item["id"] in recent_history:
            score -= 500.0
            
        if raw_lvl == lvl:
            score += 65.0
        elif raw_lvl == lvl - 1:
            score += 25.0
        elif raw_lvl < lvl - 1:
            score -= 40.0
            
        score += random.random() * 15.0
        
        scored.append((item, score))
        
    best_item = max(scored, key=lambda x: x[1])[0]
    
    utilization[best_item["id"]] += 1
    util_by_cat[map_cat_name(best_item["categoria"])] += 1
    util_by_intensity[best_item["nivelIntensidade"]] += 1
    util_by_atmosphere[atm.split()[0]] += 1
    
    recent_history.append(best_item["id"])
    if len(recent_history) > 5:
        recent_history.pop(0)

print(f"Frequência de utilização por Categoria (Total {sum(util_by_cat.values())} jogadas):")
for cat, count in util_by_cat.most_common():
    print(f"  - {cat:<20}: {count:<6} ({count/10000*100:5.2f}%)")

print("\nFrequência de utilização por Intensidade:")
for lvl, count in sorted(util_by_intensity.items()):
    print(f"  - Nível {lvl}: {count:<6} ({count/10000*100:5.2f}%)")

print("\nFrequência de utilização por Atmosfera de Partida:")
for atm, count in sorted(util_by_atmosphere.items()):
    print(f"  - {atm:<20}: {count:<6} ({count/10000*100:5.2f}%)")

never_used = [x["id"] for x in items if x["id"] not in utilization]
print(f"\nQuantidade de cartas NUNCA utilizadas em 10.000 jogadas: {len(never_used)} de {len(items)} ({len(never_used)/len(items)*100:5.2f}%)")
if never_used:
    print("Exemplos de cartas nunca utilizadas (primeiras 15):")
    for nid in never_used[:15]:
        itm = next(x for x in items if x["id"] == nid)
        print(f"  - ID: {itm['id']} | Cat: {itm['categoria']} | Lvl: {itm['nivelIntensidade']} | Clima: {itm['climaIdeal']} | Text: {itm['text'][:60]}...")
