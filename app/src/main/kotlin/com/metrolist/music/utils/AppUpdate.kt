package com.metrolist.music.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.metrolist.music.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(
    val build: Int,
    val url: String,
)

object AppUpdate {
    private const val LATEST = "https://api.github.com/repos/HaverXx/QuintaLyst/releases/latest"

    private fun open(address: String) =
        (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
        }

    suspend fun findUpdate(): Result<AppRelease?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = open(LATEST)
                try {
                    val json = JSONObject(connection.inputStream.bufferedReader().readText())
                    val build = json.getString("tag_name").removePrefix("build-").toInt()
                    val assets = json.getJSONArray("assets")
                    val url =
                        (0 until assets.length())
                            .map { assets.getJSONObject(it) }
                            .first { it.getString("name").endsWith(".apk") }
                            .getString("browser_download_url")
                    AppRelease(build, url).takeIf { it.build > BuildConfig.BUILD_NUMBER }
                } finally {
                    connection.disconnect()
                }
            }
        }

    suspend fun download(
        context: Context,
        release: AppRelease,
        onProgress: (Int) -> Unit,
    ): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(context.cacheDir, "update.apk")
                val connection = open(release.url)
                try {
                    val total = connection.contentLengthLong
                    connection.inputStream.use { input ->
                        file.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var done = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                done += read
                                if (total > 0) onProgress((done * 100 / total).toInt())
                            }
                            check(total <= 0 || done == total)
                        }
                    }
                } finally {
                    connection.disconnect()
                }
                file
            }
        }

    fun install(
        context: Context,
        file: File,
    ) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val opened =
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.isSuccess
            if (opened) return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
