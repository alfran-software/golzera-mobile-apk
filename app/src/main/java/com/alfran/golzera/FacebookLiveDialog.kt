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
import com.pedro.encoder.input.gl.render.filters.`object`.ImageFilterRender
import com.pedro.encoder.utils.gl.TranslateTo
import com.pedro.library.rtmp.RtmpStream
import com.pedro.library.view.OpenGlView

private val FacebookNavy = Color(0xFF1D3152)
private val FacebookOrange = Color(0xFFE86116)
private val FacebookLight = Color(0xFFBCCBD8)
private const val FACEBOOK_DEFAULT_URL = "rtmps://live-api-s.facebook.com:443/rtmp/"

/** Etapa 1: configura e guarda o destino. Não abre a câmera nem inicia a transmissão. */
@Composable
fun FacebookLiveDialog(
    initialUrl: String,
    initialKey: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var serverUrl by remember { mutableStateOf(initialUrl.ifBlank { FACEBOOK_DEFAULT_URL }) }
    var streamKey by remember { mutableStateOf(initialKey) }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FacebookNavy,
        title = {
            Column {
                Text("CONFIGURAR FACEBOOK LIVE", color = Color.White, fontSize = 19.sp)
                Text("VÍDEO VERTICAL 9:16 • 720 × 1280", color = FacebookOrange, fontSize = 11.sp)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it; error = "" },
                    label = { Text("URL do servidor RTMPS") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = streamKey,
                    onValueChange = { streamKey = it; error = "" },
                    label = { Text("Chave de transmissão") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = Color(0xFFFFB4A9), fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text("Toque em PRONTO para guardar os dados. A transmissão só começa depois, pelo botão da câmera.", color = FacebookLight, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (serverUrl.isBlank() || streamKey.isBlank()) {
                        error = "Informe a URL e a chave de transmissão."
                    } else {
                        onSave(serverUrl.trim(), streamKey.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FacebookOrange)
            ) { Text("PRONTO", color = Color.White) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("VOLTAR", color = FacebookLight) }
        }
    )
}

/** Etapa 2: executa a transmissão. O encerramento libera o encoder e devolve a câmera ao CameraX. */
@Composable
fun FacebookStreamingDialog(
    estado: EstadoPlacar,
    serverUrl: String,
    streamKey: String,
    controllerCameraLocal: androidx.camera.view.LifecycleCameraController,
    lifecycleOwner: LifecycleOwner,
    motorGravacao: MotorGravacao,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var status by remember { mutableStateOf("Preparando transmissão…") }
    var connected by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var surfaceReady by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var openGlView by remember { mutableStateOf<OpenGlView?>(null) }
    var scoreFilter by remember { mutableStateOf<ImageFilterRender?>(null) }
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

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
                mainHandler.post { connected = false; connecting = false; status = "Transmissão encerrada" }
            }
            override fun onAuthError() {
                mainHandler.post { connected = false; connecting = false; status = "Chave recusada. Confira a chave do Facebook." }
            }
            override fun onAuthSuccess() {
                mainHandler.post { status = "Autenticação aceita. Enviando vídeo…" }
            }
            override fun onNewBitrate(bitrate: Long) { }
        })
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionGranted = grants[Manifest.permission.CAMERA] == true && grants[Manifest.permission.RECORD_AUDIO] == true
        if (!permissionGranted) status = "Permita câmera e microfone para transmitir."
    }

    DisposableEffect(stream) {
        // Só toma posse da câmera depois que o usuário toca em Iniciar transmissão.
        controllerCameraLocal.unbind()
        onDispose {
            runCatching { if (stream.isStreaming) stream.stopStream() }
            runCatching { if (stream.isOnPreview) stream.stopPreview() }
            runCatching { stream.release() }
            runCatching { controllerCameraLocal.bindToLifecycle(lifecycleOwner) }
        }
    }

    fun iniciarSePronto() {
        if (started || !surfaceReady || openGlView == null) return
        if (!permissionGranted) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            return
        }
        try {
            val videoOk = stream.prepareVideo(720, 1280, 3_500_000, 30, 2, 0)
            val audioOk = stream.prepareAudio(44_100, true, 128_000)
            if (!videoOk || !audioOk) error("Este aparelho não conseguiu preparar áudio/vídeo.")
            stream.getGlInterface().setIsPortrait(true)
            val filtro = ImageFilterRender()
            filtro.setImage(motorGravacao.criarBitmapOverlay(estado, 720, 1280))
            filtro.setScale(100f, 100f)
            filtro.setPosition(TranslateTo.CENTER)
            scoreFilter = filtro
            stream.getGlInterface().setFilter(filtro)
            stream.startPreview(openGlView!!)
            val endpoint = serverUrl.trim().trimEnd('/') + "/" + streamKey.trim().trimStart('/')
            stream.startStream(endpoint)
            started = true
            connecting = true
            status = "Solicitando conexão ao Facebook…"
        } catch (e: Exception) {
            status = "Não foi possível iniciar: ${e.message ?: "erro desconhecido"}"
        }
    }

    LaunchedEffect(surfaceReady, permissionGranted) {
        if (surfaceReady && !started) iniciarSePronto()
    }
    LaunchedEffect(estado, scoreFilter) {
        scoreFilter?.let { filtro -> runCatching { filtro.setImage(motorGravacao.criarBitmapOverlay(estado, 720, 1280)) } }
    }

    AlertDialog(
        onDismissRequest = {
            if (!stream.isStreaming && !connecting) onDismiss()
        },
        containerColor = FacebookNavy,
        title = {
            Column {
                Text("FACEBOOK LIVE", color = Color.White, fontSize = 21.sp)
                Text("VÍDEO VERTICAL 9:16 • PLACAR INTEGRADO", color = FacebookOrange, fontSize = 11.sp)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.fillMaxWidth().height(280.dp).background(Color.Black, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            OpenGlView(ctx).also { view ->
                                openGlView = view
                                view.holder.addCallback(object : SurfaceHolder.Callback {
                                    override fun surfaceCreated(holder: SurfaceHolder) {
                                        surfaceReady = true
                                    }
                                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { }
                                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                                        surfaceReady = false
                                        if (stream.isOnPreview && !stream.isStreaming) runCatching { stream.stopPreview() }
                                    }
                                })
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(status, color = if (connected) Color(0xFF80E6A8) else FacebookLight, fontSize = 12.sp)
                Text("O placar completo é desenhado no vídeo enviado ao Facebook.", color = FacebookLight, fontSize = 10.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    runCatching { if (stream.isStreaming) stream.stopStream() }
                    runCatching { if (stream.isOnPreview) stream.stopPreview() }
                    connected = false
                    connecting = false
                    status = "Transmissão encerrada."
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB83232))
            ) { Text("ENCERRAR TRANSMISSÃO", color = Color.White) }
        },
        dismissButton = {
            TextButton(
                onClick = { if (!stream.isStreaming && !connecting) onDismiss() },
                enabled = !stream.isStreaming && !connecting
            ) { Text("FECHAR", color = FacebookLight) }
        }
    )
}
