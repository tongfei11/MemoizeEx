package net.wastu.memoize.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class LinkTitleFetcherTest {
    @Test fun extractsTitleAndDecodesEntities() {
        val html = """
            <!doctype html>
            <html>
              <head>
                <meta charset="utf-8">
                <title>Memoize &amp; Notes &#8212; Test</title>
              </head>
            </html>
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        assertEquals("Memoize & Notes — Test", LinkTitleFetcher.extractTitleFromHtml(html))
    }

    @Test fun fallsBackToOpenGraphAndMetaCharset() {
        val gbk = Charset.forName("GBK")
        val html = """
            <html><head>
              <meta charset="gbk">
              <meta property="og:title" content="中文网页标题">
            </head></html>
        """.trimIndent().toByteArray(gbk)
        assertEquals("中文网页标题", LinkTitleFetcher.extractTitleFromHtml(html))
    }

    @Test fun returnsNullWhenNoTitlePresent() {
        val html = "<html><body><p>No title</p></body></html>".toByteArray(StandardCharsets.UTF_8)
        assertNull(LinkTitleFetcher.extractTitleFromHtml(html))
    }
}
