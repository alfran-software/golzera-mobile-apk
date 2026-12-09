package com.alfran.golzera

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : ComponentActivity() {

    private val latestVersionState =
        mutableStateOf<MobileVersion?>(null)

    private val isCheckingState =
        mutableStateOf(true)

    private val checkFinishedState =
        mutableStateOf(false)

    private val isDownloadingState =
        mutableStateOf(false)

    private val downloadProgressState =
        mutableIntStateOf(0)

    private val downloadedApkState =
        mutableStateOf<File?>(null)

    private val downloadErrorState =
        mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GolzeraApp(
                latestVersion = latestVersionState.value,
                isChecking = isCheckingState.value,
                checkFinished = checkFinishedState.value,
                isDownloading = isDownloadingState.value,
                downloadProgress = downloadProgressState.intValue,
                downloadedApk = downloadedApkState.value,
                downloadError = downloadErrorState.value,
                onDownload = { downloadUpdate() },
                onInstall = { installUpdate() }
            )
        }

        checkForUpdates()
    }

    private fun checkForUpdates() {
        Thread {
            val result = UpdateChecker.checkLatestVersion()

            runOnUiThread {
                latestVersionState.value =
                    if (result != null && UpdateChecker.hasUpdate(result)) {
                        result
                    } else {
                        null
                    }

                isCheckingState.value = false
                checkFinishedState.value = true
            }
        }.start()
    }

    private fun downloadUpdate() {
        val version = latestVersionState.value ?: return

        if (isDownloadingState.value) return

        isDownloadingState.value = true
        downloadProgressState.intValue = 0
        downloadErrorState.value = null
        downloadedApkState.value = null

        Thread {
            try {
                val updateDirectory = File(cacheDir, "updates")

                val apkFile = File(
                    updateDirectory,
                    "golzera-update-${version.version}.apk"
                )

                val result = UpdateChecker.downloadApk(
                    apkUrl = version.apkUrl,
                    destination = apkFile
                ) { progress ->
                    runOnUiThread {
                        downloadProgressState.intValue = progress
                    }
                }

                runOnUiThread {
                    downloadedApkState.value = result
                    isDownloadingState.value = false
                }

            } catch (e: Exception) {
                runOnUiThread {
                    isDownloadingState.value = false
                    downloadErrorState.value =
                        e.message ?: "Não foi possível baixar a atualização."
                }
            }
        }.start()
    }

    private fun installUpdate() {
        val apkFile = downloadedApkState.value

        if (apkFile == null || !apkFile.exists()) {
            downloadErrorState.value =
                "O arquivo de atualização não foi encontrado. Baixe novamente."
            return
        }

        try {
            if (!packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )

                startActivity(settingsIntent)

                downloadErrorState.value =
                    "Autorize a instalação de aplicativos desta fonte nas configurações e volte para instalar."

                return
            }

            val apkUri = FileProvider.getUriForFile(
                this,
                "$packageName.provider",
                apkFile
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    apkUri,
                    "application/vnd.android.package-archive"
                )

                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            startActivity(installIntent)

        } catch (e: Exception) {
            downloadErrorState.value =
                e.message ?: "Não foi possível abrir o instalador."
        }
    }
}

private val Navy = Color(0xFF1D3152)
private val NavyLight = Color(0xFF263F63)
private val CardBlue = Color(0xFF2B4568)
private val Orange = Color(0xFFE86116)
private val LightBlue = Color(0xFFBCCBD8)
private val White = Color(0xFFFFFFFF)

@Composable
fun GolzeraApp(
    latestVersion: MobileVersion?,
    isChecking: Boolean,
    checkFinished: Boolean,
    isDownloading: Boolean,
    downloadProgress: Int,
    downloadedApk: File?,
    downloadError: String?,
    onDownload: () -> Unit,
    onInstall: () -> Unit
) {
    var telaAtual by remember { mutableStateOf("inicio") }
    var partidaAtual by remember { mutableStateOf<PartidaConfig?>(null) }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Navy
        ) {
            when (telaAtual) {

                "config" -> {
                    TelaConfiguracaoPartida(
                        onIniciar = { partida ->
                            partidaAtual = partida
                            telaAtual = "partida"
                        },
                        onVoltar = {
                            telaAtual = "inicio"
                        }
                    )
                }

                "partida" -> {
                    val partida = partidaAtual
                    if (partida != null) {
                        TelaPlacar(
                            partida = partida,
                            onEncerrar = {
                                partidaAtual = null
                                telaAtual = "inicio"
                            }
                        )
                    }
                }
                "camera" -> {
                    TelaCamera(
                        onVoltar = {
                            telaAtual = "inicio"
                        }
                    )
                }
                else -> {
                    TelaInicial(
                        latestVersion = latestVersion,
                        isChecking = isChecking,
                        checkFinished = checkFinished,
                        isDownloading = isDownloading,
                        downloadProgress = downloadProgress,
                        downloadedApk = downloadedApk,
                        downloadError = downloadError,
                        onDownload = onDownload,
                        onInstall = onInstall,
                        onConfigurar = {
                            telaAtual = "config"
                        }
                        onCamera = {
                            telaAtual = "camera"
                            }
                        onCamera: () -> Unit
                    )
                }
            }
        }
    }
}

