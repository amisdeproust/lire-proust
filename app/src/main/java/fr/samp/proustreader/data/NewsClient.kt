package fr.samp.proustreader.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Seul point de l'application qui ouvre une connexion réseau (vérifié par l'intégration
 * continue). Une requête `GET` conditionnelle, sans cookie ni identifiant : seuls partent
 * l'adresse demandée, `Accept`, `User-Agent` (« LireProust/<version> (Android) ») et les
 * validateurs de cache reçus du serveur. Les redirections ne sont pas suivies.
 */
class HttpNewsFetcher(
    private val url: URL,
    private val userAgent: String,
    private val timeoutMillis: Int = DEFAULT_TIMEOUT_MILLIS,
    private val maxBytes: Int = DEFAULT_MAX_BYTES,
) : NewsFetcher {

    override fun fetch(etag: String?, lastModified: String?): NewsFetchResult {
        val connection = try {
            url.openConnection() as HttpURLConnection
        } catch (error: IOException) {
            return NewsFetchResult.Failed("connexion impossible : ${error.javaClass.simpleName}")
        }
        return try {
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", userAgent)
            etag?.let { connection.setRequestProperty("If-None-Match", it) }
            lastModified?.let { connection.setRequestProperty("If-Modified-Since", it) }

            when (val status = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.use { input ->
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(8 * 1024)
                        while (true) {
                            val read = input.read(chunk)
                            if (read < 0) break
                            buffer.write(chunk, 0, read)
                            if (buffer.size() > maxBytes) {
                                return NewsFetchResult.Failed("fichier trop volumineux")
                            }
                        }
                        buffer.toString(Charsets.UTF_8.name())
                    }
                    NewsFetchResult.Updated(
                        body = body,
                        etag = connection.getHeaderField("ETag"),
                        lastModified = connection.getHeaderField("Last-Modified"),
                    )
                }
                HttpURLConnection.HTTP_NOT_MODIFIED -> NewsFetchResult.NotModified
                else -> NewsFetchResult.Failed("statut HTTP $status")
            }
        } catch (error: IOException) {
            NewsFetchResult.Failed("échec de la requête : ${error.javaClass.simpleName}")
        } catch (error: SecurityException) {
            NewsFetchResult.Failed("accès réseau refusé")
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 10_000
        const val DEFAULT_MAX_BYTES = 256 * 1024
    }
}
