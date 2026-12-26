# VERDADE OU DESAFIO — CHECKPOINT GERAL DE EVOLUÇÃO

**Documento mestre de governança e continuidade do projeto**  
**Última atualização:** 26/12/2026  
**Repositório:** [xbcprojetos-web/verdade-desafio](https://github.com/xbcprojetos-web/verdade-desafio)  
**Branch de referência:** `main`  
**Commit técnico de referência:** [47b64ff6bc5de71fb3a18fb69d5ebefdd9841026](https://github.com/xbcprojetos-web/verdade-desafio/commit/47b64ff6bc5de71fb3a18fb69d5ebefdd9841026)

---

## 1. Finalidade e regras de governança

Este documento é a referência central para registrar o estado técnico, as decisões, as dependências, os bloqueios e a sequência de evolução do aplicativo **Verdade ou Desafio**.

Regras obrigatórias:

1. Arquitetura antes de interface; auditoria antes de alteração; diagnóstico antes de planejamento; planejamento antes de execução.
2. Evolução por micro-sprints, com escopo delimitado, testes, validação, relatório técnico e atualização deste checkpoint.
3. Uma auditoria identifica riscos e evidências; não concede autorização para corrigir.
4. Nenhuma alteração em código, banco, Firebase, infraestrutura, produção ou publicação é autorizada por este documento isoladamente.
5. A conclusão ou homologação de um micro-sprint não autoriza automaticamente o próximo.
6. Preservar código, recursos e decisões existentes sempre que tecnicamente viável.
7. Toda proposta deve indicar o destino operacional. O IAStudio é a fonte operacional; GitHub é o snapshot de referência para versionamento e auditoria independente.
8. Não publicar na Play Store nem alterar ambientes de produção sem autorização expressa.

### Classificação dos entregáveis

- 🟢 **SPRINT DEFINITIVO:** escopo aprovado expressamente para execução.
- 🔵 **RESUMO DO SPRINT:** registro técnico/documental, sem autorização de execução.
- 🟡 **PLANEJAMENTO:** proposta ainda não autorizada.
- 🔴 **BLOQUEADO:** impedido por dependência, risco ou evidência insuficiente.

---

## 2. Identificação e contexto do produto

- **Produto:** Verdade ou Desafio.
- **Plataforma:** aplicativo Android.
- **Package:** `br.com.verbumhub.verdadeoudesafio`.
- **Repositório:** `xbcprojetos-web/verdade-desafio`.
- **Fonte operacional:** IAStudio.
- **Papel do GitHub:** snapshot versionado para inspeção e auditoria independente.
- **Objetivo da etapa atual:** consolidar a estrutura interna, persistência e confiabilidade antes de homologar multiplayer e avançar para preparação de publicação.

A simplificação da interface de partida deve ocorrer após a validação da estrutura interna e do multiplayer, evitando retrabalho visual sobre fluxos ainda instáveis.

---

## 3. Estado executivo atual

### 3.1 Micro-Sprint 2.2.7-A — Room v6 e persistência durável

<badge color="success">FORMALMENTE HOMOLOGADO</badge>

O Micro-Sprint **2.2.7-A**, incluindo os corretivos **A-R1 e A-R2**, foi formalmente homologado mediante autorização expressa do responsável pelo projeto.

**Snapshot homologado:** commit  
`47b64ff6bc5de71fb3a18fb69d5ebefdd9841026`

**Histórico de commits do escopo:**
- A: `38a65b02450cb6ff3a40380325b1114c66181de9`
- A-R1: `83213b543e3945151140338eb6e34d9321252247`
- A-R2: `47b64ff6bc5de71fb3a18fb69d5ebefdd9841026`

**Resultado registrado:**
- Room atualizado para schema v6.
- Entidade `AppliedRoomEvent` e tabela `applied_room_events`, com chave composta por evento e tipo de efeito.
- Migração explícita Room v5 → v6, sem fallback destrutivo.
- Aplicação idempotente dos efeitos de histórico e progresso dentro de transação Room.
- Rollback integral em caso de falha ou cancelamento.
- Propagação correta de `CancellationException`.
- Encerramento controlado dos recursos do ViewModel.
- Teste determinístico dos dois wrappers, com sinais de início de transação, cancelamento, rollback SQLite e verificação do fechamento do banco.
- README e evidências documentais R1 corrigidos para não atribuir avisos CloseGuard sem evidência individual.

**Evidências locais reportadas e registradas no snapshot:**
- Compilação Kotlin, compilação dos testes e montagem Debug: aprovadas.
- Suíte completa: **212/212 testes**, 32 classes, zero falhas, erros ou ignorados.
- Suíte Room v6: **10/10 testes**, execução isolada sem conteúdo em `system-err` e sem avisos CloseGuard.
- Execução conjunta R2: XML da classe Room sem avisos CloseGuard; avisos remanescentes foram observados em outros XMLs da suíte.
- Manifesto do pacote de auditoria R2: 85 entradas SHA-256, verificadas localmente.

**Limite da auditoria independente:** a inspeção GitHub confirmou o código, os testes e os artefatos publicados; não executou Gradle nem reproduziu o ambiente local. Não foram identificados status checks ou execução de GitHub Actions para o commit. A homologação considerou as evidências locais publicadas e a auditoria independente do snapshot.

**Limitações conhecidas preservadas:**
- Bancos anteriores à versão v5 não possuem caminho de migração coberto pelo escopo; falham explicitamente, sem apagar dados por fallback destrutivo.
- `exportSchema=false` foi mantido devido às restrições existentes do build.
- A homologação não representa certificação de dispositivos reais, Firebase, multiplayer, Billing ou publicação.

### 3.2 Situação geral da linha 2.2.7

| Micro-Sprint | Escopo | Situação |
|---|---|---|
| 2.2.7-A / A-R1 / A-R2 | Room v6 e persistência durável | 🟢 Homologado |
| 2.2.7-B | Integridade dos motores e Leilão | 🟡 Planejamento |
| 2.2.7-C | Segurança/distribuição de conteúdo | 🟡 Planejamento |
| 2.2.7-D | Contrato de segurança multiplayer | 🟡 Planejamento |
| 2.2.7-E | Sincronização confiável | 🟡 Planejamento |
| 2.2.7-F | Homologação multiplayer | 🟡 Planejamento |
| 2.2.7-G | Billing e Premium | 🟡 Planejamento |
| 2.2.7-H | Qualidade e preparação para publicação | 🟡 Planejamento |

**Nenhum micro-sprint além do A/R1/R2 está autorizado por esta homologação.**

---

## 4. Sequência oficial e dependências

A sequência de dependências estabelecida para a linha 2.2.7 é:

- A e C são frentes independentes.
- B depende da conclusão de A.
- D deve preceder E.
- E deve preceder F.
- G deve preceder H.
- Dependências externas de Firebase/Auth e Billing server-side precisam ser verificadas antes de comprometer execução que dependa delas.

A homologação de A satisfaz a dependência técnica de B, mas **não inicia nem autoriza B**. C também permanece apenas planejado. A escolha da próxima frente depende de decisão expressa do responsável, respeitando a sequência e as prioridades registradas.

---

## 5. Riscos e pendências técnicas conhecidos

Os itens abaixo são registros de auditoria e dívida técnica. Não constituem autorização para alteração.

### 5.1 Multiplayer — segurança e confidencialidade

Auditoria anterior ao 2.2.7 identificou riscos prioritários que ainda exigem tratamento em seus micro-sprints próprios:

- Possível exposição de carta secreta no estado serializado e no endpoint `/api/state`.
- Necessidade de autenticação e autorização verificáveis no fluxo multiplayer.
- Necessidade de revisar regras e isolamento de acesso no Firebase.
- Necessidade de contrato de segurança explícito para leitura e escrita de estado de partida.

**Tratamento previsto:** 2.2.7-D, seguido por 2.2.7-E e 2.2.7-F, conforme dependências. Não executar correções antecipadamente.

### 5.2 Distribuição e segurança de conteúdo

A auditoria apontou necessidade de verificar metadados de segurança de conteúdo e sua preservação nos fluxos de distribuição.

**Tratamento previsto:** 2.2.7-C, ainda em planejamento.

### 5.3 Dívida técnica — progresso do Leilão

Foi identificada possível duplicidade de avanço de progresso no fluxo do Leilão:

- `RelationshipRepository.recordGameHistory()` registra histórico e também chama `advanceGameLevelProgress(gameTitle, 20)`.
- `DesireAuctionEngine` também avança progresso usando `xpEarned`.
- Os caminhos utilizam títulos distintos: `Leilão do Amor` e `Leilão de Desejos`, podendo fragmentar a identidade do jogo no histórico/progresso.

O responsável confirmou que acumular os dois créditos não é uma regra intencional.

**Direção técnica proposta para sprint futuro:**
- Separar o registro de histórico do avanço de progresso.
- Adotar identidade canônica `Leilão de Desejos`.
- Utilizar `executeIdempotentGameProgressEffectAsync`.
- Criar teste integrado com SQLite.
- Avaliar idempotência transacional conjunta entre histórico e progresso.

**Situação:** dívida técnica registrada; não foi corrigida no 2.2.7-A/R1/R2. Deve ser incluída no escopo e na autorização próprios, sem antecipação.

### 5.4 Billing, Premium e publicação

Permanecem como frentes futuras:
- Verificação do fluxo Billing e Premium.
- Dependências de validação server-side, quando aplicáveis.
- Configuração e evidências de distribuição/assinatura Release no pipeline externo.

**Restrição permanente:** não alterar `signingConfigs`, `release`, `debugConfig` ou `debug.keystore` em `app/build.gradle.kts` durante os sprints do IAStudio. A assinatura de produção deve ser tratada no pipeline externo GitHub Actions / Google Play App Signing.

### 5.5 Evidências externas ainda necessárias

As evidências abaixo não foram substituídas pelos testes locais do 2.2.7-A:
- Revisão das Firebase Security Rules e autenticação/autorização efetivamente implantadas.
- Testes em dispositivos reais e cenários de conectividade.
- Verificação do Play Console, assinatura Release e requisitos de publicação.
- Homologação funcional completa do multiplayer.
- Verificação das integrações externas e dos ambientes correspondentes.

---

## 6. Histórico resumido anterior

- **2.2.4:** homologado anteriormente, com 162/162 testes registrados.
- **2.2.5:** foram identificados problemas em encerramento recuperável, confirmação prematura de efeitos externos/Room/XP e documentação.
- **2.2.5-R1:** corretivos fail-safe de persistência durável preparados para snapshot e auditoria.
- **2.2.6:** homologado anteriormente; snapshot `2c67a1555973aced5b45be7cd5cf79867291eed3`, 202/202 testes e ressalva documentada sobre reconciliação determinística de XP/Room.
- **2.2.7-A/R1/R2:** homologado conforme seção 3.1 deste documento.

Este histórico é resumido; relatórios e manifestos específicos permanecem nos diretórios `audit/` do repositório.

---

## 7. Regras para abertura do próximo micro-sprint

Antes de qualquer execução futura:

1. Consultar este checkpoint e os relatórios específicos do escopo.
2. Confirmar a prioridade e as dependências da frente escolhida.
3. Realizar diagnóstico/auditoria somente leitura quando houver incerteza sobre o estado atual.
4. Apresentar objetivo, justificativa, evidências, impacto, riscos, arquivos/sistemas envolvidos, testes e critérios de aceite.
5. Indicar explicitamente o destino operacional (IAStudio, GitHub, banco ou infraestrutura).
6. Classificar a proposta como 🟡 PLANEJAMENTO até receber autorização expressa.
7. Executar apenas o escopo autorizado, sem ampliar o sprint por conveniência.
8. Ao concluir, apresentar relatório, evidências, resultado dos testes, snapshot e proposta de atualização deste checkpoint.
9. Não iniciar o sprint seguinte automaticamente.

---

## 8. Registro de atualização

**26/12/2026 — Criação do documento mestre**

- Documento criado no repositório GitHub porque não havia checkpoint geral anterior localizado.
- Registrada a homologação formal de 2.2.7-A, incluindo R1 e R2.
- Registrados commit de referência, evidências, limites da auditoria, limitações conhecidas, dívidas técnicas e dependências da linha 2.2.7.
- B, C, D, E, F, G e H permanecem em planejamento.
- Nenhuma alteração de código, banco, Firebase, infraestrutura, produção ou publicação foi realizada nesta atualização documental.
- Nenhum novo micro-sprint foi iniciado ou autorizado por este registro.
