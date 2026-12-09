package com.alfran.golzera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class PartidaConfig(
    val campeonato: String,
    val timeCasa: String,
    val timeVisitante: String,
    val corCasa: Color,
    val corVisitante: Color
)

private val Fundo = Color(0xFF1D3152)
private val Cartao = Color(0xFF263F63)
private val Laranja = Color(0xFFE86116)
private val Branco = Color(0xFFFFFFFF)
private val AzulClaro = Color(0xFFBCCBD8)

private val CoresEquipes = listOf(
    "Azul" to Color(0xFF1976D2),
    "Vermelho" to Color(0xFFD32F2F),
    "Verde" to Color(0xFF388E3C),
    "Laranja" to Color(0xFFE86116),
    "Preto" to Color(0xFF212121),
    "Branco" to Color(0xFFEEEEEE)
)

@Composable
fun TelaConfiguracaoPartida(
    onIniciar: (PartidaConfig) -> Unit,
    onVoltar: () -> Unit
) {
    var campeonato by remember { mutableStateOf("") }
    var timeCasa by remember { mutableStateOf("") }
    var timeVisitante by remember { mutableStateOf("") }

    var corCasa by remember { mutableStateOf(CoresEquipes[0].second) }
    var corVisitante by remember { mutableStateOf(CoresEquipes[1].second) }

    var erro by remember { mutableStateOf(false) }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Fundo
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "GOLZERA MOBILE",
                    color = Laranja,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "CONFIGURAR PARTIDA",
                    color = Branco,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Informe os dados do confronto.",
                    color = AzulClaro,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Cartao
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {

                        Text(
                            text = "CAMPEONATO",
                            color = Laranja,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = campeonato,
                            onValueChange = { campeonato = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nome do campeonato") },
                            singleLine = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                EquipeCard(
                    titulo = "TIME DA CASA",
                    nome = timeCasa,
                    onNomeChange = { timeCasa = it },
                    corSelecionada = corCasa,
                    onCorChange = { corCasa = it }
                )

                Spacer(modifier = Modifier.height(16.dp))

                EquipeCard(
                    titulo = "TIME VISITANTE",
                    nome = timeVisitante,
                    onNomeChange = { timeVisitante = it },
                    corSelecionada = corVisitante,
                    onCorChange = { corVisitante = it }
                )

                if (erro) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Informe o nome dos dois times.",
                        color = Laranja,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Button(
                    onClick = {
                        if (
                            timeCasa.isBlank() ||
                            timeVisitante.isBlank()
                        ) {
                            erro = true
                        } else {
                            erro = false

                            onIniciar(
                                PartidaConfig(
                                    campeonato = campeonato.trim(),
                                    timeCasa = timeCasa.trim(),
                                    timeVisitante = timeVisitante.trim(),
                                    corCasa = corCasa,
                                    corVisitante = corVisitante
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Laranja
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "INICIAR PARTIDA",
                        color = Branco,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onVoltar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "VOLTAR",
                        color = AzulClaro
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "ALFRAN SOFTWARE",
                    color = AzulClaro,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
private fun EquipeCard(
    titulo: String,
    nome: String,
    onNomeChange: (String) -> Unit,
    corSelecionada: Color,
    onCorChange: (Color) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Cartao
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {

            Text(
                text = titulo,
                color = Laranja,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = nome,
                onValueChange = onNomeChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nome da equipe") },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "COR DA EQUIPE",
                color = AzulClaro,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoresEquipes.chunked(3).forEach { linha ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        linha.forEach { (nomeCor, cor) ->
                            Button(
                                onClick = { onCorChange(cor) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(
                                    horizontal = 4.dp,
                                    vertical = 8.dp
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (corSelecionada == cor) {
                                        cor
                                    } else {
                                        Cartao
                                    }
                                )
                            ) {
                                Text(
                                    text = nomeCor,
                                    color = if (nomeCor == "Branco") {
                                        Color.Black
                                    } else {
                                        Branco
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
