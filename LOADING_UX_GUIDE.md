# Loading UX Guide — Manual de Design de Transições

Este guia estabelece os padrões visuais e regras de interação que devem ser seguidos ao projetar e estender qualquer tela ou elemento de transição no **Duo Connect**.

---

## 1. Grid, Espaçamentos e Proporções

* **Padding Padrão**: Sempre utilizar margens de `24.dp` nas bordas principais para evitar que textos poéticos fiquem muito próximos dos limites da tela física.
* **Espaçamento entre Elementos**: Utilizar a escala do grid Material 3 (`14.dp`, `20.dp`, `24.dp`, `42.dp`) para estabelecer uma hierarquia de leitura equilibrada e espaçosa.
* **Área de Respiro**: Pelo menos 40% da área útil da tela deve ser deixada intocada, atuando como espaço negativo (*negative space*) para acalmar a visão do usuário.

---

## 2. Tipografia e Cores

* **Títulos Institucionais**: Utilizar fontes condensadas em caixa alta com espaçamento largo entre letras (`letterSpacing = 2.sp`), pintadas com transparência sutil (`Color.White.copy(0.4f)`).
* **Textos Narrativos**: Utilizar tamanho médio (`18.sp`), peso intermediário (`FontWeight.SemiBold`) e cor totalmente branca (`Color.White`), garantindo o máximo contraste sobre o fundo cósmico escuro.
* **Textos de Dicas**: Utilizar fontes menores (`13.sp`) com tons suaves de cinza ou ardósia (`Color.LightGray.copy(0.9f)`).
* **Fundos de Cartão**: Sempre translúcidos no tom obsidian escuro (`Color(0xFF130E26).copy(0.85f)`), com bordas finas e sutis em branco translúcido (`Color.White.copy(0.06f)`) e cantos arredondados generosos (`20.dp`).

---

## 3. Comportamento Interativo (Pular Preparação)
* O botão de escape discreto deve ser posicionado na base inferior central da tela.
* Nunca exibir o botão de pular no primeiro milissegundo de carregamento para evitar toques acidentais ou automáticos. O botão deve surgir em um fade suave somente após **1 segundo (1000ms)** de imersão.
* O toque no botão de pular deve interromper qualquer corrotina de animação de forma síncrona e guiar o usuário imediatamente ao primeiro capítulo do jogo sem diálogos residuais de confirmação.
