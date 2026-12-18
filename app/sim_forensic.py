import re
import random
from collections import Counter

def parse_library():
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

# We want to run a scenario with:
# Atmosphere: Safadeza (style contains "Safado")
# Intensity: Level 5
# Engine: Adaptativa (initial emotional state AQUECIMENTO, dramatic moment DESCONTRACAO)
# Session: New, History: Empty
# Group: GRUPO_EQUILIBRADO
# Family: DESAFIO

style = "Safado 😈"
currentLevel = 5
emotionalState = "AQUECIMENTO"
dramaticMoment = "DESCONTRACAO"
profile = "GRUPO_EQUILIBRADO"
family = "DESAFIO"

desafio_cats = ["Desafio", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Evento", "Carta Especial", "Power-Up", "Castigo", "Recompensa", "Mini-Game"]

def run_scenario(pack_active=True):
    # Pack parameters
    if pack_active:
        # pack_casal_romance
        pack_categorias_habilitadas = ["Pergunta", "Desafio", "Você Prefere", "Ação Romântica", "Ação Física", "Narrativa"]
        pack_tags_ativas = ["Romântico", "Abraço", "Conexão", "Sintonia"]
    else:
        # fallback (no packs active)
        pack_categorias_habilitadas = []
        pack_tags_ativas = []
        
    pool = []
    discarded_reasons = Counter()
    
    for item in items:
        itemCategory = item["categoria"]
        
        # Family filter
        if itemCategory not in desafio_cats:
            discarded_reasons["family"] += 1
            continue
            
        # Intensity filter
        rawItemIntensity = item["nivelIntensidade"]
        if rawItemIntensity > currentLevel:
            discarded_reasons["intensity"] += 1
            continue
            
        # Safety filter
        respectsSafety = True
        if itemCategory == "Ação Sensual" and currentLevel < 3:
            respectsSafety = False
        elif itemCategory == "Ação Adulta" and currentLevel < 4:
            respectsSafety = False
            
        if not respectsSafety:
            discarded_reasons["safety"] += 1
            continue
            
        # Pack filter
        respectsPack = True
        if pack_categorias_habilitadas:
            if itemCategory not in pack_categorias_habilitadas:
                respectsPack = False
                
        if not respectsPack:
            discarded_reasons["pack"] += 1
            continue
            
        pool.append(item)
        
    results = []
    isRomantic = "Romântico" in style
    isApimentado = "Safado" in style or "Selvagem" in style or "Dominante" in style
    
    for item in pool:
        category = item["categoria"]
        rawItemIntensity = item["nivelIntensidade"]
        
        # 1. Baseline
        base_score = {
            "Pergunta": 45.0, "Eu Nunca": 25.0, "Você Prefere": 25.0, "Quebra-Gelo": 20.0, "Narrativa": 15.0,
            "Desafio": 45.0, "Ação Física": 30.0, "Ação Romântica": 25.0, "Ação Sensual": 25.0, "Ação Adulta": 25.0,
            "Evento": 15.0, "Carta Especial": 15.0, "Power-Up": 10.0, "Castigo": 10.0, "Recompensa": 10.0, "Mini-Game": 15.0
        }.get(category, 10.0)
        
        # 2. Atmosphere
        atm_score = 0.0
        if isApimentado:
            if category == "Ação Sensual": atm_score = 80.0
            elif category == "Ação Adulta": atm_score = 80.0
            elif category == "Ação Física": atm_score = 40.0
            elif category == "Castigo": atm_score = 30.0
            elif category == "Pergunta": atm_score = -30.0
            elif category == "Quebra-Gelo": atm_score = -40.0
            
        # 3. Emotional Curve
        curve_score = 0.0
        if emotionalState in ["AQUECIMENTO", "DESCOBERTA"]:
            if category == "Pergunta": curve_score = 50.0
            elif category == "Quebra-Gelo": curve_score = 60.0
            elif category == "Você Prefere": curve_score = 40.0
            elif category == "Ação Sensual": curve_score = -50.0
            elif category == "Ação Adulta": curve_score = -70.0
            elif category == "Castigo": curve_score = -30.0
            
        # 4. Dramatic Moment
        dramatic_score = 0.0
        if dramaticMoment == "DESCONTRACAO":
            if category in ["Eu Nunca", "Você Prefere", "Mini-Game"]:
                dramatic_score = 40.0
                
        # 5. Pack tags
        pack_tags_score = 0.0
        if pack_tags_ativas:
            matched_tags = [t for t in pack_tags_ativas if any(item_tag.lower() == t.lower() for item_tag in item["tags"])]
            if matched_tags:
                pack_tags_score = 20.0 + min(len(matched_tags) * 5.0, 10.0)
                
        # 6. Sovereign Intensity
        intensity_score = 0.0
        if rawItemIntensity == currentLevel:
            intensity_score = 65.0
        elif rawItemIntensity == currentLevel - 1:
            intensity_score = 25.0
        elif rawItemIntensity < currentLevel - 1:
            intensity_score = -40.0
            
        total_det = base_score + atm_score + curve_score + dramatic_score + pack_tags_score + intensity_score
        
        results.append({
            "id": item["id"],
            "text": item["text"],
            "categoria": category,
            "nivelIntensidade": rawItemIntensity,
            "base": base_score,
            "atmosfera": atm_score,
            "curva": curve_score,
            "dramatico": dramatic_score,
            "tags_pack": pack_tags_score,
            "intensidade": intensity_score,
            "total_deterministic": total_det
        })
        
    results.sort(key=lambda x: x["total_deterministic"], reverse=True)
    return results, discarded_reasons, pool

print("=========================================")
print("RUNNING WITH DEFAULT ACTIVE ROMANCE PACK")
print("=========================================")
res_pack, disc_pack, pool_pack = run_scenario(pack_active=True)
print(f"Pool size: {len(pool_pack)}")
for idx, r in enumerate(res_pack[:10]):
    print(f"#{idx+1}: {r['id']} | {r['categoria']} | Lvl {r['nivelIntensidade']} | Score: {r['total_deterministic']} pts (Base: {r['base']}, Atm: {r['atmosfera']}, Curve: {r['curva']}, PackTags: {r['tags_pack']}, Int: {r['intensidade']})")
    print(f"    Text: {r['text'][:90]}...")

print("\n=========================================")
print("RUNNING WITH FALLBACK (NO ACTIVE PACKS)")
print("=========================================")
res_fallback, disc_fallback, pool_fallback = run_scenario(pack_active=False)
print(f"Pool size: {len(pool_fallback)}")
for idx, r in enumerate(res_fallback[:10]):
    print(f"#{idx+1}: {r['id']} | {r['categoria']} | Lvl {r['nivelIntensidade']} | Score: {r['total_deterministic']} pts (Base: {r['base']}, Atm: {r['atmosfera']}, Curve: {r['curva']}, PackTags: {r['tags_pack']}, Int: {r['intensidade']})")
    print(f"    Text: {r['text'][:90]}...")
