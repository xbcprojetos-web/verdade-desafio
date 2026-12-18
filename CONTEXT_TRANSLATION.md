# Context Translation Specs — Physical-to-Digital Autotranslator

To preserve the immersion and usability of Verdade ou Desafio for long-distance couples, a highly sophisticated translation system maps physical actions and translates them on-the-fly into digital actions when the `SessionMode` is set to `REMOTE` or the relationship state is `LongDistance`.

## Core Translation Mapping

| Physical Verb/Challenge | Digital / Remote Equivalent Task |
| :--- | :--- |
| **Beije** (Kiss) | Envie um áudio sussurrando exatamente como seria o seu beijo ideal neste instante ou envie um emoji secreto que descreve sua afeição. |
| **Abrace** (Hug) | Segure a tela e grave uma mensagem de vídeo de 15 segundos olhando nos olhos do parceiro e dizendo por que ele é especial para você. |
| **Toque** (Touch) | Escolha uma foto nostálgica de vocês dois que simboliza o seu toque favorito e envie por mensagem agora mesmo, ou conte a história de um beijo inesquecível. |
| **Massagem** (Massage) | Descreva em detalhes sensoriais exatos o roteiro de uma massagem relaxante que você promete dar assim que estiverem juntos. |
| **Olhar nos Olhos** (Stare) | Façam uma chamada de vídeo / olhem fixamente para a foto um do outro por 10 segundos sem sorrir, e depois tentem adivinhar o que o outro estava pensando. |

## Execution Logic

Inside the content pipeline, when a text template is loaded:
- The game checks: `if (activeBlueprint?.sessionContext?.sessionMode == SessionMode.REMOTE || activeBlueprint?.relationshipState == RelationshipState.LongDistance)`
- If true, a translation regex or string matcher intercepts common physical keywords (e.g., `"beije"`, `"abraço"`, `"massagem"`, `"toque"`) and replaces them with their digital-friendly counterpart templates.
- This ensures 100% playable sessions with no dead-ends, maintaining a high-fidelity emotional flow even at a distance.
