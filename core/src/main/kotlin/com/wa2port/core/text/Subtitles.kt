package com.wa2port.core.text

/** One timed subtitle: shown while `startMs < t < endMs`, [text] already split into lines with `\n`. */
data class SubtitleCue(val startMs: Long, val endMs: Long, val text: String)

/**
 * One block of the Todokanai `todokanai/subtitles` file (the PC subtitle patch, a `d3d9.dll` proxy,
 * draws these over passages that have audio but no message text: roll calls, radio, songs ...).
 *
 * Header `triggerFile audioId endFile endLine`:
 * * [triggerFile] / [audioId] — the track starts when audio [audioId] begins while script
 *   [triggerFile] runs. The id is an SE number (`SE_%04d`) or a voice line number (the middle field
 *   of `%04d_%04d_%02d.ogg`); for SEs a [triggerFile] of 0 means "any script".
 * * [endFile] / [endLine] — hard cut-off: the track stops once script [endFile] reaches line [endLine].
 */
data class SubtitleTrack(
    val triggerFile: Int,
    val audioId: Int,
    val endFile: Int,
    val endLine: Int,
    val cues: List<SubtitleCue>,
)

/** Parsed `todokanai/subtitles`. */
class SubtitleStore(val tracks: List<SubtitleTrack>) {
    val isEmpty: Boolean get() = tracks.isEmpty()

    /** First track triggered by sound effect [seId] in script [file] (PC rule: file 0 matches any script). */
    fun forSe(file: Int, seId: Int): SubtitleTrack? =
        tracks.firstOrNull { it.audioId == seId && (it.triggerFile == 0 || it.triggerFile == file) }

    /** First track triggered by voice line [voiceLine] of script [file]. */
    fun forVoice(file: Int, voiceLine: Int): SubtitleTrack? =
        tracks.firstOrNull { it.triggerFile == file && it.audioId == voiceLine }

    companion object {
        val EMPTY = SubtitleStore(emptyList())

        /**
         * Parses the patch's text format: blocks delimited by lines starting with `{` and `}`; the line
         * after `{` is the header; every other line is `startMs durationMs text` with `^` as a line
         * break. Text outside blocks and malformed lines are ignored, like the PC parser does.
         */
        fun parse(bytes: ByteArray): SubtitleStore {
            val tracks = ArrayList<SubtitleTrack>()
            var header: List<Int>? = null
            var cues: ArrayList<SubtitleCue>? = null
            var expectHeader = false
            for (raw in String(bytes, Charsets.UTF_8).lineSequence()) {
                val line = raw.trimEnd('\r')
                when {
                    line.startsWith("{") -> { expectHeader = true; header = null; cues = ArrayList() }
                    line.startsWith("}") -> {
                        val h = header
                        val c = cues
                        if (h != null && c != null && c.isNotEmpty()) tracks += SubtitleTrack(h[0], h[1], h[2], h[3], c)
                        header = null; cues = null; expectHeader = false
                    }
                    expectHeader -> {
                        expectHeader = false
                        header = line.trim().split(Regex("\\s+")).mapNotNull { it.toIntOrNull() }.takeIf { it.size >= 4 }
                    }
                    cues != null && header != null -> {
                        val m = CUE.matchEntire(line) ?: continue
                        val start = m.groupValues[1].toLongOrNull() ?: continue
                        val length = m.groupValues[2].toLongOrNull() ?: continue
                        val text = m.groupValues[3].split('^').joinToString("\n") { it.trim() }
                        if (text.isNotBlank()) cues!! += SubtitleCue(start, start + length, text)
                    }
                }
            }
            return SubtitleStore(tracks)
        }

        private val CUE = Regex("""\s*(\d+)\s+(\d+) ?(.*)""")
    }
}

/**
 * Playback state of the subtitle tracks, mirroring the PC patch: one track at a time, started by an
 * audio trigger, timed on the wall clock from the trigger, and cut off when the script reaches the
 * track's end line. Pure logic; the host feeds it engine events and asks for [current] every frame.
 */
class SubtitlePlayer(private val store: SubtitleStore) {
    var track: SubtitleTrack? = null
        private set
    private var startMs = 0L

    val isPlaying: Boolean get() = track != null

    /** A sound effect starts (`SE_9763.WAV`) while [scene] runs. */
    fun onSe(scene: String, seName: String, nowMs: Long) {
        if (track != null || store.isEmpty) return
        val id = SE_NAME.find(seName)?.groupValues?.get(1)?.toIntOrNull() ?: return
        start(store.forSe(fileOf(scene), id), nowMs)
    }

    /** A voice starts (`1008_0166_04.OGG`: script, voice line, character) while [scene] runs. */
    fun onVoice(scene: String, voiceFile: String, nowMs: Long) {
        if (track != null || store.isEmpty) return
        val line = VOICE_NAME.find(voiceFile)?.groupValues?.get(1)?.toIntOrNull() ?: return
        start(store.forVoice(fileOf(scene), line), nowMs)
    }

    /** The script shows message line [lineNo] of [scene]: applies the track's hard cut-off. */
    fun onLine(scene: String, lineNo: Int) {
        val t = track ?: return
        if (t.endFile == fileOf(scene) && t.endLine <= lineNo) track = null
    }

    fun stop() {
        track = null
    }

    /** Text to draw at [nowMs], or null (between cues, after the last cue, or when idle). */
    fun current(nowMs: Long): String? {
        val t = track ?: return null
        val at = nowMs - startMs
        if (at > t.cues.last().endMs) {
            track = null
            return null
        }
        return t.cues.firstOrNull { at > it.startMs && at < it.endMs }?.text
    }

    private fun start(t: SubtitleTrack?, nowMs: Long) {
        if (t == null) return
        track = t
        startMs = nowMs
    }

    companion object {
        private val SE_NAME = Regex("""^SE_(\d+)""", RegexOption.IGNORE_CASE)
        private val VOICE_NAME = Regex("""^\d+_(\d+)_\d+""")

        /** Script number of a scene name (`1002`, or `1006` for the patch's re-split `1006_2`). */
        fun fileOf(scene: String): Int = scene.takeWhile { it.isDigit() }.toIntOrNull() ?: -1
    }
}
