package fr.samp.proustreader.data

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequestReloadIgnoringLocalCacheData
import platform.Foundation.NSURLResponse
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSURLSessionTaskDelegateProtocol
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.darwin.DISPATCH_TIME_FOREVER
import platform.darwin.NSObject
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait

/**
 * Seul point de l'application iOS qui ouvre une connexion réseau (même règle que
 * `HttpNewsFetcher` sur Android, ADR 0008) : une requête `GET` conditionnelle, session éphémère
 * sans cookie ni cache, `User-Agent` « LireProust/<version> (iOS) », délai de 10 secondes,
 * 256 Kio au plus, redirections refusées. Appel bloquant, fait hors du fil principal.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosNewsFetcher(
    private val url: String,
    private val userAgent: String,
    private val timeoutSeconds: Double = 10.0,
    private val maxBytes: Int = 256 * 1024,
) : NewsFetcher {

    private val session: NSURLSession by lazy {
        val configuration = NSURLSessionConfiguration.ephemeralSessionConfiguration.apply {
            HTTPCookieStorage = null
            HTTPShouldSetCookies = false
            URLCache = null
            requestCachePolicy = NSURLRequestReloadIgnoringLocalCacheData
            timeoutIntervalForRequest = timeoutSeconds
            timeoutIntervalForResource = timeoutSeconds
        }
        NSURLSession.sessionWithConfiguration(configuration, NoRedirects(), delegateQueue = null)
    }

    override fun fetch(etag: String?, lastModified: String?): NewsFetchResult {
        val target = NSURL.URLWithString(url) ?: return NewsFetchResult.Failed("adresse invalide")
        val request = NSMutableURLRequest.requestWithURL(target).apply {
            setHTTPMethod("GET")
            setValue("application/json", forHTTPHeaderField = "Accept")
            setValue(userAgent, forHTTPHeaderField = "User-Agent")
            etag?.let { setValue(it, forHTTPHeaderField = "If-None-Match") }
            lastModified?.let { setValue(it, forHTTPHeaderField = "If-Modified-Since") }
        }
        val semaphore = dispatch_semaphore_create(0)
        var data: NSData? = null
        var response: NSURLResponse? = null
        var failure: NSError? = null
        session.dataTaskWithRequest(request) { receivedData, receivedResponse, error ->
            data = receivedData
            response = receivedResponse
            failure = error
            dispatch_semaphore_signal(semaphore)
        }.resume()
        dispatch_semaphore_wait(semaphore, DISPATCH_TIME_FOREVER)

        failure?.let { return NewsFetchResult.Failed("échec de la requête : ${it.domain} ${it.code}") }
        val http = response as? NSHTTPURLResponse ?: return NewsFetchResult.Failed("réponse non HTTP")
        return when (val status = http.statusCode.toInt()) {
            200 -> {
                val body = data ?: return NewsFetchResult.Failed("réponse vide")
                if (body.length.toLong() > maxBytes) return NewsFetchResult.Failed("fichier trop volumineux")
                val text = NSString.create(data = body, encoding = NSUTF8StringEncoding)?.toString()
                    ?: return NewsFetchResult.Failed("texte illisible")
                NewsFetchResult.Updated(
                    body = text,
                    etag = http.valueForHTTPHeaderField("ETag"),
                    lastModified = http.valueForHTTPHeaderField("Last-Modified"),
                )
            }
            304 -> NewsFetchResult.NotModified
            else -> NewsFetchResult.Failed("statut HTTP $status")
        }
    }

    /** Refuse toute redirection : la réponse 3xx est rendue telle quelle (donc un échec). */
    private class NoRedirects : NSObject(), NSURLSessionTaskDelegateProtocol {
        @ObjCSignatureOverride
        override fun URLSession(
            session: NSURLSession,
            task: NSURLSessionTask,
            willPerformHTTPRedirection: NSHTTPURLResponse,
            newRequest: platform.Foundation.NSURLRequest,
            completionHandler: (platform.Foundation.NSURLRequest?) -> Unit,
        ) {
            completionHandler(null)
        }
    }
}
