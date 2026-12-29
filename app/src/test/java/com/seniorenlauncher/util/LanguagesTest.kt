package com.seniorenlauncher.util

import com.seniorenlauncher.CloseDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Every language has every text, with the same placeholders as the default one (Dutch, res/values). */
@RunWith(RobolectricTestRunner::class) // LocaleHelper uses Android's resources
@Config(sdk = [34])
class LanguagesTest {
    @get:Rule(order = 0) val closeDatabase = CloseDatabase()

    private val res = File("src/main/res")
    private val placeholder = Regex("%(\\d+\\$)?[ds]")

    private fun texts(folder: String): Map<String, String> = File(res, folder).listFiles { f -> f.name.startsWith("strings") }!!
        .flatMap { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
            (0 until nodes.length).map { nodes.item(it) as Element }
                .filter { it.getAttribute("translatable") != "false" }
                .map { it.getAttribute("name") to it.textContent }
        }.toMap()

    @Test fun complete() {
        val original = texts("values")
        for (code in LocaleHelper.SUPPORTED.keys - "nl") {
            val translated = texts("values-$code")
            assertEquals("missing in $code", emptySet<String>(), original.keys - translated.keys)
            assertEquals("only in $code", emptySet<String>(), translated.keys - original.keys)
            for ((name, text) in original) assertEquals("placeholders of $name in $code",
                placeholder.findAll(text).map { it.value }.sorted().toList(),
                placeholder.findAll(translated.getValue(name)).map { it.value }.sorted().toList())
        }
    }

    @Test fun italian() {
        assertEquals("Italiano", LocaleHelper.SUPPORTED["it"])
        assertEquals("it-IT", LocaleHelper.ttsTag("it"))
    }

    @Test @Config(qualifiers = "es-rES") fun spanishInSpain() {
        assertEquals("Español", LocaleHelper.SUPPORTED["es"])
        assertEquals("es", LocaleHelper.default())
        assertEquals("es-ES", LocaleHelper.ttsTag("es"))
    }

    @Test @Config(qualifiers = "es-rMX") fun spanishInMexico() {
        assertEquals("es", LocaleHelper.default())
        assertEquals("es-US", LocaleHelper.ttsTag("es"))
    }
}
