package me.mudkip.moememos.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ShareCardTemplate {
    PEACH,
    EMERALD,
    RECEIPT,
    CALENDAR,
    FRAME,
    DARK,
    GRID,
    GLASS,
}

@Serializable
enum class PeachVariant {
    APRICOT,
    SAGE,
    MIST,
}

@Serializable
enum class CalendarVariant {
    BUTTER,
    FOREST,
    PAPER,
}

@Serializable
enum class GlassVariant {
    MINT,
    SUNSET,
    DUSK,
}

@Serializable
enum class ShareCardFontSize {
    SMALL,
    MEDIUM,
    LARGE,
}

@Serializable
enum class ShareImageDisplayMode {
    ALL,
    UP_TO_6,
    UP_TO_9,
    NONE,
}

@Serializable
data class ShareCardConfig(
    val template: ShareCardTemplate = ShareCardTemplate.PEACH,
    val peachVariant: PeachVariant = PeachVariant.APRICOT,
    val calendarVariant: CalendarVariant = CalendarVariant.BUTTER,
    val glassVariant: GlassVariant = GlassVariant.MINT,
    val fontSize: ShareCardFontSize = ShareCardFontSize.MEDIUM,
    val showDate: Boolean = true,
    val showTags: Boolean = true,
    val showAuthor: Boolean = true,
    val showStats: Boolean = false,
    val showBrand: Boolean = false,
    val imageDisplayMode: ShareImageDisplayMode = ShareImageDisplayMode.ALL,
)
