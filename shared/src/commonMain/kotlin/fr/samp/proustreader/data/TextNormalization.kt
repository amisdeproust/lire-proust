package fr.samp.proustreader.data

/**
 * Décomposition canonique Unicode (NFD) : « é » devient « e » suivi de l'accent aigu combinant.
 * Fournie par chaque système (java.text.Normalizer sur Android, Foundation sur iOS).
 */
internal expect fun canonicalDecomposition(value: String): String
