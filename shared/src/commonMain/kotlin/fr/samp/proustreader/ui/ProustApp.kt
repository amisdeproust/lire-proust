package fr.samp.proustreader.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.selected
import fr.samp.proustreader.data.ReaderAmbiance
import fr.samp.proustreader.data.TextHighlight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import fr.samp.proustreader.ui.theme.ProustTheme
import fr.samp.proustreader.ui.theme.paperColorFor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import fr.samp.proustreader.data.FrenchHyphenator
import fr.samp.proustreader.data.SoftHyphenatedText
import fr.samp.proustreader.data.SOFT_HYPHEN
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.samp.proustreader.data.Bookmark
import fr.samp.proustreader.data.compareInVolume
import fr.samp.proustreader.data.isInRange
import fr.samp.proustreader.data.Passage
import fr.samp.proustreader.data.ReadingMode
import fr.samp.proustreader.data.CorpusInfo
import fr.samp.proustreader.data.TableOfContentsEntry
import fr.samp.proustreader.data.TextAnchor
import fr.samp.proustreader.data.TypographySettings
import fr.samp.proustreader.data.Volume
import fr.samp.proustreader.ui.theme.LiterataFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import fr.samp.proustreader.data.canonicalDecomposition
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Point d'entrée : applique l'ambiance choisie (Ivoire, Sépia, Nuit ou Système) à toute
 * l'application et aux barres système, puis affiche le lecteur.
 */
@Composable
fun ProustReaderApp(
    autoHideChrome: Boolean = true,
    onChromeVisibilityChanged: (Boolean) -> Unit = {},
) {
    val platform = LocalLireProustPlatform.current
    val ambiancePreferences = platform.settings
    var ambiance by remember { mutableStateOf(ambiancePreferences.read().ambiance) }
    val systemDark = isSystemInDarkTheme()
    val dark = ambiance.isDark(systemDark)
    val paper = paperColorFor(ambiance.resolved(systemDark)).toArgb()
    LaunchedEffect(dark, paper) {
        // Icônes de la barre d'état claires sur Nuit, sombres sur Ivoire et Sépia.
        platform.onSystemBarsChanged(dark, paper)
    }
    ProustTheme(ambiance = ambiance) {
        // Identifiants de test exposés à tous les écrans (lecture, recherche, signets, crédits) :
        // l'essai de la version publiée les retrouve avec uiautomator.
        Box(Modifier.fillMaxSize().exposeTestTagsToSystem()) {
            // Position et signets enregistrés avec un corpus plus ancien : convertis avant l'ouverture.
            var positionsReady by remember {
                mutableStateOf(!platform.settings.needsLayoutMigration() && !platform.bookmarks.needsLayoutMigration())
            }
            if (!positionsReady) {
                LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) { migratePositions(platform) }
                    positionsReady = true
                }
                CircularProgressIndicator(Modifier.align(Alignment.Center))
                return@Box
            }
            ProustAppContent(
                autoHideChrome = autoHideChrome,
                onChromeVisibilityChanged = onChromeVisibilityChanged,
                ambiance = ambiance,
                onAmbianceChanged = {
                    ambiance = it
                    ambiancePreferences.saveAmbiance(it)
                },
            )
        }
    }
}

