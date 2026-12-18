# Smart Tips Engine — Motor de Sugestões Contextuais

O **Smart Tips Engine** é o cérebro responsável por curar sugestões de ambientação personalizadas em tempo real para a tela de carregamento. As dicas de ambientação deixam de ser uma lista fria de verificações e passam a atuar como conselhos sussurrados pelo Concierge.

---

## 1. O Algoritmo de Personalização
Em vez de exibir dicas aleatórias ou estáticas, o motor cruza dados da modelagem do Blueprint e do estado do relacionamento para selecionar a categoria ideal:

$$\text{Tip Category} = f(\text{Mood}, \text{Session Context}, \text{Relationship State}, \text{Pack})$$

### Regras de Roteamento Dinâmico:
* **Sessões de Grupo ou Pack Festa** (`SessionMode.GROUP` ou `MoodType.Party`): Seleciona as dicas de **Grupo**, focadas em diversão coletiva, consentimento em público e riso solto.
* **Mood Sensual / BDSM**: Seleciona as dicas de **Sensualidade**, focadas em respeito mútuo, conforto corporal, ausência de julgamento e liberdade.
* **Mood Divertido / Lúdico**: Seleciona as dicas de **Diversão**, focadas em leveza, brincadeiras espontâneas e relaxamento.
* **Outros Moods (Conexão, Romance, Conversa Profunda)**: Seleciona as dicas de **Romance**, focadas em iluminação fraca, silêncio digital e ritmo de desaceleração.

---

## 2. Matriz de Sugestões Sintonizadas

### Categoria: Romance (Connect / Romance / DeepTalk)
* 🎵 *Uma música tranquila pode tornar esse momento ainda mais especial.*
* 🕯️ *Uma iluminação mais suave pode deixar o ambiente mais aconchegante.*
* 📵 *Se possível, coloquem o celular no silencioso.*
* ❤️ *O melhor momento é aquele em que vocês se sentem confortáveis.*

### Categoria: Diversão (Funny / Playful)
* 😂 *Preparem-se para rir juntos da própria rotina.*
* 🥤 *Tenham uma bebida fresca ou petiscos por perto.*
* 🎉 *Hoje vale brincar sem pressa nem preocupação.*

### Categoria: Sensual (Sensual / BDSM)
* 🔥 *Respeitem sempre o tempo, o ritmo e os limites de cada um.*
* 💬 *Conversem naturalmente sobre o que faz bem a vocês.*
* ❤️ *Não existe resposta certa. O que importa é o conforto do casal.*

### Categoria: Grupo (Party / Festa)
* 😂 *O único objetivo hoje é se divertir coletivamente.*
* 🙌 *Todo desafio ou pergunta pode ser livremente recusado.*
* 🥤 *Façam pequenas pausas e aproveitem a energia da sala.*

---

## 3. Garantia de Variabilidade (Seed de Tempo)
Para evitar que o carregamento da mesma sessão exiba sempre a mesma dica, o motor computa uma semente dinâmica baseada no hash identificador da sessão mesclado a uma janela de tempo de alta estabilidade (100 segundos):

```kotlin
val seed = (sessionId.hashCode() + (currentTimeMillis / 100000))
val selectedIndex = abs(seed) % tipList.size
```
Isso garante frescor contínuo à experiência de uso, mesmo que o casal jogue várias vezes na mesma noite.
