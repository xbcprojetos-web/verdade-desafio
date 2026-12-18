import re
import json
import random

def parse_library():
    with open("/app/src/main/java/com/example/ui/gameengine/UniversalContentLibrary.kt", "r", encoding="utf-8") as f:
        content = f.read()
    
    # Let's find all UniversalContentItem definitions.
    # Each item usually starts with UniversalContentItem( and ends with ) or another item.
    # We can use a regex to find all arguments inside UniversalContentItem(...)
    
    # Let's do a structured split on UniversalContentItem(
    items_raw = content.split("UniversalContentItem(")
    items = []
    
    for block in items_raw[1:]:
        # Find matching closing parenthesis for UniversalContentItem(
        # Since these are nested, we can count parenthesis or find up to the end of the block.
        # Let's clean up and extract fields using robust regexes on the block.
        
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
        
        # Modes
        casal_m = re.search(r'casal\s*=\s*(true|false)', block)
        casal = (casal_m.group(1) == "true") if casal_m else True
        
        grupo_m = re.search(r'grupo\s*=\s*(true|false)', block)
        grupo = (grupo_m.group(1) == "true") if grupo_m else False
        
        festa_m = re.search(r'festa\s*=\s*(true|false)', block)
        festa = (festa_m.group(1) == "true") if festa_m else False
        
        # Tags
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
            "tags": tags
        })
        
    return items

items = parse_library()
print(f"Total parsed items: {len(items)}")
