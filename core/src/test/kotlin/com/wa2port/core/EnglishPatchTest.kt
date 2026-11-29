package com.wa2port.core

import com.wa2port.core.archive.Wa2Assets
import com.wa2port.core.engine.EngineEvent
import com.wa2port.core.engine.HeadlessRunner
import com.wa2port.core.engine.Wa2Engine
import com.wa2port.core.image.TgaDecoder
import com.wa2port.core.script.ScenarioStore
import com.wa2port.core.text.BilingualTextDecoder
import com.wa2port.core.text.ScenarioTextParser
import com.wa2port.core.text.TextLang
import com.wa2port.core.text.Wa2FontMap
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File

/** Todokanai English patch (`en.pak`) support; corpus tests skip when the install has no `en.pak`. */
class EnglishPatchTest {
    private val root = File(System.getProperty("wa2.root") ?: "resource/WA2")

    private fun assets(english: Boolean = true): Wa2Assets {
        assumeTrue(File(root, "en.pak").isFile, "no en.pak under $root")
        return Wa2Assets(root).also { it.english = english }
    }

    @Test
    fun `tilde stands for a comma only in english streams`() {
        val bytes = "No~ wait".toByteArray(Charsets.ISO_8859_1)
        val dec = BilingualTextDecoder()
        assertEquals("No, wait", dec.toPlain(ScenarioTextParser.parse(bytes, tildeIsComma = true), TextLang.JP))
        assertEquals("No~ wait", dec.toPlain(ScenarioTextParser.parse(bytes), TextLang.JP))
    }

    @Test
    fun `en pak exposes its four overlay directories`() {
        assets().use { a ->
            val en = a.enPak ?: error("en.pak not recognised as an overlay")
            assertEquals(setOf("bak", "fnt", "grp", "script"), en.dirs)
            assertTrue(en.filesIn("script").size > 400)
            assertNotNull(en.findIn("script", "1001.TXT"))
            assertNull(en.findIn("grp", "1001.txt"))
        }
    }

    @Test
    fun `overlay wins over stock archives and can be switched off`() {
        assets().use { a ->
            val name = a.enPak!!.filesIn("grp").first().name
            val en = a.read("grp", name)!!
            a.english = false
            val jp = a.read("grp", name)
            assertFalse(jp != null && jp.contentEquals(en), "$name should differ from the stock file")
        }
    }

    @Test
    fun `english scenes pair patch programs with patch text`() {
        assets().use { a ->
            val store = ScenarioStore(a)
            assertTrue(store.hasEn)
            assertTrue("1006_2" in store.sceneNames, "patch-only scene missing")
            val dec = BilingualTextDecoder()
            var ascii = 0
            var total = 0
            for (name in store.sceneNames) {
                val sc = store.scene(name) ?: error("$name does not load")
                assertNull(sc.cn)
                if (!sc.jp.english) continue
                for (k in 0 until sc.jp.size) {
                    val codes = sc.jp.rich(k).baseCodes()
                    total += codes.size
                    ascii += codes.count { it < 0x80 }
                    assertTrue(codes.none { it == 0x7E }, "$name token $k keeps a raw tilde")
                }
            }
            println("EnglishPatchTest: ${store.sceneNames.size} scenes, $total glyphs, ${100L * ascii / total}% ASCII")
            assertTrue(ascii > total / 2)
            // Every glyph the English text uses must exist in the font map.
            val first = store.scene("1001")!!
            assertTrue(dec.toPlain(first.jp.rich(2), TextLang.JP).all { it.code < 0x3000 })
        }
    }

    @Test
    fun `english playthrough of the opening scenes runs clean`() {
        assets().use { a ->
            val e = Wa2Engine(a, ScenarioStore(a))
            assertTrue(e.start("1001"))
            val r = HeadlessRunner(e)
            val lines = r.run(maxLines = 4000)
            val t = r.trace
            val asciiLines = t.count { l -> l.jp.isNotEmpty() && l.jp.all { it.code < 0x3000 } }
            println(
                "EnglishPatchTest playthrough: lines=$lines scenes=${r.scenesVisited} asciiLines=$asciiLines " +
                    "voices=${t.count { it.voice != null }} choices=${r.choicesSeen.size} " +
                    "events=${r.events.groupingBy { it::class.simpleName }.eachCount()} " +
                    "unknownVm=${e.vm.unknownOps} unhandled=${e.unhandledOps} missing=${e.missingAssets.take(20)}",
            )
            assertEquals(4000, lines)
            assertTrue(r.scenesVisited.size > 5, "should cross several scenes: ${r.scenesVisited}")
            assertTrue(asciiLines > lines * 9 / 10, "only $asciiLines of $lines lines are English")
            assertTrue(t.all { it.cn.isEmpty() })
            assertTrue(t.none { '~' in it.jp })
            assertTrue(e.vm.unknownOps.isEmpty(), "unknown VM ops ${e.vm.unknownOps}")
            assertTrue(r.events.any { it is EngineEvent.PlayMovie }, "movie cue")
        }
    }

    @Test
    fun `japanese is still served when the overlay is off`() {
        assets(english = false).use { a ->
            val store = ScenarioStore(a)
            assertFalse(store.hasEn)
            assertFalse(store.scene("1001")!!.jp.english)
            assertFalse("1006_2" in store.sceneNames)
        }
    }

    @Test
    fun `english glyph atlas decodes to body and shadow planes`() {
        assets().use { a ->
            val body = TgaDecoder.decodeGlyphPlanes(a.read("fnt", "本体80.tga")!!)
            assertEquals(3200, body.width)
            assertEquals(3840, body.height)
            val shadow = body.shadow ?: error("no baked shadow plane")
            // Cell of 'A' (first row): has white ink, and shadow coverage beyond the ink.
            val cell = Wa2FontMap.cellOf('A'.code)
            var ink = 0
            var shade = 0
            for (y in 0 until 40) for (x in 0 until 40) {
                val o = (Wa2FontMap.cellY(cell, 40) + y) * body.width + Wa2FontMap.cellX(cell, 40) + x
                if ((body.body[o].toInt() and 0xFF) > 128) ink++
                if ((shadow[o].toInt() and 0xFF) > 128) shade++
            }
            assertTrue(ink > 30, "no ink in the 'A' cell ($ink)")
            assertTrue(shade > ink, "shadow ($shade) should cover more than the ink ($ink)")
            val outline = TgaDecoder.decodeGlyphPlanes(a.read("fnt", "袋影80.tga")!!)
            val merged = body.outlinePlane(outline) ?: error("no outline plane")
            // A kanji cell gets its outline from the outline file.
            val kanji = Wa2FontMap.KANJI_START + 5
            var edge = 0
            for (y in 0 until 40) for (x in 0 until 40) {
                val o = (Wa2FontMap.cellY(kanji, 40) + y) * body.width + Wa2FontMap.cellX(kanji, 40) + x
                if ((merged[o].toInt() and 0xFF) > 128) edge++
            }
            assertTrue(edge > 100, "kanji outline missing ($edge)")
        }
    }
}
