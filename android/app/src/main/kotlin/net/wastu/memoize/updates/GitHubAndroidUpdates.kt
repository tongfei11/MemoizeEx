package net.wastu.memoize.updates

import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class ReleaseDocument(val body: String, val next: String? = null)

/** Public GitHub transport; it never receives an account token or server URL. */
interface PublicReleaseApi {
    suspend fun get(address: String): ReleaseDocument
}

data class AndroidUpdate(val versionName: String, val versionCode: Int, val apkAddress: String, val sha256: String = "")

class GitHubAndroidUpdates(
    private val api: PublicReleaseApi = UrlConnectionReleaseApi(),
    private val repository: String = DEFAULT_REPOSITORY,
) {
    private val startUrl = "https://api.github.com/repos/$repository/releases?per_page=100"

    suspend fun find(installedCode: Long, certificate: String): AndroidUpdate? {
        val visited = mutableSetOf<String>()
        var page: String? = startUrl
        var newest: AndroidUpdate? = null
        var reachedCurrentOrOlder = false

        while (page != null && !reachedCurrentOrOlder) {
            val address = page
            require(validPage(address) && visited.add(address)) { "无效或重复的 GitHub 发布页地址" }
            val document = api.get(address)
            val releases = Json.parseToJsonElement(document.body).jsonArray.map { it.jsonObject }
            page = document.next

            for (release in releases) {
                val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: continue
                val name = releaseTag.matchEntire(tag)?.groupValues?.get(1) ?: continue
                if (release["draft"]?.jsonPrimitive?.booleanOrNull != false ||
                    release["prerelease"]?.jsonPrimitive?.booleanOrNull != false) continue
                val assets = release["assets"]?.jsonArray?.associate { asset ->
                    val fields = asset.jsonObject
                    fields["name"]!!.jsonPrimitive.content to fields["browser_download_url"]!!.jsonPrimitive.content
                } ?: continue
                val filename = when {
                    "MemoizeEx-$name.apk" in assets -> "MemoizeEx-$name.apk"
                    "Memoize-$name.apk" in assets -> "Memoize-$name.apk"
                    else -> continue
                }
                val apk = assets[filename] ?: continue
                val manifest = assets["release.json"] ?: continue
                require(validAsset(apk, tag, filename) && validAsset(manifest, tag, "release.json")) { "无效的 Android 发布资源来源" }
                val metadata = Json.parseToJsonElement(api.get(manifest).body).jsonObject
                val code = metadata["version_code"]?.jsonPrimitive?.intOrNull ?: continue
                val sha = metadata["assets"]?.jsonObject?.get(filename)?.jsonPrimitive?.contentOrNull.orEmpty()
                if (metadata["schema"]?.jsonPrimitive?.intOrNull != 1 ||
                    metadata["repository"]?.jsonPrimitive?.contentOrNull != repository ||
                    metadata["platform"]?.jsonPrimitive?.contentOrNull != "android" ||
                    metadata["tag"]?.jsonPrimitive?.contentOrNull != tag ||
                    metadata["version_name"]?.jsonPrimitive?.contentOrNull != name ||
                    metadata["source_sha"]?.jsonPrimitive?.contentOrNull?.matches(Regex("[0-9a-f]{40}")) != true ||
                    !sha.matches(Regex("[0-9a-f]{64}")) ||
                    metadata["signing_certificate_sha256"]?.jsonPrimitive?.contentOrNull?.lowercase() != certificate.lowercase() ||
                    code !in 1..2_100_000_000) continue
                if (code <= installedCode) {
                    reachedCurrentOrOlder = true
                    break
                }
                if (code > (newest?.versionCode ?: 0)) {
                    newest = AndroidUpdate(name, code, apk, sha)
                    reachedCurrentOrOlder = true
                    break
                }
            }
        }
        return newest
    }

    private fun validPage(address: String): Boolean = URI(address).let {
        it.scheme == "https" && it.host == "api.github.com" && it.userInfo == null && it.port == -1 &&
            it.path == "/repos/$repository/releases" && it.fragment == null
    }

    private fun validAsset(address: String, tag: String, filename: String): Boolean = URI(address).let {
        it.scheme == "https" && it.host == "github.com" && it.userInfo == null && it.port == -1 &&
            it.path == "/$repository/releases/download/$tag/$filename" && it.query == null && it.fragment == null
    }

    companion object {
        private val releaseTag = Regex("(?:android/)?v([0-9]+\\.[0-9]+\\.[0-9]+)")
        const val DEFAULT_REPOSITORY = "tongfei11/MemoizeEx"
        const val start = "https://api.github.com/repos/$DEFAULT_REPOSITORY/releases?per_page=100"
    }
}

class UrlConnectionReleaseApi : PublicReleaseApi {
    override suspend fun get(address: String): ReleaseDocument = withContext(Dispatchers.IO) {
        var current = URI(address)
        repeat(6) {
            require(current.scheme == "https" && current.userInfo == null && current.port == -1 &&
                current.host in setOf("api.github.com", "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")) {
                "无效的更新发布源"
            }
            val connection = current.toURL().openConnection() as java.net.HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("User-Agent", "MemoizeEx-Android")
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            try {
                if (connection.responseCode in 300..399) {
                    current = current.resolve(connection.getHeaderField("Location") ?: error("更新重定向缺少目标地址"))
                } else {
                    check(connection.responseCode == 200) { "检查 GitHub 更新失败（HTTP ${connection.responseCode}）" }
                    val bytes = connection.inputStream.use { input ->
                        input.readNBytes(8 * 1024 * 1024 + 1).also { check(it.size <= 8 * 1024 * 1024) { "发布信息响应过大" } }
                    }
                    val next = connection.getHeaderField("Link")?.split(',')?.firstNotNullOfOrNull { link ->
                        Regex("<([^>]+)>;\\s*rel=\"next\"").find(link)?.groupValues?.get(1)
                    }
                    return@withContext ReleaseDocument(bytes.toString(Charsets.UTF_8), next)
                }
            } finally {
                connection.disconnect()
            }
        }
        error("更新重定向次数过多")
    }
}