/** Si le corpus ne s'ouvre pas, rien n'est converti : le lecteur affichera l'erreur et l'on réessaiera. */
private fun migratePositions(platform: LireProustPlatform) {
    try {
        platform.settings.migrateLayout(platform.corpus::ordinalFromLayout)
        platform.bookmarks.migrateLayout(platform.corpus::ordinalFromLayout)
    } catch (error: Exception) {
        platform.error("ProustReader", "Position et signets non convertis.", error)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProustAppContent(
    autoHideChrome: Boolean,
    onChromeVisibilityChanged: (Boolean) -> Unit,
    ambiance: ReaderAmbiance,
    onAmbianceChanged: (ReaderAmbiance) -> Unit,
) {
    val platform = LocalLireProustPlatform.current
    val repository = platform.corpus
    val preferences = platform.settings
    val persisted = remember { preferences.read() }
    val bookmarkStore = platform.bookmarks
    val newsRepository = platform.news

    var volumes by remember { mutableStateOf<List<Volume>>(emptyList()) }
    var selectedVolumeId by remember { mutableStateOf(persisted.volumeId.orEmpty()) }
    var focusOrdinal by remember { mutableStateOf(persisted.ordinal) }
    var focusCharacterOffset by remember { mutableStateOf(persisted.characterOffset) }
    var pageTrail by remember { mutableStateOf<PageTrail?>(null) }
    var currentAnchor by remember {
        mutableStateOf(
            TextAnchor(
                volumeId = persisted.volumeId.orEmpty(),
                ordinal = persisted.ordinal,
                characterOffset = persisted.characterOffset,
            ),
        )
    }
    var passages by remember { mutableStateOf<List<Passage>>(emptyList()) }
    var continuousPassages by remember { mutableStateOf<List<Passage>>(emptyList()) }
    var tableOfContents by remember { mutableStateOf<List<TableOfContentsEntry>>(emptyList()) }
    var windowCharacterOffset by remember { mutableStateOf(0) }
    var volumeProgress by remember { mutableStateOf(0f) }
    var readingMode by remember { mutableStateOf(persisted.readingMode) }
    var typography by remember { mutableStateOf(persisted.typography) }
    var chromeVisible by remember { mutableStateOf(true) }
    var navigationOpen by remember { mutableStateOf(false) }
    var creditsOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    // Point de reprise conservé pendant la consultation d'un passage tiré au hasard
    // (comme sur lireproust.fr, « Au hasard » ne déplace pas le point de reprise).
    var randomVisitResume by remember { mutableStateOf<TextAnchor?>(null) }
    var sectionNotice by remember { mutableStateOf<String?>(null) }
    var bookmarks by remember { mutableStateOf<List<Bookmark>>(bookmarkStore.list()) }
    // Occurrence de la dernière recherche ouverte, surlignée dans le lecteur jusqu'à la navigation suivante.
    var searchHighlight by remember { mutableStateOf<TextHighlight?>(null) }
    var bookmarksOpen by remember { mutableStateOf(false) }
    var news by remember { mutableStateOf(newsRepository.current()) }
    var newsOpen by remember { mutableStateOf(false) }
    // Ouvert depuis le sommaire, l'écran des actualités y revient ; depuis le bandeau, il revient à la lecture.
    var newsOpenedFromNavigation by remember { mutableStateOf(false) }
    var newsNewIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bookmarkNotice by remember { mutableStateOf<String?>(null) }
    // Premier caractère qui suit la page affichée (borne exclue), pour savoir si elle porte un signet.
    var currentPageEnd by remember { mutableStateOf<TextAnchor?>(null) }
    val appScope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var turnSequence by remember { mutableStateOf(0) }
    var turnRequest by remember { mutableStateOf(PageTurnRequest(0, 0)) }
    var canPagePrevious by remember { mutableStateOf(false) }
    var canPageNext by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        runCatchingUnlessCancelled { withContext(Dispatchers.IO) { repository.loadVolumes() } }
            .onSuccess { loadedVolumes ->
                volumes = loadedVolumes
                val restoredVolume = loadedVolumes.firstOrNull { it.id == selectedVolumeId }
                if (restoredVolume == null) {
                    selectedVolumeId = loadedVolumes.firstOrNull()?.id.orEmpty()
                    focusOrdinal = 0
                    focusCharacterOffset = 0
                } else {
                    focusOrdinal = focusOrdinal.coerceIn(0, (restoredVolume.blockCount - 1).coerceAtLeast(0))
                }
            }
            .onFailure {
                platform.error("ProustReader", "Le corpus n’a pas pu être ouvert.", it)
                errorMessage = "Le corpus n’a pas pu être ouvert. Fermez puis rouvrez l’application ; si le problème persiste, réinstallez-la."
            }
        loading = false
    }

    LaunchedEffect(selectedVolumeId, focusOrdinal) {
        if (selectedVolumeId.isBlank()) return@LaunchedEffect
        loading = true
        runCatchingUnlessCancelled {
            withContext(Dispatchers.IO) {
                val firstWanted = if (focusCharacterOffset == PASSAGE_END_OFFSET) {
                    val from = (focusOrdinal - TITLE_RUN_LOOKBACK).coerceAtLeast(0)
                    titleRunStart(repository.loadWindow(selectedVolumeId, from, minPassages = TITLE_RUN_LOOKBACK + 1), focusOrdinal)
                } else {
                    focusOrdinal
                }
                val loadedPassages = repository.loadWindow(selectedVolumeId, firstWanted)
                val firstOrdinal = loadedPassages.firstOrNull()?.ordinal ?: 0
                loadedPassages to repository.countCharactersBefore(selectedVolumeId, firstOrdinal)
            }
        }.onSuccess { (loadedPassages, characterOffset) ->
            passages = loadedPassages
            windowCharacterOffset = characterOffset
            errorMessage = null
        }
            .onFailure {
                platform.error("ProustReader", "Le passage n’a pas pu être chargé.", it)
                errorMessage = "Le passage n’a pas pu être chargé. Fermez puis rouvrez l’application ; si le problème persiste, réinstallez-la."
            }
        loading = false
    }

    LaunchedEffect(selectedVolumeId) {
        if (selectedVolumeId.isBlank()) return@LaunchedEffect
        runCatchingUnlessCancelled {
            withContext(Dispatchers.IO) { repository.loadNavigation(selectedVolumeId) }
        }.onSuccess { tableOfContents = it }
    }

    LaunchedEffect(selectedVolumeId, readingMode) {
        if (selectedVolumeId.isBlank() || readingMode != ReadingMode.Continuous) return@LaunchedEffect
        loading = true
        runCatchingUnlessCancelled {
            withContext(Dispatchers.IO) { repository.loadPassages(selectedVolumeId) }
        }.onSuccess { continuousPassages = it }
            .onFailure {
                platform.error("ProustReader", "Le volume n’a pas pu être chargé.", it)
                errorMessage = "Le volume n’a pas pu être chargé. Fermez puis rouvrez l’application ; si le problème persiste, réinstallez-la."
            }
        loading = false
    }

    LaunchedEffect(currentAnchor, readingMode, randomVisitResume) {
        if (currentAnchor.volumeId.isNotBlank() && randomVisitResume == null) {
            preferences.savePosition(
                volumeId = currentAnchor.volumeId,
                ordinal = currentAnchor.ordinal,
                characterOffset = currentAnchor.characterOffset,
                readingMode = readingMode,
            )
        }
    }

    LaunchedEffect(typography) {
        preferences.saveTypography(typography)
    }

    // Actualités de la SAMP (ADR 0008) : à chaque retour au premier plan, le fichier du site est
    // relu si le délai est écoulé. Un échec est silencieux ; la lecture n'en dépend jamais.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        appScope.launch {
            runCatchingUnlessCancelled {
                withContext(Dispatchers.IO) { newsRepository.refreshIfDue() }
            }.onSuccess { refreshed -> if (refreshed != null) news = refreshed }
                .onFailure { platform.warn("ProustReader", "Actualités non relues.", it) }
        }
    }

    fun openNews(fromNavigation: Boolean) {
        newsNewIds = news.unreadIds
        newsOpenedFromNavigation = fromNavigation
        news = newsRepository.markSeen(news.items.map { it.id })
        navigationOpen = false
        newsOpen = true
    }

    LaunchedEffect(chromeVisible, navigationOpen, settingsOpen, loading) {
        if (
            autoHideChrome &&
            chromeVisible &&
            !navigationOpen &&
            !settingsOpen &&
            !loading
        ) {
            delay(CHROME_AUTO_HIDE_MILLIS)
            chromeVisible = false
        }
    }

    LaunchedEffect(chromeVisible) {
        onChromeVisibilityChanged(chromeVisible)
    }

    LaunchedEffect(bookmarkNotice) {
        if (bookmarkNotice != null) {
            delay(BOOKMARK_NOTICE_MILLIS)
            bookmarkNotice = null
        }
    }

    /** Ouvre la lecture exactement à l'ancrage (signet). */
    fun openAnchor(anchor: TextAnchor) {
        randomVisitResume = null
        searchHighlight = null
        if (anchor.volumeId != selectedVolumeId) {
            selectedVolumeId = anchor.volumeId
            continuousPassages = emptyList()
            tableOfContents = emptyList()
            passages = emptyList()
        } else if (passages.none { it.ordinal == anchor.ordinal }) {
            passages = emptyList()
        }
        focusOrdinal = anchor.ordinal
        focusCharacterOffset = anchor.characterOffset
        currentAnchor = anchor
        currentPageEnd = null
        bookmarksOpen = false
        navigationOpen = false
        chromeVisible = false
    }

    if (newsOpen) {
        NewsScreen(
            items = news.items,
            newIds = newsNewIds,
            onDismiss = {
                newsOpen = false
                navigationOpen = newsOpenedFromNavigation
            },
        )
        return
    }

    if (bookmarksOpen) {
        BookmarksScreen(
            bookmarks = bookmarks,
            onOpen = { bookmark -> openAnchor(bookmark.anchor) },
            onRemove = { bookmark -> bookmarks = bookmarkStore.remove(listOf(bookmark.clientId)) },
            onDismiss = {
                bookmarksOpen = false
                navigationOpen = true
            },
        )
        return
    }

    if (searchOpen) {
        SearchScreen(
            volumes = volumes,
            onDismiss = {
                searchOpen = false
                // La barre supérieure recouvrirait la première ligne de la page d'arrivée,
                // c'est-à-dire précisément le passage demandé : on la masque après un saut.
                chromeVisible = false
            },
            onSearch = { query, volumeId, exactPhrase ->
                withContext(Dispatchers.IO) {
                    repository.search(
                        rawQuery = query,
                        volumeId = volumeId,
                        exactPhrase = exactPhrase,
                    )
                }
            },
            onResultSelected = { result ->
                if (
                    result.passage.volumeId != selectedVolumeId ||
                    passages.none { it.ordinal == result.passage.ordinal }
                ) {
                    passages = emptyList()
                }
                selectedVolumeId = result.passage.volumeId
                focusOrdinal = result.passage.ordinal
                focusCharacterOffset = result.matchCharacterOffset
                searchHighlight = TextHighlight(
                    volumeId = result.passage.volumeId,
                    ordinal = result.passage.ordinal,
                    start = result.matchCharacterOffset,
                    length = result.matchLength,
                ).takeIf { result.matchLength > 0 }
                currentAnchor = TextAnchor(
                    result.passage.volumeId,
                    result.passage.ordinal,
                    result.matchCharacterOffset,
                )
                searchOpen = false
                randomVisitResume = null
                // La barre recouvrirait la première ligne de la page, où se trouve l'occurrence.
                chromeVisible = false
            },
        )
        return
    }

    if (creditsOpen) {
        val corpusInfo by produceState<CorpusInfo?>(initialValue = null, repository) {
            value = withContext(Dispatchers.IO) { runCatching { repository.loadCorpusInfo() }.getOrNull() }
        }
        CreditsScreen(
            corpus = corpusInfo,
            onDismiss = {
                creditsOpen = false
                navigationOpen = true
            },
        )
        return
    }

    val selectedVolume = volumes.firstOrNull { it.id == selectedVolumeId }
    val currentSection = tableOfContents.lastOrNull {
        it.level == 1 && it.isAtOrBefore(currentAnchor)
    } ?: tableOfContents.lastOrNull { it.isAtOrBefore(currentAnchor) }
    // Tant que la fin de la page n'est pas connue (juste après un saut), seul un signet posé
    // exactement à l'ancrage compte : on ne revendique jamais un signet d'une autre page.
    val pageEnd = currentPageEnd?.takeIf {
        it.volumeId == currentAnchor.volumeId && it.compareInVolume(currentAnchor) > 0
    }
    val pageBookmarks = if (pageEnd == null) {
        bookmarks.filter { it.anchor == currentAnchor }
    } else {
        bookmarks.filter { it.anchor.isInRange(currentAnchor, pageEnd) }
    }

    fun togglePageBookmark() {
        if (pageBookmarks.isNotEmpty()) {
            bookmarks = bookmarkStore.remove(pageBookmarks.map { it.clientId })
            bookmarkNotice = "Signet retiré"
            return
        }
        val anchor = currentAnchor
        if (anchor.volumeId.isBlank()) return
        val heading = tableOfContents
            .lastOrNull { it.level < BOOKMARK_SECTION_LEVEL && it.isAtOrBefore(anchor) }
            ?.title
        appScope.launch {
            val anchorContext = withContext(Dispatchers.IO) {
                runCatching { repository.anchorContext(anchor) }.getOrNull()
            }
            if (anchorContext == null) {
                bookmarkNotice = "Le signet n’a pas pu être enregistré."
            } else {
                bookmarks = bookmarkStore.add(anchor, anchorContext, heading)
                bookmarkNotice = "Signet ajouté"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .exposeTestTagsToSystem(),
    ) {
        when {
            errorMessage != null -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                ErrorPane(errorMessage.orEmpty())
            }
            loading && passages.isEmpty() -> CircularProgressIndicator(
                Modifier.align(Alignment.Center).safeDrawingPadding(),
            )
            readingMode == ReadingMode.Continuous -> ContinuousReader(
                passages = continuousPassages,
                settings = typography,
                focusOrdinal = focusOrdinal,
                focusCharacterOffset = focusCharacterOffset,
                highlight = searchHighlight,
                volumeCharacterCount = selectedVolume?.characterCount ?: 0,
                onToggleChrome = { chromeVisible = !chromeVisible },
                onPositionChanged = { anchor, progress ->
                    currentAnchor = anchor
                    // En lecture continue, le signet marque le passage en haut de l'écran.
                    currentPageEnd = anchor.copy(ordinal = anchor.ordinal + 1, characterOffset = 0)
                    volumeProgress = progress
                },
            )
            else -> PaginatedReader(
                passages = passages,
                settings = typography,
                focusOrdinal = focusOrdinal,
                focusCharacterOffset = focusCharacterOffset,
                highlight = searchHighlight,
                windowCharacterOffset = windowCharacterOffset,
                volumeCharacterCount = selectedVolume?.characterCount
                    ?: passages.sumOf { it.text.length },
                volumeBlockCount = selectedVolume?.blockCount ?: passages.size,
                turnRequest = turnRequest,
                pageTrail = pageTrail,
                onToggleChrome = { chromeVisible = !chromeVisible },
                onPositionChanged = { anchor, endAnchor, progress ->
                    currentAnchor = anchor.copy(volumeId = selectedVolumeId)
                    currentPageEnd = endAnchor.copy(volumeId = selectedVolumeId)
                    volumeProgress = progress
                },
                onPageAvailabilityChanged = { previous, next ->
                    canPagePrevious = previous
                    canPageNext = next
                },
                onWindowRequested = { ordinal, characterOffset, trail ->
                    pageTrail = trail
                    focusOrdinal = ordinal
                    focusCharacterOffset = characterOffset
                },
            )
        }

        randomVisitResume?.let { resume ->
            RandomVisitBanner(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(bottom = if (chromeVisible) 88.dp else 12.dp),
                onReturn = {
                    randomVisitResume = null
                    if (resume.volumeId != selectedVolumeId) {
                        searchHighlight = null
                        selectedVolumeId = resume.volumeId
                        continuousPassages = emptyList()
                        tableOfContents = emptyList()
                        passages = emptyList()
                    } else if (passages.none { it.ordinal == resume.ordinal }) {
                        passages = emptyList()
                    }
                    focusOrdinal = resume.ordinal
                    focusCharacterOffset = resume.characterOffset
                    currentAnchor = resume
                    chromeVisible = false
                },
                onKeepReadingHere = { randomVisitResume = null },
            )
        }

        news.bannerItem?.takeIf { errorMessage == null && passages.isNotEmpty() }?.let { item ->
            NewsBanner(
                item = item,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = if (chromeVisible) 76.dp else 12.dp),
                onOpen = { openNews(fromNavigation = false) },
                onClose = { news = newsRepository.markSeen(listOf(item.id)) },
            )
        }

        bookmarkNotice?.let { notice ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 76.dp)
                    .testTag("bookmark_notice"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 3.dp,
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        ReaderChrome(
            visible = chromeVisible,
            pageBookmarked = pageBookmarks.isNotEmpty(),
            onToggleBookmark = {
                togglePageBookmark()
                chromeVisible = true
            },
            readingMode = readingMode,
            sectionTitle = currentSection?.title
                ?.let(::compactSectionLabel)
                ?: selectedVolume?.title.orEmpty(),
            volumeTitle = selectedVolume?.title.orEmpty(),
            progress = volumeProgress,
            canGoPrevious = canPagePrevious,
            canGoNext = canPageNext,
            onNavigation = {
                navigationOpen = true
                chromeVisible = true
            },
            onSearch = {
                searchOpen = true
                chromeVisible = false
            },
            onTypography = {
                settingsOpen = true
                chromeVisible = true
            },
            onPrevious = {
                turnSequence += 1
                turnRequest = PageTurnRequest(turnSequence, -1)
                chromeVisible = true
            },
            onNext = {
                turnSequence += 1
                turnRequest = PageTurnRequest(turnSequence, 1)
                chromeVisible = true
            },
        )
    }

    LaunchedEffect(navigationOpen) {
        if (!navigationOpen) sectionNotice = null
    }

    fun openSection(entry: TableOfContentsEntry) {
        searchHighlight = null
        sectionNotice = null
        if (entry.volumeId != selectedVolumeId) {
            selectedVolumeId = entry.volumeId
            continuousPassages = emptyList()
            tableOfContents = emptyList()
            passages = emptyList()
        } else if (passages.none { it.ordinal == entry.ordinal }) {
            passages = emptyList()
        }
        focusOrdinal = entry.ordinal
        focusCharacterOffset = entry.characterOffset
        currentAnchor = TextAnchor(entry.volumeId, entry.ordinal, entry.characterOffset)
        navigationOpen = false
        chromeVisible = false
    }

    if (navigationOpen) {
        ReaderNavigationScreen(
            volumes = volumes,
            selectedVolumeId = selectedVolumeId,
            entries = tableOfContents,
            currentOrdinal = currentAnchor.ordinal,
            currentCharacterOffset = currentAnchor.characterOffset,
            readingMode = readingMode,
            sectionNotice = sectionNotice,
            onVolumeSelected = { volumeId ->
                if (volumeId != selectedVolumeId) {
                    randomVisitResume = null
                    passages = emptyList()
                    searchHighlight = null
                    selectedVolumeId = volumeId
                    focusOrdinal = 0
                    focusCharacterOffset = 0
                    currentAnchor = TextAnchor(volumeId, 0)
                    continuousPassages = emptyList()
                    tableOfContents = emptyList()
                }
            },
            onEntrySelected = { entry ->
                randomVisitResume = null
                if (passages.none { it.ordinal == entry.ordinal }) {
                    passages = emptyList()
                }
                focusOrdinal = entry.ordinal
                focusCharacterOffset = entry.characterOffset
                currentAnchor = TextAnchor(
                    entry.volumeId,
                    entry.ordinal,
                    entry.characterOffset,
                )
                navigationOpen = false
                // Comme après une recherche : le début de la section ne doit pas être caché par la barre.
                chromeVisible = false
            },
            onReadingModeChanged = { mode ->
                focusOrdinal = currentAnchor.ordinal
                focusCharacterOffset = currentAnchor.characterOffset
                readingMode = mode
            },
            onSectionStep = { direction ->
                val anchor = currentAnchor
                appScope.launch {
                    val target = withContext(Dispatchers.IO) {
                        repository.neighbourSection(anchor.volumeId, anchor.ordinal, direction)
                    }
                    if (target != null) {
                        openSection(target)
                    } else {
                        sectionNotice = if (direction < 0) "Vous êtes à la première section." else "Vous êtes à la dernière section."
                    }
                }
            },
            onRandomSection = {
                appScope.launch {
                    val target = withContext(Dispatchers.IO) { repository.randomSection() }
                    if (target != null) {
                        if (randomVisitResume == null) randomVisitResume = currentAnchor
                        openSection(target)
                    }
                }
            },
            onSearch = {
                navigationOpen = false
                searchOpen = true
            },
            newsCount = news.items.size,
            newsUnreadCount = news.unreadIds.size,
            onNews = { openNews(fromNavigation = true) },
            bookmarkCount = bookmarks.size,
            onBookmarks = {
                navigationOpen = false
                bookmarksOpen = true
            },
            onCredits = {
                navigationOpen = false
                creditsOpen = true
            },
            onDismiss = { navigationOpen = false },
        )
    }

    if (settingsOpen) {
        TypographySheet(
            settings = typography,
            ambiance = ambiance,
            onAmbianceChanged = onAmbianceChanged,
            onSettingsChanged = {
                focusOrdinal = currentAnchor.ordinal
                focusCharacterOffset = currentAnchor.characterOffset
                typography = it
            },
            onDismiss = { settingsOpen = false },
        )
    }

}

