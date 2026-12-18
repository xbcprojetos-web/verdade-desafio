# EXPERIENCE_LIBRARY (Biblioteca de Experiências)

Este documento descreve o funcionamento do subsistema da Biblioteca de Experiências no Duo Connect, detalhando como as jornadas integradas são gerenciadas e compostas dinamicamente para o casal.

## O Que São Experiências?
Diferente de um jogo puro, uma **Experiência** (ou **Jornada**) é um roteiro pré-estruturado ou composto dinamicamente de interações que pode guiar o casal por múltiplos ritmos de intimidade, diálogos e dinâmicas lúdicas. Ela é ideal para casais que buscam uma sessão guiada baseada em um objetivo de conexão bem estabelecido (ex: resolver um conflito, desacelerar antes de dormir ou reacender a chama).

## Catálogo de Experiências Cadastradas
Atualmente, as seguintes experiências estão integradas no catálogo:

| ID | Nome | Descrição | Foco |
| :--- | :--- | :--- | :--- |
| `exp_reconexao` | Reconexão | Jornada para restabelecer o diálogo aberto e a intimidade emocional profunda. | Romance |
| `exp_esquentar` | Esquentar a Noite | Jornada ousada e picante para explorar a atração física com intensidade. | Sensual |
| `exp_risadas` | Dar Boas Risadas | Perguntas leves, desafios descontraídos e momentos hilários para rir a dois. | Diversão |
| `exp_dormir` | Antes de Dormir | Sessão tranquila e calma para desacelerar, agradecer e relaxar antes de dormir. | Conversas |
| `exp_longa_distancia` | Longa Distância | Atividades e dinâmicas adaptadas para casais em conexão virtual. | Remoto |
| `exp_festa` | Festa | Experiência dinâmica e espontânea para animar encontros com grupos de casais. | Grupo |
| `exp_cafe` | Café e Conversa | Diálogos matinais inspiradores e afetuosos para começar o dia bem conectados. | Conversas |
| `exp_romance` | Romance | Uma jornada clássica para desfrutar de carinhos físicos, beijos e elogios. | Romance |

## Funcionamento do Lançamento Direto
Quando o usuário clica em qualquer uma das experiências na tela `ExplorarScreen`:
1. O `LivingCatalog` captura o ID da experiência.
2. Ele mapeia os pacotes de conteúdo recomendados (como `pack_romantic`, `pack_spicy`, etc.) e determina a intensidade recomendada (de 1 a 5).
3. Ele configura o motor de jogo inicial adequado (como `truth_or_dare_extreme` ou `desire_auction` ou `never_have_i_ever`).
4. Ele sincroniza o `SessionConstitution.activeSession` e o `ExperiencePackManager` em segundo plano.
5. Direciona imediatamente para a tela `PERGUNTAS`, onde a jornada começa sem atritos.
