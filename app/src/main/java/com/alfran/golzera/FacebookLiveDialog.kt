package com.alfran.golzera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.SurfaceHolder
import androidx.compose.foundation.layout.*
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

/**
 * Transmissão em segundo plano visual: NÃO é Dialog.
 * O OpenGlView ocupa a área da câmera, mas fica atrás dos controles Compose,
 * permitindo operar gols, cronômetro e demais comandos durante a live.
 */
@Composable
fun FacebookStreamingSurface(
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
                mainHandler.post { /* conexão em andamento */ }
            }
            override fun onConnectionSuccess() {
                mainHandler.post { /* transmissão conectada */ }
            }
            override fun onConnectionFailed(reason: String) {
                mainHandler.post { onDismiss() }
            }
            override fun onDisconnect() {
                mainHandler.post { /* encerrada */ }
            }
            override fun onAuthError() {
                mainHandler.post { onDismiss() }
            }
            override fun onAuthSuccess() {
                mainHandler.post { /* autenticação aceita */ }
            }
            override fun onNewBitrate(bitrate: Long) { }
        })
    }

    // A câmera local é liberada para o RootEncoder durante a live e restaurada
    // automaticamente quando o usuário encerra a transmissão.
    DisposableEffect(stream) {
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
            onDismiss()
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
            // O envio segue em segundo plano, mantendo os controles visíveis.
        } catch (e: Exception) {
            onDismiss()
        }
    }

    LaunchedEffect(surfaceReady, permissionGranted) {
        if (surfaceReady && !started) iniciarSePronto()
    }
    LaunchedEffect(estado, scoreFilter) {
        scoreFilter?.let { filtro ->
            runCatching { filtro.setImage(motorGravacao.criarBitmapOverlay(estado, 720, 1280)) }
        }
    }

    // O vídeo ocupa a área inteira, sem AlertDialog, janela ou caixa bloqueando
    // os controles. Este composable deve ser inserido ANTES dos controles na Box.
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                OpenGlView(ctx).also { view ->
                    view.isClickable = false
                    view.isFocusable = false
                    openGlView = view
                    view.holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) { surfaceReady = true }
                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { }
                        override fun surfaceDestroyed(holder: SurfaceHolder) { surfaceReady = false }
                    })
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
