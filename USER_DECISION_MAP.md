# USER DECISION MAP (SINTONIA V5)

This map defines how warm, emotional user choices map onto our underlying technical system parameters. The user selects a vibe, and the orchestrator translates it immediately.

## 1. Choice Translation Matrix

| Vibe Chosen | Target Intent (Internal) | Mood Type (Internal) | Automatic Context |
| :--- | :--- | :--- | :--- |
| **❤️ Nos aproximar** | `CONNECT` | `MoodType.Connect` | `LOCAL_COUPLE` |
| **🔥 Esquentar a noite** | `SEDUCE` | `MoodType.Sensual` | `LOCAL_COUPLE` |
| **😂 Dar boas risadas** | `LAUGH` | `MoodType.Funny` | `LOCAL_COUPLE` |
| **🧠 Conversar** | `DEEP_CONVERSATION`| `MoodType.DeepTalk` | `LOCAL_COUPLE` |
| **🎭 Experimentar algo novo**| `TRY_SOMETHING_NEW` | `MoodType.Fantasy` | `LOCAL_COUPLE` |
| **🥂 Receber amigos** | `CONNECT` | `MoodType.Party` | `LOCAL_GROUP` |
| **✈️ Jogar à distância** | `CONNECT` | `MoodType.Romance` | `REMOTE_COUPLE` |

---

## 2. Default Parameters (Invisible Defaults)

Unless customized in the "Personalizar" sheet, the system automatically uses these healthy defaults to guarantee instant play:
- **Duration**: `30 minutes` (Humanized: "30 minutos").
- **Hour**: Current hour or default `21:00`.
- **Day**: Current day of the week.
- **Partner**: Auto-selected (Larissa) since she is the only registered partner, minimizing redundant prompts.
- **Privacy**: `SessionPrivacy.COUPLE_ONLY`.
