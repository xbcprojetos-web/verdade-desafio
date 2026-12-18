# PACK_REGISTRY (Registro de Packs de Conteúdo)

Este documento mapeia os pacotes de perguntas e dinâmicas estruturados no Duo Connect, detalhando seus focos, conteúdo e compatibilidade.

## Packs de Conteúdo Disponíveis

### 1. Pack Romance (`pack_romance`)
- **Foco**: Fortalecimento de laços de carinho, declarações emocionais e pequenos gestos que inspiram cumplicidade clássica.
- **Emoji**: ❤️
- **Intensidade Sugerida**: 1 - 3

### 2. Pack Afeto (`pack_afeto`)
- **Foco**: Frases acolhedoras, elogios estruturados, gratidão e pequenos rituais diários de amor.
- **Emoji**: 🌸
- **Intensidade Sugerida**: 1 - 2

### 3. Pack Sensorial (`pack_sensorial`)
- **Foco**: Estimulação de sentidos (toque, massagens, aromas) e exploração da intimidade física de maneira leve e prazerosa.
- **Emoji**: 🕯️
- **Intensidade Sugerida**: 2 - 4

### 4. Pack BDSM (`pack_bdsm`)
- **Foco**: Introdução lúdica e descontraída a dinâmicas de poder, dominação, submissão e uso de amarras sob total consentimento.
- **Emoji**: ⛓️
- **Intensidade Sugerida**: 4 - 5

### 5. Pack Memórias (`pack_memorias`)
- **Foco**: Recordar o início do namoro, momentos marcantes passados juntos e reflexões sobre marcos felizes.
- **Emoji**: 🧭
- **Intensidade Sugerida**: 1 - 2

### 6. Pack Perguntas Profundas (`pack_perguntas_profundas`)
- **Foco**: Conexão de alma para alma, explorando crenças sobre o amor, futuro e sentimentos existenciais do parceiro.
- **Emoji**: 💬
- **Intensidade Sugerida**: 1 - 3

### 7. Pack Premium (`pack_premium`)
- **Foco**: Perguntas exclusivas de altíssimo nível, cenários táticos e dinâmicas sofisticadas exclusivas para assinantes.
- **Emoji**: 💎
- **Intensidade Sugerida**: 3 - 5
- **Status**: Premium (VIP)

### 8. Pack Festa (`pack_festa`)
- **Foco**: Desafios hilários, piadas, dinâmicas de rodada rápida de risadas em grupo ou encontros sociais de casais.
- **Emoji**: 🥂
- **Intensidade Sugerida**: 2 - 4
- **Status**: Novo

## Mecanismo de Sincronização
Os pacotes selecionados são repassados ao `ExperiencePackManager.syncActivePacks(listOf(...))` durante a montagem direta de jogos ou jornadas, garantindo que o pool de perguntas consumido pelo motor reflita a categoria e os pacotes ativados no momento do clique.
