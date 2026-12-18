# PLATFORM GAME PROTOCOL

Este documento estabelece o protocolo oficial de troca de informações e sincronia em tempo real de estados entre a Plataforma Experience First e as dinâmicas de jogo.

---

## 1. Protocolo de Comunicação e Mensageria

Para manter a plataforma flexível e os jogos totalmente desacoplados, a comunicação de estado ocorre de forma bidirecional através de canais declarativos:

### 1.1 Entradas (Plataforma ──> Jogo)
Injetados na inicialização do jogo através do `ExperienceBlueprint`.
*   **Dados Básicos:** Identidade da sessão, participantes ativos, modo de compartilhamento (`LOCAL` ou `REMOTE`).
*   **Restrições Ambientais:** Bloqueio de desafios físicos caso o casal escolha privacidade máxima, ou remoção de perguntas de bebida caso o álcool esteja desmarcado.
*   **Diretivas de IA (Narrator Guide):** Frases, tons de voz e ganchos gerados dinamicamente pela IA para guiar o tom íntimo da noite.

### 1.2 Saídas (Jogo ──> Plataforma)
Transmitidos assincronamente através das chamadas de métodos da interface ou emissões no `GameEventBus`.
*   **Progresso Interno (`emitProgress`):** Disparado em frações decimais (ex: `0.33f` para indicar 1/3 concluído) para que a barra de progresso global do HUD acompanhe o avanço em tempo real.
*   **Registro de Memória (`emitMemory`):** Comunica histórias, notas e risos gravados ou digitados pelo casal para salvamento no banco de dados local.

---

## 2. Estratégias de Resiliência e Fallbacks

Para evitar que erros em jogos interrompam a jornada do casal:

*   **Validação de Dados:** Se um parâmetro exigido do Blueprint estiver nulo ou corrompido, o jogo deve adotar valores padrões pré-definidos (ex: se a lista de participantes estiver vazia, assumir `"Você"` e `"Seu Amor"`).
*   **Gestão de Exceções em Renderização:** O bloco de renderização do jogo deve ser isolado. Eventuais falhas em animações ou transições de cartas não devem travar a aplicação, mantendo o botão padrão de saída e avanço do HUD sempre ativos.
*   **Armazenamento em Cache Local:** Se a conexão cair em uma sessão remota, o jogo mantém o estado localmente e sincroniza as atualizações de XP em lote assim que o canal de comunicação restabelecer.
