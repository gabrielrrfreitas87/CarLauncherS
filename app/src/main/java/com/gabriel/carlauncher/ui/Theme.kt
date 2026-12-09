package com.gabriel.carlauncher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

data class CarTheme(
    val name: String,
    val bgTop: Color,
    val bgBottom: Color,
    val card: Color,
    val cardBorder: Color,
    val text: Color,
    val sub: Color,
    val accent: Color,
    val accent2: Color,
    val track: Color,
    val danger: Color,
    val light: Boolean
)

/** Três identidades visuais: Noite, Banguela e Fúria. */
val Themes = listOf(
    CarTheme(
        "Noite", Color(0xFF0E1626), Color(0xFF05080F),
        Color(0x14FFFFFF), Color(0x26FFFFFF),
        Color(0xFFF3F4F6), Color(0xFF9CA3AF),
        Color(0xFF38BDF8), Color(0xFF818CF8),
        Color(0x26FFFFFF), Color(0xFFF87171), false
    ),
    CarTheme(
        "Banguela", Color(0xFFC3CDDC), Color(0xFF8E9BB0),
        Color(0x80FFFFFF), Color(0x99FFFFFF),
        Color(0xFF111827), Color(0xFF4B5563),
        Color(0xFF2F80ED), Color(0xFF56CCF2),
        Color(0x26000000), Color(0xFFE5484D), true
    ),
    CarTheme(
        "Fúria", Color(0xFF050914), Color(0xFF010207),
        Color(0xB20A1424), Color(0xAA167BFF),
        Color(0xFFF4F7FF), Color(0xFF9AA9C0),
        Color(0xFF168BFF), Color(0xFF7A4DFF),
        Color(0x553A8BFF), Color(0xFFFF5268), false
    )
)

val Fonts = listOf(
    "Padrão" to androidx.compose.ui.text.font.FontFamily.Default,
    "Sans" to androidx.compose.ui.text.font.FontFamily.SansSerif,
    "Serifada" to androidx.compose.ui.text.font.FontFamily.Serif,
    "Mono" to androidx.compose.ui.text.font.FontFamily.Monospace,
    "Cursiva" to androidx.compose.ui.text.font.FontFamily.Cursive
)

val CarColors = listOf(
    "Preto" to Color(0xFF15171C),
    "Branco" to Color(0xFFEDEFF2),
    "Prata" to Color(0xFFA7AEB8),
    "Vermelho" to Color(0xFFC62828),
    "Azul" to Color(0xFF1E4FA8),
    "Verde" to Color(0xFF1F6B45)
)

fun CarTheme.withAccent(argb: Int): CarTheme =
    if (argb == 0) this else {
        val c = Color(argb)
        copy(accent = c, accent2 = lerp(c, Color.White, 0.35f))
    }
