package com.irvingguerra.litedash

import java.text.Normalizer
import java.util.Locale

internal fun matchesSensorQuery(name: String, id: String, query: String): Boolean {
    fun normalize(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
    val needle = normalize(query.trim())
    return normalize(name).contains(needle) || normalize(id).contains(needle)
}
