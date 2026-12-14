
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val ProNavy = Color(0xFF1D3152)
private val ProOrange = Color(0xFFE86116)
private val ProWhite = Color.White
private val ProLightBlue = Color(0xFFBCCBD8)
private val ProCard = Color(0xE62B4568)
private val PenaltyGreen = Color(0xFF20C66B)
private val PenaltyRed = Color(0xFFE04444)
private val PenaltyGray = Color(0xFF78849C)

@Composable
fun TelaPlacar(
    partida: PartidaConfig,
    onEncerrar: () -> Unit,
    onEstadoPlacarAtualizado: (EstadoPlacar) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val margemSuperiorPreviewPx = WindowInsets.statusBars.getTop(density) + with(density) { 8.dp.toPx() }

    var golsCasa by remember { mutableIntStateOf(0) }
    var golsVisitante by remember { mutableIntStateOf(0) }

    // Cada item: true = gol, false = cobrança perdida
    val penaltisCasa = remember { mutableStateListOf<Boolean>() }
    val penaltisVisitante = remember { mutableStateListOf<Boolean>() }

    var segundos by remember { mutableIntStateOf(0) }
    var cronometroAtivo by remember { mutableStateOf(false) }

    var periodo by remember { mutableStateOf("1º TEMPO") }
    var modoPenaltis by remember { mutableStateOf(false) }

    var cameraFrontal by remember { mutableStateOf(false) }

    // Posição e tamanho do placar
    var deslocamentoX by remember { mutableFloatStateOf(0f) }
    var deslocamentoY by remember { mutableFloatStateOf(0f) }
    var tamanhoPlacar by remember { mutableFloatStateOf(1f) }
    var controlesExpandidos by remember { mutableStateOf(false) }
    var controlesOcultos by remember { mutableStateOf(false) }
    var transparenciaPainel by remember { mutableFloatStateOf(0.97f) }

    var gravando by remember { mutableStateOf(false) }
    var mensagemGravacao by remember { mutableStateOf("") }
    var mostrarFacebookLive by remember { mutableStateOf(false) }
    var mostrarFacebookStreaming by remember { mutableStateOf(false) }
    val preferenciasFacebook = remember { context.getSharedPreferences("facebook_live", android.content.Context.MODE_PRIVATE) }
    var facebookUrl by remember { mutableStateOf(preferenciasFacebook.getString("url", "rtmps://live-api-s.facebook.com:443/rtmp/") ?: "rtmps://live-api-s.facebook.com:443/rtmp/") }
    var facebookKey by remember { mutableStateOf(preferenciasFacebook.getString("key", "") ?: "") }
    var facebookConfigurado by remember { mutableStateOf(facebookKey.isNotBlank()) }
    var transmitindoFacebook by remember { mutableStateOf(false) }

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

    val motorGravacao = remember(controller) {
        MotorGravacao(context, controller)
    }

    DisposableEffect(motorGravacao) {
        onDispose {
            motorGravacao.close()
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

    // Cronômetro
    LaunchedEffect(cronometroAtivo, modoPenaltis) {
        while (cronometroAtivo && !modoPenaltis) {
            delay(1000)
            segundos++
        }
    }

    // Quando as duas equipes completarem cinco cobranças,
    // mantém o resultado na tela por um instante e inicia novo ciclo.
    LaunchedEffect(penaltisCasa.size, penaltisVisitante.size) {
        if (
            penaltisCasa.size == 5 &&
            penaltisVisitante.size == 5
        ) {
            delay(1800)
            penaltisCasa.clear()
            penaltisVisitante.clear()
        }
    }

    val minutosFormatados =
        (segundos / 60).toString().padStart(2, '0')

    val segundosFormatados =
        (segundos % 60).toString().padStart(2, '0')

    // ENVIA O ESTADO ATUAL DO PLACAR PARA O RENDERIZADOR.
    // O painel de controles não faz parte desses dados.
    val estadoPlacarAtual = EstadoPlacar(
        campeonato = partida.campeonato,
        timeCasa = partida.timeCasa,
        timeVisitante = partida.timeVisitante,
        corCasa = partida.corCasa,
        corVisitante = partida.corVisitante,
        golsCasa = golsCasa,
        golsVisitante = golsVisitante,
        periodo = periodo,
        segundos = segundos,
        modoPenaltis = modoPenaltis,
        penaltisCasa = penaltisCasa.toList(),
        penaltisVisitante = penaltisVisitante.toList(),
        deslocamentoX = deslocamentoX,
        deslocamentoY = deslocamentoY,
        tamanhoPlacar = tamanhoPlacar,
        transparencia = 0.95f
    )

    SideEffect {
        onEstadoPlacarAtualizado(estadoPlacarAtual)
        motorGravacao.atualizarEstado(estadoPlacarAtual)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {

        // CÂMERA
        if (cameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        this.controller = controller
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { tamanho ->
                        motorGravacao.atualizarTamanhoPreview(
                            largura = tamanho.width,
                            altura = tamanho.height,
                            margemSuperiorPx = margemSuperiorPreviewPx
                        )
                    }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ProNavy),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "CÂMERA NÃO AUTORIZADA",
                        color = ProWhite,
                        fontWeight = FontWeight.Bold
                    )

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
        }

        // SUPERFÍCIE DA TRANSMISSÃO: vídeo fica atrás dos controles.
        if (mostrarFacebookStreaming) {
            FacebookStreamingSurface(
                estado = estadoPlacarAtual,
                serverUrl = facebookUrl,
                streamKey = facebookKey,
                controllerCameraLocal = controller,
                lifecycleOwner = lifecycleOwner,
                motorGravacao = motorGravacao,
                onDismiss = {
                    mostrarFacebookStreaming = false
                    transmitindoFacebook = false
                    facebookConfigurado = false
                    facebookKey = ""
                    preferenciasFacebook.edit().remove("key").apply()
                }
            )
        }

        // ÁREA DE PRODUÇÃO
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {

        // PLACAR ARRASTÁVEL
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset {
                            IntOffset(
                                deslocamentoX.roundToInt(),
                                deslocamentoY.roundToInt()
                            )
                        }
                        .graphicsLayer {
                            scaleX = tamanhoPlacar
                            scaleY = tamanhoPlacar
                            // O OverlayEffect é aplicado somente ao vídeo gravado.
                            // A camada Compose precisa continuar visível no celular
                            // para que o operador veja e mova o placar durante a gravação.
                            // Ela não é capturada pelo VideoCapture.
                            alpha = 1f
                        }
                        .pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    deslocamentoX += dragAmount.x
                                    deslocamentoY += dragAmount.y
                                }
                            )
                        }
                        .background(
                            ProNavy.copy(alpha = 0.95f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        modifier = Modifier.widthIn(min = 280.dp),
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
                            Text(
                                text = "$golsCasa  -  $golsVisitante",
                                color = ProWhite,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black
                            )

                            Text(
                                text = if (modoPenaltis) {
                                    "DISPUTA DE PÊNALTIS"
                                } else {
                                    periodo
                                },
                                color = ProOrange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            if (!modoPenaltis) {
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

                    // BOLINHAS DA DISPUTA
                    if (modoPenaltis) {
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BolinhasPenaltis(penaltisCasa)

                            BolinhasPenaltis(penaltisVisitante)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // PAINEL DE CONTROLES — pode ser totalmente ocultado durante a transmissão.
            if (!controlesOcultos) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            ProNavy.copy(alpha = transparenciaPainel),
                            RoundedCornerShape(14.dp)
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Alça para expandir/recolher e comando para ocultar todo o painel.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = { controlesExpandidos = !controlesExpandidos },
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .pointerInput(Unit) {
                                    var deslocamento = 0f
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { _, dragAmount ->
                                            deslocamento += dragAmount
                                        },
                                        onDragEnd = {
                                            if (deslocamento < -25f) controlesExpandidos = true
                                            if (deslocamento > 25f) controlesExpandidos = false
                                            deslocamento = 0f
                                        }
                                    )
                                },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            Text(
                                if (controlesExpandidos) "⌄ RECOLHER" else "⌃ MAIS CONTROLES",
                                color = ProLightBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { controlesOcultos = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text(
                                "✕ OCULTAR",
                                color = Color(0xFFFFB4A9),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(
                            onClick = {
                                when {
                                    transmitindoFacebook -> {
                                        mostrarFacebookStreaming = false
                                        transmitindoFacebook = false
                                        facebookConfigurado = false
                                        facebookKey = ""
                                        preferenciasFacebook.edit().remove("key").apply()
                                    }
                                    facebookConfigurado -> {
                                        transmitindoFacebook = true
                                        mostrarFacebookStreaming = true
                                    }
                                    else -> mostrarFacebookLive = true
                                }
                            },
                            enabled = cameraPermission && audioPermission && !gravando,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (transmitindoFacebook) Color(0xFFB83232) else Color(0xFF1877F2)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                when {
                                    transmitindoFacebook -> "ENCERRAR TRANSMISSÃO"
                                    facebookConfigurado -> "INICIAR TRANSMISSÃO"
                                    else -> "TRANSMITIR AO VIVO NO FACEBOOK"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(
                            onClick = {
                                if (gravando) {
                                    motorGravacao.parar()
                                } else if (cameraPermission && audioPermission) {
                                    mensagemGravacao = "Preparando gravação..."
                                    motorGravacao.iniciar(
                                        aoIniciar = {
                                            gravando = true
                                            mensagemGravacao = "GRAVANDO VÍDEO"
                                        },
                                        aoFinalizar = { resultado ->
                                            gravando = false
                                            mensagemGravacao = if (resultado != null) {
                                                "Vídeo salvo em Filmes/GOLZERA"
                                            } else {
                                                "Não foi possível salvar o vídeo."
                                            }
                                        }
                                    )
                                } else {
                                    mensagemGravacao =
                                        "Autorize câmera e microfone para gravar."
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO
                                        )
                                    )
                                }
                            },
                            enabled = cameraPermission && (audioPermission || gravando),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (gravando) {
                                    Color(0xFFB83232)
                                } else {
                                    Color(0xFF16834A)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (gravando) "■ PARAR GRAVAÇÃO" else "● INICIAR GRAVAÇÃO",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (mensagemGravacao.isNotBlank()) {
                        Text(
                            mensagemGravacao,
                            color = if (gravando) Color(0xFF80E6A8) else ProLightBlue,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (modoPenaltis) {
                        Text(
                            "DISPUTA DE PÊNALTIS",
                            color = ProOrange,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Registre cada cobrança como gol ou perdida.",
                            color = ProLightBlue,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ControleCobrancas(
                                nome = partida.timeCasa,
                                quantidade = penaltisCasa.size,
                                modifier = Modifier.weight(1f),
                                onGol = { registrarPenalti(penaltisCasa, true) },
                                onPerdeu = { registrarPenalti(penaltisCasa, false) },
                                onDesfazer = {
                                    if (penaltisCasa.isNotEmpty()) {
                                        penaltisCasa.removeAt(penaltisCasa.lastIndex)
                                    }
                                }
                            )
                            ControleCobrancas(
                                nome = partida.timeVisitante,
                                quantidade = penaltisVisitante.size,
                                modifier = Modifier.weight(1f),
                                onGol = { registrarPenalti(penaltisVisitante, true) },
                                onPerdeu = { registrarPenalti(penaltisVisitante, false) },
                                onDesfazer = {
                                    if (penaltisVisitante.isNotEmpty()) {
                                        penaltisVisitante.removeAt(penaltisVisitante.lastIndex)
                                    }
                                }
                            )
                        }
                        TextButton(onClick = { modoPenaltis = false }) {
                            Text(
                                "VOLTAR AO JOGO",
                                color = ProLightBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            "CONTROLE DO PLACAR",
                            color = ProOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // CONTROLES PRINCIPAIS: gols, cronômetro e zerar placar.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ControleGols(
                                nome = partida.timeCasa,
                                modifier = Modifier.weight(1f),
                                onMais = { golsCasa++ },
                                onMenos = { if (golsCasa > 0) golsCasa-- }
                            )
                            ControleGols(
                                nome = partida.timeVisitante,
                                modifier = Modifier.weight(1f),
                                onMais = { golsVisitante++ },
                                onMenos = { if (golsVisitante > 0) golsVisitante-- }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { cronometroAtivo = !cronometroAtivo },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (cronometroAtivo) {
                                        Color(0xFFB83232)
                                    } else {
                                        ProOrange
                                    }
                                )
                            ) {
                                Text(if (cronometroAtivo) "PAUSAR" else "INICIAR")
                            }
                            OutlinedButton(
                                onClick = {
                                    golsCasa = 0
                                    golsVisitante = 0
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ZERAR PLACAR", color = ProWhite)
                            }
                        }

                        Button(
                            onClick = {
                                cronometroAtivo = false
                                modoPenaltis = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF7A3E91)
                            )
                        ) {
                            Text(
                                "INICIAR DISPUTA DE PÊNALTIS",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // DEMAIS OPÇÕES: só aparecem quando o painel é expandido.
                        if (controlesExpandidos) {
                            HorizontalDivider(
                                color = ProLightBlue.copy(alpha = 0.3f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "TRANSPARÊNCIA DO PAINEL",
                                    color = ProLightBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${(transparenciaPainel * 100).roundToInt()}%",
                                    color = ProWhite,
                                    fontSize = 11.sp
                                )
                            }
                            Slider(
                                value = transparenciaPainel,
                                onValueChange = { transparenciaPainel = it },
                                valueRange = 0.15f..1f,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        cronometroAtivo = false
                                        segundos = 0
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ZERAR TEMPO", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        periodo = "1º TEMPO"
                                        cronometroAtivo = false
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("1º TEMPO", color = ProWhite, fontSize = 11.sp)
                                }
                            }

                            Text(
                                "PERÍODO DA PARTIDA",
                                color = ProLightBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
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
                                    OutlinedButton(
                                        onClick = {
                                            periodo = opcao
                                            cronometroAtivo = false
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = 9.dp,
                                            vertical = 5.dp
                                        )
                                    ) {
                                        Text(
                                            opcao,
                                            color = if (periodo == opcao) ProOrange else ProWhite,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "TAMANHO DO PLACAR",
                                color = ProLightBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = {
                                        tamanhoPlacar =
                                            (tamanhoPlacar - 0.1f).coerceAtLeast(0.6f)
                                    }
                                ) {
                                    Text("−", color = ProWhite, fontSize = 20.sp)
                                }
                                Text(
                                    "${(tamanhoPlacar * 100).roundToInt()}%",
                                    color = ProWhite,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = {
                                        tamanhoPlacar =
                                            (tamanhoPlacar + 0.1f).coerceAtMost(1.8f)
                                    }
                                ) {
                                    Text("+", color = ProWhite, fontSize = 20.sp)
                                }
                            }
                            Text(
                                "Para mover, pressione e segure o placar.",
                                color = ProLightBlue,
                                fontSize = 9.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { cameraFrontal = !cameraFrontal },
                                enabled = cameraPermission && !gravando,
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

                            OutlinedButton(
                                onClick = {
                                    cronometroAtivo = false
                                    segundos = 0
                                    golsCasa = 0
                                    golsVisitante = 0
                                    penaltisCasa.clear()
                                    penaltisVisitante.clear()
                                    periodo = "1º TEMPO"
                                    modoPenaltis = false
                                    tamanhoPlacar = 1f
                                    deslocamentoX = 0f
                                    deslocamentoY = 0f
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("ZERAR PARTIDA COMPLETA", color = ProLightBlue)
                            }

                            TextButton(
                                onClick = {
                                    cronometroAtivo = false
                                    if (gravando) motorGravacao.parar()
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
            } else {
                Column(
                    modifier = Modifier.align(Alignment.End),
                    horizontalAlignment = Alignment.End
                ) {
                    if (gravando) {
                        Button(
                            onClick = { motorGravacao.parar() },
                            modifier = Modifier.padding(6.dp).height(38.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB83232)
                            )
                        ) {
                            Text("■ PARAR GRAVAÇÃO", fontSize = 10.sp)
                        }
                    }

                    Button(
                        onClick = { controlesOcultos = false },
                        modifier = Modifier
                            .padding(6.dp)
                            .height(38.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ProNavy.copy(alpha = 0.72f)
                        )
                    ) {
                        Text(
                            "☰ CONTROLES",
                            color = ProWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (mostrarFacebookLive) {
        FacebookLiveDialog(
            initialUrl = facebookUrl,
            initialKey = facebookKey,
            onSave = { url, key ->
                facebookUrl = url
                facebookKey = key
                facebookConfigurado = true
                preferenciasFacebook.edit().putString("url", url).putString("key", key).apply()
                mostrarFacebookLive = false
            },
            onDismiss = { mostrarFacebookLive = false }
        )
    }

}

private fun registrarPenalti(
    lista: SnapshotStateList<Boolean>,
    convertido: Boolean
) {
    if (lista.size < 5) {
        lista.add(convertido)
    }
}

@Composable
private fun BolinhasPenaltis(
    cobrancas: List<Boolean>
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { indice ->
            val cor = when {
                indice >= cobrancas.size -> PenaltyGray
                cobrancas[indice] -> PenaltyGreen
                else -> PenaltyRed
            }

            Box(
                modifier = Modifier
                    .size(13.dp)
                    .background(cor, CircleShape)
            )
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
            .background(ProCard, RoundedCornerShape(10.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            nome,
            color = ProWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(5.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
private fun ControleCobrancas(
    nome: String,
    quantidade: Int,
    modifier: Modifier = Modifier,
    onGol: () -> Unit,
    onPerdeu: () -> Unit,
    onDesfazer: () -> Unit
) {
    Column(
        modifier = modifier
            .background(ProCard, RoundedCornerShape(10.dp))
            .padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            nome,
            color = ProWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Text(
            "$quantidade / 5 cobranças",
            color = ProLightBlue,
            fontSize = 10.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onGol,
            enabled = quantidade < 5,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PenaltyGreen
            )
        ) {
            Text("GOL", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onPerdeu,
            enabled = quantidade < 5,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PenaltyRed
            )
        ) {
            Text("PERDEU", fontWeight = FontWeight.Bold)
        }

        TextButton(
            onClick = onDesfazer,
            enabled = quantidade > 0
        ) {
            Text(
                "DESFAZER",
                color = ProLightBlue,
                fontSize = 10.sp
            )
        }
    }
}
