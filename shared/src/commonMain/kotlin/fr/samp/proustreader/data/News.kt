package fr.samp.proustreader.data

/**
 * Actualités de la SAMP affichées dans l'application (ADR 0008).
 *
 * Elles sont rédigées dans l'administration du site www.amisdeproust.fr, qui les publie dans un
 * fichier JSON public (`schema_version` 1). L'application lit ce fichier sans rien transmettre
 * d'autre que la requête elle-même : ni identifiant, ni cookie, ni information sur la lecture.
 */
data class NewsItem(
    val id: String,
    val publishedAtMillis: Long,
    val expiresAtMillis: Long?,
    val important: Boolean,
    val title: String,
    val summary: String,
    val url: String?,
)

/** État des actualités à un instant donné : liste affichable et identifiants déjà vus. */
data class NewsSnapshot(
    val items: List<NewsItem>,
    val seenIds: Set<String>,
) {
    val unreadIds: Set<String> get() = items.map { it.id }.filterNot { it in seenIds }.toSet()

    /** Actualité importante pas encore vue, annoncée par un bandeau à l'ouverture. */
    val bannerItem: NewsItem? get() = items.firstOrNull { it.important && it.id !in seenIds }

    companion object {
        val EMPTY = NewsSnapshot(emptyList(), emptySet())
    }
}

/** Lecture du fichier des actualités publié par le site (format `schema_version` 1, ADR 0008). */
object NewsFeed {
    const val SCHEMA_VERSION = 1
    const val MAX_ITEMS = 20
    const val MAX_TITLE_LENGTH = 160
    const val MAX_SUMMARY_LENGTH = 400
    const val ALLOWED_URL_PREFIX = "https://www.amisdeproust.fr/"

    private val ID_PATTERN = Regex("^[A-Za-z0-9._:-]{1,64}$")

    /**
     * Lit le fichier publié par le site.
     *
     * Renvoie `null` si le fichier est illisible (JSON invalide, structure absente) : l'ancienne
     * liste est alors conservée. Une `schema_version` inconnue donne une liste vide sans erreur.
     * Les éléments invalides sont écartés un par un ; les actualités expirées à [nowMillis] ne
     * sont pas renvoyées.
     */
    fun parse(json: String, nowMillis: Long): List<NewsItem>? {
        val root = parseJsonOrNull(json) as? kotlinx.serialization.json.JsonObject ?: return null
        val version = root.optInt("schema_version", -1)
        if (version < 1) return null
        if (version != SCHEMA_VERSION) return emptyList()
        val items = root.optArray("items") ?: return null
        return items.mapNotNull { it as? kotlinx.serialization.json.JsonObject }
            .mapNotNull { runCatching { decode(it) }.getOrNull() }
            .filter { item -> item.expiresAtMillis.let { it == null || it > nowMillis } }
            .distinctBy { it.id }
            .sortedByDescending { it.publishedAtMillis }
            .take(MAX_ITEMS)
    }

    private fun decode(item: kotlinx.serialization.json.JsonObject): NewsItem? {
        val id = item.optString("id").takeIf { ID_PATTERN.matches(it) } ?: return null
        val title = cleanText(item.nullableString("title"), MAX_TITLE_LENGTH, keepLineBreaks = false)
        if (title.isEmpty()) return null
        val publishedAt = parseInstant(item.nullableString("published_at")) ?: return null
        return NewsItem(
            id = id,
            publishedAtMillis = publishedAt,
            expiresAtMillis = parseInstant(item.nullableString("expires_at")),
            important = item.optString("importance") == "important",
            title = title,
            summary = cleanText(item.nullableString("summary"), MAX_SUMMARY_LENGTH, keepLineBreaks = true),
            url = item.nullableString("url")?.trim()?.takeIf(::isAllowedUrl),
        )
    }

    fun isAllowedUrl(url: String): Boolean =
        url.startsWith(ALLOWED_URL_PREFIX) && url.none { it.isWhitespace() || it.isISOControl() }

    /** Instant ISO 8601 (`Z` ou décalage horaire) en millisecondes, ou null. */
    @OptIn(kotlin.time.ExperimentalTime::class)
    fun parseInstant(value: String?): Long? {
        val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching { kotlin.time.Instant.parse(text).toEpochMilliseconds() }.getOrNull()
    }

