package fr.samp.proustreader.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import fr.samp.proustreader.shared.R

actual val LiterataFontFamily: FontFamily = FontFamily(
    Font(resId = R.font.literata_variable, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(resId = R.font.literata_italic_variable, weight = FontWeight.Normal, style = FontStyle.Italic),
)
