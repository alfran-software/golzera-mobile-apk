
package com.alfran.golzera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.ui.platform.LocalContext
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

    var cameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var audioPermission by remember {
