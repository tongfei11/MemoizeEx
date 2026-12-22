package net.wastu.memoize.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Fetches an HTML page title with bounded size and short timeouts for automatic link labeling. */
object LinkTitleFetcher {
    private const val MAX_BYTES = 262_144
    private val TITLE_REGEX = Regex("<title\\b[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val META_PROP_FIRST = Regex(
        "<meta\\b[^>]*(?:property|name)\\s*=\\s*[\"'](?:og:title|twitter:title)[\"'][^>]*content\\s*=\\s*[\"'](.*?)[\"'][^>]*>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val META_CONTENT_FIRST = Regex(
        "<meta\\b[^>]*content\\s*=\\s*[\"'](.*?)[\"'][^>]*(?:property|name)\\s*=\\s*[\"'](?:og:title|twitter:title)[\"'][^>]*>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val META_CHARSET = Regex("<meta\\b[^>]*charset\\s*=\\s*[\"']?([A-Za-z0-9._-]+)", RegexOption.IGNORE_CASE)
    private val HTML_ENTITY = Regex("&(#x[0-9A-Fa-f]+|#[0-9]+|[A-Za-z]+);")

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(rawUrl: String): String? = withContext(Dispatchers.IO) {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return@withContext null
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) return@withContext null
        runCatching {
            val request = Request.Builder()
                .url(uri.toASCIIString())
                .get()
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .build()
            execute(request)
        }.getOrNull()
    }

    private suspend fun execute(request: Request): String? = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resume(null)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val result = response.use { res ->
                        if (!res.isSuccessful) return@use null
                        val contentType = res.header("Content-Type").orEmpty().lowercase()
                        if (contentType.isNotEmpty() &&
                            !contentType.contains("html") &&
                            !contentType.contains("xhtml") &&
                            !contentType.contains("xml")
                        ) {
                            return@use null
                        }
                        val bytes = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        res.body.byteStream().use { stream ->
                            while (bytes.size() < MAX_BYTES) {
                                val read = stream.read(buf, 0, minOf(buf.size, MAX_BYTES - bytes.size()))
                                if (read <= 0) break
                                bytes.write(buf, 0, read)
                            }
                        }
                        val rawBytes = bytes.toByteArray()
                        val headerCharset = res.body.contentType()?.charset(null)
                        extractTitleFromHtml(rawBytes, headerCharset)
                    }
                    if (cont.isActive) cont.resume(result)
                } catch (e: Exception) {
                    if (cont.isActive) cont.resumeWithException(e)
                }
            }
        })
    }

    internal fun extractTitleFromHtml(bytes: ByteArray, headerCharset: Charset? = null): String? {
        if (bytes.isEmpty()) return null
        val latinPreview = String(bytes, 0, minOf(bytes.size, 4096), StandardCharsets.ISO_8859_1)
        val metaCharset = META_CHARSET.find(latinPreview)?.groupValues?.getOrNull(1)?.let { name ->
            runCatching { Charset.forName(name) }.getOrNull()
        }
        val charset = headerCharset ?: metaCharset ?: StandardCharsets.UTF_8
        val html = String(bytes, charset)
        val raw = TITLE_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?: META_PROP_FIRST.find(html)?.groupValues?.getOrNull(1)
            ?: META_CONTENT_FIRST.find(html)?.groupValues?.getOrNull(1)
            ?: return null
        val cleaned = decodeHtmlEntities(raw)
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        return cleaned.takeIf { it.isNotEmpty() }?.take(120)
    }

    internal fun decodeHtmlEntities(text: String): String = HTML_ENTITY.replace(text) { match ->
        val token = match.groupValues[1]
        when {
            token.startsWith("#x", ignoreCase = true) -> token.drop(2).toIntOrNull(16)?.let { code ->
                if (Character.isValidCodePoint(code)) String(Character.toChars(code)) else null
            } ?: match.value
            token.startsWith("#") -> token.drop(1).toIntOrNull()?.let { code ->
                if (Character.isValidCodePoint(code)) String(Character.toChars(code)) else null
            } ?: match.value
            else -> when (token.lowercase()) {
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos" -> "'"
                "nbsp" -> " "
                "mdash" -> "—"
                "ndash" -> "–"
                "hellip" -> "…"
                else -> match.value
            }
        }
    }
}
