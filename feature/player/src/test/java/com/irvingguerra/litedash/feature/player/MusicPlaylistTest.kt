package com.irvingguerra.litedash.feature.player

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicPlaylistTest {
    @Test
    fun roundTripKeepsTrackOrderAndNames() {
        val lists = listOf(
            MusicPlaylist("1", "Rock & ação", listOf("usb:/track-b", "usb:/track-a")),
            MusicPlaylist("2", "USB", emptyList()),
        )
        assertEquals(lists, playlistsFromJson(playlistsToJson(lists)))
    }

    @Test
    fun invalidEntriesDoNotEraseOtherPlaylists() {
        val text = """[null, {"id":"broken"}, {"id":"1","name":"Road","tracks":["b","a","b"]}]"""
        assertEquals(listOf(MusicPlaylist("1", "Road", listOf("b", "a"))), playlistsFromJson(text))
        assertEquals(emptyList<MusicPlaylist>(), playlistsFromJson("broken"))
    }
}
