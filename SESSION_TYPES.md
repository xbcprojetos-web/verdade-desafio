# Session Types: Especificações de Modos de Jogo Duo Connect
## Detalhamento Técnico e de UX dos 5 Modos de Conexão da Plataforma V3

---

### 1. MODO: LOCAL_COUPLE (Casal Presencial)

* **Objetivo:** Estimular a intimidade, o diálogo profundo e a cumplicidade de forma presencial através do compartilhamento de um único dispositivo físico.
* **Restrições:** 
  * Exclusivo para 2 jogadores.
  * Requer proximidade física.
  * Sem suporte a conexões de rede simultâneas.
* **Capacidades:** Acesso livre a todo o conteúdo, incluindo pacotes picantes, sensuais e confessionais profundos.
* **Forma de Interação:** O celular é passado de mão em mão (Mecânica *Pass-and-Play*).
* **Tipo de Cartas Permitido:** Todas as cartas do catálogo (Romantic, Deep, Fun, Sexy, Extreme).
* **Tipo de Desafio Permitido:** Desafios de toque físico, segredos sussurrados, brincadeiras sensuais e perguntas confessionais de alto envolvimento.
* **Forma de Navegação:** Linear e sequencial, ditada pelos turnos de cada parceiro.
* **HUD:** Foco na intimidade. Cores quentes (Rich Rose, Cherry Pink), fontes grandes e elegantes para leitura de perto, botões arredondados e amigáveis para toques relaxados.
* **Persistência:** Histórico local em Room (sincronizado com a conta principal em segundo plano). Alto nível de privacidade (respostas picantes nunca são salvas em log público).
* **Cronômetros:** Sem limites de tempo rígidos (para não apressar momentos românticos ou de reflexão emocional).
* **Comunicação:** Puramente física, presencial e de diálogo direto.

---

### 2. MODO: LOCAL_GROUP (Grupo Presencial / Modo Festa)

* **Objetivo:** Promover gargalhadas, integração, quebra-gelo e diversão coletiva para grupos de amigos ou casais em reuniões presenciais.
* **Restrições:** 
  * Mínimo de 3 jogadores, sem limite teórico superior.
  * Bloqueio automático de conteúdo de intimidade física extrema e perguntas sensuais delicadas por padrão.
* **Capacidades:** Sorteio dinâmico de turnos, dinâmica de cartas coletivas e desafios de "apontar para o culpado".
* **Forma de Interação:** Um único celular é colocado no centro da mesa (Mecanismo *Boardgame Tabletop*) ou rotacionado entre o grupo.
* **Tipo de Cartas Permitido:** Cartas de quebra-gelo (*Icebreakers*), trivias engraçadas, desafios sociais cômicos e perguntas de opinião comum.
* **Tipo de Desafio Permitido:** Desafios de atuação, imitação, contar piadas, revelar curiosidades engraçadas e pagar "prendas" públicas de festa.
* **Forma de Navegação:** Turnos circulares gerados aleatoriamente pelo `Chaos Turn` do motor.
* **HUD:** Alta energia. Uso de cores dinâmicas e contrastantes, animações de comemoração na tela e efeitos sonoros nítidos para chamar a atenção da sala.
* **Persistência:** Efêmera. Salva apenas os nomes do grupo durante a sessão ativa; ao encerrar, as estatísticas de diversão são consolidadas, mas os nomes extras são descartados para manter a privacidade.
* **Cronômetros:** Cronômetro regressivo ativo de **30 a 45 segundos** para forçar respostas rápidas e dinâmicas, mantendo o ritmo da festa aquecido.
* **Comunicação:** Presencial, focada na bagunça e risadas no ambiente físico.

---

### 3. MODO: REMOTE_COUPLE (Casal à Distância)

* **Objetivo:** Manter casais geograficamente separados conectados emocionalmente de forma contínua através de dinâmicas interativas síncronas.
* **Restrições:** 
  * Exclusivo para 2 jogadores.
  * Requer conexão estável de internet de ambos os lados.
