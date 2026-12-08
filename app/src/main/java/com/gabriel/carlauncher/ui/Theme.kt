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

/** Índice 0 = tema claro (estilo "gelo"); os demais são escuros. */
val Themes = listOf(
    CarTheme(
        "Gelo", Color(0xFFC3CDDC), Color(0xFF8E9BB0),
        Color(0x80FFFFFF), Color(0x99FFFFFF),
        Color(0xFF111827), Color(0xFF4B5563),
        Color(0xFF2F80ED), Color(0xFF56CCF2),
        Color(0x26000000), Color(0xFFE5484D), true
    ),
    CarTheme(
        "Noite", Color(0xFF0E1626), Color(0xFF05080F),
        Color(0x14FFFFFF), Color(0x26FFFFFF),
        Color(0xFFF3F4F6), Color(0xFF9CA3AF),
        Color(0xFF38BDF8), Color(0xFF818CF8),
        Color(0x26FFFFFF), Color(0xFFF87171), false
    ),
    CarTheme(
        "Esporte", Color(0xFF1C0C0F), Color(0xFF070304),
        Color(0x14FFFFFF), Color(0x26FFFFFF),
        Color(0xFFF9FAFB), Color(0xFFA1A1AA),
        Color(0xFFEF4444), Color(0xFFF59E0B),
        Color(0x26FFFFFF), Color(0xFFFF8A80), false
    ),
    CarTheme(
        "Neon", Color(0xFF170B30), Color(0xFF05020F),
        Color(0x14FFFFFF), Color(0x2EFFFFFF),
        Color(0xFFF5F3FF), Color(0xFFA5A1C2),
        Color(0xFFD946EF), Color(0xFF22D3EE),
        Color(0x26FFFFFF), Color(0xFFFB7185), false
    ),
    CarTheme(
        "Eco", Color(0xFF08190F), Color(0xFF020805),
        Color(0x14FFFFFF), Color(0x26FFFFFF),
        Color(0xFFF0FDF4), Color(0xFF9DB5A5),
        Color(0xFF22C55E), Color(0xFFA3E635),
        Color(0x26FFFFFF), Color(0xFFF87171), false
    ),
    CarTheme(
        "Âmbar", Color(0xFF1B1409), Color(0xFF070502),
        Color(0x14FFFFFF), Color(0x26FFFFFF),
        Color(0xFFFFFBEB), Color(0xFFB8AB8A),
        Color(0xFFF59E0B), Color(0xFFFB923C),
        Color(0x26FFFFFF), Color(0xFFEF4444), false
    ),
    CarTheme(
        "Banguela", Color(0xFF07142B), Color(0xFF02050D),
        Color(0x1A142A4A), Color(0x663B82F6),
        Color(0xFFF4F7FC), Color(0xFFA8B8D4),
        Color(0xFF079BFF), Color(0xFF62C8FF),
        Color(0x332A70C8), Color(0xFFFF5964), false
    ),
    CarTheme(
        "ChatGPT Carbon", Color(0xFF050B16), Color(0xFF02050B),
        Color(0xA6111D2D), Color(0x9938BDF8),
        Color(0xFFF4F8FF), Color(0xFF9DAEC4),
        Color(0xFF16B8FF), Color(0xFF7DD3FC),
        Color(0x6638BDF8), Color(0xFFFF5964), false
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

/** Troca a cor de destaque do tema pela escolhida pelo usuário (0 = manter a do tema). */
fun CarTheme.withAccent(argb: Int): CarTheme =
    if (argb == 0) this
    else {
        val c = Color(argb)
        copy(accent = c, accent2 = lerp(c, Color.White, 0.35f))
    }
