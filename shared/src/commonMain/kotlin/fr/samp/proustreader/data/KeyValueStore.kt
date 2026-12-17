package fr.samp.proustreader.data

/**
 * Petit stockage clé-valeur local fourni par chaque système (SharedPreferences sur Android,
 * NSUserDefaults sur iOS). Les réglages, les signets et l'état des actualités s'y rangent sous
 * les mêmes clés et dans le même format sur les deux systèmes.
 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun getInt(key: String, default: Int): Int
    fun getLong(key: String, default: Long): Long
    fun getFloat(key: String, default: Float): Float
    fun getBoolean(key: String, default: Boolean): Boolean

    /** Écritures groupées, appliquées ensemble. */
    fun edit(block: Editor.() -> Unit)

    interface Editor {
        fun putString(key: String, value: String?)
        fun putInt(key: String, value: Int)
        fun putLong(key: String, value: Long)
        fun putFloat(key: String, value: Float)
        fun putBoolean(key: String, value: Boolean)
    }
}

/** Verrou d'exclusion mutuelle, réentrant, fourni par chaque système. */
expect class PlatformLock() {
    fun <T> withLock(block: () -> T): T
}
