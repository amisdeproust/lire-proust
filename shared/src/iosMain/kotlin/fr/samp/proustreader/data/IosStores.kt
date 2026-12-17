package fr.samp.proustreader.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.NativeSQLiteDriver
import platform.Foundation.NSBundle
import platform.Foundation.NSNumber
import platform.Foundation.NSUserDefaults

/**
 * Stockage clé-valeur iOS : une suite NSUserDefaults par fichier Android
 * (`fr.lireproust.app.reader_preferences`, `….reader_bookmarks`, `….reader_news`).
 */
class UserDefaultsStore(name: String) : KeyValueStore {
    private val defaults = NSUserDefaults(suiteName = "fr.lireproust.app.$name")

    override fun getString(key: String): String? = defaults.stringForKey(key)

    override fun getInt(key: String, default: Int): Int = number(key)?.intValue ?: default

    override fun getLong(key: String, default: Long): Long = number(key)?.longLongValue ?: default

    override fun getFloat(key: String, default: Float): Float = number(key)?.floatValue ?: default

    override fun getBoolean(key: String, default: Boolean): Boolean = number(key)?.boolValue ?: default

    private fun number(key: String): NSNumber? = defaults.objectForKey(key) as? NSNumber

    override fun edit(block: KeyValueStore.Editor.() -> Unit) {
        object : KeyValueStore.Editor {
            override fun putString(key: String, value: String?) {
                if (value == null) defaults.removeObjectForKey(key) else defaults.setObject(value, key)
            }
            override fun putInt(key: String, value: Int) = defaults.setInteger(value.toLong(), key)
            override fun putLong(key: String, value: Long) = defaults.setObject(NSNumber(longLong = value), key)
            override fun putFloat(key: String, value: Float) = defaults.setFloat(value, key)
            override fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, key)
        }.block()
    }
}

/**
 * Base du corpus sur iOS : le fichier `proust-corpus.db` du paquet de l'application, ouvert
 * directement (le paquet est en lecture seule : aucune copie, aucune écriture). Une seule
 * connexion, protégée par un verrou : les requêtes de l'interface peuvent venir de plusieurs fils.
 */
class IosCorpusDatabase(private val path: String = bundledCorpusPath()) : SqlDatabase {
    private val lock = PlatformLock()
    private val connection: SQLiteConnection by lazy { NativeSQLiteDriver().open(path) }

    override fun <T> query(sql: String, arguments: List<String>, read: (SqlCursor) -> T): T = lock.withLock {
        val statement = connection.prepare(sql)
        try {
            arguments.forEachIndexed { index, value -> statement.bindText(index + 1, value) }
            read(StatementCursor(statement))
        } finally {
            statement.close()
        }
    }

    companion object {
        fun bundledCorpusPath(): String =
            NSBundle.mainBundle.pathForResource("proust-corpus", "db")
                ?: error("La base du corpus est absente du paquet de l'application.")
    }
}

private class StatementCursor(private val statement: SQLiteStatement) : SqlCursor {
    override fun moveToNext(): Boolean = statement.step()
    override fun isNull(column: Int): Boolean = statement.isNull(column)
    override fun getString(column: Int): String = statement.getText(column)
    override fun getLong(column: Int): Long = statement.getLong(column)
}
