package com.alfran.golzera

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

private val ProNavy = Color(0xFF1D3152)
private val ProOrange = Color(0xFFE86116)
private val ProWhite = Color.White
private val ProLightBlue = Color(0xFFBCCBD8)
private val ProCard = Color(0xE62B4568)

@Composable
fun TelaPlacar(
    partida: PartidaConfig,
    onEncerrar: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var golsCasa by remember { mutableIntStateOf(0) }
    var golsVisitante by remember { mutableIntStateOf(0) }

    var penaltisCasa by remember { mutableIntStateOf(0) }
    var penaltisVisitante by remember { mutableIntStateOf(0) }

    var segundos by remember { mutableIntStateOf(0) }
    var cronometroAtivo by remember { mutableStateOf(false) }

    var periodo by remember { mutableStateOf("1º TEMPO") }
    var modoPenaltis by remember { mutableStateOf(false) }

    var cameraFrontal by remember { mutableStateOf(false) }

    var cameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var audioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            cameraPermission =
                permissions[Manifest.permission.CAMERA] == true ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

            audioPermission =
                permissions[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
        }

    LaunchedEffect(Unit) {
        if (!cameraPermission || !audioPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
                )
            )
        }
    }

    LaunchedEffect(cameraPermission, cameraFrontal) {
        if (cameraPermission) {
            controller.unbind()

            controller.cameraSelector =
                if (cameraFrontal) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

            controller.bindToLifecycle(lifecycleOwner)
        } else {
            controller.unbind()
        }
    }

    DisposableEffect(controller) {
        onDispose {
            controller.unbind()
        }
    }

    LaunchedEffect(cronometroAtivo, modoPenaltis) {
        while (cronometroAtivo && !modoPenaltis) {
            delay(1000)
            segundos++
        }
    }

    val minutosFormatados =
        (segundos / 60).toString().padStart(2, '0')

    val segundosFormatados =
        (segundos % 60).toString().padStart(2, '0')

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {

        // CÂMERA COMO FUNDO
        if (cameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        this.controller = controller
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ProNavy),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "CÂMERA NÃO AUTORIZADA",
                    color = ProWhite,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ProOrange
                    )
                ) {
                    Text("AUTORIZAR CÂMERA")
                }
            }
        }

        // PLACAR E CONTROLES SOBRE A CÂMERA
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {

            // PLACAR DA TRANSMISSÃO
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        ProNavy.copy(alpha = 0.94f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = partida.campeonato.ifBlank { "AMISTOSO" },
                    color = ProLightBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {

                    ColunaEquipeTransmissao(
                        nome = partida.timeCasa,
                        cor = partida.corCasa,
                        gols = golsCasa,
                        modifier = Modifier.weight(1f)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        if (modoPenaltis) {
                            Text(
                                text = "PÊNALTIS",
                                color = ProOrange,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "$penaltisCasa  -  $penaltisVisitante",
                                color = ProWhite,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Black
                            )
                        } else {
                            Text(
                                text = golsCasa.toString() +
                                    "  -  " +
                                    golsVisitante.toString(),
                                color = ProWhite,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black
                            )

                            Text(
                                text = periodo,
                                color = ProOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "$minutosFormatados:$segundosFormatados",
                                color = ProWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    ColunaEquipeTransmissao(
                        nome = partida.timeVisitante,
                        cor = partida.corVisitante,
                        gols = golsVisitante,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (modoPenaltis) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "DISPUTA DE PÊNALTIS",
                        color = ProOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // PAINEL DE COMANDOS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        ProNavy.copy(alpha = 0.96f),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if (modoPenaltis) {

                    Text(
                        text = "CONTROLE DE PÊNALTIS",
                        color = ProOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ControlePenaltis(
                            nome = partida.timeCasa,
                            quantidade = penaltisCasa,
                            cor = partida.corCasa,
                            modifier = Modifier.weight(1f),
                            onAdicionar = {
                                penaltisCasa++
                            },
                            onRemover = {
                                if (penaltisCasa > 0) penaltisCasa--
                            }
                        )

                        ControlePenaltis(
                            nome = partida.timeVisitante,
                            quantidade = penaltisVisitante,
                            cor = partida.corVisitante,
                            modifier = Modifier.weight(1f),
                            onAdicionar = {
                                penaltisVisitante++
                            },
                            onRemover = {
                                if (penaltisVisitante > 0) penaltisVisitante--
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = {
                            modoPenaltis = false
                        }
                    ) {
                        Text(
                            "VOLTAR AO JOGO",
                            color = ProLightBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }

                } else {

                    Text(
                        text = "CONTROLE DO PLACAR",
                        color = ProOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // ADICIONAR E REMOVER GOLS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControleGols(
                            nome = partida.timeCasa,
                            modifier = Modifier.weight(1f),
                            onMais = { golsCasa++ },
                            onMenos = {
                                if (golsCasa > 0) golsCasa--
                            }
                        )

                        ControleGols(
                            nome = partida.timeVisitante,
                            modifier = Modifier.weight(1f),
                            onMais = { golsVisitante++ },
                            onMenos = {
                                if (golsVisitante > 0) golsVisitante--
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // CRONÔMETRO
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                cronometroAtivo = !cronometroAtivo
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (cronometroAtivo) {
                                    Color(0xFFB83232)
                                } else {
                                    ProOrange
                                }
                            )
                        ) {
                            Text(
                                if (cronometroAtivo) "PAUSAR" else "INICIAR"
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                cronometroAtivo = false
                                segundos = 0
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ZERAR", color = ProWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // PERÍODOS
                    Text(
                        text = "PERÍODO DA PARTIDA",
                        color = ProLightBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "1º TEMPO",
                            "2º TEMPO",
                            "ACRÉSCIMOS",
                            "PRORROGAÇÃO"
                        ).forEach { opcao ->

                            Button(
                                onClick = {
                                    periodo = opcao
                                    cronometroAtivo = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor =
                                        if (periodo == opcao) {
                                            ProOrange
                                        } else {
                                            Color(0xFF405777)
                                        }
                                ),
                                contentPadding = PaddingValues(
                                    horizontal = 10.dp,
                                    vertical = 7.dp
                                )
                            ) {
                                Text(
                                    text = opcao,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // MODO PÊNALTIS
                    Button(
                        onClick = {
                            cronometroAtivo = false
                            modoPenaltis = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF7A3E91)
                        )
                    ) {
                        Text(
                            "ENTRAR NO MODO PÊNALTIS",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // CÂMERA
                    OutlinedButton(
                        onClick = {
                            cameraFrontal = !cameraFrontal
                        },
                        enabled = cameraPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (cameraFrontal) {
                                "USAR CÂMERA TRASEIRA"
                            } else {
                                "USAR CÂMERA FRONTAL"
                            },
                            color = ProWhite
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            cronometroAtivo = false
                            segundos = 0
                            golsCasa = 0
                            golsVisitante = 0
                            penaltisCasa = 0
                            penaltisVisitante = 0
                            periodo = "1º TEMPO"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "ZERAR PARTIDA",
                            color = ProLightBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = {
                            cronometroAtivo = false
                            onEncerrar()
                        }
                    ) {
                        Text(
                            "ENCERRAR PARTIDA",
                            color = Color(0xFFFF7777),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColunaEquipeTransmissao(
    nome: String,
    cor: Color,
    gols: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(cor, RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = nome,
            color = ProWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )

        Text(
            text = gols.toString(),
            color = ProLightBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ControleGols(
    nome: String,
    modifier: Modifier = Modifier,
    onMais: () -> Unit,
    onMenos: () -> Unit
) {
    Column(
        modifier = modifier
            .background(
                ProCard,
                RoundedCornerShape(10.dp)
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = nome,
            color = ProWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onMenos,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF78849C)
                )
            ) {
                Text("−", fontSize = 22.sp)
            }

            Button(
                onClick = onMais,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProOrange
                )
            ) {
                Text("+", fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun ControlePenaltis(
    nome: String,
    quantidade: Int,
    cor: Color,
    modifier: Modifier = Modifier,
    onAdicionar: () -> Unit,
    onRemover: () -> Unit
) {
    Column(
        modifier = modifier
            .background(
                ProCard,
                RoundedCornerShape(10.dp)
            )
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(cor, RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = nome,
            color = ProWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Text(
            text = quantidade.toString(),
            color = ProWhite,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onRemover,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF78849C)
                )
            ) {
                Text("−", fontSize = 22.sp)
            }

            Button(
                onClick = onAdicionar,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProOrange
                )
            ) {
                Text("+", fontSize = 22.sp)
            }
        }
    }
}
