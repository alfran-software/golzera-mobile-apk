
package com.alfran.golzera

import org.json.JSONArray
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

}