* **Capacidades:** Sincronização de tela em tempo real, suporte à revelação simultânea de respostas ocultas e chat integrado de intimidade.
* **Forma de Interação:** Cada parceiro usa sua própria tela em seu respectivo dispositivo remoto.
* **Tipo de Cartas Permitido:** Cartas de conexão emocional profunda, saudade, diálogo sobre o futuro, planos conjuntos e fantasias compartilhadas (com filtros ajustáveis de consentimento mútuo).
* **Tipo de Desafio Permitido:** Desafios de envio de mensagens românticas, envio de fotos especiais privadas em chats externos e confissões mútuas de saudade.
* **Forma de Navegação:** Passagem de turno automática baseada na confirmação de leitura e clique de ambos os dispositivos.
* **HUD:** Aconchegante e emotivo. Janela dividida (Split-Screen conceitual) para ver as reações de clique do outro, indicador visual de quando o parceiro está digitando e botões de reações dinâmicas rápidas (corações, beijos virtuais).
* **Persistência:** Sincronização em nuvem segura através de banco de dados em tempo real (Firestore / WebSockets), garantindo que as memórias respondidas fiquem gravadas na conta de ambos.
* **Cronômetros:** Cronômetro opcional para jogos dinâmicos, mas ajustável para manter o foco na conversa.
* **Comunicação:** Chat síncrono interno integrado e suporte para inicialização rápida de chamada de voz ou vídeo integrada de fundo.

---

### 4. MODO: REMOTE_GROUP (Grupo à Distância / Festa Virtual)

* **Objetivo:** Viabilizar sessões de jogos de tabuleiro divertidos e dinâmicos para grupos de amigos geograficamente espalhados.
* **Restrições:** 
  * Requer internet rápida.
  * Exige que cada participante possua o aplicativo instalado ou use o cliente web leve.
* **Capacidades:** Suporte a salas de jogos (Lobbies) por código PIN, suporte a dezenas de jogadores simultâneos e votação em tempo real.
* **Forma de Interação:** Multiplayer síncrono com votação secreta nas respectivas telas.
* **Tipo de Cartas Permitido:** Trivias de grupo, mecânicas de votação (*"Quem é mais provável que..."*), perguntas de múltiplas escolhas rápidas e cartas de quebra-gelo de rede.
* **Tipo de Desafio Permitido:** Votações em massa de culpados, quizzes cronometrados competitivos e desafios de enviar fotos engraçadas no grupo de jogo.
* **Forma de Navegação:** Fluxo orquestrado centralmente pelo Host da sala. Cada usuário vota em sua própria tela e a tela do Host (ou todas) revela o resultado consolidado.
* **HUD:** Estilo painel de game show (*Kahoot / Jackbox-style*). Painéis limpos, botões grandes de seleção rápida, rankings coloridos brilhantes que mostram quem está ganhando mais pontos e streaks de respostas certas.
* **Persistência:** Session-scoped. O progresso desaparece ao fechar a sala, mas os jogadores acumulam pontos que podem ser exibidos em um ranking geral global.
* **Cronômetros:** Cronômetros agressivos e obrigatórios de **20 segundos** para votação e respostas.
* **Comunicação:** Mensagens WebSocket JSON de baixíssima latência para sincronizar os estados das perguntas, turnos e pontuações do lobby.

---

### 5. MODO: HYBRID (Híbrido)

* **Objetivo:** Conectar pessoas reunidas fisicamente em um mesmo local com participantes adicionais que estão participando à distância (ex: amigos que não puderam comparecer à noite de jogos presencial).
* **Restrições:** 
  * Requer pelo menos um celular local servindo de "Hub" (Host presencial) e conexões de rede síncronas para os remotos.
* **Capacidades:** Combinar o modo *Pass-and-Play* (para quem está no sofá) com sincronização em nuvem remota (para quem está fora).
* **Forma de Interação:** O celular do Host serve como a tela principal da sala (Mural), enquanto os remotos usam seus dispositivos como controles individuais para responder e votar de longe.
* **Tipo de Cartas Permitido:** Idêntico ao `LOCAL_GROUP` (cartas divertidas, trivias, quebra-gelo, com censura de conteúdo íntimo ativada por padrão).
* **Tipo de Desafio Permitido:** Quizzes mistos, dinâmicas cooperativas onde os jogadores locais devem adivinhar o voto dos jogadores remotos.
* **Forma de Navegação:** Turnos mistos gerenciados de forma equilibrada entre os participantes da sala física e os conectados à distância.
* **HUD:** Design versátil que adapta a interface dependendo de como o participante entrou na sala (como jogador local ou controle remoto).
* **Persistência:** Sincronização centralizada no servidor da partida; histórico das sessões consolidado de forma leve.
* **Cronômetros:** Cronômetros moderados de **30 segundos** para equilibrar a dinâmica de discussão do ambiente físico com a agilidade necessária dos remotos.
* **Comunicação:** Orquestração dupla: WebSocket para dados de jogo síncronos e indicação no HUD de quem deve falar/agir na rodada atual.
