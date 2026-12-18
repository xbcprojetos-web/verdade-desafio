# Seletor de Atmosferas V2 (MOOD SELECTOR)

Este documento mapeia todas as atmosferas (humores) disponíveis na plataforma e como elas se integram perfeitamente com os motores internos da plataforma sem quebras de compatibilidade.

---

## 1. Mapeamento das 10 Atmosferas Restauradas

Para remover os limites impostos na Sprint anterior, resgatamos e estruturamos todas as opções de atmosfera cadastradas no motor de recomendação:

| Ícone | Nome Comercial | Tipo Técnico (`MoodType`) | Descrição e Propósito da Sessão |
| :---: | :--- | :--- | :--- |
| ❤️ | **Conectar** | `MoodType.Connect` | Diálogos tranquilos, admiração e conversas leves. |
| 🔥 | **Romance** | `MoodType.Romance` | Toques sutis, carinhos leves e conexão calorosa. |
| 😂 | **Diversão** | `MoodType.Funny` | Dinâmicas de risos espontâneos para tirar a tensão da rotina. |
| 🧠 | **Conversa Profunda** | `MoodType.DeepTalk` | Desvendar os pensamentos, medos e desejos do outro. |
| ✨ | **Relaxar** | `MoodType.Honeymoon` | Meditação, respiração a dois e gratidão antes de dormir. |
| 🎉 | **Festa** | `MoodType.Party` | Dinâmica barulhenta e animada para interações ágeis. |
| 🔥 | **Sensual** | `MoodType.Sensual` | Clima íntimo e caloroso com propostas quentes de desejos. |
| ⛓️ | **Intenso** | `MoodType.BDSM` | Exploração de limites com regras explícitas e segurança. |
| 🌍 | **Social** | `MoodType.Swing` | Foco em interações expandidas e socialização de casal. |
| 🎲 | **Aleatório** | `MoodType.Connect` | Deixa o algoritmo da plataforma calibrar uma dinâmica surpresa. |

---

## 2. Adaptação Estética e Fluida

Ao selecionar uma atmosfera no BottomSheet, o sistema:

1.  **Herda a Cor e Identidade:** A cor primária de destaque (como os detalhes e chips de botões) se adapta dinamicamente para sinalizar visualmente a mudança de tom emocional.
2.  **Calibra o Motor de IA:** O narrador virtual herda o `activeExperienceMode` para gerar textos, perguntas e dicas com o linguajar perfeito correspondente ao humor escolhido.
