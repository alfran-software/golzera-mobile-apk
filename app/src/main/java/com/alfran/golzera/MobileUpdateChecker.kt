
package com.alfran.golzera

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class MobileUpdate(
    val version: String,
    val versionCode: Int,
    val apkUrl: String,
    val releaseNotes: String,
    val forceUpdate: Boolean
)

object MobileUpdateChecker {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun check(
        context: Context,
        callback: (MobileUpdate?, String?) -> Unit
    ) {
        val appContext = context.applicationContext

        executor.execute {
            var connection: HttpURLConnection? = null

            try {
                val url = URL(
                    BuildConfig.SUPABASE_URL +
                    "/rest/v1/mobile_versions" +
                    "?select=version,version_code,apk_url,release_notes,force_update" +
                    "&active=eq.true" +
                    "&order=version_code.desc" +
                    "&limit=1"
                )

                connection = url.openConnection() as HttpURLConnection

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

                val responseCode = connection.responseCode

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("Erro ao consultar Supabase: HTTP $responseCode")
                }

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                val versions = JSONArray(response)

                if (versions.length() == 0) {
                    mainHandler.post {
                        callback(null, null)
                    }
                    return@execute
                }

                val item = versions.getJSONObject(0)

                val versionCode = item.getInt("version_code")

                val installedVersionCode =
                    if (Build.VERSION.SDK_INT >= 28) {
                        appContext.packageManager
                            .getPackageInfo(appContext.packageName, 0)
                            .longVersionCode.toInt()
                    } else {
                        @Suppress("DEPRECATION")
                        appContext.packageManager
                            .getPackageInfo(appContext.packageName, 0)
                            .versionCode
                    }

                if (versionCode <= installedVersionCode) {
                    mainHandler.post {
                        callback(null, null)
                    }
                    return@execute
                }

                val update = MobileUpdate(
                    version = item.getString("version"),
                    versionCode = versionCode,
                    apkUrl = item.getString("apk_url"),
                    releaseNotes = item.optString("release_notes", ""),
                    forceUpdate = item.optBoolean("force_update", false)
                )

                mainHandler.post {
                    callback(update, null)
                }

            } catch (e: Exception) {
                mainHandler.post {
                    callback(null, e.message ?: "Erro desconhecido")
                }
            } finally {
                connection?.disconnect()
            }
        }
    }
}
