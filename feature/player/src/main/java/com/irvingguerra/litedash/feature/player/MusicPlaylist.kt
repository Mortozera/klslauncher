package com.irvingguerra.litedash.feature.player

import org.json.JSONArray
import org.json.JSONObject

/** Store library keys so MediaStore can issue fresh URIs when the USB drive is reconnected. */
internal data class MusicPlaylist(val id: String, val name: String, val keys: List<String>) {
    fun tracks(available: Map<String, Track>): List<Track> = keys.mapNotNull(available::get)
}

internal fun playlistsFromJson(text: String?): List<MusicPlaylist> = runCatching {
    val array = JSONArray(text ?: return emptyList())
    (0 until array.length()).mapNotNull { index ->
        val entry = array.optJSONObject(index) ?: return@mapNotNull null
        val id = entry.optString("id")
        val name = entry.optString("name").trim()
        val keys = entry.optJSONArray("tracks") ?: return@mapNotNull null
        if (id.isBlank() || name.isBlank()) return@mapNotNull null
        MusicPlaylist(id, name, (0 until keys.length()).mapNotNull {
            keys.optString(it).takeIf(String::isNotEmpty)
        }.distinct())
    }.distinctBy { it.id }
}.getOrDefault(emptyList())

internal fun playlistsToJson(playlists: List<MusicPlaylist>): String = JSONArray(playlists.map {
    JSONObject().put("id", it.id).put("name", it.name).put("tracks", JSONArray(it.keys))
}).toString()
