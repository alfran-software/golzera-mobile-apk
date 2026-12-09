
package com.alfran.golzera

import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class MobileVersion(
    val version: String,
    val versionCode: Int,
    val apkUrl: String,
    val releaseNotes: String,
    val forceUpdate: Boolean
)

object UpdateChecker {

    fun checkLatestVersion(): MobileVersion? {
        var connection: HttpURLConnection? = null

        return try {
            val address =
                "${BuildConfig.SUPABASE_URL}/rest/v1/mobile_versions" +
                "?select=version,version_code,apk_url,release_notes,force_update" +
                "&active=eq.true" +
                "&order=version_code.desc" +
                "&limit=1"

            connection = URL(address).openConnection()
                as HttpURLConnection

            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            connection.setRequestProperty(
                "apikey",
                BuildConfig.SUPABASE_KEY
            )

            connection.setRequestProperty(
                "Authorization",
                "Bearer ${BuildConfig.SUPABASE_KEY}"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            if (connection.responseCode != 200) {
                return null
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val versions = JSONArray(response)

            if (versions.length() == 0) {
                return null
            }

            val item = versions.getJSONObject(0)

            MobileVersion(
                version = item.getString("version"),
                versionCode = item.getInt("version_code"),
                apkUrl = item.getString("apk_url"),
                releaseNotes = item.optString("release_notes", ""),
                forceUpdate = item.optBoolean("force_update", false)
            )

        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun hasUpdate(latestVersion: MobileVersion): Boolean {
        return latestVersion.versionCode > BuildConfig.VERSION_CODE
    }

    fun isUpdateMandatory(latestVersion: MobileVersion): Boolean {
        return hasUpdate(latestVersion) && latestVersion.forceUpdate
    }

    fun downloadApk(
        apkUrl: String,
        destination: File,
        onProgress: (Int) -> Unit
    ): File {

        var connection: HttpURLConnection? = null

        try {
            require(apkUrl.startsWith("https://")) {
                "A URL de download precisa utilizar HTTPS."
            }

            connection = URL(apkUrl).openConnection()
                as HttpURLConnection

            connection.requestMethod = "GET"
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.instanceFollowRedirects = true

            val responseCode = connection.responseCode

            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw Exception("Erro no servidor. Código: $responseCode")
            }

            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L

            destination.parentFile?.mkdirs()

            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->

                    val buffer = ByteArray(8192)
                    var bytesRead: Int

                    while (input.read(buffer).also {
                            bytesRead = it
                        } != -1) {

                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        if (totalBytes > 0) {
                            val progress =
                                ((downloadedBytes * 100) / totalBytes)
                                    .toInt()
                                    .coerceIn(0, 100)

                            onProgress(progress)
                        }
                    }

                    output.flush()
                }
            }

            if (!destination.exists() || destination.length() < 4) {
                throw Exception("O arquivo baixado está vazio ou incompleto.")
            }

            val validZip = destination.inputStream().use { input ->
                val first = input.read()
                val second = input.read()

                first == 0x50 && second == 0x4B
            }

            if (!validZip) {
                throw Exception("O arquivo recebido não parece ser um APK válido.")
            }

            onProgress(100)

            return destination

        } catch (e: Exception) {
            destination.delete()
            throw e

        } finally {
            connection?.disconnect()
        }
    }
}
