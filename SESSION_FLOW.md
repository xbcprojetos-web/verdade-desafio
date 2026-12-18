# Session Flow

O ciclo de vida de uma sessão estruturada no **Experience Journey Engine** gerencia de ponta a ponta os estados de interação do aplicativo, mantendo os jogos legados intactos.

## 1. Fluxograma de Sessão

```
[ Catálogo Explorar ]
        │
        ▼ (Toque em Experiência)
┌───────────────────────────────────────┐
│     Diálogo de Configuração de        │
│             Jornada                   │
│ - Escolha de Compatibilidade          │
│ - Tempo Disponível (15/30/45 min)     │
└───────────────────────────────────────┘
        │
        ▼ (Iniciar)
┌───────────────────────────────────────┐
│       Fase de Preparação (PREP)       │
│ - Checklist de Ambiência Física       │
│ - Tip de IA Baseado em Fadiga         │
└───────────────────────────────────────┘
        │
        ▼ (Iniciar Primeiro Capítulo)
┌───────────────────────────────────────┐
│     Fase Ativa de Capítulo (ACTIVE)   │
│ - Timeline do Progresso               │
│ - Execução do Jogo Delegado           │
│ - Coleta de XP e Atividades           │
└───────────────────────────────────────┘
        │
  ┌─────┴────────────────────────┐
  ▼ (Se há mais capítulos)        ▼ (Último Capítulo)
┌───────────────────────────┐  ┌───────────────────────────┐
│  Fase de Transição        │  │ Fase de Encerramento      │
│  - Estética Glassmorphic  │  │ - Estatísticas da Noite   │
│  - Prompts de Sintonia    │  │ - Registro na Cápsula     │
└───────────────────────────┘  └───────────────────────────┘
        │                              │
        └──────➔ Próximo Capítulo ➔────┘
```

## 2. Compatibilidades de Conexão (Modos Multiplayer)
O motor adapta os capítulos para dar suporte total a cinco modelos de presença de jogo:

### A. Casal Local (📱)
- **Foco**: Intimidade corporal, toque lúdico, sussurros e perguntas íntimas.
- **Formatação de Sessão**: Configura 2 jogadores locais.

### B. Casal Remoto (🌐)
- **Foco**: Perguntas expressivas através da tela, promessas virtuais e superação da distância.
- **Formatação de Sessão**: Seleciona jogos otimizados para vídeo/voz.

### C. Grupo Local (🥂)
- **Foco**: Quebra-gelo ruidosos, risadas coletivas e batalha de afinidades competitivas entre casais na sala.
- **Formatação de Sessão**: Adiciona 4 jogadores locais e alterna turnos de forma cômica.

### D. Grupo Remoto (🖥️)
- **Foco**: Desafios na câmera, brincadeiras coletivas rápidas e integração via chamada.
- **Formatação de Sessão**: Jogos de revelação divertidos.

### E. Híbrido (📡)
- **Foco**: Desafios cruzados que integram quem está na sala física com os participantes presentes na tela digital.
- **Formatação de Sessão**: Dinâmicas ágeis alternando presença física e virtual.
