
package com.alfran.golzera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Renderizador visual exclusivo do vídeo.
 *
 * Desenha apenas o placar.
 * Não possui painel, botões ou controles.
 *
 * Os dados são recebidos de EstadoPlacar.
 */
@Composable
fun PlacarRenderizado(
    estado: EstadoPlacar,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(min = 280.dp)
            .graphicsLayer {
                scaleX = estado.tamanhoPlacar
                scaleY = estado.tamanhoPlacar
                translationX = estado.deslocamentoX
                translationY = estado.deslocamentoY
            }
            .background(
                color = Color(0xF21D3152),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(
                horizontal = 14.dp,
                vertical = 10.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = estado.campeonato.ifBlank {
                "AMISTOSO"
            },
            color = Color(0xFFBCCBD8),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            EquipeRenderizada(
                nome = estado.timeCasa,
                cor = estado.corCasa,
                modifier = Modifier.weight(1f)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Text(
                    text = "${estado.golsCasa} - ${estado.golsVisitante}",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black
                )

                Text(
                    text = if (estado.modoPenaltis) {
                        "PÊNALTIS"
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
                modifier = Modifier.weight(1f)
            )
        }

        if (estado.modoPenaltis) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PenalidadesRenderizadas(
                    resultados = estado.penaltisCasa
                )

                PenalidadesRenderizadas(
                    resultados = estado.penaltisVisitante
                )
            }
        }
    }
}

@Composable
private fun EquipeRenderizada(
    nome: String,
    cor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = nome.ifBlank { "EQUIPE" },
            color = cor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun PenalidadesRenderizadas(
    resultados: List<Boolean>
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        resultados.forEach { convertido ->
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(
                        color = if (convertido) {
                            Color(0xFF20C66B)
                        } else {
                            Color(0xFFE04444)
                        },
                        shape = CircleShape
                    )
            )
        }
    }
}
