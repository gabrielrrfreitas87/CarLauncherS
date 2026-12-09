package com.gabriel.carlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.MainVM

private class Snap(
    val accent: Int, val c1: Int, val c2: Int, val text: Int, val line: Int, val card: Int,
    val mode: Int, val speed: Float
)

private val EdTabs = listOf("Destaque", "Fundo 1", "Fundo 2", "Linha", "Botões", "Texto")
private val PanelBg = Color(0xF2121720)
private val PanelText = Color(0xFFEAF0FA)

/** Editor de tema: painel lateral com visualização ao vivo; Cancelar desfaz tudo. */
@Composable
fun ThemeEditor(vm: MainVM, t: CarTheme) {
    val snap = remember { Snap(vm.accentArgb, vm.color1, vm.color2, vm.textArgb, vm.lineArgb, vm.cardArgb, vm.bgMode, vm.bgSpeed) }
    var tab by remember { mutableIntStateOf(0) }
    var resetKey by remember { mutableIntStateOf(0) }

    fun cancel() {
        vm.updateAccent(snap.accent); vm.updateColor1(snap.c1); vm.updateColor2(snap.c2)
        vm.updateTextColor(snap.text); vm.updateLine(snap.line); vm.updateCard(snap.card)
        vm.updateBgMode(snap.mode); vm.updateBgSpeed(snap.speed)
        vm.themeEditor = false
    }
    BackHandler { cancel() }

    val current = when (tab) {
        0 -> t.accent.toArgb()
        1 -> vm.color1
        2 -> vm.color2
        3 -> t.cardBorder.toArgb()
        4 -> t.card.toArgb()
        else -> t.text.toArgb()
    }
    val hasAlpha = tab == 3 || tab == 4

    Box(Modifier.fillMaxHeight().fillMaxWidth()) {
        Column(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.42f)
                .background(PanelBg).border(1.dp, t.accent.copy(alpha = 0.5f))
                .padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("EDITOR DE TEMA", color = t.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, fontFamily = Orbitron)
            for (row in 0..1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..2) {
                        val i = row * 3 + c
                        EdBtn(EdTabs[i], tab == i, t, Modifier.weight(1f)) { tab = i }
                    }
                }
            }

            val hsv = remember(tab, resetKey) { FloatArray(3).also { android.graphics.Color.colorToHSV(current, it) } }
            var h by remember(tab, resetKey) { mutableFloatStateOf(hsv[0]) }
            var sat by remember(tab, resetKey) { mutableFloatStateOf(hsv[1]) }
            var v by remember(tab, resetKey) { mutableFloatStateOf(hsv[2]) }
            var a by remember(tab, resetKey) { mutableFloatStateOf(android.graphics.Color.alpha(current) / 255f) }

            fun apply() {
                val argb = android.graphics.Color.HSVToColor(
                    if (hasAlpha) (a * 255).toInt().coerceIn(0, 255) else 255, floatArrayOf(h, sat, v)
                )
                when (tab) {
                    0 -> vm.updateAccent(argb)
                    1 -> vm.updateColor1(argb)
                    2 -> vm.updateColor2(argb)
                    3 -> vm.updateLine(argb)
                    4 -> vm.updateCard(argb)
                    else -> vm.updateTextColor(argb)
                }
            }

            val pure = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, sat, 1f)))
            val full = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, sat, v)))
            val rainbow = Brush.horizontalGradient((0..6).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f))) })

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("COR", color = PanelText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.height(22.dp).fillMaxWidth(0.25f).clip(RoundedCornerShape(6.dp)).background(full.copy(alpha = if (hasAlpha) a else 1f)).border(1.dp, PanelText.copy(alpha = 0.6f), RoundedCornerShape(6.dp)))
                EdBtn("Cinza", sat < 0.02f, t, Modifier.fillMaxWidth(0.3f)) { sat = if (sat < 0.02f) 0.8f else 0f; apply() }
            }
            GradSlider(h, 0f, 360f, rainbow) { h = it; if (sat < 0.02f) sat = 0.8f; apply() }
            Text("BRILHO", color = PanelText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            GradSlider(v, 0f, 1f, Brush.horizontalGradient(listOf(Color.Black, pure))) { v = it; apply() }
            if (hasAlpha) {
                Text("TRANSPARÊNCIA", color = PanelText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                GradSlider(a, 0f, 1f, Brush.horizontalGradient(listOf(Color.Transparent, full))) { a = it; apply() }
            }

            Text("FUNDO", color = PanelText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EdBtn("Estrada", vm.bgMode == 0, t, Modifier.weight(1f)) { vm.updateBgMode(0) }
                EdBtn("Gradiente", vm.bgMode == 1, t, Modifier.weight(1f)) { vm.updateBgMode(1) }
                EdBtn("Animado", vm.bgMode == 2, t, Modifier.weight(1f)) { vm.updateBgMode(2) }
            }
            if (vm.bgMode == 2) {
                Text("Troca a cada ${"%.0f".format(vm.bgSpeed)} s", color = PanelText.copy(alpha = 0.7f), fontSize = 12.sp)
                Slider(
                    value = vm.bgSpeed, onValueChange = { vm.updateBgSpeed(it) }, valueRange = 2f..20f,
                    colors = SliderDefaults.colors(thumbColor = t.accent, activeTrackColor = t.accent)
                )
            } else if (vm.bgMode == 0) {
                Text("Use Gradiente ou Animado para ver a Cor 1 e a Cor 2 no fundo.", color = PanelText.copy(alpha = 0.7f), fontSize = 11.sp)
            }

            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EdBtn("RESTAURAR", false, t, Modifier.weight(1f)) {
                    vm.updateAccent(0); vm.updateColor1(0xFF07112B.toInt()); vm.updateColor2(0xFF1E5BFF.toInt())
                    vm.updateTextColor(0); vm.updateLine(0); vm.updateCard(0); resetKey++
                }
                EdBtn("CANCELAR", false, t, Modifier.weight(1f)) { cancel() }
                EdBtn("APLICAR", true, t, Modifier.weight(1f)) { vm.themeEditor = false }
            }
        }
    }
}

@Composable
private fun EdBtn(label: String, selected: Boolean, t: CarTheme, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.height(38.dp).clip(shape)
            .background(if (selected) t.accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.07f))
            .border(1.dp, if (selected) t.accent else Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) t.accent else PanelText, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun GradSlider(value: Float, min: Float, max: Float, brush: Brush, onChange: (Float) -> Unit) {
    Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White.copy(alpha = 0.10f)).background(brush))
        Slider(
            value = value.coerceIn(min, max), onValueChange = onChange, valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent
            )
        )
    }
}