private data class PageTurnRequest(val sequence: Int, val direction: Int)

/**
 * Pages déjà lues avant la fenêtre ouverte à ([ordinal], [characterOffset]), dans l'ordre :
 * le début de chacune, en passage et caractère. Le retour en arrière rouvre exactement ces
 * pages, au lieu de les recalculer depuis le début d'un passage, ce qui donnait d'autres
 * coupures, voire la page de titre deux fois (retour de test du 26/12/2026). Elle ne vaut que
 * pour cette fenêtre et cette mise en page ([layoutKey]) : tout autre déplacement l'oublie.
 */
private data class PageTrail(
    val ordinal: Int,
    val characterOffset: Int,
    val layoutKey: Any,
    val pageStarts: List<Pair<Int, Int>>,
)

private const val MAX_PAGE_TRAIL = 1_000

private enum class ReaderIcon {
    Contents,
    Bookmark,
    Search,
    Typography,
}

private const val BOOKMARK_NOTICE_MILLIS = 2_200L

/** Niveau des sections numérotées au sommaire : un signet retient la partie ou le chapitre au-dessus. */
private const val BOOKMARK_SECTION_LEVEL = 3

@Composable
private fun ReaderChrome(
    visible: Boolean,
    pageBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    readingMode: ReadingMode,
    sectionTitle: String,
    volumeTitle: String,
    progress: Float,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onNavigation: () -> Unit,
    onSearch: () -> Unit,
    onTypography: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
                .testTag("volume_progress"),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
            gapSize = 0.dp,
            drawStopIndicator = {},
        )

        ChromeEdgeScrim(
            visible = visible,
            modifier = Modifier.align(Alignment.TopCenter),
            atTop = true,
        )
        ChromeEdgeScrim(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            atTop = false,
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn() + slideInVertically { -it / 3 },
            exit = fadeOut() + slideOutVertically { -it / 3 },
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("reader_header"),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReaderIconButton(
                        icon = ReaderIcon.Contents,
                        description = "Ouvrir le sommaire",
                        testTag = "navigation_open",
                        onClick = onNavigation,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = onNavigation,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.66f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = sectionTitle.ifBlank { volumeTitle },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (sectionTitle.isNotBlank() && sectionTitle != volumeTitle) {
                                Text(
                                    text = volumeTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    ReaderIconButton(
                        icon = ReaderIcon.Bookmark,
                        description = if (pageBookmarked) {
                            "Retirer le signet de cette page"
                        } else {
                            "Marquer cette page d’un signet"
                        },
                        testTag = "bookmark_toggle",
                        selected = pageBookmarked,
                        onClick = onToggleBookmark,
                    )
                    Spacer(Modifier.width(4.dp))
                    ReaderIconButton(
                        icon = ReaderIcon.Search,
                        description = "Rechercher dans l’œuvre",
                        testTag = "search_open",
                        onClick = onSearch,
                    )
                    Spacer(Modifier.width(4.dp))
                    ReaderIconButton(
                        icon = ReaderIcon.Typography,
                        description = "Confort de lecture",
                        testTag = "typography_open",
                        onClick = onTypography,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
        ) {
            Surface(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (readingMode == ReadingMode.Paginated) {
                        PageNavigationButton(
                            pointsForward = false,
                            description = "Page précédente",
                            enabled = canGoPrevious,
                            testTag = "page_previous",
                            onClick = onPrevious,
                        )
                    }
                    Surface(
                        onClick = onNavigation,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.74f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = volumeProgressLabel(progress),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.testTag("page_counter"),
                            )
                            Text(
                                text = if (readingMode == ReadingMode.Paginated) {
                                    "Lecture par pages"
                                } else {
                                    "Lecture continue"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.68f),
                            )
                        }
                    }
                    if (readingMode == ReadingMode.Paginated) {
                        PageNavigationButton(
                            pointsForward = true,
                            description = "Page suivante",
                            enabled = canGoNext,
                            testTag = "page_next",
                            onClick = onNext,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChromeEdgeScrim(
    visible: Boolean,
    modifier: Modifier,
    atTop: Boolean,
) {
    val background = MaterialTheme.colorScheme.background
    val colors = if (atTop) {
        listOf(background, background.copy(alpha = 0.98f), Color.Transparent)
    } else {
        listOf(Color.Transparent, background.copy(alpha = 0.98f), background)
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (atTop) 104.dp else 132.dp)
                .background(Brush.verticalGradient(colors)),
        )
    }
}

@Composable
private fun ReaderIconButton(
    icon: ReaderIcon,
    description: String,
    testTag: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (icon == ReaderIcon.Bookmark) {
                    stateDescription = if (selected) "Page marquée" else "Page non marquée"
                }
            },
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.primary,
        shadowElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon == ReaderIcon.Typography) {
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LiterataFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            } else {
                val iconColor = LocalContentColor.current
                Canvas(Modifier.size(22.dp)) {
                    val strokeWidth = 2.dp.toPx()
                    when (icon) {
                        ReaderIcon.Contents -> {
                            val ys = listOf(5.dp.toPx(), 11.dp.toPx(), 17.dp.toPx())
                            ys.forEach { y ->
                                drawCircle(iconColor, radius = 1.4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(3.dp.toPx(), y))
                                drawLine(
                                    color = iconColor,
                                    start = androidx.compose.ui.geometry.Offset(7.dp.toPx(), y),
                                    end = androidx.compose.ui.geometry.Offset(20.dp.toPx(), y),
                                    strokeWidth = strokeWidth,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                        ReaderIcon.Search -> {
                            drawCircle(
                                color = iconColor,
                                radius = 6.5.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(9.5.dp.toPx(), 9.5.dp.toPx()),
                                style = Stroke(width = strokeWidth),
                            )
                            drawLine(
                                color = iconColor,
                                start = androidx.compose.ui.geometry.Offset(14.5.dp.toPx(), 14.5.dp.toPx()),
                                end = androidx.compose.ui.geometry.Offset(20.dp.toPx(), 20.dp.toPx()),
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                        ReaderIcon.Bookmark -> {
                            // Ruban de signet : rectangle échancré en bas, plein quand la page est marquée.
                            val ribbon = Path().apply {
                                moveTo(5.dp.toPx(), 2.dp.toPx())
                                lineTo(17.dp.toPx(), 2.dp.toPx())
                                lineTo(17.dp.toPx(), 20.dp.toPx())
                                lineTo(11.dp.toPx(), 15.dp.toPx())
                                lineTo(5.dp.toPx(), 20.dp.toPx())
                                close()
                            }
                            if (selected) {
                                drawPath(ribbon, iconColor)
                            } else {
                                drawPath(
                                    ribbon,
                                    iconColor,
                                    style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
                                )
                            }
                        }
                        ReaderIcon.Typography -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderNavigationScreen(
    volumes: List<Volume>,
    selectedVolumeId: String,
    entries: List<TableOfContentsEntry>,
    currentOrdinal: Int,
    currentCharacterOffset: Int,
    readingMode: ReadingMode,
    onVolumeSelected: (String) -> Unit,
    onEntrySelected: (TableOfContentsEntry) -> Unit,
    onReadingModeChanged: (ReadingMode) -> Unit,
    sectionNotice: String?,
    onSectionStep: (direction: Int) -> Unit,
    onRandomSection: () -> Unit,
    onSearch: () -> Unit,
    newsCount: Int,
    newsUnreadCount: Int,
    onNews: () -> Unit,
    bookmarkCount: Int,
    onBookmarks: () -> Unit,
    onCredits: () -> Unit,
    onDismiss: () -> Unit,
) {
    PlatformBackHandler(onBack = onDismiss)
    var volumeMenuOpen by remember { mutableStateOf(false) }
    var filter by remember(selectedVolumeId) { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val visibleEntries = remember(entries, filter) { filterNavigationEntries(entries, filter) }
    val selectedVolume = volumes.firstOrNull { it.id == selectedVolumeId }
    val activeEntry = entries.lastOrNull { entry ->
        entry.isAtOrBefore(
            TextAnchor(
                volumeId = selectedVolumeId,
                ordinal = currentOrdinal,
                characterOffset = currentCharacterOffset,
            ),
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageNavigationButton(
                    pointsForward = false,
                    description = "Revenir à la lecture",
                    enabled = true,
                    testTag = "navigation_close",
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Sommaire", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Choisissez un volume, puis une section.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CreditsButton(onClick = onCredits)
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("table_of_contents"),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Les commandes défilent avec la liste : aux grandes tailles de texte, elles
                // ne doivent jamais occuper tout l'écran et masquer les sections.
                item(key = "navigation_controls") {
                    Column {
                        Spacer(Modifier.height(18.dp))
                        Box {
                            Surface(
                                onClick = { volumeMenuOpen = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("volume_selector"),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("VOLUME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            selectedVolume?.title ?: "Choisir un volume",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text("⌄", style = MaterialTheme.typography.titleLarge)
                                }
                            }
                            DropdownMenu(
                                expanded = volumeMenuOpen,
                                onDismissRequest = { volumeMenuOpen = false },
                            ) {
                                volumes.forEach { volume ->
                                    DropdownMenuItem(
                                        modifier = Modifier.testTag("volume_option_${volume.id}"),
                                        text = { Text("${volume.position}. ${volume.title}") },
                                        onClick = {
                                            onVolumeSelected(volume.id)
                                            volumeMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onSearch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("navigation_search"),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("⌕", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Rechercher dans l’œuvre", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Mot, expression ou passage dans les sept volumes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onBookmarks,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("navigation_bookmarks"),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Signets", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                Text(
                                    bookmarkCountLabel(bookmarkCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.testTag("navigation_bookmark_count"),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onNews,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("navigation_news"),
                            shape = MaterialTheme.shapes.large,
                            color = if (newsUnreadCount > 0) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (newsUnreadCount > 0) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Actualités de la SAMP",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    newsCountLabel(newsCount, newsUnreadCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.testTag("navigation_news_count"),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ModeButton(
                                label = "Pages",
                                selected = readingMode == ReadingMode.Paginated,
                                modifier = Modifier.weight(1f),
                            ) { onReadingModeChanged(ReadingMode.Paginated) }
                            ModeButton(
                                label = "Continu",
                                selected = readingMode == ReadingMode.Continuous,
                                modifier = Modifier.weight(1f),
                            ) { onReadingModeChanged(ReadingMode.Continuous) }
                        }
                        Spacer(Modifier.height(10.dp))
                        // Au-delà de 150 % d'échelle de police, les trois libellés ne tiennent plus côte à côte :
                        // les boutons sont empilés sur toute la largeur plutôt que coupés au milieu d'un mot.
                        val stackSectionButtons = LocalDensity.current.fontScale >= 1.5f
                        val sectionButtons: List<Triple<String, String, String>> = listOf(
                            Triple("‹ Section", "Section précédente", "section_previous"),
                            Triple("Au hasard", "Ouvrir une section au hasard", "section_random"),
                            Triple("Section ›", "Section suivante", "section_next"),
                        )
                        val sectionActions: List<() -> Unit> = listOf({ onSectionStep(-1) }, onRandomSection, { onSectionStep(1) })
                        if (stackSectionButtons) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sectionButtons.forEachIndexed { index, (label, description, tag) ->
                                    SectionStepButton(
                                        label = label,
                                        description = description,
                                        testTag = tag,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = sectionActions[index],
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                sectionButtons.forEachIndexed { index, (label, description, tag) ->
                                    SectionStepButton(
                                        label = label,
                                        description = description,
                                        testTag = tag,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onClick = sectionActions[index],
                                    )
                                }
                            }
                        }
                        sectionNotice?.let { notice ->
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp).testTag("section_notice"),
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "SECTIONS DU VOLUME",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = "Parties, chapitres et sections numérotées comme sur lireproust.fr ; les repères indiquent l’étendue de chacune.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = filter,
                            onValueChange = { filter = it },
                            singleLine = true,
                            label = { Text("Filtrer : numéro, titre ou premiers mots", style = MaterialTheme.typography.bodyMedium) },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            // « OK » ferme le clavier : la liste filtrée redevient visible en entier.
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth().testTag("navigation_filter"),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (visibleEntries.isEmpty()) {
                    item(key = "toc_empty") {
                        Text(
                            if (entries.isEmpty()) "Aucune division n’est indiquée dans ce volume." else "Aucune section ne correspond.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = visibleEntries,
                        key = { _, entry ->
                            "${entry.ordinal}:${entry.characterOffset}:${entry.level}:${entry.title}"
                        },
                    ) { _, entry ->
                        val active = entry == activeEntry
                        val displayTitle = splitTocTitle(entry.title)
                        val nextBoundary = entries
                            .drop(entries.indexOf(entry) + 1)
                            .firstOrNull { following -> following.level <= entry.level }
                            ?.volumeCharacterOffset
                            ?: selectedVolume?.characterCount
                            ?: entry.volumeCharacterOffset
                        Surface(
                            onClick = { onEntrySelected(entry) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("toc_entry_${entry.ordinal}_${entry.characterOffset}"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (active) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 14.dp + ((entry.level - 1).coerceAtMost(2) * 12).dp,
                                    top = 10.dp,
                                    end = 14.dp,
                                    bottom = 10.dp,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (active) {
                                    Box(
                                        Modifier
                                            .width(4.dp)
                                            .height(30.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                CircleShape,
                                            ),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    displayTitle.eyebrow?.let { eyebrow ->
                                        Text(
                                            text = eyebrow,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = displayTitle.label,
                                        style = if (active) {
                                            MaterialTheme.typography.labelLarge
                                        } else {
                                            MaterialTheme.typography.bodyMedium
                                        },
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = tocRangeLabel(
                                        startCharacter = entry.volumeCharacterOffset,
                                        endCharacter = nextBoundary,
                                        volumeCharacterCount = selectedVolume?.characterCount ?: 0,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Filtre le sommaire comme le site : par numéro de section (« 37 » trouve la section 037),
 * par titre ou par premiers mots, sans tenir compte de la casse ni des accents.
 */
fun filterNavigationEntries(entries: List<TableOfContentsEntry>, query: String): List<TableOfContentsEntry> {
    val wanted = foldForFilter(query)
    if (wanted.isBlank()) return entries
    val number = wanted.toIntOrNull()
    fun sectionNumber(entry: TableOfContentsEntry): Int? =
        Regex("^section (\\d+)").find(foldForFilter(entry.title))?.groupValues?.get(1)?.toIntOrNull()
    // Un numéro tapé seul (« 87 ») désigne la section 087 : les titres et premiers mots qui
    // contiennent « 87 » ne s'y ajoutent pas. Ils ne servent que si aucune section ne porte ce numéro.
    if (number != null) {
        val byNumber = entries.filter { sectionNumber(it) == number }
        if (byNumber.isNotEmpty()) return byNumber
    }
    return entries.filter { entry -> foldForFilter(entry.title).contains(wanted) }
}

fun foldForFilter(value: String): String =
    canonicalDecomposition(value.lowercase())
        .filterNot { it.category.code.startsWith("M") }
        .replace('’', '\'')
        .replace(Regex("\\s+"), " ")
        .trim()

private fun TableOfContentsEntry.isAtOrBefore(anchor: TextAnchor): Boolean =
    ordinal < anchor.ordinal ||
        (ordinal == anchor.ordinal && characterOffset <= anchor.characterOffset)

fun tocEntryLabel(title: String): String = compactSectionLabel(title)

data class TocDisplayTitle(
    val eyebrow: String?,
    val label: String,
)

fun splitTocTitle(title: String): TocDisplayTitle {
    val parts = title.split(" — ", limit = 2)
    return if (parts.size == 2) {
        TocDisplayTitle(eyebrow = parts[0], label = parts[1])
    } else {
        TocDisplayTitle(eyebrow = null, label = tocEntryLabel(title))
    }
}

fun tocRangeLabel(
    startCharacter: Int,
    endCharacter: Int,
    volumeCharacterCount: Int,
): String {
    if (volumeCharacterCount <= 0) return "—"
    val startPercent = ((startCharacter.toFloat() / volumeCharacterCount) * 100)
        .toInt()
        .coerceIn(0, 100)
    val endPercent = ((endCharacter.toFloat() / volumeCharacterCount) * 100)
        .toInt()
        .coerceIn(startPercent, 100)
    val start = if (startPercent == 0) "début" else "$startPercent %"
    val end = if (endCharacter >= volumeCharacterCount) "fin" else "$endPercent %"
    return "$start–$end"
}

@Composable
private fun SectionStepButton(
    label: String,
    description: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .semantics { contentDescription = description }
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                // Deux lignes aux grandes tailles de texte plutôt qu'un libellé tronqué.
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun ModeButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(if (label == "Pages") "mode_pages" else "mode_continuous")
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
@Composable
fun PageNavigationButton(
    pointsForward: Boolean,
    description: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        },
        shadowElevation = if (enabled) 1.dp else 0.dp,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            val chevronColor = LocalContentColor.current
            Canvas(Modifier.size(22.dp)) {
                val left = size.width * 0.32f
                val right = size.width * 0.68f
                val top = size.height * 0.20f
                val middle = size.height * 0.50f
                val bottom = size.height * 0.80f
                val pointX = if (pointsForward) right else left
                val tailX = if (pointsForward) left else right
                val chevron = Path().apply {
                    moveTo(tailX, top)
                    lineTo(pointX, middle)
                    lineTo(tailX, bottom)
                }
                drawPath(
                    path = chevron,
                    color = chevronColor,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ContinuousReader(
    passages: List<Passage>,
    settings: TypographySettings,
    focusOrdinal: Int,
    focusCharacterOffset: Int,
    highlight: TextHighlight?,
    volumeCharacterCount: Int,
    onToggleChrome: () -> Unit,
    onPositionChanged: (TextAnchor, Float) -> Unit,
) {
    val listState = rememberLazyListState()
    val characterOffsets = remember(passages) {
        buildList {
            var offset = 0
            passages.forEach { passage ->
                add(offset)
                offset += passage.text.length
            }
        }
    }
    // Mise en page des paragraphes affichés, par ordinal : elle convertit un décalage en
    // caractères en position verticale, et inversement, pour que la lecture continue tienne
    // la même position que la lecture par pages, à la ligne près, même au milieu d'un long paragraphe.
    val layouts = remember(passages, settings) { HashMap<Int, PassageLayout>() }
    var restoring by remember { mutableStateOf(true) }
    LaunchedEffect(passages, focusOrdinal, focusCharacterOffset, settings) {
        if (passages.isEmpty()) return@LaunchedEffect
        restoring = true
        val focusIndex = passages.indexOfFirst { it.ordinal == focusOrdinal }.coerceAtLeast(0)
        listState.scrollToItem(focusIndex)
        if (focusCharacterOffset > 0) {
            val ordinal = passages[focusIndex].ordinal
            var layout = layouts[ordinal]
            var frames = 0
            while (layout == null && frames < 30) {
                withFrameNanos { }
                layout = layouts[ordinal]
                frames += 1
            }
            if (layout != null) {
                val offset = layout.displayOffset(focusCharacterOffset)
                val line = layout.result.getLineForOffset(offset)
                listState.scrollToItem(focusIndex, layout.result.getLineTop(line).toInt())
            }
        }
        restoring = false
    }
    LaunchedEffect(listState, passages, volumeCharacterCount) {
        snapshotFlow {
            if (restoring) null else listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
            .collect { visible ->
                val (index, scrollOffset) = visible ?: return@collect
                val passage = passages.getOrNull(index) ?: return@collect
                val characterOffset = layouts[passage.ordinal]
                    ?.let { it.logicalOffset(firstVisibleLineStart(it.result, scrollOffset)) }
                    ?: 0
                val progress = if (volumeCharacterCount > 0) {
                    ((characterOffsets.getOrElse(index) { 0 } + characterOffset).toFloat() / volumeCharacterCount)
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
                onPositionChanged(TextAnchor(passage.volumeId, passage.ordinal, characterOffset), progress)
            }
    }

    if (passages.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .displayCutoutPadding()
            .testTag("reader_continuous")
            .pointerInput(Unit) { detectTapGestures { onToggleChrome() } },
        contentPadding = PaddingValues(
            horizontal = settings.horizontalMarginDp.dp,
            vertical = READING_VERTICAL_MARGIN,
        ),
    ) {
        items(passages, key = { it.rowId }) { passage ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier.widthIn(max = MAX_READING_COLUMN_WIDTH).fillMaxWidth(),
                ) {
                    PassageText(
                        passage = passage,
                        settings = settings,
                        highlight = highlight?.takeIf { it.ordinal == passage.ordinal && it.volumeId == passage.volumeId },
                    ) { layouts[passage.ordinal] = it }
                    Spacer(Modifier.height(settings.paragraphSpacingDp.dp))
                }
            }
        }
    }
}

@Composable
private fun PassageText(
    passage: Passage,
    settings: TypographySettings,
    highlight: TextHighlight? = null,
    onBodyLayout: (PassageLayout) -> Unit = {},
) {
    val bodyStyle = readerTextStyle(settings)
    if (passage.isDedication()) {
        Text(
            text = formatDedication(passage.text),
            style = bodyStyle.copy(
                fontSize = (settings.fontSizeSp * 0.82f).sp,
                lineHeight = (settings.fontSizeSp * 1.25f).sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.End,
                textIndent = TextIndent.None,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 18.dp),
        )
    } else if (passage.isDisplayHeading()) {
        Text(
            text = formatReaderHeading(passage.text),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = (settings.fontSizeSp + 3f).sp,
                lineHeight = ((settings.fontSizeSp + 3f) * 1.3f).sp,
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 8.dp)
                .semantics { heading() },
        )
    } else {
        val highlightColor = searchHighlightColor()
        val softHyphenation = settings.hyphenation && !TEXT_ENGINE_HYPHENATES
        val hyphenated = remember(passage.text, softHyphenation) {
            if (softHyphenation) FrenchHyphenator.hyphenate(passage.text) else SoftHyphenatedText.unchanged(passage.text)
        }
        val body = remember(hyphenated, highlight, highlightColor) {
            buildAnnotatedString {
                append(hyphenated.display)
                if (highlight != null && highlight.length > 0 && highlight.start < passage.text.length) {
                    addStyle(
                        SpanStyle(background = highlightColor),
                        hyphenated.displayOffset(highlight.start),
                        hyphenated.displayOffset((highlight.start + highlight.length).coerceAtMost(passage.text.length)),
                    )
                }
            }
        }
        // iOS : le moteur coupe aux tirets conditionnels sans les dessiner ; ceux qui finissent une
        // ligne deviennent des traits d'union visibles (même longueur, décalages inchangés).
        var shown by remember(body) { mutableStateOf(body) }
        var fixedForWidth by remember(body) { mutableStateOf(-1) }
        var attempts by remember(body) { mutableStateOf(0 to -1) } // (essais, largeur)
        Text(
            text = shown,
            style = bodyStyle,
            onTextLayout = { layout ->
                onBodyLayout(PassageLayout(layout, hyphenated))
                val width = layout.layoutInput.constraints.maxWidth
                if (softHyphenation && hyphenated.insertions.isNotEmpty() && fixedForWidth != width) {
                    val atLineEnds = softHyphensAtLineEnds(layout, hyphenated.display).toSet()
                    val visible = shown.text.indices.filter {
                        shown.text[it] == VISIBLE_HYPHEN && hyphenated.display[it] == SOFT_HYPHEN
                    }.toSet()
                    val toShow = atLineEnds - visible
                    val toHide = visible - atLineEnds
                    val tries = if (attempts.second == width) attempts.first else 0
                    if ((toShow.isEmpty() && toHide.isEmpty()) || tries >= 3) {
                        fixedForWidth = width
                    } else {
                        attempts = (tries + 1) to width
                        shown = shown.withCharacterAt(toShow, VISIBLE_HYPHEN).withCharacterAt(toHide, SOFT_HYPHEN)
                    }
                }
            },
        )
    }
}

/** Mise en page d'un paragraphe affiché, avec la correspondance entre texte du corpus et texte affiché. */
class PassageLayout(val result: TextLayoutResult, private val hyphenation: SoftHyphenatedText) {
    fun displayOffset(logical: Int): Int = hyphenation.displayOffset(logical)
    fun logicalOffset(display: Int): Int = hyphenation.logicalOffset(display)
}

/** Fond de l'occurrence de recherche surlignée dans le lecteur, lisible dans les trois ambiances. */
@Composable
private fun searchHighlightColor(): Color = MaterialTheme.colorScheme.primaryContainer



/**
 * Premier caractère de la première ligne entièrement visible quand le paragraphe est décalé
 * de `scrollOffset` pixels vers le haut ; 0 si le paragraphe commence à l'écran.
 */
fun firstVisibleLineStart(layout: TextLayoutResult, scrollOffset: Int): Int {
    if (scrollOffset <= 0 || layout.lineCount == 0) return 0
    var line = layout.getLineForVerticalPosition(scrollOffset.toFloat())
    if (layout.getLineTop(line) < scrollOffset - 1 && line < layout.lineCount - 1) line += 1
    return layout.getLineStart(line)
}

@Composable
private fun readerTextStyle(settings: TypographySettings): TextStyle = MaterialTheme.typography.bodyLarge.copy(
    fontFamily = LiterataFontFamily,
    fontSize = settings.fontSizeSp.sp,
    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
    textAlign = if (settings.justified) TextAlign.Justify else TextAlign.Start,
    textIndent = TextIndent(firstLine = (settings.fontSizeSp * settings.firstLineIndentEm).sp),
    lineBreak = LineBreak.Paragraph,
    hyphens = if (settings.hyphenation) Hyphens.Auto else Hyphens.None,
    localeList = LocaleList(Locale("fr-FR")),
    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.94f),
)

@Composable
private fun PaginatedReader(
    passages: List<Passage>,
    settings: TypographySettings,
    focusOrdinal: Int,
    focusCharacterOffset: Int,
    highlight: TextHighlight?,
    windowCharacterOffset: Int,
    volumeCharacterCount: Int,
    volumeBlockCount: Int,
    turnRequest: PageTurnRequest,
    pageTrail: PageTrail?,
    onToggleChrome: () -> Unit,
    onPositionChanged: (anchor: TextAnchor, endAnchor: TextAnchor, progress: Float) -> Unit,
    onPageAvailabilityChanged: (canGoPrevious: Boolean, canGoNext: Boolean) -> Unit,
    onWindowRequested: (ordinal: Int, characterOffset: Int, trail: PageTrail?) -> Unit,
) {
    val highlightColor = searchHighlightColor()
    val visibleHighlight = highlight?.takeIf { mark -> passages.any { it.volumeId == mark.volumeId } }
    val softHyphenation = settings.hyphenation && !TEXT_ENGINE_HYPHENATES
    val document = remember(passages, focusOrdinal, focusCharacterOffset, settings.fontSizeSp, visibleHighlight, highlightColor, softHyphenation) {
        buildReaderDocument(
            passages = passages,
            focusOrdinal = focusOrdinal,
            bodyFontSizeSp = settings.fontSizeSp,
            focusCharacterOffset = focusCharacterOffset,
            highlight = visibleHighlight,
            highlightColor = highlightColor,
            softHyphenation = softHyphenation,
        )
    }
    val style = readerTextStyle(settings)
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val density = LocalDensity.current
    // Dernière demande de page déjà exécutée. Elle survit au changement de fenêtre et n'est
    // jamais rejouée quand la vue paginée est recomposée (bascule de mode, nouvelle fenêtre,
    // réglages) : sans cela, un changement de fenêtre avançait d'une page de trop.
    var handledTurnSequence by remember { mutableStateOf(turnRequest.sequence) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .displayCutoutPadding()
            .testTag("reading_viewport"),
    ) {
        val horizontalPadding = settings.horizontalMarginDp.dp
        val textColumnWidth = (maxWidth - horizontalPadding * 2)
            .coerceAtMost(MAX_READING_COLUMN_WIDTH)
        val widthPx = with(density) { textColumnWidth.roundToPx() }
        val heightPx = with(density) {
            (
                maxHeight -
                    READING_VERTICAL_MARGIN * 2 -
                    READER_TEXT_VERTICAL_PADDING * 2
                ).roundToPx()
        }
        val paginated = remember(document.text, document.focusOffset, style, widthPx, heightPx, softHyphenation) {
            paginateDocument(
                document.text,
                measurer,
                style,
                widthPx,
                heightPx,
                forcedBreak = document.focusOffset.takeIf { it > 0 },
                visibleHyphens = softHyphenation,
            )
        }
        val measuredPages = paginated.pages
        val windowReachesVolumeEnd = (passages.lastOrNull()?.ordinal ?: -1) + 1 >= volumeBlockCount
        // La dernière page d'une fenêtre s'arrête là où s'arrête le texte chargé, pas là où la
        // page est pleine : elle n'est pas montrée. La page suivante est calculée dans une
        // nouvelle fenêtre qui commence exactement à son premier caractère, si bien qu'une page
        // est toujours la même pour un même ancrage (reprise, signet, changement de mode).
        val layoutKey = listOf(widthPx, heightPx, style, softHyphenation)
        val trail = pageTrail?.takeIf {
            it.ordinal == focusOrdinal && it.characterOffset == focusCharacterOffset && it.layoutKey == layoutKey
        }
        val trailStarts = trail?.pageStarts.orEmpty()
        val pages = remember(measuredPages, windowReachesVolumeEnd, document.focusOffset, document.focusAtPassageEnd, trailStarts.isNotEmpty()) {
            val kept = truncatedWindowPagesRemoved(measuredPages, windowReachesVolumeEnd, document.focusOffset)
            // Les pages d'avant l'ancrage sont recalculées depuis le début du passage et ne sont
            // pas celles qui ont été lues : quand on sait lesquelles l'ont été, on rouvre celles-là.
            if (trailStarts.isNotEmpty() && !document.focusAtPassageEnd) {
                kept.dropWhile { it.startOffset < document.focusOffset }.ifEmpty { kept }
            } else {
                kept
            }
        }
        val continuation = remember(measuredPages, pages, document) {
            val lastShown = pages.lastOrNull()?.let { last -> measuredPages.indexOfFirst { it.startOffset == last.startOffset } } ?: -1
            measuredPages.getOrNull(lastShown + 1)?.let { hidden ->
                readerPositionForPage(document, hidden, windowCharacterOffset = 0, volumeCharacterCount = 1).anchor
            }
        }
        val initialPage = remember(pages, document.focusOffset, document.focusAtPassageEnd) {
            if (document.focusAtPassageEnd) {
                // Retour depuis la fenêtre suivante : la page qui finit avec le passage.
                pages.indexOfLast { it.endOffset <= document.focusOffset }.coerceAtLeast(0)
            } else {
                findPageIndexForOffset(pages, document.focusOffset)
            }
        }

        if (pages.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            key(document.text, style, widthPx, heightPx, focusOrdinal, focusCharacterOffset) {
                val pagerState = rememberPagerState(
                    initialPage = initialPage,
                    pageCount = { pages.size },
                )
                val scope = rememberCoroutineScope()
                val currentPage = pagerState.currentPage.coerceIn(0, pages.lastIndex)

                fun pageStart(page: MeasuredPage): Pair<Int, Int> =
                    readerPositionForPage(document, page, windowCharacterOffset = 0, volumeCharacterCount = 1)
                        .anchor.let { it.ordinal to it.characterOffset }

                fun forwardTrail(ordinal: Int, characterOffset: Int) = PageTrail(
                    ordinal = ordinal,
                    characterOffset = characterOffset,
                    layoutKey = layoutKey,
                    pageStarts = (trailStarts + pages.map(::pageStart)).distinct().takeLast(MAX_PAGE_TRAIL),
                )

                fun turnPage(direction: Int) {
                    if (direction < 0 && currentPage > 0) {
                        scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                    } else if (direction > 0 && currentPage < pages.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                    } else if (direction < 0 && trailStarts.isNotEmpty()) {
                        val (ordinal, characterOffset) = trailStarts.last()
                        onWindowRequested(
                            ordinal,
                            characterOffset,
                            PageTrail(ordinal, characterOffset, layoutKey, trailStarts.dropLast(1)),
                        )
                    } else if (direction < 0) {
                        val previousOrdinal = (passages.firstOrNull()?.ordinal ?: 0) - 1
                        if (previousOrdinal >= 0) onWindowRequested(previousOrdinal, PASSAGE_END_OFFSET, null)
                    } else if (continuation != null) {
                        onWindowRequested(
                            continuation.ordinal,
                            continuation.characterOffset,
                            forwardTrail(continuation.ordinal, continuation.characterOffset),
                        )
                    } else {
                        val nextOrdinal = (passages.lastOrNull()?.ordinal ?: -1) + 1
                        if (nextOrdinal < volumeBlockCount) onWindowRequested(nextOrdinal, 0, forwardTrail(nextOrdinal, 0))
                    }
                }

                LaunchedEffect(pagerState, document.text, windowCharacterOffset, volumeCharacterCount) {
                    snapshotFlow { pagerState.settledPage }
                        .distinctUntilChanged()
                        .collect { pageIndex ->
                            val position = readerPositionForPage(
                                document = document,
                                page = pages[pageIndex.coerceIn(0, pages.lastIndex)],
                                windowCharacterOffset = windowCharacterOffset,
                                volumeCharacterCount = volumeCharacterCount,
                            )
                            onPositionChanged(position.anchor, position.endAnchor, position.progress)
                            onPageAvailabilityChanged(
                                pageIndex > 0 || (passages.firstOrNull()?.ordinal ?: 0) > 0 || trailStarts.isNotEmpty(),
                                pageIndex < pages.lastIndex || continuation != null || !windowReachesVolumeEnd,
                            )
                        }
                }

                LaunchedEffect(turnRequest.sequence) {
                    if (turnRequest.sequence > handledTurnSequence && turnRequest.direction != 0) {
                        handledTurnSequence = turnRequest.sequence
                        turnPage(turnRequest.direction)
                    }
                }

                // Glissement au-delà de la première ou de la dernière page de la fenêtre chargée :
                // le pager ne peut plus défiler, le geste tourne la page comme les flèches, qui
                // chargent la fenêtre voisine (sans cela, le glissement semblait cesser de marcher).
                val edgeSwipeThresholdPx = with(density) { EDGE_SWIPE_THRESHOLD.toPx() }
                val latestTurnPage by rememberUpdatedState<(Int) -> Unit>({ direction -> turnPage(direction) })
                val edgeSwipe = remember(pagerState, edgeSwipeThresholdPx) {
                    object : NestedScrollConnection {
                        var pending = 0f
                        var fired = false

                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            if (source != NestedScrollSource.UserInput || fired) return Offset.Zero
                            pending += available.x
                            if (pending <= -edgeSwipeThresholdPx) {
                                fired = true
                                latestTurnPage(1)
                            } else if (pending >= edgeSwipeThresholdPx) {
                                fired = true
                                latestTurnPage(-1)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            pending = 0f
                            fired = false
                            return Velocity.Zero
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = READING_VERTICAL_MARGIN,
                            bottom = READING_VERTICAL_MARGIN,
                        ),
                ) {
                    // Le pager occupe toute la largeur de l'écran : les zones de toucher latérales
                    // comprennent les marges, et deux pages voisines restent séparées par les marges
                    // pendant qu'on tourne la page (leurs lignes ne se touchent plus).
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .nestedScroll(edgeSwipe)
                            .pointerInput(pages, currentPage) {
                                detectTapGestures { position ->
                                    when {
                                        position.x < size.width * 0.30f -> turnPage(-1)
                                        position.x > size.width * 0.70f -> turnPage(1)
                                        else -> onToggleChrome()
                                    }
                                }
                            }
                            .testTag("reader_paginated"),
                        beyondViewportPageCount = 1,
                        // Pas d'étirement en bout de fenêtre : il déformait la page et la laissait
                        // paraître arrêtée à mi-course.
                        overscrollEffect = null,
                    ) { page ->
                        val pageData = pages[page]
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Text(
                                text = pageText(
                                    paginated.text,
                                    pageData.startOffset,
                                    paginated.text.length,
                                    style.hasFirstLineIndent(),
                                ),
                                style = style,
                                maxLines = pageData.lineCount,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier
                                    .width(textColumnWidth)
                                    .fillMaxHeight()
                                    .clipToBounds()
                                    .padding(vertical = READER_TEXT_VERTICAL_PADDING)
                                    .semantics {
                                        this[SemanticsProperties.Text] = listOf(pageData.text)
                                    }
                                    .testTag("page_text"),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Phrase d'exemple des réglages : elle suit aussi les marges, comme la page (retour du 30/12/2026). */
@Composable
fun TypographyPreview(settings: TypographySettings) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("typography_preview"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.background,
    ) {
        Text(
            text = "Longtemps, je me suis couché de bonne heure.",
            style = readerTextStyle(settings).copy(
                fontSize = settings.fontSizeSp.coerceAtMost(24f).sp,
            ),
            modifier = Modifier
                .padding(horizontal = settings.horizontalMarginDp.dp, vertical = 18.dp)
                .testTag("typography_preview_text"),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypographySheet(
    settings: TypographySettings,
    ambiance: ReaderAmbiance,
    onAmbianceChanged: (ReaderAmbiance) -> Unit,
    onSettingsChanged: (TypographySettings) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
        ) {
            item {
                Text("Confort de lecture", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ajustez la page sans perdre votre position.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                TypographyPreview(settings)
                Spacer(Modifier.height(16.dp))
                Text(
                    "AMBIANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                AmbianceButtons(ambiance, onAmbianceChanged)
                Spacer(Modifier.height(16.dp))
                Text(
                    "PROFILS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                TypographyProfileButtons(onSettingsChanged)
                Spacer(Modifier.height(22.dp))
            }
            item {
                SettingSlider("Corps", settings.fontSizeSp, 16f..32f, "${settings.fontSizeSp.toInt()} pt") {
                    onSettingsChanged(settings.copy(fontSizeSp = it))
                }
            }
            item {
                SettingSlider("Interligne", settings.lineHeightMultiplier, 1.25f..2f, formatFrenchDecimal(settings.lineHeightMultiplier, 2)) {
                    onSettingsChanged(settings.copy(lineHeightMultiplier = it))
                }
            }
            item {
                SettingSlider("Marges", settings.horizontalMarginDp, 12f..56f, "${settings.horizontalMarginDp.toInt()} dp") {
                    onSettingsChanged(settings.copy(horizontalMarginDp = it))
                }
            }
            item {
                SettingSlider("Entre les paragraphes", settings.paragraphSpacingDp, 0f..36f, "${settings.paragraphSpacingDp.toInt()} dp") {
                    onSettingsChanged(settings.copy(paragraphSpacingDp = it))
                }
            }
            item {
                SettingSlider("Retrait de première ligne", settings.firstLineIndentEm, 0f..1.8f, formatFrenchDecimal(settings.firstLineIndentEm, 1) + " em") {
                    onSettingsChanged(settings.copy(firstLineIndentEm = it))
                }
            }
            item {
                ToggleSetting(
                    label = "Texte justifié",
                    description = "Aligne les deux bords de la colonne.",
                    checked = settings.justified,
                    onCheckedChange = { onSettingsChanged(settings.copy(justified = it)) },
                )
                ToggleSetting(
                    label = "Césures françaises",
                    description = "Évite les grands blancs dans le texte justifié.",
                    checked = settings.hyphenation,
                    onCheckedChange = { onSettingsChanged(settings.copy(hyphenation = it)) },
                )
            }
        }
    }
}

private val AMBIANCE_CHOICES = listOf(
    ReaderAmbiance.Ivory to "Ivoire",
    ReaderAmbiance.Sepia to "Sépia",
    ReaderAmbiance.Night to "Nuit",
    ReaderAmbiance.System to "Système",
)

private val TYPOGRAPHY_PROFILES = listOf(
    "Littéraire" to TypographySettings(
        fontSizeSp = 20f,
        lineHeightMultiplier = 1.52f,
        horizontalMarginDp = 24f,
        paragraphSpacingDp = 16f,
        firstLineIndentEm = 0f,
        justified = true,
        hyphenation = true,
    ),
    "Accessible" to TypographySettings(
        fontSizeSp = 22f,
        lineHeightMultiplier = 1.65f,
        horizontalMarginDp = 24f,
        paragraphSpacingDp = 20f,
        firstLineIndentEm = 0f,
        justified = false,
        hyphenation = false,
    ),
    "Compact" to TypographySettings(
        fontSizeSp = 18f,
        lineHeightMultiplier = 1.42f,
        horizontalMarginDp = 20f,
        paragraphSpacingDp = 10f,
        firstLineIndentEm = 1.15f,
        justified = true,
        hyphenation = true,
    ),
)

@Composable
fun AmbianceButtons(ambiance: ReaderAmbiance, onAmbianceChanged: (ReaderAmbiance) -> Unit) {
    SettingButtonGrid(AMBIANCE_CHOICES.map { it.second }, columnChoices = listOf(4, 2, 1)) { index, modifier ->
        val (option, label) = AMBIANCE_CHOICES[index]
        AmbianceButton(
            label = label,
            selected = option == ambiance,
            testTag = "ambiance_${option.name.lowercase()}",
            modifier = modifier,
            onClick = { onAmbianceChanged(option) },
        )
    }
}

@Composable
fun TypographyProfileButtons(onSettingsChanged: (TypographySettings) -> Unit) {
    SettingButtonGrid(TYPOGRAPHY_PROFILES.map { it.first }, columnChoices = listOf(3, 1)) { index, modifier ->
        val (label, profile) = TYPOGRAPHY_PROFILES[index]
        TypographyProfileButton(label = label, modifier = modifier) { onSettingsChanged(profile) }
    }
}

/**
 * Boutons côte à côte tant que chaque libellé tient sur une ligne, sinon répartis sur plusieurs rangées :
 * en très grands caractères, « Accessible » et « Système » étaient coupés (30/12/2026).
 */
@Composable
private fun SettingButtonGrid(
    labels: List<String>,
    columnChoices: List<Int>,
    button: @Composable (Int, Modifier) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widestLabel = with(density) {
            labels.maxOf { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }.toDp()
        }
        val needed = widestLabel + SETTING_BUTTON_PADDING * 2 + 1.dp
        val columns = columnChoices.firstOrNull { count ->
            (maxWidth - SETTING_BUTTON_GAP * (count - 1)) / count >= needed
        } ?: columnChoices.last()
        Column(verticalArrangement = Arrangement.spacedBy(SETTING_BUTTON_GAP)) {
            labels.indices.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SETTING_BUTTON_GAP),
                ) {
                    row.forEach { index -> button(index, Modifier.weight(1f)) }
                }
            }
        }
    }
}

private val SETTING_BUTTON_GAP = 8.dp
private val SETTING_BUTTON_PADDING = 4.dp

@Composable
private fun AmbianceButton(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .semantics { this.selected = selected },
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = SETTING_BUTTON_PADDING)) {
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
private fun TypographyProfileButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = SETTING_BUTTON_PADDING)) {
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ToggleSetting(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Medium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Réglage à curseur. Le libellé passe à la ligne en très grands caractères ; la valeur reste entière. */
@Composable
fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(12.dp))
        Text(valueLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, softWrap = false, maxLines = 1)
    }
    Slider(value = value, onValueChange = onValueChange, valueRange = range)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ErrorPane(message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Le texte ne peut pas être affiché", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val CHROME_AUTO_HIDE_MILLIS = 7_000L
private val MAX_READING_COLUMN_WIDTH = 720.dp
private val READING_VERTICAL_MARGIN = 12.dp
private val READER_TEXT_VERTICAL_PADDING = 4.dp

/** Distance de glissement, au bout de la fenêtre chargée, qui tourne la page. */
private val EDGE_SWIPE_THRESHOLD = 48.dp

fun volumeProgressLabel(progress: Float): String {
    val percent = progress.coerceIn(0f, 1f) * 100f
    return when {
        percent < 0.05f -> "Début du volume"
        percent < 10f -> formatFrenchDecimal(percent, 1) + " % du volume"
        else -> "${percent.toInt()} % du volume"
    }
}

fun compactSectionLabel(title: String): String {
    val partPrefix = Regex(
        pattern = "^(PREMIÈRE|DEUXIÈME|TROISIÈME|QUATRIÈME|CINQUIÈME|SIXIÈME|SEPTIÈME)\\s+PARTIE\\s*[-—:]?\\s*",
        option = RegexOption.IGNORE_CASE,
    )
    return title.replace(partPrefix, "").ifBlank { title }
}

/**
 * Bandeau affiché pendant la consultation d'un passage tiré au hasard : le point de
 * reprise n'est pas déplacé tant que le lecteur ne choisit pas de poursuivre ici.
 */
@Composable
private fun RandomVisitBanner(
    onReturn: () -> Unit,
    onKeepReadingHere: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .testTag("random_visit_banner"),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = "Passage tiré au hasard. Votre point de reprise est conservé.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onReturn,
                    modifier = Modifier.testTag("random_visit_return"),
                ) { Text("Revenir à ma lecture") }
                TextButton(
                    onClick = onKeepReadingHere,
                    modifier = Modifier.testTag("random_visit_keep"),
                ) { Text("Lire à partir d’ici") }
            }
        }
    }
}
