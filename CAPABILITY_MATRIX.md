# CAPABILITY MATRIX
> "Definição formal das regras de geração e exibição de conteúdo baseado no contexto humano."

---

## 1. Matriz de Filtros de Conteúdo

A tabela abaixo dita quais capacidades físicas ou virtuais de interação são autorizadas para cada contexto de sessão:

| Capacidade | Casal Presencial | Casal Online (Remoto) | Grupo Local (Amigos) | Grupo Online (Remoto) |
| :--- | :---: | :---: | :---: | :---: |
| **Toque Físico** | ✔ Sim | ✖ Não | ✖ Não | ✖ Não |
| **Olhar Fixo Presencial** | ✔ Sim | ✖ Não | ✔ Sim | ✖ Não |
| **Sussurro Íntimo** | ✔ Sim | ✖ Não | ✖ Não | ✖ Não |
| **Compartilhar Tela** | ✔ Sim | ✔ Sim | ✔ Sim | ✔ Sim |
| **Chamada de Vídeo/Câmera**| ✖ N/A | ✔ Sim | ✖ N/A | ✔ Sim |
| **Votação Secreta** | ✖ Não | ✖ Não | ✔ Sim | ✔ Sim |
| **Perguntas Picantes / BDSM**| ✔ Sim | ✔ Sim | ✖ Não | ✖ Não |
| **Desafio Físico (Ação)** | ✔ Sim | ✖ Não | ✔ Sim | ✖ Não |
| **Mensagem Privada / Chat** | ✖ N/A | ✔ Sim | ✖ N/A | ✔ Sim |

## 2. Consumo de IA (Fórmula de Prompting)
Ao gerar desafios, os agentes de inteligência artificial devem interpolar a matriz de capabilidade na base de seu prompt de sistema:

```
[PROMPT CONSTRAINTS]
- Active Session Mode: {sessionMode}
- Human Context: {humanContext}
- Physical Touch Allowed: {isTouchAllowed}
- Intimacy Allowed: {isIntimacyAllowed}
- Video Interactions Allowed: {isVideoAllowed}
```
