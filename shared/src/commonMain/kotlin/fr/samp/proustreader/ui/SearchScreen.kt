package fr.samp.proustreader.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.samp.proustreader.data.SearchResult
import fr.samp.proustreader.data.Volume
import fr.samp.proustreader.ui.theme.LiterataFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SearchScreen(
    volumes: List<Volume>,
    onDismiss: () -> Unit,
    onSearch: suspend (query: String, volumeId: String?, exactPhrase: Boolean) -> List<SearchResult>,
    onResultSelected: (SearchResult) -> Unit,
) {
    val platform = LocalLireProustPlatform.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedVolumeId by rememberSaveable { mutableStateOf<String?>(null) }
    var exactPhrase by rememberSaveable { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    PlatformBackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(query, selectedVolumeId, exactPhrase) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.length < MINIMUM_QUERY_LENGTH) {
            results = emptyList()
            searching = false
            searchError = null
            return@LaunchedEffect
        }
        searching = true
        searchError = null
        try {
            delay(SEARCH_DEBOUNCE_MILLIS)
            results = onSearch(normalizedQuery, selectedVolumeId, exactPhrase)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            results = emptyList()
            // Le message technique de SQLite n'est pas montré : il n'aiderait pas le lecteur.
            platform.warn("ProustSearch", "Recherche impossible", error)
            searchError = "La recherche n’a pas pu aboutir. Essayez d’autres mots, sans signes particuliers."
        } finally {
            searching = false
        }
    }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.statusBarsPadding(),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PageNavigationButton(
                        pointsForward = false,
                        description = "Retour à la lecture",
                        enabled = true,
                        testTag = "search_close",
                        onClick = onDismiss,
                    )
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("search_field"),
                        placeholder = { Text("Mot ou expression…", maxLines = 1) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.extraLarge,
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier
                                        .testTag("search_clear")
                                        .semantics { contentDescription = "Effacer la recherche" },
                                ) {
                                    val color = MaterialTheme.colorScheme.primary
                                    Canvas(Modifier.size(16.dp)) {
                                        val strokeWidth = 2.dp.toPx()
                                        drawLine(
                                            color = color,
                                            start = androidx.compose.ui.geometry.Offset(2.dp.toPx(), 2.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = StrokeCap.Round,
                                        )
                                        drawLine(
                                            color = color,
                                            start = androidx.compose.ui.geometry.Offset(size.width - 2.dp.toPx(), 2.dp.toPx()),
                                            end = androidx.compose.ui.geometry.Offset(2.dp.toPx(), size.height - 2.dp.toPx()),
                                            strokeWidth = strokeWidth,
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .fillMaxSize(),
            ) {
                SearchFilters(
                    volumes = volumes,
                    selectedVolumeId = selectedVolumeId,
                    exactPhrase = exactPhrase,
                    onVolumeSelected = { selectedVolumeId = it },
                    onExactPhraseChanged = { exactPhrase = it },
                )

                when {
                    query.isBlank() -> SearchWelcome(onSuggestionSelected = { query = it })
                    query.trim().length < MINIMUM_QUERY_LENGTH -> SearchHint()
                    searching -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.testTag("search_loading"))
                    }
                    searchError != null -> SearchMessage(
                        title = "Recherche indisponible",
                        body = searchError.orEmpty(),
                    )
                    results.isEmpty() -> SearchMessage(
                        title = "Aucune occurrence",
                        body = "Essayez un mot plus court, retirez le filtre de volume ou désactivez l’expression exacte.",
                    )
                    else -> SearchResults(
                        query = query,
                        exactPhrase = exactPhrase,
                        results = results,
                        volumes = volumes,
                        onResultSelected = { result ->
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onResultSelected(result)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchFilters(
    volumes: List<Volume>,
    selectedVolumeId: String?,
    exactPhrase: Boolean,
    onVolumeSelected: (String?) -> Unit,
    onExactPhraseChanged: (Boolean) -> Unit,
) {
    var volumeMenuOpen by remember { mutableStateOf(false) }
    val selectedVolume = volumes.firstOrNull { it.id == selectedVolumeId }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            Surface(
                onClick = { volumeMenuOpen = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_filter_all")
                    .semantics {
                        contentDescription = "Choisir le volume de recherche"
                    },
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "DANS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = selectedVolume?.title ?: "Tous les volumes",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val chevronColor = MaterialTheme.colorScheme.primary
                    Canvas(Modifier.size(width = 14.dp, height = 8.dp)) {
                        val strokeWidth = 1.8.dp.toPx()
                        drawLine(
                            color = chevronColor,
                            start = androidx.compose.ui.geometry.Offset(1.dp.toPx(), 1.dp.toPx()),
                            end = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height - 1.dp.toPx()),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = chevronColor,
                            start = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height - 1.dp.toPx()),
                            end = androidx.compose.ui.geometry.Offset(size.width - 1.dp.toPx(), 1.dp.toPx()),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
            DropdownMenu(
                expanded = volumeMenuOpen,
                onDismissRequest = { volumeMenuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Tous les volumes") },
                    onClick = {
                        onVolumeSelected(null)
                        volumeMenuOpen = false
                    },
                )
                volumes.forEach { volume ->
                    DropdownMenuItem(
                        text = { Text("${volume.position}. ${volume.title}") },
                        onClick = {
                            onVolumeSelected(volume.id)
                            volumeMenuOpen = false
                        },
                        modifier = Modifier.testTag("search_filter_${volume.id}"),
                    )
                }
            }
        }
        FilterChip(
            selected = exactPhrase,
            onClick = { onExactPhraseChanged(!exactPhrase) },
            label = { Text("Phrase exacte", maxLines = 1) },
            modifier = Modifier.testTag("search_exact_phrase"),
        )
    }
}

@Composable
private fun SearchWelcome(onSuggestionSelected: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text(
                    text = "Explorer l’œuvre",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = LiterataFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Retrouvez un mot, une phrase ou un souvenir parmi les sept volumes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "POUR COMMENCER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SearchSuggestion(
                        text = SEARCH_SUGGESTIONS[0],
                        modifier = Modifier.weight(1f),
                        onClick = onSuggestionSelected,
                    )
                    SearchSuggestion(
                        text = SEARCH_SUGGESTIONS[1],
                        modifier = Modifier.weight(1f),
                        onClick = onSuggestionSelected,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SearchSuggestion(
                        text = SEARCH_SUGGESTIONS[2],
                        modifier = Modifier.weight(1f),
                        onClick = onSuggestionSelected,
                    )
                    SearchSuggestion(
                        text = SEARCH_SUGGESTIONS[3],
                        modifier = Modifier.weight(1f),
                        onClick = onSuggestionSelected,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 15.dp)) {
                Text(
                    text = "Tout Proust, immédiatement",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "La recherche reste hors ligne et chaque résultat s’ouvre directement dans son contexte.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SearchSuggestion(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (String) -> Unit,
) {
    Surface(
        onClick = { onClick(text) },
        modifier = modifier.height(48.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = LiterataFontFamily,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

@Composable
private fun SearchHint() {
    SearchMessage(
        title = "Continuez à écrire",
        body = "Deux caractères suffisent pour lancer la recherche hors ligne.",
    )
}

@Composable
private fun SearchMessage(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchResults(
    query: String,
    exactPhrase: Boolean,
    results: List<SearchResult>,
    volumes: List<Volume>,
    onResultSelected: (SearchResult) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = if (results.size == SEARCH_RESULT_LIMIT) {
                "Les $SEARCH_RESULT_LIMIT premières occurrences"
            } else {
                "${results.size} occurrence${if (results.size > 1) "s" else ""}"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(results, key = { it.passage.rowId }) { result ->
                val volume = volumes.firstOrNull { it.id == result.passage.volumeId }
                SearchResultCard(
                    result = result,
                    volume = volume,
                    query = query,
                    exactPhrase = exactPhrase,
                    onClick = { onResultSelected(result) },
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: SearchResult,
    volume: Volume?,
    query: String,
    exactPhrase: Boolean,
    onClick: () -> Unit,
) {
    val progress = volume?.takeIf { it.blockCount > 0 }?.let {
        ((result.passage.ordinal + 1).toFloat() / it.blockCount * 100).roundToInt().coerceIn(0, 100)
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().testTag("search_result"),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        if (volume != null) append("${volume.position}. ")
                        append(result.volumeTitle)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (progress != null) {
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = "$progress %",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = highlightedExcerpt(result.passage.text, query, exactPhrase),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = LiterataFontFamily,
                    fontSize = 17.sp,
                    lineHeight = 25.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 5,
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = "Ouvrir dans le texte",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
fun highlightedExcerpt(
    source: String,
    query: String,
    exactPhrase: Boolean = false,
    maxLength: Int = 320,
): AnnotatedString {
    val excerpt = searchExcerpt(source, query, exactPhrase, maxLength)
    return AnnotatedString.Builder(excerpt.text).apply {
        excerpt.highlights.forEach { range ->
            addStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    background = MaterialTheme.colorScheme.primaryContainer,
                    fontWeight = FontWeight.SemiBold,
                ),
                range.first,
                range.last + 1,
            )
        }
    }.toAnnotatedString()
}

/** Extrait d'un résultat et occurrences à y surligner (positions dans [text]). */
data class SearchExcerpt(val text: String, val highlights: List<IntRange>)

/**
 * Extrait d'environ [maxLength] caractères autour de la première occurrence. Les occurrences sont
 * cherchées sans tenir compte des accents ni de la casse (« eglise » trouve « église ») et, en
 * expression exacte, seule l'expression entière compte : sans cela, l'extrait pouvait ne pas
 * contenir le mot trouvé, et « je me » surlignait chaque « je » et chaque « me ».
 */
fun searchExcerpt(source: String, query: String, exactPhrase: Boolean, maxLength: Int = 320): SearchExcerpt {
    val normalized = source.replace(Regex("\\s+"), " ").trim()
    val all = fr.samp.proustreader.data.SearchQuery.highlightRanges(normalized, query, exactPhrase)
    val firstMatch = all.firstOrNull()?.first ?: 0

    var start = (firstMatch - 90).coerceAtLeast(0)
    if (start > 0) {
        start = normalized.indexOf(' ', start).takeIf { it in (start + 1)..firstMatch }?.plus(1) ?: start
    }
    var end = (start + maxLength).coerceAtMost(normalized.length)
    if (end < normalized.length) {
        end = normalized.lastIndexOf(' ', end).takeIf { it > start } ?: end
    }
    val prefix = if (start > 0) "… " else ""
    val text = buildString {
        append(prefix)
        append(normalized.substring(start, end))
        if (end < normalized.length) append(" …")
    }
    val shift = prefix.length - start
    val highlights = all
        .filter { it.first >= start && it.last < end }
        .map { (it.first + shift)..(it.last + shift) }
    return SearchExcerpt(text, highlights)
}

private const val MINIMUM_QUERY_LENGTH = 2
private const val SEARCH_DEBOUNCE_MILLIS = 280L
private const val SEARCH_RESULT_LIMIT = 100
private val SEARCH_SUGGESTIONS = listOf("madeleine", "Combray", "mémoire", "temps perdu")
