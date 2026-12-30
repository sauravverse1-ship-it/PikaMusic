package com.nexamusic.music.utils

import com.music.spine.ModuleSearchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleTrackMatcherTest {
    private fun track(
        id: String,
        title: String,
        artist: String = "",
        duration: Int = 200,
        album: String = "",
    ) = ModuleSearchResult(id = id, title = title, artist = artist, duration = duration, album = album)

    @Test fun `rejects version mismatches in both directions`() {
        val originalTarget = ModuleTrackMatcher.Target("Kesariya", listOf("Arijit Singh"), 268)
        assertFalse(ModuleTrackMatcher.matches(track("1", "Kesariya (Remix)", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("2", "Kesariya (Slowed + Reverb)", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("3", "Kesariya (Live)", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("4", "Kesariya (Acoustic)", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("5", "Kesariya Instrumental", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("6", "Kesariya (Cover)", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("7", "Kesariya (Nightcore)", "Arijit Singh", 268), originalTarget))
        assertFalse(ModuleTrackMatcher.matches(track("8", "Kesariya (Lo-Fi)", "Arijit Singh", 268), originalTarget))

        val remixTarget = ModuleTrackMatcher.Target("Kesariya [Remix]", listOf("Arijit Singh"), 268)
        assertFalse(ModuleTrackMatcher.matches(track("9", "Kesariya", "Arijit Singh", 268), remixTarget))
        assertTrue(ModuleTrackMatcher.matches(track("10", "Kesariya (Remix)", "Arijit Singh", 268), remixTarget))
    }

    @Test fun `rejects no-vocal album editions standing in for vocal tracks`() {
        val target = ModuleTrackMatcher.Target("Am I Dreaming", listOf("Metro Boomin"), 256)
        assertFalse(
            ModuleTrackMatcher.matches(
                track("1", "Am I Dreaming", "Metro Boomin", 256, album = "Metroverse (Instrumental Edition)"),
                target,
            ),
        )
    }

    @Test fun `accepts packaging differences and partial artist credits`() {
        val target = ModuleTrackMatcher.Target(
            title = """Paniyon Sa (From "Satyamev Jayate") [Official Video] | 4K""",
            artists = listOf("Atif Aslam"),
            durationSec = 236,
        )
        assertTrue(
            ModuleTrackMatcher.matches(
                track("1", "Paniyon Sa", "Atif Aslam, Tulsi Kumar", 236),
                target,
            ),
        )
    }

    @Test fun `rejects substring false artist matches and large duration drifts`() {
        val target = ModuleTrackMatcher.Target("Magic", listOf("Queen"), 220)
        assertFalse(ModuleTrackMatcher.matches(track("1", "Magic", "Queensrÿche", 220), target))
        assertFalse(ModuleTrackMatcher.matches(track("2", "Magic", "Queen", 320), target))
        assertTrue(ModuleTrackMatcher.matches(track("3", "Magic", "Queen", 222), target))
    }

    @Test fun `ranks exact artist and tight duration above looser hits`() {
        val target = ModuleTrackMatcher.Target("Blinding Lights", listOf("The Weeknd"), 200, album = "After Hours")
        val ranked = ModuleTrackMatcher.ranked(
            listOf(
                track("loose", "Blinding Lights", "The Weeknd, Rosalía", 215, album = "Single"),
                track("best", "Blinding Lights", "The Weeknd", 200, album = "After Hours"),
                track("remix", "Blinding Lights (Remix)", "The Weeknd", 200, album = "After Hours"),
            ),
            target,
        )
        assertEquals(listOf("best", "loose"), ranked.map { it.id })
    }

    @Test fun `credit override works only for exact non-video runtime`() {
        val audioTarget = ModuleTrackMatcher.Target("Jhak Maar Ke", listOf("Pritam"), 233, isVideo = false)
        assertTrue(ModuleTrackMatcher.matches(track("1", "Jhak Maar Ke", "Neeraj Shridhar", 233), audioTarget))
        assertFalse(ModuleTrackMatcher.matches(track("2", "Jhak Maar Ke", "Neeraj Shridhar", 241), audioTarget))

        val videoTarget = ModuleTrackMatcher.Target("Brown Rang", listOf("Yo Yo Honey Singh"), 211, isVideo = true)
        assertFalse(ModuleTrackMatcher.matches(track("3", "Brown Rang", "Someone Else", 211), videoTarget))
    }

    @Test fun `rejects malformed and doubled-origin stream URLs`() {
        assertTrue(ModulePlaybackResolver.validUrl("https://cdn.example.com/audio/track.flac?sig=abc"))
        assertFalse(ModulePlaybackResolver.validUrl(""))
        assertFalse(ModulePlaybackResolver.validUrl("/relative/path.flac"))
        assertFalse(ModulePlaybackResolver.validUrl("file:///data/data/secret"))
        assertFalse(ModulePlaybackResolver.validUrl("https://cdn.example.com/track.mp3?bad=with space"))
        assertFalse(ModulePlaybackResolver.validUrl("https://cdn.example.com/undefined"))
        assertFalse(
            ModulePlaybackResolver.validUrl(
                "https://sp-ad-fa.audio.tidal.com/mediatracks/blob/https://sp-ad-fa.audio.tidal.com/mediatracks/blob/0.mp4",
            ),
        )
    }

    @Test fun `detects conflicting albums when target lacks release metadata`() {
        val target = ModuleTrackMatcher.Target("Tum Hi Ho", listOf("Arijit Singh"), 262, album = null)
        val candidates = listOf(
            track("1", "Tum Hi Ho", "Arijit Singh", 262, album = "Aashiqui 2"),
            track("2", "Tum Hi Ho", "Arijit Singh, Mithoon", 261, album = "Love Hits"),
        )
        assertTrue(ModuleTrackMatcher.hasConflictingAlbums(candidates, target))
        assertEquals("2", ModuleTrackMatcher.uniquelyMostCreditedCloseMatch(candidates, target)?.id)
        assertNotNull(ModuleTrackMatcher.queries(target).firstOrNull())
        assertNull(ModuleTrackMatcher.score(track("x", "Other Song", "Arijit Singh", 262), target))
    }

    @Test fun `handles Latin accents and kana-romaji matching`() {
        val turkish = ModuleTrackMatcher.Target("Şımarık", listOf("Tarkan"), 190)
        assertTrue(ModuleTrackMatcher.matches(track("1", "Simarik", "Tarkan", 190), turkish))

        val kana = ModuleTrackMatcher.Target("コイコガレ", listOf("milet"), 215)
        assertTrue(ModuleTrackMatcher.matches(track("2", "Koi Kogare", "milet", 215), kana))
    }
}
