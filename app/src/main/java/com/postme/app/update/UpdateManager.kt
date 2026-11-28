package com.postme.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

data class UpdateInfo(
    val versionName: String,
    val notes: String,
    val downloadUrl: String,
    val fileName: String
)

class UpdateManager(
    private val context: Context,
    private val client: OkHttpClient,
    private val apiUrl: String = "https://api.github.com/repos/arybishal/postme/releases/latest"
) {

    fun checkForUpdate(currentVersion: String): UpdateInfo? {
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "PostMe-Android")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Update check failed (HTTP ${response.code})")
            val release = response.body?.string()?.let {
                kotlinx.serialization.json.Json.parseToJsonElement(it).jsonObject
            } ?: error("Empty update response")

            val latest = release["tag_name"]?.jsonPrimitive?.content?.trim()?.removePrefix("v")
                ?: return null
            if (!isNewer(latest, currentVersion)) return null

            val apk = release["assets"]?.jsonArray
                ?.map { it.jsonObject }
                ?.firstOrNull { it["name"]?.jsonPrimitive?.content?.endsWith(".apk") == true }
                ?: return null

            return UpdateInfo(
                versionName = latest,
                notes = release["body"]?.jsonPrimitive?.content.orEmpty().trim(),
                downloadUrl = apk["browser_download_url"]?.jsonPrimitive?.content ?: return null,
                fileName = apk["name"]?.jsonPrimitive?.content ?: return null
            )
        }
    }

    fun download(info: UpdateInfo, onProgress: (Int) -> Unit): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, info.fileName)
        val request = Request.Builder()
            .url(info.downloadUrl)
            .header("User-Agent", "PostMe-Android")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Download failed (HTTP ${response.code})")
            val body = response.body ?: error("Empty update download")
            val total = body.contentLength()
            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var written = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0) onProgress((written * 100 / total).toInt().coerceIn(0, 99))
                    }
                }
            }
        }
        onProgress(100)
        return target
    }

    companion object {
        fun isNewer(latest: String, current: String): Boolean {
            val a = latest.split('.').map { it.toIntOrNull() ?: 0 }
            val b = current.split('.').map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(a.size, b.size)) {
                val left = a.getOrElse(i) { 0 }
                val right = b.getOrElse(i) { 0 }
                if (left != right) return left > right
            }
            return false
        }
    }
}

/** Starts the system installer. Returns false after opening the unknown-sources setting. */
fun installApk(context: Context, file: File): Boolean {
    if (!context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        )
        return false
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    context.startActivity(
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    )
    return true
}
