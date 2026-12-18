# Configurações de Conexão e Sessão (SESSION CONFIGURATION)

Este documento dita como a plataforma gerencia o modo de compartilhamento da tela e o contexto humano (`HumanContext`) com base nas escolhas dos usuários.

---

## 1. Modos de Sessão Suportados

Para abranger todas as realidades dos relacionamentos modernos, permitimos o refinamento da sessão em 6 variações táticas de conexão:

*   **👫 Casal Local (`SessionMode.LOCAL` + `HumanContext.LOCAL_COUPLE`):**
    A tradicional jogabilidade a dois compartilhando o mesmo dispositivo móvel lado a lado.
*   **📱 Casal Remoto (`SessionMode.REMOTE` + `HumanContext.REMOTE_COUPLE`):**
    Adaptação perfeita de rede para casais que buscam intimidade e conexão à distância.
*   **👨👩👧 Grupo Local (`SessionMode.GROUP` + `HumanContext.LOCAL_GROUP`):**
    Interações e desafios divertidos para brincar pessoalmente com amigos próximos ou múltiplos casais.
*   **🌎 Grupo Online (`SessionMode.REMOTE` + `HumanContext.REMOTE_GROUP`):**
    Sessão em ambiente digital com múltiplos participantes em conexões virtuais.
*   **🎉 Festa (`SessionMode.GROUP` + `HumanContext.FRIENDS`):**
    Uma dinâmica acelerada e espontânea para esquentar encontros festivos.
*   **🌐 Híbrido (`SessionMode.HYBRID` + `HumanContext.HYBRID`):**
    Combinação rica de participantes presenciais interconectados com convidados virtuais.

---

## 2. Compatibilidade e Filtros do Jogo (Capability Matrix)

Ao alterar as configurações acima, a inteligência do `PlatformOrchestrator` cruza as capacidades do catálogo (por meio da `Capability Matrix` já implementada):

1.  **Sessões `REMOTE`:** Remove dinâmicas de beijos ou carícias físicas pesadas e prioriza jogos de perguntas de sintonia, conversação e revelações.
2.  **Sessões `GROUP`:** Desativa perguntas extremamente confidenciais e redireciona o loop do jogo para cartas mais amigáveis e caóticas (como as dinâmicas do "Eu Nunca").
