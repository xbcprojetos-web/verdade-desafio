# Reorganização dos Módulos da Plataforma Duo Connect
## Redução de Sobrecarga Visual e Reestruturação Hierárquica de Recursos

---

### 1. Reorganização Arquitetural dos Recursos
A atual dispersão de configurações e estados cria ruído visual na experiência global. Para tornar o aplicativo limpo, elegante e intuitivo, reclassificamos todas as funcionalidades existentes de acordo com o seu momento ideal de interação.

---

### 2. Onde Cada Funcionalidade Deve Morar?

#### A. Funcionalidades que Moram Dentro do Perfil / "Nossa História" (Aba 3)
Esta é a aba emocional e informativa. Contém o patrimônio acumulado do casal dentro da plataforma.

* **Estatísticas de Sintonia:** Nível de XP do casal, conquistas compartilhadas e histórico de dias ativos.
* **Respostas do Passado:** Diário das perguntas rápidas de Sintonia respondidas por ambos, servindo como uma gaveta de memórias.
* **Preferências Individuais e do Parceiro:** Love Languages (Linguagens do Amor), datas importantes (aniversário de namoro/casamento) e preferências básicas de convivência.
* **Informações do Casal:** Nomes e foto/avatar dos participantes.

#### B. Funcionalidades que Moram nas Configurações do Aplicativo (Acessível por engrenagem discreta)
Apenas itens burocráticos, administrativos e técnicos que não interferem na poesia do relacionamento cotidiano.

* **Gerenciamento de Conta:** E-mail de cadastro, exclusão de conta, sincronização de dispositivos.
* **Gerenciamento de Assinatura:** Status Duo Premium (Duo Club), restauração de compras e preços.
* **Configurações de Notificação:** Ativação de lembretes diários, horários sugeridos de push.
* **Ajustes de Acessibilidade / Idioma:** Suporte a múltiplos idiomas e tamanho de fontes.
* **Termos de Uso e Suporte:** Links legais e canal de atendimento ao cliente.

#### C. Funcionalidades que Existem Apenas Durante Uma Partida (Gameplay In-Game)
Mecânicas dinâmicas e imersivas que dão suporte à partida ativa. Devem sumir quando o jogo acaba.

* **Seletor de Jogadores:** Quem joga o turno atual (Chaos Turn, seletor de participante ativo).
* **Mecânica de Timer de Ação:** O relógio em contagem regressiva para forçar respostas espontâneas.
* **Indicadores de Intensidade da Questão:** Visualizadores dinâmicos que mostram o "calor" da pergunta atual (com base no Experience Director).
* **Botão de Emergência / Pular Pergunta:** Saída segura para pular uma pergunta muito delicada (preservando o bem-estar do casal).
* **Controle de Pausa / Encerrar Partida:** Caixa de diálogo para salvar progresso temporariamente ou desistir com elegância.

#### D. Funcionalidades que Existem Apenas Antes Da Partida (Pré-Jogo / Lobby)
Configurações contextuais para personalizar a sessão específica que está prestes a começar.

* **Filtros de Baralhos / Content Packs:** Escolher quais categorias temáticas estarão presentes (Romantic, Spicy, Deep, Fun, etc.).
* **Seletor de Jogadores Ativos:** Confirmar quem participará da sessão naquele momento.
* **Ajuste de Intensidade de Partida:** Escolher se a partida começa leve ou vai direto ao assunto.
* **Tempo Sugerido de Partida:** Limite de rodadas ou minutos desejados para a sessão de jogo.

#### E. Funcionalidades que Devem Desaparecer Completamente
Itens que causam atrito desnecessário ou que foram superados pelo amadurecimento do produto.

* **Medidor Estático e Global de Intensidade:** Ajustar a intensidade fora do contexto de um jogo é abstrato demais para o usuário e causa confusão.
* **Aba Separada de Gerenciamento de Parceiro:** Um menu isolado que serve apenas para convidar o parceiro é um desperdício. Deve ser integrado organicamente ao fluxo de Onboarding ou no topo do "Nosso Espaço".
* **Dashboard com dezenas de Cards de Progresso Individual:** O casal quer focar na sua conexão conjunta, não em comparar estatísticas secas como se fosse um painel corporativo.

---

### 3. Matriz de Autoridade e Fluxo de Telas (Resumo Visual)

```
[Fluxo de Acesso Técnico]
Dashboard Principal (Início)
 ├──> Topo Esquerdo: Perfil do Casal ("Nossa História") -> Preferências, Conquistas, XP
 ├──> Topo Direito: Configurações Gerais -> Assinatura, Notificações, Conta
 └──> Centro: Botão Rápido de Jogo & Pergunta do Dia
```

Isso reduz a navegação do aplicativo para uma estrutura elegante e centralizada, garantindo que o foco do casal esteja na interação mútua, e não em encontrar botões escondidos no sistema.
