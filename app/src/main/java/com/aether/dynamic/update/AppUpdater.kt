package com.aether.dynamic.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.aether.dynamic.BuildConfig
import com.aether.dynamic.util.Format
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** GitHub Releases 最新版資訊 */
data class ReleaseInfo(
    val tagName: String,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val shaSumsUrl: String?,
    val htmlUrl: String,
)

/**
 * 自動更新（比照 AetherFiles）：
 * 查 GitHub Releases -> 下載 APK 與 SHA256SUMS.txt ->
 * 驗證 SHA-256、套件名稱、versionCode 較新、簽章指紋與已安裝版相同 ->
 * 交給系統安裝器，絕不靜默安裝。
 */
object AppUpdater {

    private const val REPO_API =
        "https://api.github.com/repos/hankyleisplay/AetherDynamic/releases/latest"

    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    suspend fun checkLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val json = JSONObject(httpGetText(REPO_API))
        val tag = json.optString("tag_name")
        if (tag.isBlank()) return@withContext null

        var apkName = ""
        var apkUrl = ""
        var shaSumsUrl: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                when {
                    name.endsWith(".apk", ignoreCase = true) -> {
                        apkName = name
                        apkUrl = url
                    }
                    name == "SHA256SUMS.txt" -> shaSumsUrl = url
                }
            }
        }
        ReleaseInfo(
            tagName = tag,
            notes = json.optString("body"),
            apkName = apkName,
            apkUrl = apkUrl,
            shaSumsUrl = shaSumsUrl,
            htmlUrl = json.optString("html_url"),
        )
    }

    fun isNewer(release: ReleaseInfo): Boolean =
        Format.compareVersion(release.tagName, BuildConfig.VERSION_NAME) > 0

    /**
     * 下載並驗證更新 APK，全部通過才回傳檔案；任一驗證失敗丟例外並刪檔。
     */
    suspend fun downloadAndVerify(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        require(release.apkUrl.isNotBlank()) { "此 Release 沒有 APK 資產" }
        val shaUrl = release.shaSumsUrl
            ?: throw IllegalStateException("此 Release 缺少 SHA256SUMS.txt，拒絕下載")

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(dir, release.apkName.ifBlank { "AetherDynamic-update.apk" })

        try {
            download(release.apkUrl, apkFile, onProgress)

            // 1) SHA-256 必須與 SHA256SUMS.txt 相符
            val sumsText = httpGetText(shaUrl)
            val expected = Format.sha256FromSums(sumsText, apkFile.name)
                ?: throw IllegalStateException("SHA256SUMS.txt 找不到 ${apkFile.name} 的雜湊")
            val actual = sha256Hex(apkFile)
            if (!actual.equals(expected, ignoreCase = true)) {
                throw IllegalStateException("SHA-256 不相符，已刪除下載檔")
            }

            // 2) 套件名稱 / versionCode / 簽章指紋驗證
            val pm = context.packageManager
            val archive = pm.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.GET_SIGNING_CERTIFICATES,
            ) ?: throw IllegalStateException("無法解析下載的 APK")

            if (archive.packageName != context.packageName) {
                throw IllegalStateException("套件名稱不符：${archive.packageName}")
            }
            val archiveVersionCode = archive.longVersionCode
            val installedVersionCode =
                pm.getPackageInfo(context.packageName, 0).longVersionCode
            if (archiveVersionCode <= installedVersionCode) {
                throw IllegalStateException("下載的版本沒有比已安裝版新")
            }
            val archiveCerts = certFingerprints(archive.signingInfo?.apkContentsSigners)
            val installed = pm.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES,
            )
            val installedCerts = certFingerprints(installed.signingInfo?.apkContentsSigners)
            if (archiveCerts.isEmpty() || archiveCerts != installedCerts) {
                throw IllegalStateException("簽章指紋與已安裝版不同，拒絕安裝")
            }

            apkFile
        } catch (e: Exception) {
            apkFile.delete()
            throw e
        }
    }

    /** 交給系統安裝器（使用者確認，絕不靜默） */
    fun launchInstaller(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "com.aether.dynamic.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    // ---------- 內部工具 ----------

    private fun certFingerprints(signers: Array<Signature>?): Set<String> {
        if (signers.isNullOrEmpty()) return emptySet()
        val digest = MessageDigest.getInstance("SHA-256")
        return signers.map { signature ->
            digest.reset()
            digest.digest(signature.toByteArray())
                .joinToString(":") { "%02X".format(it) }
        }.toSet()
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun openAllowedConnection(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "AetherDynamic/${BuildConfig.VERSION_NAME}")
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        // 觸發連線後檢查最終主機（重新導向也必須在允許清單內）
        connection.connect()
        val host = connection.url.host.lowercase()
        if (host !in ALLOWED_HOSTS) {
            connection.disconnect()
            throw IllegalStateException("不允許的下載主機：$host")
        }
        if (connection.responseCode !in 200..299) {
            val code = connection.responseCode
            connection.disconnect()
            throw IllegalStateException("下載失敗（HTTP $code）")
        }
        return connection
    }

    private fun httpGetText(url: String): String {
        val connection = openAllowedConnection(url)
        try {
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun download(url: String, target: File, onProgress: (Float) -> Unit) {
        val connection = openAllowedConnection(url)
        try {
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) onProgress(downloaded.toFloat() / total)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    /** 目前 Android 版本是否支援未知來源安裝授權頁（API 26+ 皆可） */
    fun canRequestInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
}
