package fr.samp.proustreader.data

import android.content.Context

/** Réglages et dernière position (fichier `reader_preferences`, inclus dans la sauvegarde, ADR 0005). */
class ReaderPreferences(context: Context) :
    ReaderSettingsStore by KeyValueReaderSettings(SharedPreferencesStore(context, KeyValueReaderSettings.STORE_NAME))
