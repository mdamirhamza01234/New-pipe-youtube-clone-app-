package com.youtubeclone.app.update

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.youtubeclone.app.BuildConfig
import com.youtubeclone.app.DownloaderImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File

private const val RELEASE_API_URL =
    "https://api.github.com/repos/mdamirhamza01234/New-pipe-youtube-clone-app-/releases/tags/latest"

/**
 * App khulne par GitHub ke "latest" release se naya build check karta hai.
 * Mila to ek-tap mein download karke seedha install prompt dikha deta hai —
 * delete/dobara-install nahi karna padta, bas install confirm karna hota hai.
 */
object UpdateChecker {
    var available by mutableStateOf(false)
        private set
    var newVersionName by mutableStateOf("")
        private set
    var downloading by mutableStateOf(false)
        private set
    var progress by mutableStateOf(0f)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var apkUrl: String? = null
    private val client get() = DownloaderImpl.instance.client

    /** Chup-chaap check karta hai; internet na ho ya GitHub na mile to kuch nahi hota. */
    suspend fun check() {
        try {
            val body = withContext(Dispatchers.IO) {
                client.newCall(Request.Builder().url(RELEASE_API_URL).build()).execute().use {
                    if (!it.isSuccessful) null else it.body?.string()
                }
            } ?: return
            val json = JSONObject(body)
            val remoteCode = Regex("versionCode:\\s*(\\d+)")
                .find(json.optString("body")) ?.groupValues?.get(1)?.toIntOrNull() ?: return
            if (remoteCode <= BuildConfig.VERSION_CODE) return

            val asset = json.optJSONArray("assets")?.let { arr ->
                (0 until arr.length()).map { arr.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk") }
            } ?: return

            apkUrl = asset.optString("browser_download_url")
            newVersionName = "v$remoteCode"
            available = true
        } catch (_: Throwable) {
            // Update check optional hai — fail hua to chup rahenge, app normally chalegi
        }
    }

    /** APK ko cache mein download karke seedha Android ka install prompt kholta hai. */
    suspend fun downloadAndInstall(ctx: Context) {
        val url = apkUrl ?: return
        downloading = true
        progress = 0f
        error = null
        try {
            val file = File(ctx.cacheDir, "update.apk")
            withContext(Dispatchers.IO) {
                client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                    val respBody = resp.body ?: throw Exception("Download mein kuch gadbad")
                    val total = respBody.contentLength()
                    file.outputStream().use { out ->
                        respBody.byteStream().use { input ->
                            val buf = ByteArray(16 * 1024)
                            var done = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n == -1) break
                                out.write(buf, 0, n)
                                done += n
                                if (total > 0) progress = (done.toFloat() / total).coerceIn(0f, 1f)
                            }
                        }
                    }
                }
            }
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(intent)
        } catch (e: Throwable) {
            error = e.message ?: "Download fail ho gaya, Download link se try karo"
        } finally {
            downloading = false
        }
    }
}
