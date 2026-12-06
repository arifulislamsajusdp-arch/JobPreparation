package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(
    val code: String,
    val badgeText: String,
    val nativeLabel: String
) {
    BN(code = "BN", badgeText = "বাং", nativeLabel = "বাংলা"),
    EN(code = "EN", badgeText = "EN", nativeLabel = "English");

    fun toggled(): AppLanguage = if (this == BN) EN else BN

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: BN
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BN }

@Composable
@ReadOnlyComposable
fun tr(bn: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.EN) en else bn

fun tr(lang: AppLanguage, bn: String, en: String): String =
    if (lang == AppLanguage.EN) en else bn
