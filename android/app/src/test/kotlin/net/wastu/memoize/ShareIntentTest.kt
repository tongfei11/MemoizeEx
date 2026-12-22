package net.wastu.memoize

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareIntentTest {
    @Test fun browserLinkExtractsTitleAndUrlIntoOneNote() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "GitHub - MemoizeEx")
            putExtra(Intent.EXTRA_TEXT, "https://github.com/tongfei11/MemoizeEx")
        }

        val payload = extractSharePayload(intent)

        assertNotNull(payload)
        assertEquals("GitHub - MemoizeEx\nhttps://github.com/tongfei11/MemoizeEx", payload!!.text)
        assertEquals(emptyList<Uri>(), payload.attachments)
    }

    @Test fun titleAppearingOnlyInsideUrlSlugIsStillPrepended() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "memoize")
            putExtra(Intent.EXTRA_TEXT, "https://github.com/tongfei11/memoize")
        }

        val payload = extractSharePayload(intent)

        assertEquals("memoize\nhttps://github.com/tongfei11/memoize", payload!!.text)
    }

    @Test fun titleAlreadyIncludedInShareBodyIsNotDuplicated() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Android 分享实现")
            putExtra(Intent.EXTRA_TEXT, "【教程】Android 分享实现 https://example.com/post")
        }

        val payload = extractSharePayload(intent)

        assertEquals("【教程】Android 分享实现 https://example.com/post", payload!!.text)
    }

    @Test fun htmlAnchorFallbackRecoversLinkTitle() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_TEXT, "https://developer.android.com/training/sharing/receive")
            putExtra(
                Intent.EXTRA_HTML_TEXT,
                "<a href=\"https://developer.android.com/training/sharing/receive\">Receive simple data from other apps</a>",
            )
        }

        val payload = extractSharePayload(intent)

        assertEquals(
            "Receive simple data from other apps\nhttps://developer.android.com/training/sharing/receive",
            payload!!.text,
        )
    }

    @Test fun sendMultipleDeduplicatesAttachmentsAndKeepsHttpUrlsAsText() {
        val photo1 = Uri.parse("content://media/external/images/1")
        val photo2 = Uri.parse("content://media/external/images/2")
        val link = Uri.parse("https://example.com/gallery")
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_SUBJECT, "旅行相册")
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(photo1, photo2))
            clipData = ClipData.newRawUri("shared", photo1).apply {
                addItem(ClipData.Item(link))
            }
        }

        val payload = extractSharePayload(intent)

        assertNotNull(payload)
        assertEquals("旅行相册\nhttps://example.com/gallery", payload!!.text)
        assertEquals(listOf(photo1, photo2), payload.attachments)
    }

    @Test fun emptyShareIntentReturnsNull() {
        val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
        assertNull(extractSharePayload(intent))
    }
}
