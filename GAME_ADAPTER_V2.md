# GAME ADAPTER V2
> "Auditoria e manual de integração para minijogos legados e futuros"

---

## 1. Visão Geral
O **Game Adapter V2** é a ponte que traduz o objeto soberano `ExperienceBlueprint` para as engines específicas de gameplay de cada minijogo. Ele garante que os jogos parem de ler estados paralelos ou globais (como `activeMood` ou `isGameplayActive` soltos no ViewModel) e operem de forma hermética e previsível.

---

## 2. Mapa de Consumo por Jogo

Abaixo está o mapeamento de como cada minijogo atual consome as propriedades do Blueprint V2 para reconfigurar sua interface e banco de cartas em tempo de execução:

### A. Verdade ou Desafio (Cartas)
- **`activeParticipants`**: Define dinamicamente o carrossel de seleção de quem joga contra quem.
- **`allowedCapabilities["SpicyQuestions"]`**: Se for `false`, remove todas as cartas de categoria picante ou sensual do deck.
- **`allowedCapabilities["PhysicalTouch"]`**: Se for `false`, remove ações que exijam contato físico, abraços ou toques diretos.
- **`narratorStyle`**: Ajusta o tom do botão de geração por IA do Gemini.

### B. Eu Nunca (Never Have I Ever)
- **`activeParticipants`**: Alinha o placar de pontuação e os avatares na parte inferior do HUD.
- **`allowedCapabilities["SpicyQuestions"]`**: Filtra as perguntas do banco de segredos para adequar ao ambiente familiar ou de grupo/amigos.

### C. Leilão de Desejos (Desire Auction)
- **`allowedCapabilities["PhysicalTouch"]` & `allowedCapabilities["WhisperIntimacy"]`**: Se qualquer uma for `false`, desativa este minijogo por completo e propõe um redirecionamento suave para a Trivia de Conexão no HUD da Home.

---

## 3. Diretrizes de Desenvolvimento para Novos Jogos
Ao criar qualquer um dos próximos 9 jogos planejados para a plataforma Duo Connect V5:
1. **Regra de Ouro**: É estritamente proibido criar botões de seleção de participantes, preferências de clima ou tempos limites dentro da tela do minijogo.
2. Toda a configuração prévia de gameplay deve ser herdada diretamente das variáveis correspondentes no `ExperienceBlueprint`.
3. O jogo deve inicializar lendo a lista `scheduledPacing` para saber qual o módulo ativo e qual a intensidade ideal para renderização.
