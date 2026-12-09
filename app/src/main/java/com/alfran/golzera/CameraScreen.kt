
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

private val CameraNavy = Color(0xFF1D3152)
private val CameraOrange = Color(0xFFE86116)
private val CameraWhite = Color.White
private val CameraLightBlue = Color(0xFFBCCBD8)

@Composable
fun TelaCamera(
    onVoltar: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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

    var previewAtiva by remember { mutableStateOf(false) }

    var cameraFrontal by remember { mutableStateOf(false) }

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

            if (cameraPermission) {
                previewAtiva = true
            }
        }

    LaunchedEffect(previewAtiva, cameraFrontal) {
        if (previewAtiva && cameraPermission) {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CameraNavy)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "CÂMERA",
            color = CameraWhite,
            fontSize = 25.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "PRÉ-VISUALIZAÇÃO DE VÍDEO",
            color = CameraOrange,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Color.Black,
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {

            if (previewAtiva && cameraPermission) {

                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            this.controller = controller
                            scaleType =
                                PreviewView.ScaleType.FILL_CENTER
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

            } else {

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CÂMERA DESATIVADA",
                        color = CameraLightBlue,
                        fontSize = 15.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Ative a câmera para visualizar a imagem.",
                        color = CameraLightBlue,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (audioPermission) {
                "MICROFONE: PERMISSÃO CONCEDIDA"
            } else {
                "MICROFONE: AGUARDANDO PERMISSÃO"
            },
            color = CameraLightBlue,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                if (!cameraPermission || !audioPermission) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                        )
                    )
                } else {
                    previewAtiva = !previewAtiva
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (previewAtiva) {
                    Color(0xFFB83232)
                } else {
                    CameraOrange
                }
            )
        ) {
            Text(
                text = if (previewAtiva) {
                    "PARAR CÂMERA"
                } else {
                    "ATIVAR CÂMERA"
                },
                color = CameraWhite
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                cameraFrontal = !cameraFrontal
            },
            enabled = previewAtiva,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "ALTERNAR CÂMERA",
                color = CameraWhite
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(onClick = onVoltar) {
            Text(
                text = "VOLTAR",
                color = CameraLightBlue
            )
        }
    }
}
