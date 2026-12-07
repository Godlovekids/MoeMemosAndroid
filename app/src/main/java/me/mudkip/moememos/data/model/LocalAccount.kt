package me.mudkip.moememos.data.model

import kotlinx.serialization.Serializable

@Serializable
data class LocalAccount(
    val enabled: Boolean = true,
    val startDateEpochSecond: Long = 0L,
    val name: String = "",
)

fun LocalAccount.displayName(fallback: String): String = name.trim().ifEmpty { fallback }
