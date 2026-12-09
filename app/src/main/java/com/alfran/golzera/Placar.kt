package com.alfran.golzera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun TelaPlacar(
    partida: PartidaConfig,
    onEncerrar: () -> Unit
) {
    var golsCasa by remember { mutableIntStateOf(0) }
    var golsVisitante by remember { mutableIntStateOf(0) }

    var segundos by remember { mutableIntStateOf(0) }
    var cronometroAtivo by remember { mutableStateOf(false) }

    var periodo by remember { mutableStateOf("1º TEMPO") }

    LaunchedEffect(cronometroAtivo) {
        while (cronometroAtivo) {
            delay(1000)
            segundos++
        }
    }

    val minutosFormatados = (segundos / 60).toString().padStart(2, '0')
    val segundosFormatados = (segundos % 60).toString().padStart(2, '0')

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1D3152))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GOLZERA MOBILE",
            color = Color(0xFFBCCBD8),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = partida.campeonato.ifBlank { "AMISTOSO" },
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = periodo,
            color = Color(0xFFE86116),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "$minutosFormatados:$segundosFormatados",
            color = Color.White,
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { cronometroAtivo = !cronometroAtivo },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE86116)
                )
            ) {
                Text(if (cronometroAtivo) "PAUSAR" else "INICIAR")
            }

            OutlinedButton(
                onClick = {
                    cronometroAtivo = false
                    segundos = 0
                }
            ) {
                Text("ZERAR", color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EquipePlacar(
                nome = partida.timeCasa,
                cor = partida.corCasa,
                gols = golsCasa,
                onMais = { golsCasa++ },
                onMenos = {
                    if (golsCasa > 0) golsCasa--
                },
                modifier = Modifier.weight(1f)
            )

            EquipePlacar(
                nome = partida.timeVisitante,
                cor = partida.corVisitante,
                gols = golsVisitante,
                onMais = { golsVisitante++ },
                onMenos = {
                    if (golsVisitante > 0) golsVisitante--
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "PERÍODO DA PARTIDA",
            color = Color(0xFFBCCBD8),
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("1º TEMPO", "INTERVALO", "2º TEMPO").forEach { opcao ->
                Button(
                    onClick = {
                        periodo = opcao
                        cronometroAtivo = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (periodo == opcao)
                            Color(0xFFE86116)
                        else
                            Color(0xFF2B4568)
                    ),
                    contentPadding = PaddingValues(
                        horizontal = 10.dp,
                        vertical = 8.dp
                    )
                ) {
                    Text(
                        text = opcao,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = {
                cronometroAtivo = false
                onEncerrar()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "ENCERRAR PARTIDA",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EquipePlacar(
    nome: String,
    cor: Color,
    gols: Int,
    onMais: () -> Unit,
    onMenos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(
                Color(0xFF2B4568),
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(cor, RoundedCornerShape(8.dp))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = nome,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = gols.toString(),
            color = Color.White,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onMenos,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF78849C)
                ),
                contentPadding = PaddingValues(12.dp)
            ) {
                Text("−", fontSize = 22.sp)
            }

            Button(
                onClick = onMais,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE86116)
                ),
                contentPadding = PaddingValues(12.dp)
            ) {
                Text("+", fontSize = 22.sp)
            }
        }
    }
}
