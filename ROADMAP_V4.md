# Roadmap de Implementação: Plataforma Duo Connect V4
## Cronograma de Engenharia, Migração Incremental de Estado e Lançamento de Módulos

---

### 1. Estratégia de Migração Sem Risco (Zero Downtime / Zero Regression)
A transição para a Plataforma V4 exige cautela extrema para não invalidar o progresso dos usuários ativos que possuem dados salvos de sintonia e histórico de jogos. 

Adotaremos um cronograma de entrega estruturado em **3 Fases Consecutivas**, garantindo que cada componente seja exaustivamente validado por compilações estáveis de Gradle e testes de arquitetura antes de avançar.

---

### 2. Cronograma Detalhado por Fases de Entrega

```
[FASE 1: FUNDAÇÃO & DOMÍNIO DE SESSÃO] ────────> Criação de ExperienceSession & Home V4 (Mockada)
                                                        │
[FASE 2: CONTEXT & MOOD ENGINE] ───────────────> Automação de Regras & Filtro Inteligente de Cartas
                                                        │
[FASE 3: INTELIGÊNCIA REATIVO & REDE] ─────────> Recomendador Inteligente & Salas Multi-dispositivo
```

#### FASE 1: Fundação do Domínio de Sessão & Nova Home (Sprints 63 - 64)
* **Objetivos:** Estabelecer a nova estrutura de banco de dados e rotas lógicas sem alterar a gameplay.
* **Entregas Principais:**
  1. Criação das novas classes de domínio `ExperienceSession` e os enumeradores de `MoodType` e `HumanContext`.
  2. Implementação das rotas de Jetpack Navigation para suportar o fluxo: **Home -> Escolha de Mood -> Lobby de Sessão -> Gameplay**.
  3. Redesenho visual da Home baseado na especificação de `UX_HOME_V4.md` (com a pergunta de Sintonia Diária em destaque no topo).
  4. Criação do adaptador de retrocompatibilidade para garantir que os jogos atuais rodem sem saber que estão sob o comando de uma `ExperienceSession`.

#### FASE 2: Integração de Motores de Atmosfera (Sprints 65 - 66)
* **Objetivos:** Automatizar as regras de intensidade e segurança baseadas no humor e perfil dos jogadores.
* **Entregas Principais:**
  1. Desenvolvimento lógico do **Mood Engine** e **Context Engine** como interceptadores reativos de regras.
  2. Implementação do **Filtro de Segurança e Consentimento** no banco de dados Room (marcação de metadados nas tabelas de cartas).
  3. Adaptação do `ContentDirectorAI` para ler o contexto ativo e desativar baralhos inadequados de forma automática em tempo real.
  4. Lançamento da nova tela de Biblioteca de Experiências (`UX_LIBRARY_V4.md`).

#### FASE 3: Algoritmo de Recomendação e Conectividade de Rede (Sprints 67 - 68)
* **Objetivos:** Habilitar as sugestões automatizadas por inteligência e conexões multiplayer de alta performance.
* **Entregas Principais:**
  1. Ativação do algoritmo de pontuação matemática de relevância do `ExperienceRecommendationEngine` na Home.
  2. Implementação da sincronização de rede em tempo real para os modos `REMOTE_COUPLE` e `REMOTE_GROUP` via WebSockets estáveis.
  3. Polimento visual fino (microinterações, animações de revelação e vibração tátil premium descritas no guia estético).
  4. Lançamento oficial da assinatura Premium **Duo Club** nas lojas de aplicativos.
