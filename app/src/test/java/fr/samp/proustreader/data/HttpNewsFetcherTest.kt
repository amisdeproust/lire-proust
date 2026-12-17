package fr.samp.proustreader.data

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.net.URL
import java.util.concurrent.CopyOnWriteArrayList

/** Requêtes réelles contre un petit serveur local : ce qui part de l'application et ce qu'elle accepte. */
class HttpNewsFetcherTest {
    private lateinit var server: HttpServer
    private val requests = CopyOnWriteArrayList<Map<String, String?>>()
    private var handler: (HttpExchange) -> Unit = {}

    @Before
    fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            requests += mapOf(
                "method" to exchange.requestMethod,
                "path" to exchange.requestURI.path,
                "query" to exchange.requestURI.rawQuery,
                "user-agent" to exchange.requestHeaders.getFirst("User-Agent"),
                "cookie" to exchange.requestHeaders.getFirst("Cookie"),
                "if-none-match" to exchange.requestHeaders.getFirst("If-None-Match"),
                "if-modified-since" to exchange.requestHeaders.getFirst("If-Modified-Since"),
                "accept" to exchange.requestHeaders.getFirst("Accept"),
            )
            handler(exchange)
            exchange.close()
        }
        server.start()
    }

    @After
    fun stop() = server.stop(0)

    private fun fetcher(timeout: Int = 2_000, maxBytes: Int = 1024) = HttpNewsFetcher(
        url = URL("http://127.0.0.1:${server.address.port}/api/lire-proust/actualites.json"),
        userAgent = "LireProust/0.1.0 (Android)",
        timeoutMillis = timeout,
        maxBytes = maxBytes,
    )

    private fun respond(exchange: HttpExchange, status: Int, body: String = "", headers: Map<String, String> = emptyMap()) {
        headers.forEach { (name, value) -> exchange.responseHeaders.add(name, value) }
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
        if (bytes.isNotEmpty()) exchange.responseBody.use { it.write(bytes) }
    }

    @Test
    fun plainGetWithoutIdentifiers() {
        handler = { respond(it, 200, """{"schema_version":1,"items":[]}""", mapOf("ETag" to "\"v1\"", "Last-Modified" to "Tue, 01 Dec 2026 09:00:00 GMT")) }
        val result = fetcher().fetch(null, null)

        assertEquals(
            NewsFetchResult.Updated("""{"schema_version":1,"items":[]}""", "\"v1\"", "Tue, 01 Dec 2026 09:00:00 GMT"),
            result,
        )
        val request = requests.single()
        assertEquals("GET", request["method"])
        assertEquals("/api/lire-proust/actualites.json", request["path"])
        assertNull("Aucun paramètre ajouté à l'adresse.", request["query"])
        assertNull("Aucun cookie.", request["cookie"])
        assertEquals("LireProust/0.1.0 (Android)", request["user-agent"])
        assertEquals("application/json", request["accept"])
        assertNull(request["if-none-match"])
    }

    @Test
    fun conditionalRequestAnswered304() {
        handler = { respond(it, 304) }
        assertEquals(NewsFetchResult.NotModified, fetcher().fetch("\"v1\"", "Tue, 01 Dec 2026 09:00:00 GMT"))
        assertEquals("\"v1\"", requests.single()["if-none-match"])
        assertEquals("Tue, 01 Dec 2026 09:00:00 GMT", requests.single()["if-modified-since"])
    }

    @Test
    fun redirectsAreNotFollowed() {
        handler = { exchange ->
            if (exchange.requestURI.path == "/ailleurs") {
                respond(exchange, 200, """{"schema_version":1,"items":[]}""")
            } else {
                respond(exchange, 301, headers = mapOf("Location" to "/ailleurs"))
            }
        }
        val result = fetcher().fetch(null, null)
        assertTrue(result is NewsFetchResult.Failed)
        assertEquals(1, requests.size)
    }

    @Test
    fun errorsAndOversizedFilesFail() {
        handler = { respond(it, 404, "introuvable") }
        assertTrue(fetcher().fetch(null, null) is NewsFetchResult.Failed)

        handler = { respond(it, 200, "x".repeat(5_000)) }
        assertEquals(NewsFetchResult.Failed("fichier trop volumineux"), fetcher(maxBytes = 1024).fetch(null, null))
    }

    @Test
    fun slowServerTimesOut() {
        handler = { exchange ->
            Thread.sleep(1_500)
            respond(exchange, 200, "{}")
        }
        val started = System.nanoTime()
        val result = fetcher(timeout = 300).fetch(null, null)
        assertTrue(result is NewsFetchResult.Failed)
        assertTrue((System.nanoTime() - started) / 1_000_000 < 1_400)
    }

    @Test
    fun unreachableServerFails() {
        server.stop(0)
        assertTrue(fetcher(timeout = 500).fetch(null, null) is NewsFetchResult.Failed)
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { start() }
    }
}