@Composable
private fun TelaInicial(
    latestVersion: MobileVersion?,
    isChecking: Boolean,
    checkFinished: Boolean,
    isDownloading: Boolean,
    downloadProgress: Int,
    downloadedApk: File?,
    downloadError: String?,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onConfigurar: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "GOLZERA",
            fontSize = 42.sp,
            fontWeight = FontWeight.Black,
            color = White,
            letterSpacing = 1.sp
        )

        Text(
            text = "MOBILE",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = Orange,
            letterSpacing = 7.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "PRODUÇÃO ESPORTIVA",
            fontSize = 11.sp,
            color = LightBlue,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(38.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = NavyLight
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "SUA TRANSMISSÃO.",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "DO SEU JEITO.",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Leve a produção esportiva para dentro do campo. Controle sua transmissão diretamente pelo celular.",
                    fontSize = 14.sp,
                    color = LightBlue,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(26.dp))

                Button(
                    onClick = onConfigurar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange
                    )
                ) {
                    Text(
                        text = "CONFIGURAR TRANSMISSÃO",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = White
                    )
                }
                OutlinedButton(
                    onClick = onCamera,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "TESTAR CÂMERA",
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "CONTROLES E PRODUÇÃO ESPORTIVA",
                    fontSize = 9.sp,
                    color = LightBlue,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = CardBlue
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {

                Text(
                    text = "ATUALIZAÇÕES",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    isChecking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Orange,
                                strokeWidth = 2.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = "Verificando atualizações...",
                                color = LightBlue,
                                fontSize = 12.sp
                            )
                        }
                    }

                    latestVersion != null -> {
                        Text(
                            text = "NOVA VERSÃO DISPONÍVEL",
                            color = Orange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Versão ${latestVersion.version}",
                            color = White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (latestVersion.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = latestVersion.releaseNotes,
                                color = LightBlue,
                                fontSize = 12.sp
                            )
                        }

                        if (UpdateChecker.isUpdateMandatory(latestVersion)) {
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "ATUALIZAÇÃO OBRIGATÓRIA",
                                color = Orange,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        when {
                            isDownloading -> {
                                Text(
                                    text = "BAIXANDO ATUALIZAÇÃO: $downloadProgress%",
                                    color = White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                LinearProgressIndicator(
                                    progress = downloadProgress / 100f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp),
                                    color = Orange,
                                    trackColor = NavyLight
                                )
                            }

                            downloadedApk != null -> {
                                Text(
                                    text = "DOWNLOAD CONCLUÍDO!",
                                    color = Orange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = onInstall,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Orange
                                    )
                                ) {
                                    Text(
                                        text = "INSTALAR ATUALIZAÇÃO",
                                        color = White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            else -> {
                                Button(
                                    onClick = onDownload,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Orange
                                    )
                                ) {
                                    Text(
                                        text = "BAIXAR ATUALIZAÇÃO",
                                        color = White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (downloadError != null) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = downloadError,
                                color = Orange,
                                fontSize = 11.sp
                            )

                            if (downloadedApk != null) {
                                TextButton(onClick = onInstall) {
                                    Text(
                                        text = "TENTAR INSTALAR NOVAMENTE",
                                        color = White
                                    )
                                }
                            }
                        }
                    }

                    checkFinished -> {
                        Text(
                            text = "CONSULTA FINALIZADA",
                            color = White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(5.dp))

                        Text(
                            text = "Não foi encontrada uma atualização disponível ou não foi possível consultar o servidor.",
                            color = LightBlue,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(35.dp))

        Box(
            modifier = Modifier
                .width(45.dp)
                .height(3.dp)
                .background(
                    Orange,
                    RoundedCornerShape(10.dp)
                )
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "ALFRAN SOFTWARE",
            color = LightBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "TECNOLOGIA PARA A PRODUÇÃO ESPORTIVA",
            color = LightBlue,
            fontSize = 8.sp,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun TelaResumoPartida(
    partida: PartidaConfig,
    onVoltar: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Navy
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = "PARTIDA CONFIGURADA",
                color = Orange,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = partida.campeonato.ifBlank {
                    "AMISTOSO"
                },
                color = LightBlue,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(35.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                partida.corCasa,
                                RoundedCornerShape(10.dp)
                            )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = partida.timeCasa,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "VS",
                    color = Orange,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                partida.corVisitante,
                                RoundedCornerShape(10.dp)
                            )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = partida.timeVisitante,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = "PRÓXIMA ETAPA: CONTROLES DO PLACAR",
                color = LightBlue,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = onVoltar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Orange
                )
            ) {
                Text(
                    text = "VOLTAR AO INÍCIO",
                    color = White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
