# Experience Preview V2

Este documento descreve a nova arquitetura e design da tela de preparação de experiências (`ExperiencePreviewScreen`) implementada na Sprint 76.5, focando em UX Premium e eliminação de atrito.

## 1. Visão Geral

A versão 2 da tela de preparação foi totalmente redesenhada sob o conceito de **"Concierge Emocional"**. O objetivo é apresentar ao usuário uma recomendação perfeitamente calibrada de forma imediata, sem a sobrecarga visual de formulários de configuração iniciais.

## 2. Fluxo Simplificado de Experiência

A tela agora opera sob dois níveis de engajamento do usuário:

1. **Fluxo Principal (Padrão):**
   - O usuário abre a tela do Concierge.
   - Ele visualiza a recomendação pronta com o resumo compacto do dia.
   - Toca em **"Começar Agora ❤️"** para iniciar imediatamente a jornada.
   - **Zero atrito:** Sem necessidade de responder formulários ou fazer ajustes prévios.

2. **Fluxo Avançado (Personalizado):**
   - Caso o usuário queira refinar a sessão, ele toca no botão secundário **"Personalizar Experiência ▼"**.
   - Abre-se o **BottomSheet Premium**, permitindo ajuste detalhado de atmosfera, tempo e conexão.
   - Salva suas preferências clicando em **"Aplicar Ajustes 💾"** e inicia o jogo.

## 3. Benefícios Clave

- **Redução de Ruído Visual:** Reduzimos a área ocupada pelas configurações originais em 100% na tela de repouso, promovendo foco no conteúdo emocional.
- **Botão Acima da Linha de Corte:** O botão de início de jogo agora está centralizado na primeira metade da tela, dispensando rolagem de tela.
- **Uso de Transições e Controles Modernos:** O BottomSheet utiliza padrões modernos do Material 3 com cantos arredondados e suporte a arrasto (drag handle).
