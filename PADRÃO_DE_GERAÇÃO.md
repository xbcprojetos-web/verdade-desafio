# PADRÃO DE GERAÇÃO E SIMULAÇÃO (PADRÃO_DE_GERAÇÃO.md)

Este documento dita as normas e parâmetros para testes de estresse, simulação stocástica de rodadas e o checklist de verificação final para admissão de novos conteúdos gerados pelo GEC.

---

## 1. REGRAS DO SIMULADOR E STRESS-TESTS

O Simulador executa baterias de simulação de alta performance para certificar que o balanceamento estrutural da biblioteca converge para comportamentos agradáveis sob condições extremas.

### 1.1 Limites de Simulação e Critérios de Aceitação
O operador deve executar simulações de no mínimo:
*   **100 Rodadas:** Validação funcional rápida em fase de desenvolvimento.
*   **1.000 Rodadas:** Validação estrutural de consistência climática.
*   **10.000 Rodadas:** Validação de estresse de convergência probabilística.
*   **100.000 Rodadas:** Stress-test extremo para atestar vazamento de memória e estabilidade da CPU.

### 1.2 Métricas de Sucesso do Stress-Test (Acceptance Criteria)
*   **Taxa de Erros Encontrados (Selection Failures):** Deve ser estritamente **0%**. A simulação não pode falhar ao selecionar uma carta, confiando nas regras integradas de relaxamento dinâmico (Fallback).
*   **Score de Transição Suave (Transition Smoothness):** Pelo menos **80%** das rodadas devem transicionar o nível de intensidade de forma incremental (variação máxima de 1 ponto de intensidade entre turnos consecutivos). Isso previne sobressaltos emocionais desagradáveis.
*   **Taxa de Repetição Consecutiva (Repetition Rate):** Menor que **1%**, garantido pelo cache de repetição circular.

---

## 2. FLUXOGRAMA OFICIAL DA GERAÇÃO GEC

```
 [Início de Geração de Lote]
             │
             ▼
 [Geração Procedural / Escrita] ──► Produção de cartas com modelo GeneratedEnterpriseContent.
             │
             ▼
    [Validador de Sanidade] ────► Executa testes de sintaxe, ID, categorias e Blacklist.
             │
             ├──► Falhou? ──► [RETORNA / CORRIGE CARTA] (Adicionado aos Órfãos)
             │
             └──► Sucesso? ──► [Encaminha para Balanceamento]
                                         │
                                         v
                            [Balanceador Estatístico] ──► Analisa distribuição global de níveis e categorias.
                                         │
                                         ├──► Fora da Meta? ──► [AJUSTA PROPORÇÃO DO LOTE]
                                         │
                                         └──► Equilibrado? ──► [Encaminha para Auditoria]
                                                                     │
                                                                     v
                                                            [Auditor de Cobertura] ──► Emite relatório final e checa acessibilidade.
                                                                     │
                                                                     v
                                                            [Simulador Estocástico] ─► Roda até 100k turnos para garantir convergência.
                                                                     │
                                                                     v
                                                            [LOTE DE CONTEÚDO HOMOLOGADO]
```

---

## 3. CHECKLIST DE QUALIDADE DO GEC

Antes de qualquer pacote de conteúdo ser integrado definitivamente à biblioteca oficial de produção do jogo, ele deve ser homologado via testes automáticos com os seguintes resultados:
- [x] **0 Erros de Validação:** Nenhuma carta pode violar as restrições de família, categoria, público ou jogadores.
- [x] **0 Erros na Simulação:** Rodar simulações de até 10.000 rodadas sem qualquer travamento, loop infinito ou falhas de seleção de cartas.
- [x] **Mapeamento de Fallback:** Garantir que o sistema de relaxamento climatológico selecione cartas de apoio perfeitamente caso o pool esteja restrito.
- [x] **Compilação sem Erros:** Todas as classes do GEC devem compilar 100% de forma estática no ambiente Android/Gradle.
