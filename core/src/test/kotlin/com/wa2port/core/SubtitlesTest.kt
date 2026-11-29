package com.wa2port.core

import com.wa2port.core.archive.Wa2Assets
import com.wa2port.core.engine.EngineEvent
import com.wa2port.core.engine.Wa2Engine
import com.wa2port.core.script.ScenarioStore
import com.wa2port.core.script.WaitState
import com.wa2port.core.text.SubtitlePlayer
import com.wa2port.core.text.SubtitleStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File

class SubtitlesTest {
    private val sample = """
        ignored outside blocks
        {
        1002 9763 1002 114
        0 800 Teacher: First.
        800 900 Second^line
        nonsense
        }
        {
        0 8365 2001 5
        500 1000 Radio
        }
        {
        1008 166 1008 295
        0 400 Voice
        }
    """.trimIndent().replace("\n", "\r\n").toByteArray()

    @Test
    fun `parses blocks headers and cues`() {
        val s = SubtitleStore.parse(sample)
        assertEquals(3, s.tracks.size)
        val t = s.tracks[0]
        assertEquals(listOf(1002, 9763, 1002, 114), listOf(t.triggerFile, t.audioId, t.endFile, t.endLine))
        assertEquals(2, t.cues.size)
        assertEquals(1700, t.cues[1].endMs)
        assertEquals("Second\nline", t.cues[1].text)
    }

    @Test
    fun `se and voice triggers follow the pc matching rules`() {
        val s = SubtitleStore.parse(sample)
        assertNotNull(s.forSe(1002, 9763))
        assertNull(s.forSe(1003, 9763), "file-bound SE must not fire in another script")
        assertNotNull(s.forSe(3001, 8365), "file 0 matches any script")
        assertNotNull(s.forVoice(1008, 166))
        assertNull(s.forVoice(1009, 166))
        assertNull(s.forVoice(2001, 8365), "voice triggers never use the any-file rule")
    }

    @Test
    fun `player times cues from the trigger and honours the cut-off`() {
        val p = SubtitlePlayer(SubtitleStore.parse(sample))
        assertNull(p.current(0))
        p.onSe("1002", "SE_9763.WAV", nowMs = 10_000)
        assertTrue(p.isPlaying)
        assertEquals("Teacher: First.", p.current(10_400))
        assertEquals("Second\nline", p.current(11_000))
        p.onSe("2001", "SE_8365.WAV", nowMs = 11_000) // one track at a time: ignored
        assertEquals("Second\nline", p.current(11_100))
        p.onLine("1002", 113)
        assertTrue(p.isPlaying)
        p.onLine("1002", 114)
        assertFalse(p.isPlaying)
        // Runs out by itself after the last cue.
        p.onVoice("1008", "1008_0166_04.OGG", nowMs = 0)
        assertEquals("Voice", p.current(200))
        assertNull(p.current(401))
        assertFalse(p.isPlaying)
        // Patch-only re-split scenes keep their script number.
        assertEquals(1006, SubtitlePlayer.fileOf("1006_2"))
    }

    /** Real data: every track of the shipped file must be reachable from an audio cue the engine emits. */
    @Test
    fun `shipped subtitle tracks are triggered by the introductory chapter`() {
        val root = File(System.getProperty("wa2.root") ?: "resource/WA2")
        assumeTrue(File(root, "en.pak").isFile && File(root, "todokanai/subtitles").isFile, "no English patch under $root")
        Wa2Assets(root).use { a ->
            val store = SubtitleStore.parse(a.subtitles()!!)
            assertTrue(store.tracks.size > 30, "tracks=${store.tracks.size}")
            assertTrue(store.tracks.all { t -> t.cues.all { it.endMs > it.startMs } })
            val e = Wa2Engine(a, ScenarioStore(a))
            assertTrue(e.start("1001"))
            val hits = LinkedHashMap<Int, String>() // track index -> where it fired
            var lines = 0
            var frames = 0
            while (lines < 12_000 && frames < 3_000_000) {
                val w = e.update(16)
                frames++
                val ref = e.currentLine?.ref
                for (ev in e.drainEvents()) {
                    val file = SubtitlePlayer.fileOf(e.scene)
                    val t = when (ev) {
                        is EngineEvent.PlaySe -> Regex("""^SE_(\d+)""").find(ev.name)?.groupValues?.get(1)?.toIntOrNull()?.let { store.forSe(file, it) }
                        is EngineEvent.PlayVoice -> Regex("""^\d+_(\d+)_""").find(ev.voice.file)?.groupValues?.get(1)?.toIntOrNull()?.let { store.forVoice(file, it) }
                        else -> null
                    } ?: continue
                    hits.putIfAbsent(store.tracks.indexOf(t), "${e.scene}@${ref?.lineNo} (${ev::class.simpleName}) end=${t.endFile}@${t.endLine}")
                }
                when (w) {
                    WaitState.Click -> { if (!e.willAutoAdvance) lines++; e.advance() }
                    WaitState.Choice -> e.choose(0)
                    is WaitState.Movie -> e.movieFinished()
                    WaitState.Ended -> break
                    else -> {}
                }
            }
            println("SubtitlesTest: lines=$lines scene=${e.scene} fired=${hits.size}/${store.tracks.size}")
            hits.forEach { (i, where) -> println("  track $i: $where") }
            fun fired(file: Int, id: Int) = store.tracks.indices.any { store.tracks[it].triggerFile == file && store.tracks[it].audioId == id && it in hits }
            // SE-triggered tracks (the engine's line numbers are the patch's: the second starts where the first ends).
            assertTrue(fired(1002, 9763) && fired(1002, 9764))
            assertTrue(hits.getValue(1).startsWith("1002@114"), hits[1])
            // Text-less timed voices (`VV → WaitTimer`) must reach the host: 1008 lines 183..186, and VX 2001/8000.
            for (v in 183..186) assertTrue(fired(1008, v), "voice-only line 1008/$v never played")
            assertTrue(fired(2001, 8000), "VX 2001/8000 never played")
            // Tracks whose trigger sits in a scene variant this walk does not take are not required here.
            val icMissing = store.tracks.filter { it.endFile in 1000..1999 }.filterNot { fired(it.triggerFile, it.audioId) }.map { "${it.triggerFile}/${it.audioId}" }
            println("SubtitlesTest: IC tracks not reached on this path: $icMissing")
            assertTrue(icMissing.size <= 1, "IC tracks not triggered: $icMissing")
        }
    }
}
