
package com.alfran.golzera

import androidx.compose.ui.graphics.Color

/**
 * Estado compartilhado entre a interface do GOLZERA
 * e o renderizador da gravação.
 *
 * Não contém informações dos controles do painel.
 */
data class EstadoPlacar(
    val campeonato: String = "",
    val timeCasa: String = "",
    val timeVisitante: String = "",

    val corCasa: Color = Color.White,
    val corVisitante: Color = Color.White,

    val golsCasa: Int = 0,
    val golsVisitante: Int = 0,

    val periodo: String = "1º TEMPO",
    val segundos: Int = 0,

    val modoPenaltis: Boolean = false,

    val penaltisCasa: List<Boolean> = emptyList(),
    val penaltisVisitante: List<Boolean> = emptyList(),

    // Posição e escala do placar na imagem.
    val deslocamentoX: Float = 0f,
    val deslocamentoY: Float = 0f,
    val tamanhoPlacar: Float = 1f,

    // Transparência da camada do placar.
    val transparencia: Float = 0.95f
) {
    val tempoFormatado: String
        get() {
            val minutos = segundos / 60
            val segundosRestantes = segundos % 60

            return "%02d:%02d".format(
                minutos,
                segundosRestantes
            )
        }
}
