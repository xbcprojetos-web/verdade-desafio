# Pacote de Homologação Física LAN — Micro-Sprint 2.3-C (incluindo R1 e R2)

- **Projeto:** Verdade ou Desafio (`br.com.verbumhub.verdadeoudesafio`)
- **Snapshot-base verificado:** `180c1dfaeed939bc7171424faeb3e3e99da998f1` (`xbcprojetos-web/verdade-desafio`, branch `main`)
- **APK de referência:** `app/build/outputs/apk/debug/app-debug.apk` (`versionName = 2.2.1`, `versionCode = 6`, variante `debug`, `minSdk = 24`, `targetSdk = 36`)
- **Estado atual:** **PREPARAÇÃO CONCLUÍDA — HOMOLOGAÇÃO FÍSICA PENDENTE**

> **Aviso de governança:** Este diretório contém exclusivamente documentação operacional e de auditoria do **Micro-Sprint 2.3-C-LAN**. Nenhuma linha de código de produção, teste automatizado, configuração Gradle ou documentação anterior foi alterada. O Micro-Sprint 2.3-C **não está homologado** até a execução presencial dos 12 cenários em hardware real e posterior análise das evidências.

---

## Mapa dos Entregáveis

| Arquivo | Entregáveis Cobertos | Finalidade |
|---|---|---|
| [`01-auditoria-snapshot-e-ambiente.md`](./01-auditoria-snapshot-e-ambiente.md) | **1, 2 e 3** | Auditoria do snapshot-base (SHA-256 12/12 + APK), verificação dos fluxos TCP/Web/QR/PIN e timings reais de produção, checklist dos 3 dispositivos e guia completo de instalação e configuração do ambiente Wi-Fi. |
| [`02-protocolo-12-cenarios.md`](./02-protocolo-12-cenarios.md) | **4** | Roteiro passo a passo reproduzível dos **12 cenários obrigatórios**, incluindo critérios reforçados para os Cenários 7, 8, 9, 10, 11 e 12 e orientação de interrupção em caso de falha. |
| [`03-fichas-individuais-evidencias.md`](./03-fichas-individuais-evidencias.md) | **5** | **12 fichas individuais de campo** prontas para preenchimento durante a execução presencial, com diretrizes de sanitização de dados e credenciais. |
| [`04-matriz-consolidada-resultados.md`](./04-matriz-consolidada-resultados.md) | **6** | **Matriz consolidada dos 12 cenários** para fechamento documental, contagem de status (`APROVADO` / `FALHOU` / `NÃO EXECUTADO`) e trilha de assinatura da homologação. |
| [`05-guia-logs-falhas-criterios-riscos.md`](./05-guia-logs-falhas-criterios-riscos.md) | **7, 8, 9 e 10** | Guia operacional de coleta de logs (ADB `logcat`, DevTools/Web Inspector), **proposta isolada de instrumentação de logs (não implementada)**, protocolo de interrupção/investigação de falhas, critérios objetivos de homologação final e limitações/riscos residuais. |

---

## Fluxo Recomendado para o Dia da Execução Presencial

1. Conferir o **Checklist de Preparação** e instalar o mesmo APK em Android 1 e Android 2 (`01-auditoria-snapshot-e-ambiente.md`).
2. Configurar captura de logs ADB e inspetor remoto do navegador no Smartphone 3 (`05-guia-logs-falhas-criterios-riscos.md`).
3. Executar sequencialmente os **Cenários 1 a 12** seguindo o roteiro (`02-protocolo-12-cenarios.md`), preenchendo imediatamente a ficha correspondente (`03-fichas-individuais-evidencias.md`).
4. Consolidar os resultados na matriz (`04-matriz-consolidada-resultados.md`) e aplicar os critérios objetivos de decisão final (`05-guia-logs-falhas-criterios-riscos.md`).