    /**
     * Texte brut affichable : caractères de contrôle retirés, blancs ordinaires réduits,
     * espaces insécables conservées, coupure propre (jamais au milieu d'une paire de
     * substitution) avec points de suspension au-delà de [maxLength].
     */
    fun cleanText(raw: String?, maxLength: Int, keepLineBreaks: Boolean): String {
        if (raw.isNullOrEmpty()) return ""
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        val builder = StringBuilder(normalized.length)
        for (character in normalized) {
            when {
                character == '\n' -> builder.append(if (keepLineBreaks) '\n' else ' ')
                character == '\t' -> builder.append(' ')
                character.isISOControl() -> Unit
                else -> builder.append(character)
            }
        }
        var text = builder.toString()
            .replace(Regex(" {2,}"), " ")
            .replace(Regex(" *\n *"), "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
        if (text.length > maxLength) {
            var cut = maxLength - 1
            if (cut > 0 && text[cut - 1].isHighSurrogate()) cut -= 1
            text = text.substring(0, cut).trimEnd() + "…"
        }
        return text
    }
}

/** Résultat d'une lecture du fichier des actualités. */
sealed interface NewsFetchResult {
    data class Updated(val body: String, val etag: String?, val lastModified: String?) : NewsFetchResult
    data object NotModified : NewsFetchResult
    data class Failed(val reason: String) : NewsFetchResult
}

/** Lecture du fichier du site : seule connexion réseau de l'application, fournie par chaque système. */
fun interface NewsFetcher {
    fun fetch(etag: String?, lastModified: String?): NewsFetchResult
}

/** Ce que l'application garde des actualités entre deux ouvertures. */
data class NewsState(
    val feedJson: String? = null,
    val etag: String? = null,
    val lastModified: String? = null,
    val nextCheckAtMillis: Long = 0L,
    val seenIds: Set<String> = emptySet(),
)

interface NewsStateStore {
    fun read(): NewsState
    fun write(state: NewsState)
}

/** État des actualités dans le stockage clé-valeur `reader_news` (exclu de la sauvegarde Android). */
class KeyValueNewsStateStore(private val store: KeyValueStore) : NewsStateStore {
    override fun read(): NewsState = NewsState(
        feedJson = store.getString(KEY_FEED),
        etag = store.getString(KEY_ETAG),
        lastModified = store.getString(KEY_LAST_MODIFIED),
        nextCheckAtMillis = store.getLong(KEY_NEXT_CHECK, 0L),
        seenIds = store.getString(KEY_SEEN)
            ?.let(::parseJsonOrNull)
            ?.let { it as? kotlinx.serialization.json.JsonArray }
            ?.mapNotNull { (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf(String::isNotEmpty) }
            ?.toSet()
            .orEmpty(),
    )

    override fun write(state: NewsState) {
        store.edit {
            putString(KEY_FEED, state.feedJson)
            putString(KEY_ETAG, state.etag)
            putString(KEY_LAST_MODIFIED, state.lastModified)
            putLong(KEY_NEXT_CHECK, state.nextCheckAtMillis)
            putString(
                KEY_SEEN,
                kotlinx.serialization.json.JsonArray(
                    state.seenIds.sorted().map { kotlinx.serialization.json.JsonPrimitive(it) },
                ).toString(),
            )
        }
    }

    companion object {
        const val STORE_NAME = "reader_news"
        private const val KEY_FEED = "feed"
        private const val KEY_ETAG = "etag"
        private const val KEY_LAST_MODIFIED = "last_modified"
        private const val KEY_NEXT_CHECK = "next_check_at"
        private const val KEY_SEEN = "seen"
    }
}

/**
 * Actualités : cache local, lecture du fichier du site au plus une fois par 24 heures après
 * une lecture réussie, nouvel essai au plus tôt une heure après un échec. Toujours actif
 * (décision du propriétaire, ADR 0008) ; la lecture de l'œuvre n'en dépend jamais.
 */
@OptIn(kotlin.time.ExperimentalTime::class)
class NewsRepository(
    private val store: NewsStateStore,
    private val fetcher: NewsFetcher,
    private val clock: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
) : NewsSource {
    override fun current(): NewsSnapshot = LOCK.withLock { snapshotOf(store.read()) }

    override fun refreshIfDue(): NewsSnapshot? {
        val before = LOCK.withLock { store.read() }
        val now = clock()
        if (!isDue(before, now)) return null
        val result = fetcher.fetch(
            etag = before.etag.takeIf { before.feedJson != null },
            lastModified = before.lastModified.takeIf { before.feedJson != null },
        )
        return LOCK.withLock {
            // Relu sous verrou : des actualités ont pu être marquées comme vues pendant la requête.
            val latest = store.read()
            val updated = when (result) {
                is NewsFetchResult.Updated -> {
                    val items = NewsFeed.parse(result.body, now)
                    if (items == null) {
                        latest.copy(nextCheckAtMillis = now + RETRY_AFTER_FAILURE_MILLIS)
                    } else {
                        latest.copy(
                            feedJson = result.body,
                            etag = result.etag,
                            lastModified = result.lastModified,
                            nextCheckAtMillis = now + CHECK_INTERVAL_MILLIS,
                            seenIds = latest.seenIds.pruned(items),
                        )
                    }
                }
                NewsFetchResult.NotModified -> latest.copy(nextCheckAtMillis = now + CHECK_INTERVAL_MILLIS)
                is NewsFetchResult.Failed -> latest.copy(nextCheckAtMillis = now + RETRY_AFTER_FAILURE_MILLIS)
            }
            store.write(updated)
            snapshotOf(updated)
        }
    }

    override fun markSeen(ids: Collection<String>): NewsSnapshot = LOCK.withLock {
        val state = store.read()
        val updated = state.copy(seenIds = state.seenIds + ids)
        if (updated != state) store.write(updated)
        snapshotOf(updated)
    }

    private fun snapshotOf(state: NewsState): NewsSnapshot {
        val items = state.feedJson?.let { NewsFeed.parse(it, clock()) }.orEmpty()
        return NewsSnapshot(items, state.seenIds)
    }

    private fun isDue(state: NewsState, now: Long): Boolean =
        // Une échéance très lointaine signale une horloge remise en arrière : on vérifie.
        now >= state.nextCheckAtMillis || state.nextCheckAtMillis - now > CHECK_INTERVAL_MILLIS + RETRY_AFTER_FAILURE_MILLIS

    /** Les identifiants vus qui ne figurent plus dans le fichier sont oubliés (borne de taille). */
    private fun Set<String>.pruned(items: List<NewsItem>): Set<String> {
        val present = items.map { it.id }.toSet()
        return filter { it in present }.toSet()
    }

    companion object {
        const val CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000
        const val RETRY_AFTER_FAILURE_MILLIS = 60L * 60 * 1000
        private val LOCK = PlatformLock()
    }
}
