package com.alfran.golzera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
private val Orange = Color(0xFFE86116)
private val LightBlue = Color(0xFFBCCBD8)

@Composable
fun GolzeraApp(
    latestVersion: MobileVersion?,
    isChecking: Boolean,
    checkFinished: Boolean
) {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Navy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "GOLZERA",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )

                Text(
                    text = "MOBILE",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange,
                    letterSpacing = 6.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "PRODUÇÃO ESPORTIVA",
                    fontSize = 12.sp,
                    color = LightBlue,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(35.dp))

                when {
                    isChecking -> {
                        CircularProgressIndicator(
                            color = Orange,
                            modifier = Modifier.size(28.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "VERIFICANDO ATUALIZAÇÕES...",
                            color = LightBlue,
                            fontSize = 11.sp
                        )
                    }

                    latestVersion != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Color(0xFF2B4568),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NOVA VERSÃO DISPONÍVEL",
                                color = Orange,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Versão ${latestVersion.version}",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (latestVersion.releaseNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = latestVersion.releaseNotes,
                                    color = LightBlue,
                                    fontSize = 13.sp
                                )
                            }

                            if (UpdateChecker.isUpdateMandatory(latestVersion)) {
                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "ATUALIZAÇÃO OBRIGATÓRIA",
                                    color = Orange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "O download será disponibilizado em breve.",
                                color = LightBlue,
                                fontSize = 11.sp
                            )
                        }
                    }

                    checkFinished -> {
                        Text(
                            text = "VERIFICAÇÃO DE ATUALIZAÇÕES CONCLUÍDA",
                            color = LightBlue,
                            fontSize = 11.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Nenhuma atualização encontrada ou não foi possível consultar o servidor.",
                            color = LightBlue,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(35.dp))

                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(55.dp)
                ) {
                    Text(
                        text = "EM BREVE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(65.dp))

                Text(
                    text = "ALFRAN SOFTWARE",
                    color = LightBlue,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}
