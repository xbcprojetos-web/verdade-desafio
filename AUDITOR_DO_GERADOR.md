# MANUAL DE AUDITORIA E DIAGNÓSTICO (AUDITOR_DO_GERADOR.md)

Este documento especifica a mecânica de auditoria, cálculo de desvio, detecção de gargalos e as rotinas de verificação lógica incorporadas no **Gerador Enterprise de Conteúdo (GEC)**.

---

## 1. SISTEMA DE DIAGNÓSTICO DO VALIDADOR

O `Validador` analisa a carta através de um pipeline sequencial de checagens. Cada regra violada adiciona um elemento explicativo à lista de **Erros** (bloqueia o salvamento) ou **Avisos** (permite salvamento com alertas de qualidade):

```
                       [CARTA DE CONTEÚDO]
                                │
                                v
               [Regra 1: ID Válido e Exclusivo]
                                │
                                v
                [Regra 2: Coerência de Domínio]
             (Família, Categoria e Atmosfera Válidas)
                                │
                                v
              [Regra 3: Consistência de Jogadores]
                 (minPlayers <= maxPlayers)
                                │
                                v
              [Regra 4: Validação de Comprimento]
               (Evita textos vazios ou truncados)
                                │
                                v
              [Regra 5: Filtro Clínico Blacklist]
              (Inspeção de termos vulgares/ofensivos)
                                │
                                v
                    [RELATÓRIO DE DIAGNÓSTICO]
```

---

## 2. BALANCEADOR: REGRA DE MENSURAÇÃO DO DESVIO E SCORE

O balanceamento calcula a distância euclidiana acumulada entre as frequências reais de intensidade e os limites preconizados no **Guia de Balanceamento**:

$$\text{Desvio Total} = \sum_{i=1}^{5} \left| \text{Frequência Real}(i) - \text{Frequência Alvo}(i) \right|$$

O *Score de Equilíbrio Estatístico* é computado na escala $[0, 100]$ através da seguinte formulação:

$$\text{Balance Score} = \left( 100.0 - (\text{Desvio Total} \times 50.0) \right). \text{coerceIn}(0.0, 100.0)$$

Se o balance score ficar abaixo de **75%**, o balanceador aciona um alerta de desbalanço estrutural crítico, instruindo os designers de conteúdo a gerar cartas focadas no nível em déficit para estabilizar a curva de progressão.

---

## 3. AUDITORIA: IDENTIFICAÇÃO DE CARTAS ÓRFÃS E INACESSÍVEIS

*   **Conteúdos Órfãos:** Cartas que falham nas checagens fundamentais do Validador, sendo inutilizadas no motor principal para evitar erros em execução na interface.
*   **Conteúdos Inacessíveis:** Cartas com metadados matematicamente impossíveis de serem preenchidos na sessão ordinária de jogo, tais como:
    1.  Mínimo de participantes configurado acima de **12** (limite de tela do celular).
    2.  Restrições ambientais ou físicas mutuamente excludentes (ex: exigir toque físico em modo sem toque).
*   **Alertas de Gargalo:** Alertas disparados caso alguma categoria canônica ou atmosfera possua zero cartas cadastradas no pool total.
