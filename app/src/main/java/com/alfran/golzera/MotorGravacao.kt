package com.alfran.golzera

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Log
import androidx.camera.core.CameraEffect
import androidx.camera.effects.OverlayEffect
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.video.AudioConfig
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

/**
 * Motor de gravação do GOLZERA.
 *
 * O efeito é aplicado somente ao VIDEO_CAPTURE. Assim, o placar é
 * incorporado ao MP4, enquanto os controles Compose continuam fora do vídeo.
 */
class MotorGravacao(
    private val context: Context,
    private val controller: LifecycleCameraController
) : AutoCloseable {

    private val estadoAtual = AtomicReference(EstadoPlacar())
    private val overlayAtivo = AtomicBoolean(false)
    private val handlerThread = HandlerThread("GolzeraOverlay").apply { start() }
    private val handler = Handler(handlerThread.looper)

    private var recording: Recording? = null

    private val overlayEffect = OverlayEffect(
        CameraEffect.PREVIEW or CameraEffect.VIDEO_CAPTURE,
        0,
        handler
    ) { erro ->
        Log.e("GOLZERA", "Erro no efeito de vídeo", erro)
    }

    init {
        overlayEffect.setOnDrawListener { frame ->
            if (overlayAtivo.get()) {
                desenharPlacar(
                    frame.overlayCanvas,
                    frame.size.width,
                    frame.size.height
                )
            }
            true
        }

        // O mesmo quadro processado atende ao preview e ao vídeo.
        // Fora da gravação, o efeito fica visualmente transparente.
        controller.setEffects(setOf(overlayEffect))
    }

    fun atualizarEstado(estado: EstadoPlacar) {
        estadoAtual.set(estado)
    }

    fun estaGravando(): Boolean = recording != null

    fun iniciar(
        aoIniciar: () -> Unit,
        aoFinalizar: (String?) -> Unit
    ) {
        if (recording != null) return

        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            aoFinalizar("Permissão de armazenamento necessária para salvar o vídeo.")
            return
        }
