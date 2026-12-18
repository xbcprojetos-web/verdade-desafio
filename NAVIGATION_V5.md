# NAVIGATION V5 AUDIT
> "Auditoria do fluxo de telas e controle de rotas adaptativas."

---

## 1. Rotas Definidas na MainActivity
A navegação usa rotas baseadas em strings:
- **`ONBOARDING`**: Fluxo inicial de configuração do usuário.
- **`DASHBOARD`**: Central da Home V5 (contém abas de Experiência, Histórico, Nós e Perfil).
- **`PERGUNTAS`**: Arena de Gameplay unificada.

## 2. Pontos Críticos Saneados
- **Navegação Cega Desativada**: Anteriormente, o usuário conseguia clicar na Bottom Bar e transitar para telas secundárias antes de finalizar o Discovery Flow. Agora, o `MainActivity.kt` lê o estado `isSessionDiscoveryActive` exposto pela `HomeV5Screen` e oculta a Bottom Bar inteiramente enquanto o contexto mestre não for resolvido.
- **Desconexão do Modo**: O botão voltar no cabeçalho da Home V5 agora efetua o logout da sessão, limpando o contexto ativo e retornando de forma segura ao Discovery Flow.
