package com.gabriel.carlauncher.ui

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabriel.carlauncher.MainVM

private fun openSystemEq(ctx: Context): Boolean = try {
    val i = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
        .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
        .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(i)
    true
} catch (e: Exception) {
    false
}

private fun freqLabel(hz: Int): String =
    if (hz >= 1000) {
        if (hz % 1000 == 0) "${hz / 1000} kHz" else "%.1f kHz".format(hz / 1000f)
    } else {
        "$hz Hz"
    }

@Composable
private fun VSlider(frac: Float, zeroFrac: Float, t: CarTheme, modifier: Modifier, onChange: (Float) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    Canvas(
        modifier
            .pointerInput(Unit) {
                val pad = 14.dp.toPx()
                detectTapGestures { o ->
                    cb(1f - ((o.y - pad) / (size.height - 2 * pad)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                val pad = 14.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { o -> cb(1f - ((o.y - pad) / (size.height - 2 * pad)).coerceIn(0f, 1f)) }
                ) { change, _ ->
                    change.consume()
                    cb(1f - ((change.position.y - pad) / (size.height - 2 * pad)).coerceIn(0f, 1f))
                }
            }
    ) {
        val pad = 14.dp.toPx()
        val w = 8.dp.toPx()
        val cx = size.width / 2
        val top = pad
        val span = size.height - 2 * pad
        val y = top + span * (1f - frac.coerceIn(0f, 1f))
        val zy = top + span * (1f - zeroFrac.coerceIn(0f, 1f))
        drawRoundRect(t.track, Offset(cx - w / 2, top), Size(w, span), CornerRadius(w / 2, w / 2))
        drawRoundRect(t.accent, Offset(cx - w / 2, y), Size(w, top + span - y), CornerRadius(w / 2, w / 2))
        drawLine(t.sub, Offset(cx - 18.dp.toPx(), zy), Offset(cx + 18.dp.toPx(), zy), strokeWidth = 2.dp.toPx())
        drawCircle(Color.White, 13.dp.toPx(), Offset(cx, y))
        drawCircle(t.accent, 9.dp.toPx(), Offset(cx, y))
    }
}

@Composable
fun EqScreen(vm: MainVM, t: CarTheme) {
    val s by vm.eq.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Glass(t, Modifier.weight(0.38f).fillMaxHeight()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Equalizador", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = s.enabled, onCheckedChange = { vm.eq.setOn(it) }, enabled = s.supported)
                }
                Text(s.status, color = t.sub, fontSize = 12.sp)

                if (s.supported) {
                    Text("Predefinições", color = t.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        s.presets.forEach { p -> Chip(p, s.preset == p, t) { vm.eq.usePreset(p) } }
                    }
                    if (s.bassOk) {
                        Text("Grave extra: ${s.bass / 10}%", color = t.text, fontSize = 14.sp)
                        Slider(
                            value = s.bass.toFloat(),
                            onValueChange = { vm.eq.setBass(it.toInt()) },
                            valueRange = 0f..1000f
                        )
                    }
                    if (s.loudOk) {
                        Text("Volume extra: +${"%.1f".format(s.loud / 100f)} dB", color = t.text, fontSize = 14.sp)
                        Slider(
                            value = s.loud.toFloat(),
                            onValueChange = { vm.eq.setLoud(it.toInt()) },
                            valueRange = 0f..1000f
                        )
                        Text("Volume extra muito alto pode distorcer o som.", color = t.sub, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { vm.eq.usePreset("Plano") }) { Text("Restaurar plano") }
                }
                Button(
                    onClick = {
                        msg = if (openSystemEq(ctx)) "" else "Este aparelho não tem um painel de EQ do sistema acessível."
                    }
                ) { Text("Abrir EQ do sistema") }
                if (msg.isNotEmpty()) Text(msg, color = t.danger, fontSize = 12.sp)
            }
        }

        Glass(t, Modifier.weight(0.62f).fillMaxHeight()) {
            if (!s.supported) {
                Text(
                    "O equalizador do launcher não está disponível neste aparelho.\nUse o botão “Abrir EQ do sistema” ou o equalizador da própria central.",
                    color = t.sub, fontSize = 15.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            } else {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val span = (s.maxLevel - s.minLevel).coerceAtLeast(1)
                    s.levels.forEachIndexed { i, lv ->
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "%+.1f dB".format(lv / 100f),
                                color = t.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(6.dp))
                            VSlider(
                                frac = (lv - s.minLevel).toFloat() / span,
                                zeroFrac = (0 - s.minLevel).toFloat() / span,
                                t = t,
                                modifier = Modifier.weight(1f).width(56.dp)
                            ) { f -> vm.eq.setBand(i, (s.minLevel + f * span).toInt()) }
                            Spacer(Modifier.height(6.dp))
                            Text(freqLabel(s.freqs.getOrElse(i) { 0 }), color = t.sub, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
