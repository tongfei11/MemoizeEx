package net.wastu.memoize.sync

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.io.File
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.nio.file.Files
import net.wastu.memoize.data.MemoSnapshot
import net.wastu.memoize.data.NoteAttachment
import net.wastu.memoize.data.NoteVisibility

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemosClientTest {
    @Test
    fun listCompletesEveryPageOfActiveAndArchivedNotes() = runTest {
        val requests = CopyOnWriteArrayList<String>()
        withServer { server ->
            server.currentApi().createContext("/api/memos") { exchange ->
                val params = query(exchange)
                val archived = params["state"] == "ARCHIVED"
                requests += "${params["state"]}:${params["pageToken"]}"
                assertEquals("creator == \"users/synthetic\"", params["filter"])
                val second = params["pageToken"] == "next"
                val id = if (archived) if (second) "archived-two" else "archived-one" else if (second) "active-two" else "active-one"
                exchange.respond(200, JSONObject().put("memos", JSONArray().put(memo(id, archived)))
                    .put("nextPageToken", if (second) "" else "next"))
            }
            server.start()
            val result = MemosClient(url(server), "synthetic-token", "users/synthetic", true, pageSize = 1).list()
            assertEquals(setOf("memos/active-one", "memos/active-two", "memos/archived-one", "memos/archived-two"), result.map { it.remoteName }.toSet())
            assertEquals(listOf("NORMAL:", "NORMAL:next", "ARCHIVED:", "ARCHIVED:next"), requests)
        }
    }

    @Test
    fun aRepeatedPageTokenAndAFailedArchivedListNeverReturnPartialNotes() = runTest {
        withServer { server ->
            server.currentApi().createContext("/api/memos") { exchange ->
                exchange.respond(200, JSONObject().put("memos", JSONArray().put(memo("saved", false))).put("nextPageToken", "repeated"))
            }
            server.start()
            var failed = false
            try { MemosClient(url(server), "synthetic-token", "users/synthetic", true).list() }
            catch (_: IOException) { failed = true }
            assertTrue("A repeated page must reject the entire list", failed)
        }
        withServer { server ->
            server.currentApi().createContext("/api/memos") { exchange ->
                if (query(exchange)["state"] == "ARCHIVED") exchange.respond(503, JSONObject())
                else exchange.respond(200, JSONObject().put("memos", JSONArray().put(memo("saved", false))))
            }
            server.start()
            var status: Int? = null
            try { MemosClient(url(server), "synthetic-token", "users/synthetic", true).list() }
            catch (error: MemosApiException) { status = error.status }
            assertEquals(503, status)
        }
    }

    @Test
    fun anAuthenticatedRedirectDoesNotReachTheOtherOrigin() = runTest {
        withServer { other ->
            val received = CopyOnWriteArrayList<String>()
            other.createContext("/") { exchange ->
                received += exchange.requestHeaders.getFirst("Authorization") ?: "no authorization"
                exchange.respond(200, JSONObject())
            }
            other.start()
            withServer { server ->
                server.createContext("/api/auth/me") { exchange ->
                    exchange.responseHeaders.add("Location", url(other) + "/credential-capture")
                    exchange.respond(302, JSONObject())
                }
                server.start()
                var status: Int? = null
                try { MemosClient(url(server), "synthetic-secret", allowLoopbackForTests = true).authenticate() }
                catch (error: MemosApiException) { status = error.status }
                assertEquals(302, status)
                assertTrue(received.isEmpty())
            }
        }
    }

    @Test
    fun legacyServersKeepApiV1AndUsageLimitsDoNotRetry() = runTest {
        withServer { server ->
            server.createContext("/api/v1/memos") { exchange ->
                exchange.respond(200, JSONObject().put("memos", JSONArray().put(memo("legacy", false))))
            }
            server.start()
            val result = MemosClient(url(server), "synthetic-token", "users/synthetic", true).list()
            assertEquals(listOf("memos/legacy"), result.map { it.remoteName })
        }
        withServer { server ->
            server.currentApi().createContext("/api/memos") { exchange ->
                exchange.requestBody.use { it.readBytes() }
                exchange.respond(429, JSONObject().put("code", 8).put("message", "quota exceeded").put("details", JSONArray()
                    .put(JSONObject().put("@type", "type.googleapis.com/google.rpc.ErrorInfo").put("reason", "QUOTA_EXCEEDED"))
                    .put(JSONObject().put("@type", "type.googleapis.com/google.rpc.QuotaFailure").put("violations", JSONArray()
                        .put(JSONObject().put("subject", "users/synthetic").put("description", "You have reached the limit of 1 memos."))))))
            }
            server.start()
            val error = runCatching {
                MemosClient(url(server), "synthetic-token", "users/synthetic", true).create("quota-probe",
                    MemoSnapshot(content = "Over the limit", createdAt = 1_800_000_000_000, updatedAt = 1_800_000_000_000))
            }.exceptionOrNull() as MemosApiException
            assertTrue(error.quotaExceeded)
            assertFalse(error.retryable)
            assertEquals("You have reached the limit of 1 memos.", error.message)
        }
    }

    @Test
    fun httpAndHttpsOriginsNormalizeAndEquivalentOriginsShareOneNamespace() {
        assertEquals("https://example.com/memos", MemosClient.normalizedServer(" HTTPS://Example.com:443/memos/?token=ignored#fragment ").toASCIIString())
        assertEquals("http://192.168.1.100:5230", MemosClient.normalizedServer(" http://192.168.1.100:5230/ ").toASCIIString())
        val one = MemosClient.normalizedServer("https://example.com")
        val equivalent = MemosClient.normalizedServer("https://EXAMPLE.com:443/")
        assertEquals(MemosClient.accountNamespace(one, "users/a"), MemosClient.accountNamespace(equivalent, "users/a"))
        assertFalse(MemosClient.accountNamespace(one, "users/a") == MemosClient.accountNamespace(one, "users/b"))
        val httpOne = MemosClient.normalizedServer("http://192.168.1.100:80")
        val httpEquivalent = MemosClient.normalizedServer("http://192.168.1.100/")
        assertEquals(MemosClient.accountNamespace(httpOne, "users/a"), MemosClient.accountNamespace(httpEquivalent, "users/a"))
        for (url in listOf("ftp://example.com", "https://user:password@example.com", "https://example.com/../other")) {
            assertTrue("Invalid origin: $url", runCatching { MemosClient.normalizedServer(url) }.isFailure)
        }
    }

    @Test
    fun spacesEndpointsListCreateUpdateAndRoundTripMemoSpace() = runTest {
        withServer { server ->
            val requests = CopyOnWriteArrayList<String>()
            server.currentApi().createContext("/api/spaces") { exchange ->
                when (exchange.requestMethod) {
                    "GET" -> {
                        val params = query(exchange)
                        requests += "LIST:${params["pageToken"]}"
                        val second = params["pageToken"] == "p2"
                        val spaceObj = JSONObject()
                            .put("name", if (second) "spaces/space-2" else "spaces/space-1")
                            .put("title", if (second) "Design" else "Engineering")
                            .put("description", "Shared notes")
                            .put("icon", JSONObject().put("emoji", if (second) "🎨" else "🚀"))
                            .put("currentUserRole", "ADMIN")
                        exchange.respond(
                            200,
                            JSONObject().put("spaces", JSONArray().put(spaceObj))
                                .put("nextPageToken", if (second) "" else "p2")
                        )
                    }
                    "POST" -> {
                        val body = JSONObject(exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8))
                        requests += "CREATE:${body.getString("title")}"
                        exchange.respond(
                            200,
                            JSONObject()
                                .put("name", "spaces/new-space")
                                .put("title", body.getString("title"))
                                .put("description", body.optString("description"))
                                .put("icon", body.optJSONObject("icon") ?: JSONObject())
                                .put("currentUserRole", "ADMIN")
                        )
                    }
                    else -> exchange.respond(405, JSONObject())
                }
            }
            server.createContext("/api/spaces/new-space") { exchange ->
                val body = JSONObject(exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8))
                requests += "PATCH:${query(exchange)["updateMask"]}:${body.getString("title")}"
                exchange.respond(
                    200,
                    JSONObject()
                        .put("name", "spaces/new-space")
                        .put("title", body.getString("title"))
                        .put("description", body.optString("description"))
                        .put("icon", body.optJSONObject("icon") ?: JSONObject())
                        .put("currentUserRole", "ADMIN")
                )
            }
            server.createContext("/api/memos") { exchange ->
                val body = JSONObject(exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8))
                requests += "MEMO_CREATE:${body.optString("space")}:${body.optString("visibility")}"
                exchange.respond(
                    200,
                    memo("m1", false)
                        .put("space", body.optString("space"))
                        .put("visibility", body.optString("visibility", "PRIVATE"))
                )
            }
            server.createContext("/api/memos/m1") { exchange ->
                val body = JSONObject(exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8))
                val mask = query(exchange)["updateMask"].orEmpty()
                requests += "MEMO_PATCH:$mask:${body.isNull("space")}"
                exchange.respond(
                    200,
                    memo("m1", false).apply {
                        if (!body.isNull("space")) put("space", body.optString("space"))
                    }
                )
            }
            server.start()
            val client = MemosClient(url(server), "synthetic-token", "users/synthetic", true, pageSize = 1)
            val listed = client.listSpaces()
            assertEquals(2, listed.size)
            assertEquals("🚀", listed[0].icon)
            assertEquals("ADMIN", listed[0].currentUserRole)
            val created = client.createSpace("Projects", "Work items", "📁")
            assertEquals("spaces/new-space", created.name)
            assertEquals("📁", created.icon)
            val updated = client.updateSpace(created.name, "Renamed", "Updated", "✨")
            assertEquals("Renamed", updated.title)
            val baseMemo = MemoSnapshot(
                content = "Space memo",
                createdAt = 1_800_000_000_000,
                updatedAt = 1_800_000_000_000,
                visibility = NoteVisibility.SPACE,
                space = "spaces/new-space",
            )
            val createdMemo = client.create("m1", baseMemo)
            assertEquals("spaces/new-space", createdMemo.space)
            assertEquals(NoteVisibility.SPACE, createdMemo.visibility)
            val movedOut = client.update(createdMemo.copy(space = null, visibility = NoteVisibility.PRIVATE), createdMemo)
            assertEquals(null, movedOut.space)
            assertTrue(requests.any { it.startsWith("MEMO_PATCH:") && it.contains("space") && it.endsWith(":true") })
        }
    }

    @Test
    fun aBusyWriteReturnsRetryAfterWithoutAutomaticallyRepeatingTheRevision() = runTest {
        withServer { server ->
            val calls = AtomicInteger()
            server.currentApi().createContext("/api/memos") { exchange ->
                calls.incrementAndGet()
                exchange.requestBody.use { it.readBytes() }
                exchange.responseHeaders.add("Retry-After", "0")
                exchange.respond(503, JSONObject())
            }
            server.start()
            var status: Int? = null
            try {
                MemosClient(url(server), "synthetic-token", "users/synthetic", true).create("write-probe",
                    MemoSnapshot(content = "Exact single attempt", createdAt = 1_800_000_000_000, updatedAt = 1_800_000_000_000))
            } catch (error: MemosApiException) { status = error.status }
            assertEquals(503, status)
            assertEquals("Durable sync decides when to retry a sent revision", 1, calls.get())
        }
    }

    @Test
    fun externalDownloadsNeverReceiveTheConfiguredBearerCredential() = runTest {
        val directory = Files.createTempDirectory("memoize-download-contract").toFile()
        try {
            withServer { other ->
                val received = CopyOnWriteArrayList<String>()
                other.createContext("/external") { exchange ->
                    received += exchange.requestHeaders.getFirst("Authorization") ?: "no authorization"
                    exchange.respond(200, JSONObject().put("synthetic", "complete bytes"))
                }
                other.start()
                withServer { server ->
                    server.start()
                    val client = MemosClient(url(server), "synthetic-secret", allowLoopbackForTests = true)
                    val attachment = NoteAttachment(id = "external-probe", filename = "external.json", mimeType = "application/json", size = 0,
                        externalLink = url(other) + "/external", uploaded = true)
                    val file = File(directory, "complete")
                    client.download(attachment, file)
                    assertEquals(listOf("no authorization"), received)
                    assertEquals("complete bytes", JSONObject(file.readText()).getString("synthetic"))
                }
            }
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun aTruncatedDownloadPreservesThePreviousCompleteCache() = runTest {
        val directory = Files.createTempDirectory("memoize-partial-contract").toFile()
        try {
            java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1")).use { server ->
                server.soTimeout = 5_000
                kotlin.concurrent.thread(isDaemon = true, name = "synthetic-truncated-response") {
                    server.accept().use { socket ->
                        socket.soTimeout = 5_000
                        val request = socket.getInputStream().bufferedReader()
                        while (request.readLine()?.isNotEmpty() == true) { }
                        socket.getOutputStream().apply {
                            write("HTTP/1.1 200 OK\r\nContent-Length: 128\r\nConnection: close\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
                            write(byteArrayOf(1, 2, 3)); flush()
                        }
                        socket.shutdownOutput()
                    }
                }
                val file = File(directory, "complete").apply { writeText("Existing complete original") }
                val attachment = NoteAttachment(id = "partial-probe", filename = "partial.bin", mimeType = "application/octet-stream", size = 128)
                val result = runCatching { MemosClient("http://127.0.0.1:${server.localPort}", "synthetic-secret", allowLoopbackForTests = true).download(attachment, file) }
                assertTrue(result.isFailure)
                assertEquals("Existing complete original", file.readText())
                assertEquals(listOf("complete"), directory.listFiles()!!.map { it.name })
            }
        } finally { directory.deleteRecursively() }
    }

    @Test
    fun cancellationStopsAWaitingDownloadAndNeverPromotesPartialBytes() = runTest {
        val directory = Files.createTempDirectory("memoize-cancel-contract").toFile()
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        try {
            withServer { server ->
                server.createContext("/file/attachments/cancel-probe") { exchange ->
                    exchange.sendResponseHeaders(200, 1_000_000)
                    runCatching {
                        exchange.responseBody.use {
                            it.write(ByteArray(65_536)); it.flush(); started.countDown()
                            release.await(5, TimeUnit.SECONDS)
                        }
                    }
                    exchange.close()
                }
                server.start()
                val file = File(directory, "complete")
                val attachment = NoteAttachment(id = "cancel-probe", filename = "cancel.bin", mimeType = "application/octet-stream", size = 1_000_000)
                val job = launch(Dispatchers.Default) {
                    MemosClient(url(server), "synthetic-secret", allowLoopbackForTests = true).download(attachment, file)
                }
                try {
                    assertTrue(withContext(Dispatchers.IO) { started.await(5, TimeUnit.SECONDS) })
                    job.cancel()
                    withContext(Dispatchers.Default) { withTimeout(3_000) { job.join() } }
                    assertFalse(file.exists())
                    assertTrue(directory.listFiles()!!.isEmpty())
                } finally { release.countDown(); job.cancel() }
            }
        } finally { release.countDown(); directory.deleteRecursively() }
    }

    @Test
    fun listsUserMemoViewsFromApi() = runTest {
        withServer { server ->
            server.currentApi()
            server.createContext("/api/users/synthetic/views") { exchange ->
                exchange.respond(
                    200,
                    JSONObject().put(
                        "memoViews",
                        org.json.JSONArray()
                            .put(
                                JSONObject()
                                    .put("name", "users/synthetic/views/todo")
                                    .put("title", "待办事项")
                                    .put("filter", "has_incomplete_tasks")
                                    .put("icon", JSONObject().put("lucide", "check-check"))
                            )
                            .put(
                                JSONObject()
                                    .put("name", "users/synthetic/views/pinned")
                                    .put("title", "置顶笔记")
                                    .put("filter", "pinned == true")
                                    .put("icon", JSONObject().put("emoji", "📌"))
                            )
                    )
                )
            }
            server.start()
            val client = MemosClient(url(server), "synthetic-secret", user = "users/synthetic", allowLoopbackForTests = true)
            val views = client.listViews()
            assertEquals(2, views.size)
            assertEquals("待办事项", views[0].title)
            assertEquals("has_incomplete_tasks", views[0].filter)
            assertEquals("check-check", views[0].icon)
            assertEquals("📌", views[1].icon)
        }
    }

    private suspend fun withServer(block: suspend (HttpServer) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        try { block(server) } finally { server.stop(0) }
    }
    /** Memos 26.10+ answers the /api probe; servers without it are treated as 0.31 (/api/v1). */
    private fun HttpServer.currentApi(): HttpServer = apply {
        createContext("/api/auth/me") { it.respond(200, JSONObject().put("user", JSONObject().put("name", "users/synthetic"))) }
    }
    private fun url(server: HttpServer): String = "http://127.0.0.1:${server.address.port}"
    private fun query(exchange: HttpExchange): Map<String, String> = exchange.requestURI.rawQuery.orEmpty().split('&').associate { part ->
        val pair = part.split('=', limit = 2)
        URLDecoder.decode(pair[0], StandardCharsets.UTF_8) to URLDecoder.decode(pair.getOrElse(1) { "" }, StandardCharsets.UTF_8)
    }
    private fun memo(id: String, archived: Boolean): JSONObject = JSONObject().put("name", "memos/$id")
        .put("content", "Synthetic server body").put("createTime", "2026-10-01T00:00:00Z")
        .put("state", if (archived) "ARCHIVED" else "NORMAL").put("visibility", "PRIVATE")
    private fun HttpExchange.respond(status: Int, body: JSONObject) {
        val bytes = body.toString().toByteArray(StandardCharsets.UTF_8)
        responseHeaders.add("Content-Type", "application/json")
        sendResponseHeaders(status, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
        close()
    }
}
