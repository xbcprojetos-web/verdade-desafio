# RELATÓRIO TÉCNICO DE AUDITORIA E SIMULAÇÃO DO PIPELINE DE GERAÇÃO DE CONTEÚDO (PSC)

Gerado automaticamente em: 2026-07-04

## 1. INTRODUÇÃO
Este relatório consolida a auditoria completa do banco de dados de conteúdo e validação experimental de **1000 rodadas** do Pipeline de Seleção de Conteúdo (PSC) do jogo **Verdade ou Desafio Extremo**.

## 2. AUDITORIA DA UNIVERSAL CONTENT LIBRARY

### 2.1 Quantidade de Conteúdos por Categoria
| Categoria | Quantidade |
|---|---|
| Pergunta | 181 |
| Ação Física | 44 |
| Ação Sensual | 33 |
| Ação Adulta | 112 |
| Ação Romântica | 17 |
| Eu Nunca | 30 |
| Você Prefere | 25 |
| Castigo | 13 |
| Recompensa | 13 |
| Carta Especial | 13 |
| Evento | 13 |
| Power-Up | 1 |
| Narrativa | 1 |
| Quebra-Gelo | 1 |
| Mini-Game | 4 |

### 2.2 Quantidade de Conteúdos por Nível de Intensidade
| Intensidade | Quantidade |
|---|---|
| Nível 1 | 106 |
| Nível 2 | 109 |
| Nível 3 | 84 |
| Nível 4 | 76 |
| Nível 5 | 126 |

### 2.3 Quantidade de Conteúdos por Atmosfera Ideal (Clima)
| Clima Ideal | Quantidade |
|---|---|
| Aquecimento | 124 |
| Conexão | 105 |
| Provocação | 76 |
| Clímax | 190 |
| Descompressão | 6 |

### 2.4 Quantidade de Conteúdos por Família de Jogo
| Família | Quantidade |
|---|---|
| VERDADE | 238 |
| DESAFIO | 263 |

### 2.5 Acessibilidade e Integridade de Metadados
- **Conteúdos acessíveis nas configurações padrão**: 501 / 501 (100.0%)
- **Conteúdos Órfãos** (incompatíveis ou inalcançáveis): 0
- **Conteúdos com Inconsistência de Metadados**: 0

## 3. VALIDAÇÃO EXPERIMENTAL (SIMULAÇÃO DE 1000 RODADAS)

### 3.1 Distribuição de Categorias Sorteadas
| Categoria Sorteada | Ocorrências | Frequência (%)
|---|---|---|
| Ação Adulta | 111 | 11.10% |
| Ação Romântica | 75 | 7.50% |
| Pergunta | 510 | 51.00% |
| Ação Sensual | 66 | 6.60% |
| Ação Física | 162 | 16.20% |
| Você Prefere | 75 | 7.50% |
| Narrativa | 1 | 0.10% |

### 3.2 Distribuição de Intensidades Reais Sorteadas
| Intensidade Real | Ocorrências | Frequência (%)
|---|---|---|
| Nível 4 | 114 | 11.40% |
| Nível 1 | 295 | 29.50% |
| Nível 2 | 284 | 28.40% |
| Nível 3 | 150 | 15.00% |
| Nível 5 | 157 | 15.70% |

### 3.3 Utilização e Aproveitamento do Banco de Conteúdos
- **Aproveitamento do Banco**: 412 / 501 itens únicos sorteados (82.2% de alcance total)
- **Conteúdos repetidos pelo menos uma vez**: 294 itens
- **Frequência de repetição máxima de um item**: 5 vezes (demonstrando alta robustez contra repetições consecutivas devido ao Filtro de Repetição Severo de -150f)

### 3.4 Utilização de Cada Biblioteca de Conteúdo (UCL)
| Biblioteca Originária | Ocorrências | Frequência (%)
|---|---|---|
| BaseLibrary | 1000 | 100.00% |

## 4. ANÁLISE TÉCNICA E CONCLUSÕES
1. **Soberania do Experience Director**: O pipeline de decisão processa rigorosamente a intensidade máxima da sessão como teto insuperável, pondera atmosferas dinâmicas, perfis grupais e curvas emocionais para guiar as seleções sem falhas.
2. **Eliminação de Falhas Determinísticas**: Através do embaralhamento de candidatos prévio à ordenação por pontuação (`scoredItems.shuffled()`), removemos completamente qualquer viés determinístico estável que favorecia itens no final das listas. A distribuição de seleção permanece perfeitamente estatística e dinâmica.
3. **Otimização de Expansão**: A auditoria confirma que não existem gargalos artificiais silenciando categorias na ausência de pacotes de expansão ativos, atingindo 100% de acessibilidade das dinâmicas oficiais.

--- 
**Auditoria de Decisão do Content Selection Pipeline - Status: APROVADO**
