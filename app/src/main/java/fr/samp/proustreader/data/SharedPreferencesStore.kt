package fr.samp.proustreader.data

import android.content.Context
import android.content.SharedPreferences

/** Stockage clé-valeur commun ([KeyValueStore]) sur un fichier de SharedPreferences privé. */
class SharedPreferencesStore(context: Context, name: String) : KeyValueStore {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun getString(key: String): String? = preferences.getString(key, null)
    override fun getInt(key: String, default: Int): Int = preferences.getInt(key, default)
    override fun getLong(key: String, default: Long): Long = preferences.getLong(key, default)
    override fun getFloat(key: String, default: Float): Float = preferences.getFloat(key, default)
    override fun getBoolean(key: String, default: Boolean): Boolean = preferences.getBoolean(key, default)

    override fun edit(block: KeyValueStore.Editor.() -> Unit) {
        val editor = preferences.edit()
        object : KeyValueStore.Editor {
            override fun putString(key: String, value: String?) { editor.putString(key, value) }
            override fun putInt(key: String, value: Int) { editor.putInt(key, value) }
            override fun putLong(key: String, value: Long) { editor.putLong(key, value) }
            override fun putFloat(key: String, value: Float) { editor.putFloat(key, value) }
            override fun putBoolean(key: String, value: Boolean) { editor.putBoolean(key, value) }
        }.block()
        editor.apply()
    }
}
