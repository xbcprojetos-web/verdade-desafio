# Memory Capture System

O encerramento de toda jornada emocional culmina no registro de uma nova memória para a história do casal ou grupo. O **Memory Capture System** foi projetado para registrar o pós-jogo de forma afetiva e perpétua.

## 1. Fluxo de Registro
No final de cada sessão:
- O casal visualiza uma retrospectiva das pontuações, tempo sintonizado e conquistas acumuladas.
- Um campo de entrada afetivo convida-os a registrar a essência daquela noite: *"O que vocês querem lembrar desse momento daqui a 5 anos?"*
- O casal escolhe um ícone simbólico de lembrança (ex: 🥂, 🕯️, 🍿, 💑) e dá um título personalizado para a memória.

## 2. Persistência de Recordações
A memória registrada é automaticamente injetada no banco de dados e perfil do casal via:

```kotlin
onAddMemory(
    "Jornada: ${state.experienceTitle}",
    userInputText,
    chosenEmoji,
    currentDate
)
```

Isso garante que a jornada se sintonize na "Cápsula do Tempo" e na timeline do casal, criando uma sensação constante de evolução de relacionamento e resgate memorial positivo.
