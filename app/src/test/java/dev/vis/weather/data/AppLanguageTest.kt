package dev.vis.weather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppLanguageTest {
    private fun l(tag: String) = Locale.forLanguageTag(tag)

    @Test fun `keeps the phone's region for the same language`() {
        assertEquals(l("en-GB"), AppLanguage.withRegion(l("en"), listOf(l("nl-NL"), l("en-GB"))))
    }

    @Test fun `a language the phone doesn't use has no region`() {
        assertEquals(l("de"), AppLanguage.withRegion(l("de"), listOf(l("en-GB"))))
    }

    @Test fun `a translation for one country stays that one`() {
        assertEquals(l("pt-BR"), AppLanguage.withRegion(l("pt-BR"), listOf(l("pt-PT"))))
    }

    @Test fun `lists every translation`() {
        val tags = AppLanguage.all.map { it.toLanguageTag() }
        assertTrue(tags.toString(), tags.containsAll(listOf("en", "de", "pt-BR", "zh-CN", "ja", "id")))
        assertEquals(tags.size, tags.toSet().size)
    }
}
