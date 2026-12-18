# DISCOVERY FLOW AUDIT
> "Análise do funil de onboarding conversacional e árvore de decisões humanas."

---

## 1. Árvore de Decisão Implementada
O funil de entrada foi otimizado para evitar fadiga de decisão (Decision Fatigue). O usuário responde a apenas 1 ou 2 perguntas conversacionais curtas:

```
                      [Escolha sua Experiência]
                                 │
      ┌──────────────┬───────────┴───┬──────────────┐
      ▼              ▼               ▼              ▼
  ❤️ Casal       👥 Grupo      📱 À distância   🎉 Festa / ✨ Surpresa
      │              │               │              │
  Vocês estão:   Quantas pess.?  Quem jogará?     [Auto-set]
  🏠 Juntos      - 3, 4, 5, 6+   - Parceiro
  📱 Distância                   - Amigos
```

## 2. Eliminação de Perguntas Redundantes
- O formulário de preferências sexuais, nível de intimidade física tolerada e duração estimada foi encapsulado diretamente sob a seleção do modo de jogo e tipo de relacionamento, eliminando a barreira de 4 etapas que causava atrito na abertura do aplicativo.
- O tempo de sessão é pré-definido pelo modo (Ex: Grupo = 45 min, Casal Presencial = 30 min) mas ainda pode ser alterado sutilmente no Composer sem bloquear a recomendação inicial.

## 3. Avaliação de Atrito
- **Cinematic Loading Overlays**: Foram inseridos loaders temáticos curtos (500ms cada etapa) como `"Mapeando contexto humano..."` e `"Filtrando catálogo..."` para dar uma sensação premium de personalização em tempo real conduzida por IA.
