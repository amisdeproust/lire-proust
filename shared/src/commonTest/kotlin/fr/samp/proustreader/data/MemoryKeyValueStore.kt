package fr.samp.proustreader.data

class MemoryKeyValueStore : KeyValueStore {
    val values = mutableMapOf<String, Any?>()

    override fun getString(key: String): String? = values[key] as? String
    override fun getInt(key: String, default: Int): Int = values[key] as? Int ?: default
    override fun getLong(key: String, default: Long): Long = values[key] as? Long ?: default
    override fun getFloat(key: String, default: Float): Float = values[key] as? Float ?: default
    override fun getBoolean(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default

    override fun edit(block: KeyValueStore.Editor.() -> Unit) {
        object : KeyValueStore.Editor {
            override fun putString(key: String, value: String?) { values[key] = value }
            override fun putInt(key: String, value: Int) { values[key] = value }
            override fun putLong(key: String, value: Long) { values[key] = value }
            override fun putFloat(key: String, value: Float) { values[key] = value }
            override fun putBoolean(key: String, value: Boolean) { values[key] = value }
        }.block()
    }
}
