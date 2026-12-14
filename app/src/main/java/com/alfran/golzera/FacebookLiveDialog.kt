package com.alfran.golzera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.SurfaceHolder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.gl.render.filters.`object`.TextFilterRender
import com.pedro.encoder.utils.gl.TranslateTo
import com.pedro.library.rtmp.RtmpStream
import com.pedro.library.view.OpenGlView

private val FacebookNavy = Color(0xFF1D3152)
private val FacebookOrange = Color(0xFFE86116)
private val FacebookLight = Color(0xFFBCCBD8)

/** Painel RTMPS do Facebook. O filtro de texto é aplicado no pipeline OpenGL,
 * portanto o placar segue gravado nos quadros enviados ao servidor. */
@Composable
fun FacebookLiveDialog(
    estado: EstadoPlacar,
    controllerCameraLocal: androidx.camera.view.LifecycleCameraController,
    lifecycleOwner: LifecycleOwner,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var serverUrl by remember { mutableStateOf("rtmps://live-api-s.facebook.com:443/rtmp/") }
    var streamKey by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Informe a chave do Facebook Live") }
    var connected by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var permissionsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var prepared by remember { mutableStateOf(false) }
    var surfaceReady by remember { mutableStateOf(false) }
    var openGlView by remember { mutableStateOf<OpenGlView?>(null) }
    var scoreFilter by remember { mutableStateOf<TextFilterRender?>(null) }

    val stream = remember {
        RtmpStream(context, object : ConnectChecker {
            override fun onConnectionStarted(url: String) {
                mainHandler.post { connecting = true; status = "Conectando ao Facebook…" }
            }
            override fun onConnectionSuccess() {
                mainHandler.post { connected = true; connecting = false; status = "TRANSMISSÃO AO VIVO" }
            }
            override fun onConnectionFailed(reason: String) {
                mainHandler.post { connected = false; connecting = false; status = "Falha na conexão: $reason" }
            }
            override fun onDisconnect() {
                mainHandler.post { connected = false; connecting = false; status = "Transmissão desconectada" }
            }
            override fun onAuthError() {
                mainHandler.post { connected = false; connecting = false; status = "Chave recusada. Confira a chave do Facebook." }
            }
            override fun onAuthSuccess() {
                mainHandler.post { status = "Autenticação aceita. Iniciando vídeo…" }
            }
            override fun onNewBitrate(bitrate: Long) { }
        })
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionsGranted = grants[Manifest.permission.CAMERA] == true &&
            grants[Manifest.permission.RECORD_AUDIO] == true
        status = if (permissionsGranted) "Permissões concedidas" else "Permita câmera e microfone para transmitir"
    }

    DisposableEffect(stream) {
        // Libera a câmera CameraX antes de abrir a câmera Camera2 do RootEncoder.
        controllerCameraLocal.unbind()
        onDispose {
            runCatching { if (stream.isStreaming) stream.stopStream() }
            runCatching { if (stream.isOnPreview) stream.stopPreview() }
            runCatching { stream.release() }
            // Devolve a câmera ao placar/gravação local quando o painel fecha.
            runCatching { controllerCameraLocal.bindToLifecycle(lifecycleOwner) }
        }
    }

    val textoPlacar = remember(estado) {
        val casa = estado.timeCasa.ifBlank { "CASA" }.take(14)
        val visitante = estado.timeVisitante.ifBlank { "VISITANTE" }.take(14)
        val relogio = if (estado.modoPenaltis) "PÊNALTIS" else "${estado.periodo} ${estado.tempoFormatado}"
        "${estado.campeonato.ifBlank { "GOLZERA" }.take(24)}   $casa ${estado.golsCasa} × ${estado.golsVisitante} $visitante   $relogio"
    }

    LaunchedEffect(textoPlacar, scoreFilter) {
        scoreFilter?.setText(textoPlacar, 26f, android.graphics.Color.WHITE)
    }

    AlertDialog(
        onDismissRequest = { if (!stream.isStreaming && !connecting) onDismiss() },
        containerColor = FacebookNavy,
        title = {
            Column {
                Text("FACEBOOK LIVE", color = Color.White, fontSize = 21.sp)
                Text("VÍDEO VERTICAL 9:16 • 720 × 1280", color = FacebookOrange, fontSize = 11.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                        .background(Color.Black, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            OpenGlView(ctx).also { view ->
                                openGlView = view
                                view.holder.addCallback(object : SurfaceHolder.Callback {
                                    override fun surfaceCreated(holder: SurfaceHolder) {
                                        surfaceReady = true
                                        if (prepared && !stream.isOnPreview) {
                                            runCatching { stream.startPreview(view) }
                                                .onFailure { status = "Erro ao abrir câmera: ${it.message}" }
                                        }
                                    }
                                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                                        if (prepared) {
                                            runCatching { stream.getGlInterface().setPreviewResolution(width, height) }
                                        }
                                    }
                                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                                        surfaceReady = false
                                        if (stream.isOnPreview && !stream.isStreaming) {
                                            runCatching { stream.stopPreview() }
                                        }
                                    }
                                })
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(280.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(status, color = if (connected) Color(0xFF80E6A8) else FacebookLight, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("URL do servidor RTMPS") },
                    singleLine = true,
                    enabled = !connected && !connecting,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = streamKey,
                    onValueChange = { streamKey = it },
                    label = { Text("Chave de transmissão") },
                    singleLine = true,
                    enabled = !connected && !connecting,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "O placar acima é inserido no vídeo enviado ao Facebook. A chave não é enviada para fora do aparelho pelo GOLZERA.",
                    color = FacebookLight,
                    fontSize = 10.sp
                )
            }
        },
        confirmButton = {
            if (!connected && !connecting) {
                Button(
                    onClick = {
                        if (!permissionsGranted) {
                            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                        } else if (serverUrl.isBlank() || streamKey.isBlank()) {
                            status = "Preencha a URL e a chave do Facebook Live Producer"
                        } else {
                            try {
                                if (!prepared) {
                                    val videoOk = stream.prepareVideo(720, 1280, 3_500_000, 30, 2, 0)
                                    val audioOk = stream.prepareAudio(44_100, true, 128_000)
                                    if (!videoOk || !audioOk) throw IllegalStateException("Não foi possível preparar áudio/vídeo neste aparelho")
                                    val filtro = TextFilterRender().apply {
                                        setText(textoPlacar, 26f, android.graphics.Color.WHITE)
                                        setScale(96f, 18f)
                                        setPosition(TranslateTo.TOP)
                                    }
                                    scoreFilter = filtro
                                    stream.getGlInterface().setIsPortrait(true)
                                    stream.getGlInterface().setFilter(filtro)
                                    prepared = true
                                }
                                if (surfaceReady && openGlView != null && !stream.isOnPreview) {
                                    stream.startPreview(openGlView!!)
                                }
                                val endpoint = serverUrl.trim().trimEnd('/') + "/" + streamKey.trim()
                                stream.startStream(endpoint)
                                connecting = true
                                status = "Solicitando conexão ao Facebook…"
                            } catch (error: Exception) {
                                connecting = false
                                status = "Não foi possível iniciar: ${error.message ?: "erro desconhecido"}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FacebookOrange)
                ) { Text("INICIAR TRANSMISSÃO", color = Color.White) }
            } else {
                Button(
                    onClick = {
                        runCatching { if (stream.isStreaming) stream.stopStream() }
                        connected = false
                        connecting = false
                        status = "Parando transmissão…"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB83232))
                ) { Text("PARAR TRANSMISSÃO", color = Color.White) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (stream.isStreaming) stream.stopStream()
                    onDismiss()
                },
                enabled = !stream.isStreaming && !connecting
            ) { Text("VOLTAR", color = FacebookLight) }
        }
    )
}
