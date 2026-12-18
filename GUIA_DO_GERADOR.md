# GUIA DE OPERAÇÃO DO GERADOR (GUIA_DO_GERADOR.md)

Este documento funciona como o guia operacional oficial de utilização do **Gerador Enterprise de Conteúdo (GEC)** para desenvolvedores, testadores e designers de conteúdo.

---

## 1. COMO EXECUTAR UMA GERAÇÃO EXPERIMENTAL

Para rodar uma geração procedimental e testar a capacidade do pipeline de metadados, utilize a API de teste integrada exposta pela classe `EnterpriseContentGenerator`.

```kotlin
// 1. Gerar um pool de 1.000 cartas de teste procedurais totalmente qualificadas
val bibliotecaTeste = EnterpriseContentGenerator.generateProceduralTestLibrary(1000)

// 2. Opcional: Registrar em logs de depuração para verificar integridade física
println("Gerado lote com ${bibliotecaTeste.size} cartas.")
```

---

## 2. REGRAS DE CONCORDÂNCIA E METADADOS

Durante a criação ou edição de novas dinâmicas, as seguintes regras físicas de metadados devem ser estritamente respeitadas pelo operador:

### 2.1 Restrições Sintáticas e Gramaticais
*   **Marcadores Gramaticais:** Todo template textual de desafio deve conter pelo menos o marcador `{active_player}`.
*   **Interações de Par:** Cartas marcadas com o tipo de interação `PAR_AFINIDADE` ou `PAR_OPONENTE` devem obrigatoriamente referenciar `{target_player}` e exigir `quantidadeMinima >= 2`.

### 2.2 Coerência de Clima
*   Cartas com atmosfera `"Apimentado"` ou `"Romântico"` não devem ser configuradas para público recomendado `"Amigos"` se a intensidade for nível 5. A classificação recomendada deve ser `"Adulto"`.
*   O peso de seleção base padrão deve ser `1.0f`. Cartas com alta prioridade de fluxo narrativo (como arcos climáticos ou picos emocionais) podem ser ajustadas em até `1.5f`.

---

## 3. INTEGRANDO O GERADOR COM O BANCO DE DADOS EM PRODUÇÃO

Quando for iniciada a fase de persistência massiva em banco de dados:
1.  **Conversão de Objetos:** Mapeie o objeto `GeneratedEnterpriseContent` para a entidade do banco de dados Room do aplicativo.
2.  **Fluxo de Importação Segura:**
    ```kotlin
    // Exemplo de fluxo de importação segura no ContentProvider
    fun importarLoteDeConteudo(novasCartas: List<GeneratedEnterpriseContent>) {
        val auditoria = EnterpriseContentGenerator.Auditor.audit(novasCartas)
        if (auditoria.orphanedContents.isEmpty()) {
            // Persistir de forma segura no SQLite/Room local
            persistirNoBanco(novasCartas)
        } else {
            throw IllegalArgumentException("Falha na validação do lote importado: ${auditoria.orphanedContents}")
        }
    }
    ```
