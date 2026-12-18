package com.example.domain

data class EmotionalStep(
    val phase: EmotionalPhase,
    val name: String,
    val recommendedIntensity: Int, // 1 to 5
    val focusDescription: String
)

object EmotionalProgressionEngine {
    fun generateArc(curveType: ExperienceCurveType): List<EmotionalStep> {
        return when (curveType) {
            ExperienceCurveType.ROMANCE -> listOf(
                EmotionalStep(EmotionalPhase.START, "Acolhida & Sintonia", 1, "Sintonizar batimentos cardíacos, música suave e alinhar o clima."),
                EmotionalStep(EmotionalPhase.CURIOSITY, "Troca de Olhares", 2, "Perguntas de quebra-gelo afetivas e curiosidades leves."),
                EmotionalStep(EmotionalPhase.CONNECTION, "Conexão Profunda", 3, "Diálogo sincero sobre sentimentos, gratidão e amor."),
                EmotionalStep(EmotionalPhase.PEAK, "Intimidade Compartilhada", 4, "Desafios táteis ou verbais mais íntimos e próximos."),
                EmotionalStep(EmotionalPhase.RELAXATION, "Carinho & Conforto", 2, "Abraço compartilhado, massagem leve ou elogios profundos."),
                EmotionalStep(EmotionalPhase.CLOSE, "Sintonia Consolidada", 1, "Registro de nota emocional na linha do tempo.")
            )
            ExperienceCurveType.PARTY -> listOf(
                EmotionalStep(EmotionalPhase.START, "Boas-vindas Animadas", 1, "Sintonizar energia, escolher bebidas/snacks e iniciar risadas."),
                EmotionalStep(EmotionalPhase.CURIOSITY, "Segredos Engraçados", 2, "Trivia de curiosidades hilárias sobre os participantes."),
                EmotionalStep(EmotionalPhase.FUN, "Desafios Absurdos", 3, "Competições cômicas, mímicas ou dinâmicas rápidas de ação."),
                EmotionalStep(EmotionalPhase.PEAK, "Clímax da Diversão", 5, "Batalhas em duplas ou votações coletivas decisivas."),
                EmotionalStep(EmotionalPhase.RELAXATION, "Histórias Marcantes", 2, "Relembrar micos e histórias engraçadas compartilhadas."),
                EmotionalStep(EmotionalPhase.CLOSE, "Brinde & Comemoração", 1, "Sessão concluída com risos e fotos memoráveis.")
            )
            ExperienceCurveType.BDSM -> listOf(
                EmotionalStep(EmotionalPhase.START, "Consentimento & Semáforo", 1, "Alinhamento verbal estrito de limites, palavras de segurança e expectativas."),
                EmotionalStep(EmotionalPhase.CURIOSITY, "Exploração de Desejos", 2, "Leitura de cartas com confissões de limites e fantasias sexuais toleradas."),
                EmotionalStep(EmotionalPhase.CONNECTION, "Entrega Gradual", 3, "Venda nos olhos, toques leves ou sussurros de controle."),
                EmotionalStep(EmotionalPhase.PEAK, "Dynamic Action Peak", 5, "Desafios intensos sob dinâmica de dominância/submissão negociada."),
                EmotionalStep(EmotionalPhase.RELAXATION, "Aftercare Essencial", 2, "Toque suave de carinho, hidratação, calor e apoio emocional profundo."),
                EmotionalStep(EmotionalPhase.CLOSE, "Fechamento Acolhedor", 1, "Retorno à estabilidade com agradecimento mútuo.")
            )
            ExperienceCurveType.FANTASY -> listOf(
                EmotionalStep(EmotionalPhase.START, "Entrada no Cenário", 1, "Visualização de contexto, definição de trajes ou adereços fictícios."),
                EmotionalStep(EmotionalPhase.CURIOSITY, "Assumir Personagens", 2, "Incorporação de nomes, objetivos e segredos de interpretação."),
                EmotionalStep(EmotionalPhase.CONNECTION, "Flertes Teatrais", 3, "Flerte e sedução mantendo o personagem escolhido."),
                EmotionalStep(EmotionalPhase.PEAK, "Desafio de Papel", 4, "Ação secreta ou desafio picante sugerido pelo personagem."),
                EmotionalStep(EmotionalPhase.RELAXATION, "Sair do Personagem", 2, "Feedback real sobre o que mais gostaram na interpretação."),
                EmotionalStep(EmotionalPhase.CLOSE, "Memória Adquirida", 1, "Registro do 'faz de conta' na linha do tempo do casal.")
            )
        }
    }
}
