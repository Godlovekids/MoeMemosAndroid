package me.mudkip.moememos.data.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSettingsTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun oldJsonWithoutField_defaultsToFalse() {
        val s = json.decodeFromString<UserSettings>("""{"draft":"x","autosave":true}""")
        assertFalse(s.searchIncludesArchived)
        assertTrue(s.autosave)
    }

    @Test
    fun fieldRoundTrips() {
        val s = UserSettings(
            searchIncludesArchived = true,
            shareCardConfig = ShareCardConfig(
                template = ShareCardTemplate.GLASS,
                glassVariant = GlassVariant.SUNSET,
                fontSize = ShareCardFontSize.LARGE,
                showDate = false,
                showTags = false,
                showAuthor = true,
                showStats = true,
                showBrand = true,
                imageDisplayMode = ShareImageDisplayMode.UP_TO_6,
            ),
        )
        assertEquals(s, json.decodeFromString<UserSettings>(json.encodeToString(s)))
    }

    @Test
    fun oldJsonWithoutShareCardConfig_usesExpectedDefaults() {
        val s = json.decodeFromString<UserSettings>("""{"draft":"hi"}""")
        val cfg = s.shareCardConfig
        assertEquals(ShareCardTemplate.PEACH, cfg.template)
        assertEquals(ShareImageDisplayMode.ALL, cfg.imageDisplayMode)
        assertTrue(cfg.showAuthor)
        assertTrue(cfg.showDate)
        assertTrue(cfg.showTags)
        assertFalse(cfg.showStats)
        assertFalse(cfg.showBrand)
    }

    @Test
    fun localAccountName_backwardCompatibleAndTrims() {
        val legacy = json.decodeFromString<LocalAccount>("""{"enabled":true,"startDateEpochSecond":100}""")
        assertEquals("", legacy.name)
        assertEquals("本地账号", legacy.displayName("本地账号"))
        assertEquals("Local Account", Account.Local(legacy).toUser().name)

        val named = LocalAccount(name = "  吴百万  ", startDateEpochSecond = 100)
        assertEquals("吴百万", named.displayName("本地账号"))
        assertEquals("吴百万", Account.Local(named).toUser().name)
        assertEquals(named, json.decodeFromString<LocalAccount>(json.encodeToString(named)))
    }
}
