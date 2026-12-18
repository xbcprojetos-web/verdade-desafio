# LEGACY COMPONENTS REPORT
> "Identificação e saneamento de estruturas obsoletas herdadas da era Game First."

---

## 1. Componentes Higienizados (Sprint 67 & 68)
- **`DashboardScreen.kt`**: Removido completamente. Suas responsabilidades de perfil do parceiro e estatísticas brutas foram integradas na `HomeV5Screen` sob uma aba secundária puramente contextualizada ("Nosso Espaço").
- **`HomeV4Screen` / Home Antiga**: Substituída integralmente pela `HomeV5Screen` como ponto de entrada padrão.

## 2. Componentes Legados Identificados em Quarentena
- **`IntimidadeScreen.kt` & `SintoniaScreen.kt`**:
  - *Problema*: Essas telas ainda operam no paradigma antigo, onde o usuário inicia dinâmicas isoladamente sem carregar o `SessionContext`.
  - *Ação de Mitigação*: Devem ser redefinidas para ler o contexto ativo ou, caso não exista, forçar o redirecionamento ao Discovery Flow.
- **`AmorAiScreen.kt`**:
  - *Problema*: Embora utilize a IA para aconselhamento amoroso, ela assume exclusivamente um relacionamento de casal presencial de forma implícita.
  - *Ação de Mitigação*: Adaptar os prompts de sistema para ler as variáveis do `SessionContext` soberano.

## 3. Estruturas Redundantes no Core do App
- **Navegação Cega**: A Bottom Bar original em `MainActivity.kt` permitia que o usuário transitasse para abas funcionais (como Intimidade ou Perfil) antes de responder ao Discovery Flow. Isto foi corrigido ocultando o menu de navegação enquanto o Discovery Flow estiver ativo.
- **Configurações Prévias**: Parâmetros de tempo limite e privacidade ficavam dispersos. Agora são centralizados na inicialização da sessão através das respostas do Discovery Flow.
