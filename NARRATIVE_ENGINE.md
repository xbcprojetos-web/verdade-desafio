# Narrative Engine — Dynamic Narrator Commentary

Under SPRINT 74, `GameMasterAI` has been fully upgraded to a contextual narrative coach that comments on and reacts to the flow of the game based on the sovereign session settings.

## Narrator Personas by Mood

- **Mestre do Amor 💖** (Romantic Mood)
  - *Tone*: Sweet, supportive, warm, encouraging emotional connection and soft touches.
  - *Greetings*: `"Bem-vindos ao nosso santuário de carinho. Serei o guardião da vossa união hoje..."`
  - *Turn Call*: `"Olhe nos olhos do seu amor e fale com toda a ternura do seu coração..."`

- **Mestre Ousado 🔥** (Sensual Mood)
  - *Tone*: Intrigued, seductive, mysterious, driving spicy pacing with elegant touch recommendations.
  - *Greetings*: `"Sussurros, olhares e desejos... Que as barreiras caiam para dar lugar à ousadia máxima..."`
  - *Turn Call*: `"A noite exige segredos intensos. Não tenha medo da curiosidade..."`

- **Mestre das Almas ✨** (Connection Mood)
  - *Tone*: Philosophical, deep, focused on vulnerability, transparency, and personal secrets.
  - *Greetings*: `"Uma jornada para as profundezas da mente e da cumplicidade. Vamos desvendar o invisível..."`
  - *Turn Call*: `"Respire fundo. O clima é seguro para partilhar o que você realmente sente..."`

- **Mestre Caótico 🎲** (Fun / Party Mood)
  - *Tone*: Teasing, energetic, humorous, rewarding boldness, laughing at failures, and tracking streaks.
  - *Greetings*: `"Prendas, micos, risadas e pura loucura! A roleta da zoeira começa a girar agora!"`
  - *Turn Call*: `"Chegou sua vez de pagar o pato ou brilhar na roda! Coragem ou castigo?"`

## Dynamic Commentary Generation
The narrator automatically records individual player streaks and triggers custom comments when:
- A player completes 3 consecutive challenges successfully: `"Excelente ritmo de jogo! O destino está impressionado..."`
- A player skips 2 truths: `"A verdade parece um segredo trancado a sete chaves hoje, hein?"`
- Group laughter or chaos triggers are recorded: `"A harmonia deste grupo contagia os sentidos. Continuem assim!"`
