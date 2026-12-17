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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.samp.proustreader.data.Bookmark
import fr.samp.proustreader.ui.theme.LiterataFontFamily

/** Liste des signets enregistrés sur l'appareil : ouvrir à la page marquée, ou retirer. */
@Composable
fun BookmarksScreen(
    bookmarks: List<Bookmark>,
    onOpen: (Bookmark) -> Unit,
    onRemove: (Bookmark) -> Unit,
    onDismiss: () -> Unit,
) {
    PlatformBackHandler(onBack = onDismiss)
    Surface(
        modifier = Modifier.fillMaxSize().testTag("bookmarks_screen"),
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
                    description = "Revenir au sommaire",
                    enabled = true,
                    testTag = "bookmarks_close",
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Signets",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        bookmarkCountLabel(bookmarks.size) + " · enregistrés sur cet appareil seulement",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            if (bookmarks.isEmpty()) {
                Text(
                    "Aucun signet pour l’instant. Pendant la lecture, touchez le ruban en haut de l’écran pour marquer la page.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp).testTag("bookmarks_empty"),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("bookmarks_list"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(bookmarks, key = { it.clientId }) { bookmark ->
                        BookmarkRow(bookmark, onOpen = { onOpen(bookmark) }, onRemove = { onRemove(bookmark) })
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkRow(bookmark: Bookmark, onOpen: () -> Unit, onRemove: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("bookmark_entry_${bookmark.clientId}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 10.dp, end = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = bookmarkLocationLabel(bookmark),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                bookmark.heading?.let { heading ->
                    Text(
                        text = compactSectionLabel(heading),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = bookmark.incipit,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = LiterataFontFamily,
                        fontStyle = FontStyle.Italic,
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onRemove,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("bookmark_remove_${bookmark.clientId}")
                    .semantics { contentDescription = "Retirer le signet : ${bookmark.incipit}" },
            ) { Text("Retirer") }
        }
    }
}

/** « Tome I, Du côté de chez Swann · section 001 », comme la référence d'une citation du site. */
fun bookmarkLocationLabel(bookmark: Bookmark): String = buildString {
    append("Tome ")
    append(romanNumeral(bookmark.volumePosition))
    append(", ")
    append(bookmark.volumeTitle)
    bookmark.sectionNumber?.let { append(" · section ").append(it) }
}

fun bookmarkCountLabel(count: Int): String = when (count) {
    0 -> "Aucun signet"
    1 -> "1 signet"
    else -> "$count signets"
}

fun romanNumeral(value: Int): String {
    if (value !in 1..3999) return value.toString()
    val numerals = listOf(
        1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
        50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I",
    )
    var remaining = value
    return buildString {
        numerals.forEach { (amount, symbol) ->
            while (remaining >= amount) {
                append(symbol)
                remaining -= amount
            }
        }
    }
}
