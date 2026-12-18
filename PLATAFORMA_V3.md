# Plataforma V3: Reengenharia de Experiências Sociais Duo Connect
## Do Tabuleiro Diádico Local ao Hub de Entretenimento Conectivo

---

### 1. Filosofia de Design da Plataforma V3
Até a Sprint anterior, o Duo Connect se posicionava como um catalisador de conversa íntima presencial para casais. A **Plataforma V3** rompe essa barreira física e social. O aplicativo reconhece que os casais modernos se conectam de múltiplas formas:
* Jogando abraçados no sofá de casa (*Local Couple*).
* Curtindo um churrasco ou noite de jogos com outros casais amigos (*Local Group*).
* Mantendo a chama acesa enquanto um está viajando a trabalho ou morando em outra cidade (*Remote Couple*).
* Reunindo o grupo de amigos de forma virtual para rir e quebrar o gelo (*Remote Group* ou *Hybrid*).

O jogo não é mais o ponto de partida; a **Sessão Humana (O Contexto)** é a soberana do sistema.

---

### 2. O Novo Fluxo de UX: A Decisão Soberana

No modelo anterior, o usuário escolhia o jogo e o aplicativo assumia as regras locais de casal. Na Plataforma V3, a escolha do **Como Jogar** precede a escolha do conteúdo.

```
[ PASSO 1: SELEÇÃO DO CONTEXTO DE SESSÃO ]
  "Como vocês vão jogar hoje?"
  ├── (A) A sós, no mesmo celular (LOCAL_COUPLE)
  ├── (B) Reunidos com amigos no local (LOCAL_GROUP)
  ├── (C) À distância, cada um na sua tela (REMOTE_COUPLE)
  ├── (D) Grupo de amigos online (REMOTE_GROUP)
  └── (E) Híbrido: Presencial + Remoto (HYBRID)

[ PASSO 2: FILTRAGEM INTELIGENTE DA BIBLIOTECA ]
  A Biblioteca se adapta ao Modo escolhido:
  - Selecionou (A)? Exibe categorias de Romance, Conexão e Picante.
  - Selecionou (B)? Esconde conteúdo sensual e destaca jogos de festa, trivia e mentira.

[ PASSO 3: ENTRADA IMEDIATA NA GAMEPLAY COM HUD CUSTOMIZADO ]
  - Interface do jogo ativa apenas as mecânicas suportadas por aquele contexto de rede e público.
```

---

### 3. Redesenho de Telas e Navegação Sob a Ótica V3

#### A. A Tela "Lobby de Sessão" (Substitui as configurações genéricas):
Quando o usuário seleciona um modo de jogo, ele entra em um lobby sofisticado:
* **Modos Locais:** Um painel rápido para cadastrar os nomes de quem está na sala (usando um grid de avatares divertidos).
* **Modos Remotos:** Exibe um código QR e um PIN alfanumérico de 6 dígitos (*"Compartilhe este código para outros entrarem na sala"*). O usuário vê, em tempo real, as fotos de perfil dos amigos pipocando na tela à medida que se conectam.

#### B. Painel de Controle de Conteúdo (Filtro Dinâmico):
O aplicativo oferece uma chave de controle de privacidade e filtros de conteúdo no topo do lobby:
* **"Filtro Family-Friendly"**: Ativado por padrão nos modos de grupo, garantindo que nenhuma pergunta íntima ou constrangedora cause desconforto social.
* **"Modo Sem Censura"**: Opcional para grupos de casais muito próximos ou festas adultas, permitindo perguntas audaciosas de verdade ou desafio coletivo.

---

### 4. Gestão de Latência e Sincronização em Modos Remotos
Os modos `REMOTE_COUPLE` e `REMOTE_GROUP` trazem desafios de sincronização de estado. 
* **State Sync Engine (SSE):** O aplicativo usará um protocolo baseado em WebSockets com fallback HTTP Long Polling. 
* **Host Authority:** Um usuário é definido como o criador da sala (Host). Todas as requisições de girar roleta ou revelar carta passam pela validação do Host antes de atualizar o estado global dos clientes remotos, eliminando conflitos de concorrência se dois usuários clicarem na tela ao mesmo tempo.
* **Presença Efêmera (Liveness Check):** Se um jogador desconectar repentinamente (queda de bateria ou sinal), o app de forma elegante exibe um aviso: *"Felipe está redefinindo a conexão..."* e pausa o timer da partida, mantendo a integridade da dinâmica do grupo.
