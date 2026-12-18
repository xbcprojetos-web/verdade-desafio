import sys

with open('app/src/main/java/com/example/ui/screens/PerguntasScreen.kt', 'r') as f:
    lines = f.readlines()

new_lines = [
    '                                                        val activeModId = selectedContentPacks.firstOrNull() ?: "pack_romantic"\n',
    '                                                        val activeMod = listModalidades.find { it.id == activeModId } ?: listModalidades.first()\n',
    '                                                        Text(\n',
    '                                                            text = "${activeMod.nome} ${activeMod.icone}",\n',
    '                                                            color = Color.White,\n',
    '                                                            fontSize = 18.sp,\n',
    '                                                            fontWeight = FontWeight.Black,\n',
    '                                                            textAlign = TextAlign.Center,\n',
    '                                                            modifier = Modifier.padding(vertical = 4.dp)\n',
    '                                                        )\n'
]

# Locate line index dynamically in case indexing changed slightly
target_line = '                                                            text = plugin.identity.name,\n'
found_idx = -1
for i, line in enumerate(lines):
    if line == target_line and i >= 3950 and i <= 4050:
        found_idx = i
        break

if found_idx != -1:
    # Replace lines from found_idx - 1 (the 'Text(\n') to found_idx + 6 (the ')\n')
    lines[found_idx - 1 : found_idx + 7] = new_lines
    with open('app/src/main/java/com/example/ui/screens/PerguntasScreen.kt', 'w') as f:
        f.writelines(lines)
    print("SUCCESS")
else:
    print("TARGET NOT FOUND")
