package fr.samp.proustreader.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Corpus embarqué sur Android : la base des ressources (`assets/databases`) est copiée dans le
 * dossier des bases de l'application à la première ouverture, puis à chaque nouvelle version du
 * corpus, et ouverte en lecture seule. Les requêtes sont communes à Android et iOS
 * ([SqlCorpusRepository]).
 */
class CorpusRepository(context: Context) : SqlCorpusRepository(AndroidCorpusDatabase(context.applicationContext))

private class AndroidCorpusDatabase(private val context: Context) : SqlDatabase {
    private val database: SQLiteDatabase by lazy {
        val target = context.getDatabasePath(DATABASE_NAME)
        installDatabaseIfNeeded(target)
        SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READONLY)
    }

    override fun <T> query(sql: String, arguments: List<String>, read: (SqlCursor) -> T): T =
        database.rawQuery(sql, arguments.toTypedArray()).use { cursor -> read(AndroidCursor(cursor)) }

    private fun installDatabaseIfNeeded(target: File) {
        val bundledVersion = context.assets.open(VERSION_ASSET_PATH).bufferedReader().use { it.readText().trim() }
        val versionFile = File(target.parentFile, VERSION_FILE_NAME)
        val installedVersion = if (versionFile.exists()) versionFile.readText().trim() else null
        if (target.exists() && target.length() > 0L && installedVersion == bundledVersion) return
        target.parentFile?.mkdirs()
        val staging = File(target.parentFile, "$DATABASE_NAME.installing")
        context.assets.open(ASSET_PATH).use { input ->
            staging.outputStream().use { output -> input.copyTo(output) }
        }
        // Un corpus plus ancien (ou d'une autre version) est remplacé : il est en lecture seule
        // et ne contient aucune donnée de l'utilisateur.
        listOf("", "-journal", "-wal", "-shm").forEach { suffix -> File(target.path + suffix).delete() }
        check(staging.renameTo(target)) { "Impossible d’installer la base du corpus." }
        versionFile.writeText(bundledVersion)
    }

    private companion object {
        const val DATABASE_NAME = "proust-corpus.db"
        const val ASSET_PATH = "databases/proust-corpus.db"
        const val VERSION_ASSET_PATH = "databases/proust-corpus.version"
        const val VERSION_FILE_NAME = "proust-corpus.version"
    }
}

private class AndroidCursor(private val cursor: Cursor) : SqlCursor {
    override fun moveToNext(): Boolean = cursor.moveToNext()
    override fun isNull(column: Int): Boolean = cursor.isNull(column)
    override fun getString(column: Int): String = cursor.getString(column)
    override fun getLong(column: Int): Long = cursor.getLong(column)
    override fun getInt(column: Int): Int = cursor.getInt(column)
}
