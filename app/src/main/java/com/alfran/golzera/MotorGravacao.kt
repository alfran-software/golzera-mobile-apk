package com.alfran.golzera

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Log
import androidx.camera.core.CameraEffect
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

/**
 * Gravação de vídeo do GOLZERA com o placar desenhado diretamente
 * nos quadros processados pelo CameraX.
 *
 * A interface Compose de controle não é capturada.
 */
class MotorGravacao(
    private val context: Context,
    private val controller: LifecycleCameraController
) : AutoCloseable {

    private val estadoAtual = AtomicReference(EstadoPlacar())
    private val overlayAtivo = AtomicBoolean(false)
    private val gravacaoAtiva = AtomicBoolean(false)

    private val thread = HandlerThread("GolzeraOverlay").apply { start() }
    private val handler = Handler(thread.looper)

    @Volatile
    private var recording: Recording? = null

    private val overlayEffect = OverlayEffect(
        CameraEffect.PREVIEW or CameraEffect.VIDEO_CAPTURE,
        0,
        handler
    ) { erro ->
        Log.e(TAG, "Falha no efeito de sobreposição", erro)
    }

    init {
        overlayEffect.setOnDrawListener { frame ->
            if (overlayAtivo.get()) {
                desenharPlacar(
                    canvas = frame.overlayCanvas,
                    largura = frame.size.width,
                    altura = frame.size.height,
                    estado = estadoAtual.get()
                )
            }
            true
        }

    }

    fun atualizarEstado(estado: EstadoPlacar) {
        estadoAtual.set(estado)
    }

    fun estaGravando(): Boolean = gravacaoAtiva.get()

    fun iniciar(
        aoIniciar: () -> Unit,
        aoFinalizar: (String?) -> Unit
    ) {
        if (gravacaoAtiva.get()) return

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
            )
                .setContentValues(valores)
                .build()

            // O CameraController precisa ter VIDEO_CAPTURE habilitado.
            controller.setEnabledUseCases(
                CameraController.IMAGE_CAPTURE or CameraController.VIDEO_CAPTURE
            )
            // O efeito é instalado somente quando o vídeo será gravado.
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

                        // Volta ao uso normal da câmera depois de finalizar.
                        runCatching {
                            controller.setEffects(emptySet())
                            controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                        }

                        val resultado = if (evento.error == VideoRecordEvent.Finalize.ERROR_NONE) {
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

    private fun desenharPlacar(
        canvas: Canvas,
        largura: Int,
        altura: Int,
        estado: EstadoPlacar
    ) {
        if (largura <= 0 || altura <= 0) return

        val densidade = context.resources.displayMetrics.density
        val larguraTela = context.resources.displayMetrics.widthPixels
            .coerceAtLeast(1)

        // Converte os deslocamentos medidos na tela para o tamanho do vídeo.
        val fatorVideo = largura.toFloat() / larguraTela.toFloat()
        val escala = fatorVideo * estado.tamanhoPlacar.coerceIn(0.5f, 2f)

        val larguraBase = 310f * densidade
        val alturaBase = if (estado.modoPenaltis) 126f else 104f
        val larguraPlacar = larguraBase * escala
        val alturaPlacar = alturaBase * densidade * escala

        val centroX = largura / 2f + estado.deslocamentoX * fatorVideo
        val topo = 18f * densidade * fatorVideo +
            estado.deslocamentoY * fatorVideo

        val esquerda = centroX - larguraPlacar / 2f
        val inferior = topo + alturaPlacar

        val fundo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(
                (estado.transparencia.coerceIn(0f, 1f) * 242).toInt(),
                29, 49, 82
            )
            style = Paint.Style.FILL
        }

        canvas.save()
        canvas.drawRoundRect(
            RectF(esquerda, topo, esquerda + larguraPlacar, inferior),
            12f * densidade * escala,
            12f * densidade * escala,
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

        val centro = centroX
        val topoTexto = topo + 20f * densidade * escala

        texto.color = android.graphics.Color.rgb(188, 203, 216)
        texto.textSize = 10f * densidade * escala
        canvas.drawText(
            estado.campeonato.ifBlank { "AMISTOSO" }.uppercase(),
            centro,
            topoTexto,
            texto
        )

        val linhaEquipes = topo + 53f * densidade * escala
        val margemEquipe = 75f * densidade * escala
        val xCasa = esquerda + margemEquipe
        val xVisitante = esquerda + larguraPlacar - margemEquipe

        texto.textSize = 12f * densidade * escala
        texto.color = estado.corCasa.toArgb()
        canvas.drawText(
            estado.timeCasa.ifBlank { "EQUIPE CASA" }.take(18),
            xCasa,
            linhaEquipes,
            texto
        )

        texto.color = estado.corVisitante.toArgb()
        canvas.drawText(
            estado.timeVisitante.ifBlank { "EQUIPE VISITANTE" }.take(18),
            xVisitante,
            linhaEquipes,
            texto
        )

        texto.color = android.graphics.Color.WHITE
        texto.textSize = 30f * densidade * escala
        texto.typeface = android.graphics.Typeface.create(
            "sans-serif-black",
            android.graphics.Typeface.BOLD
        )
        canvas.drawText(
            "${estado.golsCasa} - ${estado.golsVisitante}",
            centro,
            topo + 57f * densidade * escala,
            texto
        )

        texto.color = android.graphics.Color.rgb(232, 97, 22)
        texto.textSize = 10f * densidade * escala
        texto.typeface = android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText(
            if (estado.modoPenaltis) "PÊNALTIS" else estado.periodo,
            centro,
            topo + 75f * densidade * escala,
            texto
        )

        if (!estado.modoPenaltis) {
            texto.color = android.graphics.Color.WHITE
            texto.textSize = 17f * densidade * escala
            canvas.drawText(
                estado.tempoFormatado,
                centro,
                topo + 96f * densidade * escala,
                texto
            )
        } else {
            desenharPenaltis(
                canvas,
                xCasa,
                xVisitante,
                topo + 100f * densidade * escala,
                estado,
                densidade * escala
            )
        }

        canvas.restore()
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
        val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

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
