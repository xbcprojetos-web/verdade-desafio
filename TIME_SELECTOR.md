# Seletor de Tempo Granular (TIME SELECTOR)

Este documento descreve como a plataforma lida com o gerenciamento e seleção granular de tempo disponível para a atividade corrente.

---

## 1. Estrutura de Duração Oferecida

Tornamos a escolha de tempo extremamente dinâmica e flexível. No BottomSheet, o usuário possui duas formas rápidas e ergonômicas de calibrar a duração:

1.  **Chips Rápidos e Descritivos:**
    Três botões pré-calibrados para agilizar a decisão:
    -   **Rápido (15 min):** Ideal para momentos express ou pausas rápidas na rotina.
    -   **Equilibrado (30 min):** A duração padrão recomendada que oferece o melhor equilíbrio de capítulos.
    -   **Profundo (45 min+):** Sessão longa para conversar, rir e se conectar intensamente.

2.  **Opções Adicionais Granulares:**
    Exibimos de forma limpa uma grade com opções adicionais prontas:
    -   `10m`, `15m`, `20m`, `25m`, `30m`, `35m`, `40m`, `45m`, `60m`, `90m`, `120m`

3.  **Duração Personalizada Avançada:**
    Caso o casal queira um valor específico (ex: 50 minutos), ao tocar em "Duração Personalizada", abre-se um campo numérico onde podem digitar livremente o tempo desejado.

---

## 2. Impacto na Estrutura da Jornada

O tempo selecionado afeta diretamente a geração da jornada pelo `ExperienceComposer`:

-   **Duração <= 15 min:** Gera uma jornada rápida composta de no máximo 2 capítulos lineares rápidos.
-   **Duração de 15 a 45 min:** Gera uma jornada padrão equilibrada de 3 capítulos.
-   **Duração > 45 min:** Gera uma jornada completa e rica de 4 capítulos contendo dinâmicas adicionais.
