package fr.samp.proustreader.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.text.drawText
import kotlin.test.Test

/**
 * Sonde (pas une assertion) : comment le moteur de texte iOS de Compose traite la césure.
 * Le résultat s'affiche dans le journal du flux iOS (« SONDE CÉSURE »).
 */
class HyphenationProbeTest {
    private val measurer = TextMeasurer(createFontFamilyResolver(), Density(1f), LayoutDirection.Ltr)

    private fun probe(label: String, text: String, hyphens: Hyphens) {
        val style = TextStyle(
            fontSize = 16.sp,
            textAlign = TextAlign.Justify,
            hyphens = hyphens,
            lineBreak = LineBreak.Paragraph,
        )
        val result = measurer.measure(AnnotatedString(text), style, constraints = Constraints(maxWidth = 150))
        val lines = (0 until result.lineCount).joinToString(" | ") { line ->
            val start = result.getLineStart(line)
            val end = result.getLineEnd(line, visibleEnd = true)
            val shown = text.substring(start, end).replace('­', '~')
            val right = result.getLineRight(line)
            val alone = measurer.measure(AnnotatedString(text.substring(start, end).replace("­", "")), style.copy(textAlign = TextAlign.Start, hyphens = Hyphens.None)).size.width
            "«$shown» droite=${right.toInt()} seul=$alone"
        }
        println("SONDE CÉSURE [$label] lignes=${result.lineCount} : $lines")
    }

    @Test
    fun sonde() {
        val plain = "Longtemps, je me suis couché de bonne heure. Parfois, à peine ma bougie éteinte, mes yeux se fermaient."
        val soft = "Long­temps, je me suis cou­ché de bonne heure. Par­fois, à peine ma bou­gie éteinte, mes yeux se fer­maient."
        probe("auto", plain, Hyphens.Auto)
        probe("aucune", plain, Hyphens.None)
        probe("tirets conditionnels + auto", soft, Hyphens.Auto)
        probe("tirets conditionnels + aucune", soft, Hyphens.None)
        traitsVisibles(soft)
    }

    private fun traitsVisibles(soft: String) {
        val style = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Justify, lineBreak = LineBreak.Paragraph)
        val first = measurer.measure(AnnotatedString(soft), style, constraints = Constraints(maxWidth = 150))
        val ends = (0 until first.lineCount).joinToString { line ->
            "${first.getLineEnd(line, visibleEnd = false)}/${first.getLineEnd(line, visibleEnd = true)}"
        }
        val shy = soft.indices.filter { soft[it] == '\u00AD' }
        val atEnds = softHyphensAtLineEnds(first, soft)
        println("SONDE CÉSURE [fins] tirets=$shy fins(faux/vrai)=$ends trouvés=$atEnds")
        val fixed = AnnotatedString(soft).withVisibleHyphens(atEnds)
        val second = measurer.measure(fixed, style, constraints = Constraints(maxWidth = 150))
        val lines = (0 until second.lineCount).joinToString(" | ") { line ->
            fixed.text.substring(second.getLineStart(line), second.getLineEnd(line, visibleEnd = true)).replace('\u00AD', '~')
        }
        println("SONDE CÉSURE [visibles] $lines ; gardés=${softHyphensAtLineEnds(second, soft)}")
        val paginated = paginateDocument(
            AnnotatedString(soft + " " + soft), measurer, style, maxWidthPx = 150, maxHeightPx = 120, visibleHyphens = true,
        )
        val pages = paginated.pages.joinToString(" || ") {
            paginated.text.text.substring(it.startOffset, it.endOffset).replace('\u00AD', '~').replace('\n', ' ')
        }
        println("SONDE CÉSURE [pages] ${paginated.pages.size} : $pages")
        for ((label, h) in listOf("auto" to Hyphens.Auto, "aucune" to Hyphens.None)) {
            val styled = style.copy(hyphens = h, textIndent = androidx.compose.ui.text.style.TextIndent(firstLine = 20.sp))
            val doc = paginateDocument(
                AnnotatedString(soft + "\n\n" + soft), measurer, styled, maxWidthPx = 150, maxHeightPx = 400, visibleHyphens = true,
            )
            val visibles = doc.text.text.count { it == VISIBLE_HYPHEN }
            val layout = measurer.measure(doc.text, styled, constraints = Constraints(maxWidth = 150))
            val ends = (0 until layout.lineCount).joinToString { "${layout.getLineEnd(it, visibleEnd = false)}" }
            if (label == "auto") {
                val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(170, layout.size.height + 10)
                surface.canvas.clear(org.jetbrains.skia.Color.WHITE)
                androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(
                    androidx.compose.ui.unit.Density(1f), LayoutDirection.Ltr,
                    surface.canvas.asComposeCanvas(),
                    androidx.compose.ui.geometry.Size(170f, layout.size.height + 10f),
                ) { drawText(layout) }
                val png = surface.makeImageSnapshot().encodeToData()!!.bytes
                @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
                println("SONDE CÉSURE [image] " + kotlin.io.encoding.Base64.encode(png))
            }
            println("SONDE CÉSURE [style $label] visibles=$visibles fins=$ends tirets=${soft.indices.filter { soft[it] == '\u00AD' }}")
        }
    }
}
