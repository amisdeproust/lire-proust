package fr.samp.proustreader.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/** Lecture tolérante de JSON, à la manière d'org.json (`optString`, `optInt`…). */
internal fun parseJsonOrNull(text: String): JsonElement? = runCatching { Json.parseToJsonElement(text) }.getOrNull()

internal fun JsonObject.primitive(name: String): JsonPrimitive? = this[name] as? JsonPrimitive

/** Chaîne, ou null si le champ est absent ou `null` (comme `isNull` d'org.json). */
internal fun JsonObject.nullableString(name: String): String? =
    primitive(name)?.takeUnless { it is JsonNull }?.content

/** Chaîne, ou "" si le champ est absent ou `null` (comme `optString` d'org.json). */
internal fun JsonObject.optString(name: String, default: String = ""): String =
    nullableString(name) ?: default

internal fun JsonObject.optInt(name: String, default: Int = 0): Int =
    primitive(name)?.let { it.intOrNull ?: it.content.toDoubleOrNull()?.toInt() } ?: default

internal fun JsonObject.optLong(name: String, default: Long = 0L): Long =
    primitive(name)?.let { it.longOrNull ?: it.content.toDoubleOrNull()?.toLong() } ?: default

internal fun JsonObject.optObject(name: String): JsonObject? = this[name] as? JsonObject

internal fun JsonObject.optArray(name: String): JsonArray? = this[name] as? JsonArray

internal fun stringOrNull(value: String?): JsonElement = if (value == null) JsonNull else JsonPrimitive(value)
