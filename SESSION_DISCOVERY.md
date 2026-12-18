# SPRINT 77 — SESSION_DISCOVERY.md
## Customização Conversacional de Sessões e Participantes

### 1. Quem Vai Viver a Experiência?
A primeira etapa estabelece as permissões e o formato de rede física ou local da atividade. Oferecemos 5 modelos flexíveis:

- **❤️ Casal Presencial:** Sessão clássica a dois compartilhando o mesmo celular.
- **📱 Casal à Distância:** Partida sintonizada remotamente via rede.
- **🎉 Grupo Presencial:** Jogo de festa com amigos reunidos em um único local.
- **🌎 Grupo Online:** Múltiplos parceiros ou amigos jogando em tempo real à distância.
- **✨ Sessão Híbrida:** Encontros mistos presenciais e virtuais.

---

### 2. Gerenciamento Dinâmico de Grupo
Caso o usuário selecione uma opção de grupo (Grupo Presencial, Grupo Online ou Sessão Híbrida), o sistema exibe de forma reativa o painel avançado de participantes:
- **Quantidade de participantes:** Contador atualizado em tempo real.
- **Adicionar participantes:** Entrada de texto simples para novos nomes.
- **Editar nomes:** Possibilidade de modificar inline erros de digitação.
- **Remover participantes:** Botão rápido com ícone de lixeira.

### 3. Integração com o Contexto
A lista completa de participantes customizados é embutida diretamente na propriedade `participants` do `SessionContext`. O motor usa essa lista para sortear rodadas e direcionar perguntas específicas a cada membro, eliminando nomes genéricos e injetando total personalização e realismo à jogabilidade.
