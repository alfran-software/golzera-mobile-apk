
package com.alfran.golzera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Camada visual exclusiva do vídeo.
 *
 * Não contém painel, botões ou controles.
 * Recebe os dados atuais do placar.
 */
@Composable
fun PlacarRenderizado(
    estado: EstadoPlacar,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .wrapContentWidth()
            .graphicsLayerCompat(
                escala = estado.tamanhoPlacar,
                x = estado.deslocamentoX,
                y = estado.deslocamentoY
            )
            .background(
                Color(0xF21D3152),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = estado.campeonato.ifBlank { "AMISTOSO" },
            color = Color(0xFFBCCBD8),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.widthIn(min = 280.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            EquipeRenderizada(
                nome = estado.timeCasa,
                cor = estado.corCasa,
                gols = estado.golsCasa,
                modifier = Modifier.weight(1f)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = "${estado.golsCasa}  -  ${estado.golsVisitante}",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black
                )

                Text(
                    text = if (estado.modoPenaltis) {
                        "DISPUTA DE PÊNALTIS"
                    } else {
                        estado.periodo
                    },
                    color = Color(0xFFE86116),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (!estado.modoPenaltis) {
                    Text(
                        text = estado.tempoFormatado,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            EquipeRenderizada(
                nome = estado.timeVisitante,
                cor = estado.corVisitante,
                gols = estado.golsVisitante,
                modifier = Modifier.weight(1f)
            )
        }

        if (estado.modoPenaltis) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PenalidadesRenderizadas(estado.penaltisCasa)
                PenalidadesRenderizadas(estado.penaltisVisitante)
            }
        }
    }
}

@Composable
private fun EquipeRenderizada(
    nome: String,
    cor: Color,
    gols: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = nome,
            color = cor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )

        Text(
            text = gols.toString(),
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PenalidadesRenderizadas(
    resultados: List<Boolean>
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        resultados.forEach { gol ->
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(
                        if (gol) Color(0xFF20C66B)
                        else Color(0xFFE04444),
                        RoundedCornerShape(50)
                    )
            )
        }
    }
}

/**
 * Mantém posição e escala da camada gráfica.
 */
private fun Modifier.graphicsLayerCompat(
    escala: Float,
    x: Float,
    y: Float
): Modifier {
    return this.then(
        Modifier.graphicsLayerVideo(
            escala = escala,
            x = x,
            y = y
        )
    )
}
