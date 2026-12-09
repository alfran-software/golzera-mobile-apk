package com.alfran.golzera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private val latestVersionState =
        mutableStateOf<MobileVersion?>(null)

    private val isCheckingState =
        mutableStateOf(true)

    private val checkFinishedState =
        mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GolzeraApp(
                latestVersion = latestVersionState.value,
                isChecking = isCheckingState.value,
                checkFinished = checkFinishedState.value
            )
        }

        Thread {
            val result = UpdateChecker.checkLatestVersion()

            runOnUiThread {
                latestVersionState.value =
                    if (result != null && UpdateChecker.hasUpdate(result)) {
                        result
                    } else {
                        null
                    }

                isCheckingState.value = false
                checkFinishedState.value = true
            }
        }.start()
    }
}

private val Navy = Color(0xFF1D3152)
private val NavyLight = Color(0xFF263F63)
private val CardBlue = Color(0xFF2B4568)
private val Orange = Color(0xFFE86116)
private val LightBlue = Color(0xFFBCCBD8)
private val White = Color(0xFFFFFFFF)

@Composable
fun GolzeraApp(
    latestVersion: MobileVersion?,
    isChecking: Boolean,
    checkFinished: Boolean
) {
    var showComingSoon by remember { mutableStateOf(false) }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Navy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Spacer(modifier = Modifier.height(20.dp))

                // IDENTIDADE DO APLICATIVO

                Text(
                    text = "GOLZERA",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    color = White,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "MOBILE",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange,
                    letterSpacing = 7.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "PRODUÇÃO ESPORTIVA",
                    fontSize = 11.sp,
                    color = LightBlue,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(38.dp))

                // ÁREA PRINCIPAL

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = NavyLight
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = "SUA TRANSMISSÃO.",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = White,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "DO SEU JEITO.",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = Orange,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Leve a produção esportiva para dentro do campo. Controle sua transmissão diretamente pelo celular.",
                            fontSize = 14.sp,
                            color = LightBlue,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(26.dp))

                        Button(
                            onClick = {
                                showComingSoon = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Orange
                            )
                        ) {
                            Text(
                                text = "CONFIGURAR TRANSMISSÃO",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = White
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "CONTROLES E PRODUÇÃO ESPORTIVA",
                            fontSize = 9.sp,
                            color = LightBlue,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ATUALIZAÇÕES

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CardBlue
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {

                        Text(
                            text = "ATUALIZAÇÕES",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Orange,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        when {
                            isChecking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Orange,
                                        strokeWidth = 2.dp
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Text(
                                        text = "Verificando atualizações...",
                                        color = LightBlue,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            latestVersion != null -> {
                                Text(
                                    text = "NOVA VERSÃO DISPONÍVEL",
                                    color = Orange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Versão ${latestVersion.version}",
                                    color = White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                if (latestVersion.releaseNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = latestVersion.releaseNotes,
                                        color = LightBlue,
                                        fontSize = 12.sp
                                    )
                                }

                                if (UpdateChecker.isUpdateMandatory(latestVersion)) {
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "ATUALIZAÇÃO OBRIGATÓRIA",
                                        color = Orange,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Download da atualização em desenvolvimento.",
                                    color = LightBlue,
                                    fontSize = 11.sp
                                )
                            }

                            checkFinished -> {
                                Text(
                                    text = "CONSULTA FINALIZADA",
                                    color = White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = "Não foi encontrada uma atualização disponível ou não foi possível consultar o servidor.",
                                    color = LightBlue,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(35.dp))

                // RODAPÉ

                Box(
                    modifier = Modifier
                        .width(45.dp)
                        .height(3.dp)
                        .background(
                            Orange,
                            RoundedCornerShape(10.dp)
                        )
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "ALFRAN SOFTWARE",
                    color = LightBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "TECNOLOGIA PARA A PRODUÇÃO ESPORTIVA",
                    color = LightBlue,
                    fontSize = 8.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showComingSoon) {
        AlertDialog(
            onDismissRequest = {
                showComingSoon = false
            },
            containerColor = NavyLight,
            title = {
                Text(
                    text = "EM DESENVOLVIMENTO",
                    color = Orange,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "A central de transmissão do GOLZERA MOBILE está sendo preparada. Em breve você poderá configurar suas transmissões diretamente pelo celular.",
                    color = White
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showComingSoon = false
                    }
                ) {
                    Text(
                        text = "ENTENDI",
                        color = Orange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}
