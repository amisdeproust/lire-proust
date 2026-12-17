package fr.samp.proustreader.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.samp.proustreader.data.CorpusInfo
import fr.samp.proustreader.data.CorpusSource
import fr.samp.proustreader.ui.theme.LiterataFontFamily

private const val WIKISOURCE_WORK_URL =
    "https://fr.wikisource.org/wiki/%C3%80_la_recherche_du_temps_perdu"
private const val SITE_READER_URL = "https://www.amisdeproust.fr/ressources/oeuvres-de-proust/lire"
private const val LITERATA_URL = "https://github.com/googlefonts/literata"
private const val OFL_URL = "https://openfontlicense.org/open-font-license-official-text/"

@Composable
fun CreditsButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .size(48.dp)
            .testTag("credits_open")
            .semantics {
                contentDescription = "À propos, crédits et licences"
                role = Role.Button
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "i",
                fontFamily = LiterataFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontStyle = FontStyle.Italic,
                fontSize = 21.sp,
            )
        }
    }
}

@Composable
fun CreditsScreen(corpus: CorpusInfo?, onDismiss: () -> Unit) {
    PlatformBackHandler(onBack = onDismiss)
    val uriHandler = LocalUriHandler.current
    val developerName = DEVELOPER_NAME
    val versionName = LocalLireProustPlatform.current.versionName

    Surface(
        modifier = Modifier.fillMaxSize().testTag("credits_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageNavigationButton(
                    pointsForward = false,
                    description = "Revenir au sommaire",
                    enabled = true,
                    testTag = "credits_close",
                    onClick = onDismiss,
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "À propos",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Crédits, sources et licences",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("credits_list"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(horizontal = 22.dp, vertical = 24.dp)) {
                            Text(
                                text = APP_NAME,
                                style = MaterialTheme.typography.displaySmall,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = buildAnnotatedString {
                                    append("Lecteur hors ligne d’")
                                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                                        append("À la recherche du temps perdu")
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Version $versionName",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                item {
                    CreditSection(
                        eyebrow = "CONCEPTION ET DÉVELOPPEMENT",
                        testTag = "credits_developer",
                    ) {
                        Text(
                            text = "Application conçue et développée par $developerName.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 25.sp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "© 2026 $developerName — code, interface et conception éditoriale de l’application.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    CreditSection(
                        eyebrow = "ŒUVRE ET CORPUS",
                        testTag = "credits_wikisource",
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                append("Marcel Proust (1871–1922), ")
                                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                                    append("À la recherche du temps perdu")
                                }
                                append(". L’œuvre originale est dans le domaine public.")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Transcription numérique et corrections collaboratives par les contributrices et contributeurs de Wikisource en français, d’après l’édition Gallimard de 1946, réutilisées sous licence Creative Commons Attribution – Partage dans les mêmes conditions (CC BY-SA). La version de la licence déclarée par la source est indiquée pour chaque tome ci-dessous.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Découpage en sections et préparation du texte : Société des Amis de Marcel Proust, pour le lecteur lireproust.fr, dont l’application reprend le corpus afin que chaque section et chaque paragraphe désignent le même passage.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        CreditLink(
                            label = "Consulter l’œuvre sur Wikisource",
                            testTag = "credits_wikisource_link",
                            onClick = { uriHandler.openUri(WIKISOURCE_WORK_URL) },
                        )
                        Spacer(Modifier.height(8.dp))
                        CreditLink(
                            label = "Lire Proust sur lireproust.fr",
                            testTag = "credits_site_link",
                            onClick = { uriHandler.openUri(SITE_READER_URL) },
                        )
                    }
                }

                item {
                    CreditSection(eyebrow = "TRANSFORMATIONS") {
                        Text(
                            text = "Le texte a été extrait des exports Wikisource, nettoyé des éléments de navigation et de mise en page, réduit à un balisage typographique strict, normalisé en Unicode et segmenté en sections et paragraphes. L’application l’indexe pour la recherche hors ligne, restitue les divisions éditoriales et adapte la typographie et la mise en pages.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        corpus?.notice?.takeIf(String::isNotBlank)?.let { notice ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = unwrapNotice(notice),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("credits_notice"),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Le texte de Marcel Proust n’est pas revendiqué comme une création originale de l’application. Wikisource, ses contributeurs et la Wikimedia Foundation n’approuvent ni ne parrainent cette application.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    SectionHeading(
                        eyebrow = "SOURCES EXACTES",
                        supporting = "Chaque lien ouvre la révision Wikisource utilisée et donne accès à son historique de contribution.",
                    )
                }

                items(corpus?.sources.orEmpty(), key = { it.revisionId }) { source ->
                    SourceRevisionCard(
                        source = source,
                        onClick = { uriHandler.openUri(source.revisionUrl) },
                        onLicenseClick = { uriHandler.openUri(source.licenseUrl) },
                    )
                }

                corpus?.version?.takeIf(String::isNotBlank)?.let { version ->
                    item {
                        Text(
                            text = "Version du corpus : $version",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp).testTag("credits_corpus_version"),
                        )
                    }
                }

                item {
                    CreditSection(eyebrow = "TYPOGRAPHIE") {
                        Text(
                            text = "Literata",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Copyright 2017 The Literata Project Authors. Police distribuée sous SIL Open Font License 1.1.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        CreditLink(
                            label = "Projet Literata",
                            onClick = { uriHandler.openUri(LITERATA_URL) },
                        )
                        Spacer(Modifier.height(8.dp))
                        CreditLink(
                            label = "Lire la SIL Open Font License 1.1",
                            onClick = { uriHandler.openUri(OFL_URL) },
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Césure française : motifs hyph-fr du paquet hyph-utf8, copyright 1994-2002 Daniel Flipo, Bernard Gaulle, 2016 Arthur Reutenauer, sous licence MIT.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                item {
                    Text(
                        text = "Cette application est un lecteur, non une édition critique. Malgré le soin apporté à la restitution, des erreurs peuvent subsister.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditSection(
    eyebrow: String,
    testTag: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag == null) Modifier else Modifier.testTag(testTag)),
        tonalElevation = 1.dp,
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            SectionHeading(eyebrow)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SectionHeading(eyebrow: String, supporting: String? = null) {
    Column {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        if (supporting != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CreditLink(
    label: String,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (testTag == null) Modifier else Modifier.testTag(testTag)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text("↗", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
        }
    }
}

@Composable
private fun SourceRevisionCard(source: CorpusSource, onClick: () -> Unit, onLicenseClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(source.volumeTitle, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Révision Wikisource n° ${source.revisionId} du ${source.revisionTimestamp.take(10)} · " +
                        "${source.contributorsCount} contributeurs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Licence déclarée : ${source.license}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .semantics { role = Role.Button }
                        .clickable(onClick = onLicenseClick),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text("↗", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
        }
    }
}

/**
 * La notice du site est un fichier texte coupé à environ 80 colonnes : on rejoint les lignes d'un
 * même paragraphe pour laisser l'écran composer le texte, en gardant les lignes vides et les
 * lignes de type « Rubrique : valeur » qui commencent un nouvel élément.
 */
fun unwrapNotice(notice: String): String =
    notice.trim().replace("\r\n", "\n")
        .split(Regex("\n\\s*\n"))
        .joinToString("\n\n") { paragraph ->
            paragraph.lines().map(String::trim).filter(String::isNotEmpty)
                .fold(StringBuilder()) { builder, line ->
                    val startsItem = Regex("^[\\p{Lu}][^:]{0,40} : ").containsMatchIn(line)
                    if (builder.isNotEmpty()) builder.append(if (startsItem) "\n" else " ")
                    builder.append(line)
                }
                .toString()
        }
