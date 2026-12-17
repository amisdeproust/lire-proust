package fr.samp.proustreader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.samp.proustreader.data.NewsItem
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Liste des actualités de la SAMP. [newIds] : actualités pas encore vues à l'ouverture de l'écran. */
@Composable
fun NewsScreen(
    items: List<NewsItem>,
    newIds: Set<String>,
    onDismiss: () -> Unit,
) {
    PlatformBackHandler(onBack = onDismiss)
    val uriHandler = LocalUriHandler.current
    Surface(
        modifier = Modifier.fillMaxSize().testTag("news_screen"),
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
                    description = "Revenir",
                    enabled = true,
                    testTag = "news_close",
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Actualités de la SAMP",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Société des Amis de Marcel Proust et des Amis de Combray",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            if (items.isEmpty()) {
                Text(
                    "Aucune actualité pour l’instant. Les nouvelles de l’association s’afficheront ici.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp).testTag("news_empty"),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("news_list"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        NewsRow(
                            item = item,
                            isNew = item.id in newIds,
                            onOpenLink = { url -> runCatching { uriHandler.openUri(url) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsRow(item: NewsItem, isNew: Boolean, onOpenLink: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("news_item_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 6.dp)) {
            Text(
                text = newsMetaLabel(item, isNew),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 2.dp).semantics { heading() },
            )
            if (item.summary.isNotEmpty()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            item.url?.let { url ->
                TextButton(
                    onClick = { onOpenLink(url) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("news_link_${item.id}")
                        .semantics { contentDescription = "Lire la suite sur le site de la SAMP : ${item.title}" },
                ) { Text("Lire la suite sur le site ›") }
            } ?: Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Bandeau annonçant une actualité importante non lue. Il se place au-dessus du texte, se ferme
 * d'un geste et ne revient plus pour cette actualité.
 */
@Composable
fun NewsBanner(
    item: NewsItem,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("news_banner")
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shadowElevation = 4.dp,
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp)) {
            Text(
                "ACTUALITÉ DE LA SAMP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp, end = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("news_banner_close"),
                ) { Text("Fermer") }
                TextButton(
                    onClick = onOpen,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("news_banner_open"),
                ) { Text("Lire") }
            }
        }
    }
}

/** « 2 décembre 2026 · Important · Nouveau ». */
fun newsMetaLabel(item: NewsItem, isNew: Boolean, zone: TimeZone = TimeZone.currentSystemDefault()): String =
    buildList {
        add(frenchDate(item.publishedAtMillis, zone))
        if (item.important) add("Important")
        if (isNew) add("Nouveau")
    }.joinToString(" · ")

@OptIn(ExperimentalTime::class)
fun frenchDate(epochMillis: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(zone).date
    val day = if (date.day == 1) "1er" else date.day.toString()
    return "$day ${FRENCH_MONTHS[date.month.ordinal]} ${date.year}"
}

private val FRENCH_MONTHS = listOf(
    "janvier", "février", "mars", "avril", "mai", "juin",
    "juillet", "août", "septembre", "octobre", "novembre", "décembre",
)

/** Libellé de l'entrée du sommaire. */
fun newsCountLabel(total: Int, unread: Int): String = when {
    total == 0 -> "Aucune"
    unread == 0 -> "À jour"
    unread == 1 -> "1 nouvelle"
    else -> "$unread nouvelles"
}
