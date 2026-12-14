package com.alfran.golzera

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Log
import androidx.camera.core.CameraEffect
import androidx.camera.effects.Frame
import androidx.camera.effects.OverlayEffect
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.video.AudioConfig
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.max

/** Grava a câmera com o placar desenhado no próprio quadro do vídeo. */
class MotorGravacao(
    private val context: Context,
    private val controller: LifecycleCameraController
) : AutoCloseable {

    private data class PreviewGeometry(
        val width: Int = 0,
        val height: Int = 0,
        val topInsetPx: Float = 0f
    )

    private val estadoAtual = AtomicReference(EstadoPlacar())
    private val geometriaPreview = AtomicReference(PreviewGeometry())
    private val overlayAtivo = AtomicBoolean(false)
    private val gravacaoAtiva = AtomicBoolean(false)

    private val thread = HandlerThread("GolzeraOverlay").apply { start() }
    private val handler = Handler(thread.looper)

    @Volatile
    private var recording: Recording? = null

    // O efeito atua somente no vídeo gravado. A interface Compose continua
    // mostrando seu próprio placar, sem duplicá-lo na pré-visualização.
    private val overlayEffect = OverlayEffect(
        CameraEffect.VIDEO_CAPTURE,
        0,
        handler
    ) { erro ->
        Log.e(TAG, "Falha no efeito de sobreposição", erro)
    }

    init {
        overlayEffect.setOnDrawListener { frame ->
            if (overlayAtivo.get()) {
                desenharPlacar(frame, estadoAtual.get())
            }
            true
        }
    }

    fun atualizarEstado(estado: EstadoPlacar) {
        estadoAtual.set(estado)
    }

    /** Dimensões reais do PreviewView, em pixels da tela. */
    fun atualizarTamanhoPreview(largura: Int, altura: Int, margemSuperiorPx: Float) {
        geometriaPreview.set(
            PreviewGeometry(
                width = largura.coerceAtLeast(1),
                height = altura.coerceAtLeast(1),
                topInsetPx = margemSuperiorPx.coerceAtLeast(0f)
            )
        )
    }

    fun estaGravando(): Boolean = gravacaoAtiva.get()

    /**
     * Gera a textura do placar para RTMP usando o MESMO desenho e a mesma
     * geometria do OverlayEffect usado na gravação local.
     */
    fun criarBitmapOverlay(estado: EstadoPlacar, videoLargura: Int, videoAltura: Int): android.graphics.Bitmap {
        val bitmap = android.graphics.Bitmap.createBitmap(
            videoLargura.coerceAtLeast(1),
            videoAltura.coerceAtLeast(1),
            android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bitmap)
        val preview = geometriaPreview.get()
        val previewLargura = preview.width.takeIf { it > 0 }
            ?: context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
        val previewAltura = preview.height.takeIf { it > 0 }
            ?: context.resources.displayMetrics.heightPixels.coerceAtLeast(1)
        val pixelsTelaPorPixelVideo = max(
            previewLargura / videoLargura.toFloat(),
            previewAltura / videoAltura.toFloat()
        ).coerceAtLeast(0.0001f)
        val densidade = context.resources.displayMetrics.density
        val escalaPlacar = estado.tamanhoPlacar.coerceIn(0.5f, 2f)
        val largura = 310f * densidade * escalaPlacar / pixelsTelaPorPixelVideo
        val altura = 104f * densidade * escalaPlacar / pixelsTelaPorPixelVideo
        val centroX = videoLargura / 2f + estado.deslocamentoX / pixelsTelaPorPixelVideo
        val topoNaTela = preview.topInsetPx + 8f * densidade + estado.deslocamentoY
        val centroYNaTela = topoNaTela + (104f * densidade * escalaPlacar) / 2f
        val centroY = videoAltura / 2f +
            (centroYNaTela - previewAltura / 2f) / pixelsTelaPorPixelVideo

        desenharPlacarNoCanvas(
            canvas = canvas,
            centroX = centroX,
            centroY = centroY,
            largura = largura,
            altura = altura,
            estado = estado,
            escala = densidade * escalaPlacar / pixelsTelaPorPixelVideo
        )
        return bitmap
    }

    fun iniciar(
        aoIniciar: () -> Unit,
        aoFinalizar: (String?) -> Unit
    ) {
        if (gravacaoAtiva.get() || recording != null) return

        try {
            val nomeArquivo = "GOLZERA_" +
                SimpleDateFormat("yyyyMMdd_HHmmss", Locale("pt", "BR"))
                    .format(Date()) + ".mp4"

            val valores = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, nomeArquivo)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/GOLZERA"
                )
            }

            val opcoes = MediaStoreOutputOptions.Builder(
                context.contentResolver,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            ).setContentValues(valores).build()

            controller.setEnabledUseCases(
                CameraController.IMAGE_CAPTURE or CameraController.VIDEO_CAPTURE
            )
            controller.setEffects(setOf(overlayEffect))
            overlayAtivo.set(true)

            recording = controller.startRecording(
                opcoes,
                AudioConfig.create(true),
                ContextCompat.getMainExecutor(context)
            ) { evento ->
                when (evento) {
                    is VideoRecordEvent.Start -> {
                        gravacaoAtiva.set(true)
                        aoIniciar()
                    }

                    is VideoRecordEvent.Finalize -> {
                        gravacaoAtiva.set(false)
                        overlayAtivo.set(false)
                        recording = null

                        runCatching {
                            controller.setEffects(emptySet())
                            controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                        }

                        val resultado = if (
                            evento.error == VideoRecordEvent.Finalize.ERROR_NONE
                        ) {
                            evento.outputResults.outputUri.toString()
                        } else {
                            Log.e(
                                TAG,
                                "Erro ao finalizar gravação: ${evento.error}",
                                evento.cause
                            )
                            null
                        }
                        aoFinalizar(resultado)
                    }
                }
            }
        } catch (erro: Exception) {
            overlayAtivo.set(false)
            gravacaoAtiva.set(false)
            recording = null
            runCatching {
                controller.setEffects(emptySet())
                controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            }
            Log.e(TAG, "Não foi possível iniciar a gravação", erro)
            aoFinalizar(erro.message ?: "Não foi possível iniciar a gravação.")
        }
    }

    fun parar() {
        recording?.stop()
    }

    /**
     * O Canvas do OverlayEffect está nas coordenadas do buffer da câmera,
     * antes da rotação final. Primeiro convertemos para coordenadas do vídeo
     * já orientado e depois aplicamos a transformação inversa no Canvas.
     */
    private fun desenharPlacar(frame: Frame, estado: EstadoPlacar) {
        val canvas = frame.overlayCanvas
        val crop = frame.cropRect
        val rotation = ((frame.rotationDegrees % 360) + 360) % 360

        if (crop.width() <= 0 || crop.height() <= 0) return
        if (rotation !in listOf(0, 90, 180, 270)) return

        val videoLargura = if (rotation == 90 || rotation == 270) {
            crop.height().toFloat()
        } else {
            crop.width().toFloat()
        }
        val videoAltura = if (rotation == 90 || rotation == 270) {
            crop.width().toFloat()
        } else {
            crop.height().toFloat()
        }

        val preview = geometriaPreview.get()
        val previewLargura = preview.width.takeIf { it > 0 }
            ?: context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
        val previewAltura = preview.height.takeIf { it > 0 }
            ?: context.resources.displayMetrics.heightPixels.coerceAtLeast(1)

        // PreviewView usa FILL_CENTER: escala uniforme e recorta o excedente.
        // Este fator converte pixels do vídeo para pixels vistos na tela.
        val pixelsTelaPorPixelVideo = max(
            previewLargura / videoLargura,
            previewAltura / videoAltura
        ).coerceAtLeast(0.0001f)

        val densidade = context.resources.displayMetrics.density
        val escalaPlacar = estado.tamanhoPlacar.coerceIn(0.5f, 2f)
        val larguraPlacar = 310f * densidade * escalaPlacar / pixelsTelaPorPixelVideo
        val alturaPlacar = 104f * densidade * escalaPlacar / pixelsTelaPorPixelVideo

        val centroX = videoLargura / 2f +
            estado.deslocamentoX / pixelsTelaPorPixelVideo

        val topoNaTela = preview.topInsetPx + 8f * densidade + estado.deslocamentoY
        val centroYNaTela = topoNaTela + (104f * densidade * escalaPlacar) / 2f
        val centroY = videoAltura / 2f +
            (centroYNaTela - previewAltura / 2f) / pixelsTelaPorPixelVideo

        canvas.save()
        try {
            // Mapeia as coordenadas do vídeo orientado para o buffer original.
            when (rotation) {
                0 -> canvas.translate(crop.left.toFloat(), crop.top.toFloat())
                90 -> {
                    canvas.translate(
                        crop.left.toFloat(),
                        (crop.top + crop.height()).toFloat()
                    )
                    canvas.rotate(-90f)
                }
                180 -> {
                    canvas.translate(
                        (crop.left + crop.width()).toFloat(),
                        (crop.top + crop.height()).toFloat()
                    )
                    canvas.rotate(180f)
                }
                270 -> {
                    canvas.translate(
                        (crop.left + crop.width()).toFloat(),
                        crop.top.toFloat()
                    )
                    canvas.rotate(90f)
                }
            }

            desenharPlacarNoCanvas(
                canvas = canvas,
                centroX = centroX,
                centroY = centroY,
                largura = larguraPlacar,
                altura = alturaPlacar,
                estado = estado,
                escala = densidade * escalaPlacar / pixelsTelaPorPixelVideo
            )
        } finally {
            canvas.restore()
        }
    }

    private fun desenharPlacarNoCanvas(
        canvas: Canvas,
        centroX: Float,
        centroY: Float,
        largura: Float,
        altura: Float,
        estado: EstadoPlacar,
        escala: Float
    ) {
        val esquerda = centroX - largura / 2f
        val topo = centroY - altura / 2f

        val fundo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(
                (estado.transparencia.coerceIn(0f, 1f) * 242).toInt(),
                29, 49, 82
            )
            style = Paint.Style.FILL
        }

        canvas.drawRoundRect(
            RectF(esquerda, topo, esquerda + largura, topo + altura),
            12f * escala,
            12f * escala,
            fundo
        )

        val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(
                "sans-serif",
                android.graphics.Typeface.BOLD
            )
        }

        texto.color = android.graphics.Color.rgb(188, 203, 216)
        texto.textSize = 10f * escala
        canvas.drawText(
            estado.campeonato.ifBlank { "AMISTOSO" }.uppercase().take(40),
            centroX,
            topo + 20f * escala,
            texto
        )

        val linhaEquipes = topo + 53f * escala
        val margemEquipe = 75f * escala
        val xCasa = esquerda + margemEquipe
        val xVisitante = esquerda + largura - margemEquipe

        texto.textSize = 12f * escala
        texto.color = estado.corCasa.toArgb()
        canvas.drawText(estado.timeCasa.ifBlank { "EQUIPE CASA" }.take(18), xCasa, linhaEquipes, texto)

        texto.color = estado.corVisitante.toArgb()
        canvas.drawText(estado.timeVisitante.ifBlank { "EQUIPE VISITANTE" }.take(18), xVisitante, linhaEquipes, texto)

        texto.color = android.graphics.Color.WHITE
        texto.textSize = 30f * escala
        texto.typeface = android.graphics.Typeface.create(
            "sans-serif-black",
            android.graphics.Typeface.BOLD
        )
        canvas.drawText(
            "${estado.golsCasa} - ${estado.golsVisitante}",
            centroX,
            topo + 57f * escala,
            texto
        )

        texto.color = android.graphics.Color.rgb(232, 97, 22)
        texto.textSize = 10f * escala
        texto.typeface = android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText(
            if (estado.modoPenaltis) "PÊNALTIS" else estado.periodo,
            centroX,
            topo + 75f * escala,
            texto
        )

        if (!estado.modoPenaltis) {
            texto.color = android.graphics.Color.WHITE
            texto.textSize = 17f * escala
            canvas.drawText(estado.tempoFormatado, centroX, topo + 96f * escala, texto)
        } else {
            desenharPenaltis(
                canvas,
                xCasa,
                xVisitante,
                topo + 100f * escala,
                estado,
                escala
            )
        }
    }

    private fun desenharPenaltis(
        canvas: Canvas,
        xCasa: Float,
        xVisitante: Float,
        y: Float,
        estado: EstadoPlacar,
        escala: Float
    ) {
        val raio = 5f * escala
        val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        for (i in 0 until 5) {
            val deslocamento = (i - 2) * 13f * escala
            tinta.color = when {
                i >= estado.penaltisCasa.size -> android.graphics.Color.GRAY
                estado.penaltisCasa[i] -> android.graphics.Color.rgb(32, 198, 107)
                else -> android.graphics.Color.rgb(224, 68, 68)
            }
            canvas.drawCircle(xCasa + deslocamento, y, raio, tinta)

            tinta.color = when {
                i >= estado.penaltisVisitante.size -> android.graphics.Color.GRAY
                estado.penaltisVisitante[i] -> android.graphics.Color.rgb(32, 198, 107)
                else -> android.graphics.Color.rgb(224, 68, 68)
            }
            canvas.drawCircle(xVisitante + deslocamento, y, raio, tinta)
        }
    }

    override fun close() {
        parar()
        overlayAtivo.set(false)
        runCatching {
            overlayEffect.clearOnDrawListener()
            controller.setEffects(emptySet())
            overlayEffect.close()
        }.onFailure {
            Log.w(TAG, "Falha ao liberar efeito de vídeo", it)
        }
        thread.quitSafely()
    }

    private companion object {
        const val TAG = "GOLZERA"
    }
}
