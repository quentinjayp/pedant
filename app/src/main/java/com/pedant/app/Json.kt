package com.pedant.app

import org.json.JSONArray
import org.json.JSONObject

/** The strings in this array; none for no array. */
internal fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else List(length()) { getString(it) }

internal fun JSONArray.ints(): List<Int> = List(length()) { getInt(it) }

internal fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

/** The string at [name], or null if it's missing or null. */
internal fun JSONObject.optStringOrNull(name: String): String? = if (isNull(name)) null else getString(name)
