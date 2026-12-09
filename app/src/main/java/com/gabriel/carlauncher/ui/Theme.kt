package com.gabriel.carlauncher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.gabriel.carlauncher.R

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
        "Banguela", Color(0xFF16120B), Color(0xFF050505),
        Color(0x14FFFFFF), Color(0x4DD4A24A),
        Color(0xFFF5F1E8), Color(0xFFB5AA95),
        Color(0xFFE8B04A), Color(0xFFFFD98A),
        Color(0x26FFFFFF), Color(0xFFEF4444), false
    ),
    CarTheme(
        "Neo", Color(0xFF07112B), Color(0xFF020612),
        Color(0x265B9BFF), Color(0xCC2EC8F5),
        Color(0xFFEAF4FF), Color(0xFF8FA9CC),
        Color(0xFF35D0FF), Color(0xFF5B7CFF),
        Color(0x332E5A99), Color(0xFFFF5470), false
    )
)

val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold)
)

val Orbitron = FontFamily(
    Font(R.font.orbitron_regular, FontWeight.Normal),
    Font(R.font.orbitron_bold, FontWeight.Bold)
)

val MontserratBold = FontFamily(
    Font(R.font.montserrat_bold, FontWeight.Normal),
    Font(R.font.montserrat_bold, FontWeight.Medium),
    Font(R.font.montserrat_bold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold)
)

val Fonts = listOf(
    "Padrão" to Montserrat,
    "Orbitron" to Orbitron,
    "Sans" to androidx.compose.ui.text.font.FontFamily.SansSerif,
    "Serifada" to androidx.compose.ui.text.font.FontFamily.Serif,
    "Mono" to androidx.compose.ui.text.font.FontFamily.Monospace,
    "Cursiva" to androidx.compose.ui.text.font.FontFamily.Cursive,
    "Montserrat Bold" to MontserratBold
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

/** Cor de texto escolhida pelo usuário (0 = manter a do tema). */
fun CarTheme.withText(argb: Int): CarTheme =
    if (argb == 0) this
    else {
        val c = Color(argb)
        copy(text = c, sub = c.copy(alpha = 0.7f))
    }

fun CarTheme.withLine(argb: Int): CarTheme = if (argb == 0) this else copy(cardBorder = Color(argb))

fun CarTheme.withCard(argb: Int): CarTheme = if (argb == 0) this else copy(card = Color(argb))
