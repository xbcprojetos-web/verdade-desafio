# Auditoria da Plataforma Duo Connect
## Análise Estratégica de UX, Hierarquia Visual e Posicionamento de Produto (Sprint 61)

---

### 1. Diagnóstico do Estado Atual (A Grande Pergunta)
**Pergunta Crítica:** *O aplicativo Duo Connect atualmente parece um aplicativo de casal completo ou parece um aplicativo de um único jogo com um menu secundário?*

**Diagnóstico Técnico:**
Hoje, o Duo Connect se comporta majoritariamente como um **aplicativo de um único jogo** (Verdade ou Desafio) revestido com algumas abas adicionais de configuração de perfil e parceiro. 
Embora possua infraestrutura de perfil, histórico e medidores de conexão, a jornada do usuário converge agressivamente para o jogo de perguntas e respostas. Um aplicativo premium para casais (como *Paired*, *Agape* ou *Lovewick*) deve focar na **conexão contínua, hábitos diários de relacionamento e descoberta conjunta**, onde jogos específicos são apenas ferramentas para atingir esse objetivo.

---

### 2. Análise Pormenorizada de Valor vs. Esforço de Uso (Quais Telas Agregam Valor?)

| Tela / Módulo | Nível de Valor Percebido | Frequência de Uso Esperada | Destino Recomendado | Justificativa de Produto (UX) |
| :--- | :--- | :--- | :--- | :--- |
| **Biblioteca de Jogos** | **Crítico / Altíssimo** | Diário a Semanal | **Aba Principal (Destaque)** | É o motor central de atração. A promessa de ter múltiplos modos de jogo mantém a retenção. |
| **Sintonia (Verificação Diária)** | **Alto** | Diário (Short sessions) | **Fundido com o Dashboard** | Não precisa de uma aba própria e isolada. Deve morar no topo da Home como o "Check-in Diário de Sintonia" para criar o hábito diário de responder 1 pergunta simples rápida (Duolingo-style). |
| **Perfil Pessoal** | **Médio** | Esporádico (Ajustes) | **Sub-tela de Configurações** | O usuário raramente acessa seu próprio perfil uma vez cadastrado. Manter como aba inferior principal desperdiça um espaço nobre de navegação. |
| **Perfil do Parceiro** | **Médio-Alto** | Esporádico (Consulta) | **Fundido ao Hub do Casal** | O valor do perfil do parceiro está em consultar preferências, aniversário, datas especiais e "love languages". Deve morar em um hub acessível pelo canto do Dashboard, não na barra de navegação principal. |
| **Intensidade (Geral)** | **Baixo-Médio** | Pré-jogo | **Menu Interno de Configuração** | O ajuste global de intensidade do aplicativo é abstrato. A intensidade deve ser configurada *imediatamente antes de iniciar um jogo específico*, sendo sensível ao contexto daquele jogo. |

---

### 3. Eliminação de Ruído e Redundâncias (O que deve sumir ou ser integrado?)

Para alcançar a sofisticação de plataformas como *Spotify* e *Netflix*, o excesso de navegação deve ser agressivamente reduzido. 

1. **Aba de Intensidade Independente:** **Eliminar**. A intensidade é uma propriedade da sessão de jogo ou do clima do momento. Ela deve residir como um seletor visual na tela de configuração pré-partida (com belas microinterações).
2. **Aba de Perfil & Aba do Parceiro Separadas:** **Consolidar em "Hub do Casal"**. Em vez de duas abas que mostram campos de texto estáticos, teremos apenas um espaço chamado **"Nosso Espaço"** ou **"Perfil do Casal"** acessível por um atalho elegante no topo direito do Dashboard principal.
3. **Redundância de Navegação:** Atualmente, para ajustar um perfil de sintonia, o usuário clica em abas separadas, volta ao dashboard, entra em configurar, etc. O fluxo ideal deve ser linear e contextual.

---

### 4. Resposta Estruturada às Perguntas do Product Manager (Métricas de Engajamento)

#### Q1: O aplicativo parece de casal ou de um único jogo?
*Resposta:* Parece de um único jogo. A forte dominância do design do Verdade ou Desafio (mesmo com os novos motores preparados na Sprint anterior) mascara a arquitetura modular de múltiplos jogos. Precisamos apresentar uma vitrine unificada de experiências.

#### Q2: Quais telas agregam valor real?
*Resposta:* O **Dashboard de Conexão Diária** (o que faremos hoje?), a **Biblioteca de Jogos Modulares** (exploração e novidade) e as **Estatísticas Compartilhadas** (conquistas do casal, evolução e XP).

#### Q3: Quais telas podem desaparecer da navegação de 1º nível?
*Resposta:* Perfil, Parceiro, Intensidade Global e Sintonia Isolada. Todas se tornam propriedades contextuais ou sub-configurações acessíveis a partir da Home ou do menu de Ajustes.

#### Q4: Existe excesso de navegação ou redundância?
*Resposta:* Sim. A transição entre configurar perfil, consultar preferências do parceiro e escolher um jogo exige que o usuário mude de contexto de forma fragmentada. O atrito desestimula o uso frequente.

#### Q5: Como seria a navegação ideal?
*Resposta:* Uma navegação de **3 abas principais** focada em: **Hoje (Dashboard Ativo)**, **Jogar (Biblioteca)** e **Nossa História (Histórico, Conquistas e Preferências)**. O atalho de Configurações do Aplicativo fica no canto superior da aba de Perfil/História.

---

### 5. Benchmark de Redução de Atrito (Lovewick, Agapé & Paired)
Ao analisar o fluxo de entrada de aplicativos líderes:
* **Paired:** Reduz a fricção ao abrir direto em uma pergunta de conexão do dia. O usuário responde em menos de 10 segundos para ver a resposta do parceiro.
* **Between:** Foca em intimidade, abrindo direto no chat privado e mural de fotos.
* **Agape:** Uma experiência puramente textual de alta retenção onde o jogo é o diálogo diário guiado.

**Conclusão da Auditoria:** Duo Connect precisa migrar de um layout de "Aplicativo Utilitário de Jogo de Tabuleiro" para uma "Plataforma de Hábitos de Intimidade". A biblioteca de jogos é a diversão de sexta-feira à noite; as perguntas rápidas e o status de conexão diária são o motivo para abrir o aplicativo na terça-feira de manhã.
