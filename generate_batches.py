import os, json

# Script to generate 5 modular Kotlin batch files containing 2,500+ physical cards

def make_truth(cid, text, level, tags):
    tags_str = 'listOf(' + ', '.join([f'"{t}"' for t in tags]) + ')'
    return f'UniversalContentLibrary.createTruth("{cid}", "{text}", {level}, {tags_str})'

def make_dare(cid, text, level, tags):
    tags_str = 'listOf(' + ', '.join([f'"{t}"' for t in tags]) + ')'
    return f'UniversalContentLibrary.createDare("{cid}", "{text}", {level}, {tags_str})'

def make_item(cid, text, cat, sub, level, tags, modo="Casal", nsfw=False, premium=False):
    tags_str = 'listOf(' + ', '.join([f'"{t}"' for t in tags]) + ')'
    nsfw_str = "true" if nsfw else "false"
    prem_str = "true" if premium else "false"
    return f'''UniversalContentItem(
        id = "{cid}", textTemplate = "{text}", categoria = "{cat}", subcategoria = "{sub}", tipo = "Texto",
        modoSuportado = listOf("{modo}"), quantidadeMinima = 2, quantidadeMaxima = 12, nivelIntensidade = {level}, idadeMinima = 18,
        premium = {prem_str}, nsfw = {nsfw_str}, casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true,
        trisal = false, poliamor = false, tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Geral",
        climaIdeal = "Conexão", objetivoEmocional = "Diversão e Sintonia", pesoNarrativo = "medio", probabilidade = 1.0f, tags = {tags_str}
    )'''

print("Generator script template ready.")
