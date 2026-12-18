# Auditoria de Navegação (Sprint 70) — NAVIGATION_AUDIT_V6.md

## 1. Mapeamento de Rotas Atuais
- **Hoje (DASHBOARD)**: Ponto de entrada do casal. Recomendações diárias, Discovery Flow e resumos de humor em tempo real.
- **Explorar (EXPLORAR)**: Hub unificado de conteúdo de experiência. Serve como único ponto de entrada para:
  - *Perguntas & Desafios (PERGUNTAS)*: Roda da sintonia, jogos e trivia.
  - *Biblioteca de Intimidade (INTIMIDADE)*: Cartões de preferências, votações às cegas e cupons de casal.
- **Nós (SINTONIA)**: Toda a área emocional contendo Vibe Check-ins, Mapa Neural e Desafios Diários de Compatibilidade.
- **Mais (EDIT_PROFILE)**: Configurações de Perfil (Usuário/Parceiro), Sincronização offline-first e status da conta.

## 2. Telas Órfãs e Heranças Eliminadas
- **Dashboard Antigo**: Removido por completo da lógica de alternância.
- **Onboarding no Startup**: Bypassado por completo, tornando o fluxo de primeiro uso instantâneo, seguro e sem atritos técnicos.
- **Menu Lateral Antigo**: Unificado no novo design de navegação inferior (Bottom Bar) de 4 abas.

## 3. Fluxo de Navegação (Quem chama quem)
1. **Hoje** ➡️ Abre o aplicativo diretamente na tela de conexões recomendadas.
2. **Explorar** ➡️ Permite navegar para sub-páginas imersivas de jogos (`PERGUNTAS`) e intimidade (`INTIMIDADE`), as quais contam com botões elegantes de retorno ("Voltar") direto ao Hub Explorar.
3. **Nós** ➡️ Centraliza todo o diagnóstico emocional sem navegação secundária redundante.
4. **Mais** ➡️ Fornece acesso às configurações administrativas e sincronização de dados.
