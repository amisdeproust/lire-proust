package fr.samp.proustreader.data

import java.text.Normalizer

internal actual fun canonicalDecomposition(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
