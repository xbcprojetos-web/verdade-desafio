# VIEWMODEL AUDIT
> "Inventário de estados e responsabilidades da camada de arquitetura de dados."

---

## 1. ViewModels Ativos
- **`MainViewModel.kt`**:
  - *Responsabilidade*: Controla a navegação global, onboarding, histórico de sessões armazenadas no banco local e histórico de pontuação de intimidade.
  - *Consumidores*: `MainActivity.kt`, `HomeV5Screen.kt`.
  - *Estados Expostos*: `currentScreen`, `historyList`, `onboardingCompleted`.
  - *Dependência*: Camada de repositório de histórias locais.

## 2. Identificação de Otimizações
- **Unificação com o `SessionContext`**: O ViewModel expõe estados como `activeMood` e `activeIntent`. Sugerimos que esses sub-estados passem a ser propriedades computadas dentro do próprio `SessionContextFlow` para manter uma única fonte da verdade (Single Source of Truth).
- **Fusão de ViewModels de Jogo**: Cada minijogo possuía inicialmente pequenos estados locais de rodadas. Com a consolidação na arena de gameplay central, esses dados foram unificados no pipeline de estado da sessão ativa de jogo.
