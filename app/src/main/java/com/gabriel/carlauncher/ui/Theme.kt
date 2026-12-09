package com.gabriel.carlauncher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily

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
    val light: Boolean,
    val layoutStyle: Int,
    val texture: String
)

/** Temas-base: cada identidade também escolhe uma composição de tela inicial. */
val Themes = listOf(
    CarTheme("Noite", Color(0xFF101827), Color(0xFF070B12), Color(0xFF182333), Color(0xFF29394B), Color(0xFFF4F7FB), Color(0xFF9EADBD), Color(0xFF42B8F4), Color(0xFF8178F8), Color(0xFF2C3A4A), Color(0xFFFF657A), false, 0, "carbon"),
    CarTheme("Banguela", Color(0xFFD8E0EB), Color(0xFF9DAFC4), Color(0xFFEAF0F6), Color(0xFFFFFFFF), Color(0xFF172333), Color(0xFF586A7D), Color(0xFF2478D4), Color(0xFF52B6E8), Color(0xFFB8C7D7), Color(0xFFD94C55), true, 1, "soft"),
    CarTheme("Fúria", Color(0xFF090D14), Color(0xFF030508), Color(0xFF151D28), Color(0xFF354454), Color(0xFFF5F7FA), Color(0xFF929EAA), Color(0xFFFF7A35), Color(0xFFFFC15A), Color(0xFF293441), Color(0xFFFF5268), false, 2, "carbon"),
    CarTheme("Apex", Color(0xFF111519), Color(0xFF080A0C), Color(0xFF1B2327), Color(0xFF3A494B), Color(0xFFF1F5F2), Color(0xFF9EAAA6), Color(0xFFB7E35B), Color(0xFF55C5A0), Color(0xFF303B3B), Color(0xFFE65D55), false, 2, "brushed"),
    CarTheme("Lounge", Color(0xFF22201E), Color(0xFF100F0E), Color(0xFF302B27), Color(0xFF50453B), Color(0xFFF5EEE5), Color(0xFFB9AA99), Color(0xFFD4AE79), Color(0xFFE8D3B2), Color(0xFF494039), Color(0xFFC96B61), false, 1, "matte")
)

val Fonts = listOf(
    "Padrão" to FontFamily.Default,
    "Moderna" to FontFamily.SansSerif,
    "Serifada" to FontFamily.Serif,
    "Digital" to FontFamily.Monospace,
    "Cursiva" to FontFamily.Cursive
)

val CarColors = listOf(
    "Preto" to Color(0xFF15171C), "Branco" to Color(0xFFEDEFF2),
    "Prata" to Color(0xFFA7AEB8), "Vermelho" to Color(0xFFC62828),
    "Azul" to Color(0xFF1E4FA8), "Verde" to Color(0xFF1F6B45)
)

fun CarTheme.withAccent(argb: Int): CarTheme = if (argb == 0) this else {
    val c = Color(argb)
    copy(accent = c, accent2 = lerp(c, Color.White, 0.32f))
}
