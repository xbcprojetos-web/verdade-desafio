# PLANO DE EXPANSÃO E ROADMAP DA BIBLIOTECA (CONTENT_EXPANSION_ROADMAP.md)

Este documento projeta a estratégia de crescimento, escalabilidade tecnológica, internacionalização e distribuição de novos pacotes de expansão da biblioteca de conteúdos para suportar de 5.000 a mais de 20.000 cartas de forma estável no ecossistema do jogo.

---

## 1. ESCALABILIDADE DE ARQUITETURA PARA GRANDES VOLUMES

Para garantir que a performance de renderização, filtragem do PSC e consumo de bateria não sejam degradados quando a biblioteca atingir 20.000 cartas ativos, a arquitetura de dados prevê três marcos de otimização técnica infraestrutural:

```
+───────────────────────────────────────────────────────────────+
|               NÍVEL DE ESCALA E INFRAESTRUTURA                |
+───────────────────────────────────────────────────────────────+
| [MARCO 1: Até 5.000 Cartas]                                   |
| ──► Carregamento lazy em memória a partir de arquivos JSON    |
|     locais divididos por pacote temática.                     |
+───────────────────────────────────────────────────────────────+
| [MARCO 2: Até 10.000 Cartas]                                  |
| ──► Migração completa para Banco de Dados Relacional Local    |
|     (Room / SQLite) com índices compostos por:                 |
|     `categoria` + `nivel_intensidade` + `clima`.              |
+───────────────────────────────────────────────────────────────+
| [MARCO 3: Acima de 20.000 Cartas]                             |
| ──► Arquitetura Híbrida Cloud-Local (Edge Cache) com         |
|     streaming dinâmico de novos pacotes baseados em geolocal, |
|     perfil de uso e interesse de guilda.                      |
+───────────────────────────────────────────────────────────────+
```

---

## 2. ROADMAP DE LANÇAMENTO DE EXPANSÕES (OFFICIAL EXPANSIONS)

O plano de expansão comercial e de engajamento do ecossistema de jogos está estruturado em 4 grandes ondas consecutivas de distribuição de pacotes de conteúdo tematizados:

### Onda 1: O Quebra-Gelo Perfeito (Icebreakers & Social)
*   **Foco:** Confraternizações familiares, integração de calouros e dinâmicas corporativas de descompressão.
*   **Conteúdos Principais:** 500 novas perguntas de curiosidade e 500 dinâmicas de ação física leve (sem contato corporal).
*   **Intensidade de Trabalho:** Concentrado nos Níveis 1 e 2.

### Onda 2: Conexão Cúmplice (Casais & Romance VIP)
*   **Foco:** Encontros românticos, comemoração de datas comemorativas de namorados e fortalecimento de intimidade.
*   **Conteúdos Principais:** 800 cartas exclusivas com dinâmicas românticas e perguntas focadas em parceria, planos conjuntos e afetividade.
*   **Intensidade de Trabalho:** Concentrado nos Níveis 2, 3 e 4.

### Onda 3: Festa Extrema (Night Out & Caos)
*   **Foco:** Festas universitárias, baladas, resenhas de fim de semana e dinâmicas de alta diversão em grupo.
*   **Conteúdos Principais:** 1.200 dinâmicas competitivas, mini-games rápidos de reação, castigos divertidos e cartas de modificação global de ambiente.
*   **Intensidade de Trabalho:** Concentrado nos Níveis 2, 3 e 4.

### Onda 4: Sensualidade & Mistério (18+ Adult Premium)
*   **Foco:** Entretenimento adulto, revelações picantes e conexão sensual de alta intensidade para ambientes de total privacidade e segurança.
*   **Conteúdos Principais:** 1.000 dinâmicas sensuais avançadas com forte apelo cênico, integradas a salvaguardas rigorosas de consentimento.
*   **Intensidade de Trabalho:** Concentrado nos Níveis 4 e 5.

---

## 3. SUPORTE PARA EXPANSÕES DA COMUNIDADE (UGC)

Com o objetivo de criar uma comunidade vibrante e engajada, a arquitetura de conteúdo prevê a integração de **User-Generated Content (UGC)** sob os seguintes critérios de validação:

1.  **SDK de Criação Virtual (Creator Portal):** Plataforma web simplificada onde criadores de conteúdo podem escrever cartas arrastando metadados de forma intuitiva, gerando arquivos JSON em conformidade exata com o `CONTENT_METADATA_STANDARD.md`.
2.  **Validador Automatizado:** Filtro automatizado que inspeciona sintaxe, confere parâmetros de substituição e checa a ausência de palavras proibidas (conforme a Bíblia de Criação) antes de autorizar o compartilhamento do pacote.
3.  **Código de Importação Seguro:** Os jogadores podem importar decks criados pela comunidade bastando digitar um código alfanumérico simples de 6 dígitos no menu de packs do aplicativo.

---

## 4. ESTRATÉGIA DE INTERNACIONALIZAÇÃO (i18n)

A expansão geográfica da biblioteca de conteúdo seguirá a arquitetura de localização dinâmica:
*   **Isolamento Cultural:** O motor identifica o localizador de idioma do celular (`Locale.getDefault().language`) e carrega apenas os pacotes de tradução autorizados e adaptados culturalmente para a região.
*   **Adaptação de Idiomas Inicial:**
    *   **Português (pt-BR / pt-PT):** Localização inicial completa.
    *   **Inglês (en-US / en-GB):** Tradução dos decks principais focados em escalabilidade internacional.
    *   **Espanhol (es-ES / es-LA):** Tradução adaptada para mercados latino-americano e europeu.
