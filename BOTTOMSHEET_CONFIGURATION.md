# BottomSheet de Configuração Premium (M3)

Este documento descreve as diretrizes visuais e a implementação técnica do BottomSheet de customização avançada da experiência.

---

## 1. Princípios de Design Material 3

O BottomSheet da plataforma adota a especificação definitiva do Material Design 3, unindo estética e ergonomia de uso:

*   **Cantos Arredondados Superior:** Utiliza `RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)` para uma silhueta orgânica e acolhedora.
*   **Fundo Glassmorphic:** Configurado em violeta profundo translúcido (`#0F0B1E`), mantendo a harmonia com o tema "Deep Space Slate" da plataforma.
*   **Drag Handle Nativo:** Um marcador visual no topo que facilita a manipulação intuitiva por gestos (`BottomSheetDefaults.DragHandle`).
*   **Gerenciamento de Altura Inteligente:** Suporte a abertura parcial e expansão de até 90% da altura da tela (`fillMaxHeight(0.9f)`) para garantir total legibilidade no scroll.

---

## 2. Conteúdo do Painel de Customização

O painel reúne de forma organizada e agrupada todas as opções avançadas:

1.  **Seleção de Conexão (Modos de Sessão):** 6 opções ricas baseadas em interações de casal e de grupo.
2.  **Sintonia Emocional (Atmosferas):** 10 atmosferas completas descritas de forma clara.
3.  **Tempo Disponível (Granular):** Chips de acesso rápido somados a um seletor numérico para tempo personalizado.

---

## 3. Gestão de Estado Transiente

As seleções efetuadas no painel modificam os estados locais reativos na tela principal de preparação:

```kotlin
var selectedMode by remember { mutableStateOf(SessionMode.LOCAL) }
var selectedHumanContext by remember { mutableStateOf(HumanContext.LOCAL_COUPLE) }
var selectedMood by remember { mutableStateOf(MoodType.Connect) }
var selectedDuration by remember { mutableIntStateOf(30) }
```

Ao clicar em **"Aplicar Ajustes 💾"**, as configurações são gravadas no estado ativo e o BottomSheet é fechado de forma suave, atualizando o resumo instantaneamente.
