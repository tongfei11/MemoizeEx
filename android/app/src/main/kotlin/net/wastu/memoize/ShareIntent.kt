package net.wastu.memoize

import android.content.Intent
import android.net.Uri
import android.text.Html

data class SharedPayload(
    val text: String? = null,
    val attachments: List<Uri> = emptyList(),
)

private val FULL_URL_REGEX = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)
private val URL_IN_TEXT_REGEX = Regex("https?://[^\\s<>\"'\\]\\)]+", RegexOption.IGNORE_CASE)
private val HTML_ANCHOR_REGEX = Regex(
    "<a\\s[^>]*href=[\"']([^\"']+)[\"'][^>]*>(.*?)</a>",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
)

internal fun extractSharePayload(intent: Intent?): SharedPayload? {
    if (intent == null) return null
    val action = intent.action
    if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return null

    val collectedUris = LinkedHashSet<Uri>()
    if (action == Intent.ACTION_SEND) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let(collectedUris::add)
    } else {
        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let(collectedUris::addAll)
    }
    intent.clipData?.let { clip ->
        for (i in 0 until clip.itemCount) {
            clip.getItemAt(i).uri?.let(collectedUris::add)
        }
    }

    val linkUris = mutableListOf<String>()
    val attachmentUris = mutableListOf<Uri>()
    for (uri in collectedUris) {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            linkUris += uri.toString()
        } else {
            attachmentUris += uri
        }
    }

    val rawSubject = intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()?.cleanSingleLine()
    val rawExtraTitle = intent.getCharSequenceExtra(Intent.EXTRA_TITLE)?.toString()?.cleanSingleLine()
    val rawHtml = intent.getStringExtra(Intent.EXTRA_HTML_TEXT)?.trim()?.takeIf { it.isNotEmpty() }

    val htmlAnchor = rawHtml?.let { HTML_ANCHOR_REGEX.find(it) }
    val htmlAnchorTitle = htmlAnchor?.groupValues?.getOrNull(2)?.let {
        Html.fromHtml(it, Html.FROM_HTML_MODE_COMPACT).toString().cleanSingleLine()
    }
    val htmlAnchorUrl = htmlAnchor?.groupValues?.getOrNull(1)?.trim()?.takeIf {
        it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
    }

    var body = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    if (body == null && rawHtml != null) {
        body = Html.fromHtml(rawHtml, Html.FROM_HTML_MODE_COMPACT).toString().trim().takeIf { it.isNotEmpty() }
    }
    if (body == null && intent.clipData != null) {
        val clip = intent.clipData!!
        val texts = buildList {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            }
        }
        if (texts.isNotEmpty()) body = texts.joinToString("\n")
    }
    if (body == null && linkUris.isNotEmpty()) {
        body = linkUris.distinct().joinToString("\n")
    }
    if (body == null && htmlAnchorUrl != null) {
        body = htmlAnchorUrl
    }

    val candidateTitle = listOfNotNull(rawSubject, rawExtraTitle, htmlAnchorTitle)
        .firstOrNull { !isOnlyUrl(it) }

    val formattedText = formatSharedText(candidateTitle, body)
    if (formattedText == null && attachmentUris.isEmpty()) return null
    return SharedPayload(text = formattedText, attachments = attachmentUris)
}

internal fun formatSharedText(title: String?, body: String?): String? {
    val cleanTitle = title?.cleanSingleLine()
    val cleanBody = body?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanTitle == null) return cleanBody
    if (cleanBody == null) return cleanTitle
    val nonUrlBody = URL_IN_TEXT_REGEX.replace(cleanBody, " ")
    if (nonUrlBody.contains(cleanTitle, ignoreCase = true)) {
        return cleanBody
    }
    return "$cleanTitle\n$cleanBody"
}

private fun isOnlyUrl(text: String): Boolean = FULL_URL_REGEX.matches(text.trim())

private fun String.cleanSingleLine(): String? =
    replace(Regex("[\\r\\n]+"), " ")
        .replace(Regex("\\s{2,}"), " ")
        .trim()
        .takeIf { it.isNotEmpty() }
