package com.gabriel.carlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.obd.Sample
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/** Cor de alerta usada nos limites (laranja), igual em todos os temas. */
val WarnColor = Color(0xFFFFA040)

/** Rótulo pequeno em maiúsculas com espaçamento largo. */
@Composable
fun Cap(text: String, t: CarTheme, modifier: Modifier = Modifier, color: Color = t.sub) {
    Text(
        text.uppercase(), color = color, fontSize = 11.sp, letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium, modifier = modifier
    )
}

/** Painel escuro com contorno na cor de destaque (brilha quando [glow]). */
@Composable
fun Panel(
    t: CarTheme,
    modifier: Modifier = Modifier,
    glow: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    var m = modifier
        .clip(shape)
        .background(t.card)
        .border(if (glow) 1.5.dp else 1.dp, if (glow) t.accent else t.accent.copy(alpha = 0.28f), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m, content = content)
}

/** Barra segmentada (como as dos cartões do cockpit). */
@Composable
fun SegBar(frac: Float?, t: CarTheme, modifier: Modifier = Modifier, segs: Int = 22, color: Color = t.accent) {
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (segs - 1)) / segs
        val on = ((frac ?: 0f).coerceIn(0f, 1f) * segs).toInt()
        for (i in 0 until segs) {
            drawRoundRect(
                if (i < on) color else t.track,
                Offset(i * (w + gap), 0f), Size(w, size.height), CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

class MetricDef(
    val key: String,
    val label: String,
    val unit: String,
    val min: Float,
    val max: Float,
    val decimals: Int,
    val read: (Sample) -> Float
)

val ObdMetrics = listOf(
    MetricDef("rpm", "RPM", "rpm", 0f, 8000f, 0) { it.rpm },
    MetricDef("vel", "VEL", "km/h", 0f, 200f, 0) { it.speed },
    MetricDef("kml", "CONSUMO", "km/l", 0f, 30f, 1) { it.kml },
    MetricDef("motor", "MOTOR", "°C", 0f, 130f, 0) { it.coolant },
    MetricDef("bat", "BATERIA", "V", 9f, 16f, 1) { it.volt },
    MetricDef("carga", "CARGA", "%", 0f, 100f, 0) { it.load },
    MetricDef("acel", "ACELERADOR", "%", 0f, 100f, 0) { it.throttle },
    MetricDef("map", "MAP", "kPa", 0f, 110f, 0) { it.map },
    MetricDef("lph", "L/H", "L/h", 0f, 15f, 1) { it.lph }
)

fun fmtVal(v: Float?, decimals: Int): String =
    if (v == null || v.isNaN()) "--"
    else if (decimals == 0) v.toInt().toString()
    else "%.${decimals}f".format(v)

fun fmtTime(seconds: Float): String {
    val s = seconds.toInt()
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

private fun niceMax(v: Float): Float {
    if (v <= 0f) return 1f
    val mag = 10.0.pow(floor(log10(v.toDouble()))).toFloat()
    for (s in floatArrayOf(1f, 2f, 3f, 4f, 5f, 6f, 8f, 10f)) {
        if (s * mag >= v) return s * mag
    }
    return 10f * mag
}

/**
 * Gráfico de linha pelo tempo. O lado direito é sempre a amostra mais recente;
 * se houver poucos dados, a linha fica encostada à direita.
 */
@Composable
fun LineChart(
    samples: List<Sample>,
    read: (Sample) -> Float,
    windowMs: Long,
    t: CarTheme,
    modifier: Modifier,
    color: Color = t.accent,
    axes: Boolean = false,
    fixedMin: Float? = null,
    selected: Sample? = null,
    onInspect: ((Sample?) -> Unit)? = null
) {
    val now = samples.lastOrNull()?.t ?: 0L
    val from = now - windowMs
    val win = samples.filter { it.t >= from }
    val density = LocalDensity.current.density
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }

    var m = modifier
    if (onInspect != null) {
        m = m
            .pointerInput(win) {
                detectTapGestures { o ->
                    val tt = from + (o.x / size.width) * windowMs
                    onInspect(win.minByOrNull { abs(it.t - tt) })
                }
            }
            .pointerInput(win) {
                detectDragGestures(onDragEnd = {}, onDragCancel = {}) { change, _ ->
                    change.consume()
                    val tt = from + (change.position.x / size.width) * windowMs
                    onInspect(win.minByOrNull { abs(it.t - tt) })
                }
            }
    }

    Canvas(m) {
        val padL = if (axes) 52.dp.toPx() else 0f
        val padB = if (axes) 24.dp.toPx() else 0f
        val padT = 6.dp.toPx()
        val w = size.width - padL
        val h = size.height - padB - padT
        if (w <= 0f || h <= 0f) return@Canvas

        var hi = 0f
        var lo = fixedMin ?: 0f
        var any = false
        for (s in win) {
            val v = read(s)
            if (!v.isNaN()) {
                any = true
                hi = max(hi, v)
                if (fixedMin == null && v < lo) lo = v
            }
        }
        hi = niceMax(max(hi * 1.12f, lo + 1f))
        val span = max(hi - lo, 1e-3f)

        fun xOf(ts: Long): Float = padL + (ts - from).toFloat() / windowMs * w
        fun yOf(v: Float): Float = padT + h - ((v - lo) / span).coerceIn(0f, 1f) * h

        if (axes) {
            paint.textSize = 11f * density
            paint.color = t.sub.toArgb()
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 9f), 0f)
            for (i in 0..3) {
                val v = lo + span * i / 3f
                val y = yOf(v)
                drawLine(t.sub.copy(alpha = 0.25f), Offset(padL, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                paint.textAlign = android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(fmtVal(v, if (span < 20f) 1 else 0), padL - 8.dp.toPx(), y + 4.dp.toPx(), paint)
            }
            val labels = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
            for (f in labels) {
                val secs = (windowMs / 1000f) * (1f - f)
                val txt = if (secs < 1f) "agora" else if (secs < 60f) "-${secs.toInt()}s" else {
                    val mm = (secs / 60f).toInt()
                    val ss = (secs % 60f).toInt()
                    if (ss == 0) "-${mm}min" else "-${mm}min${ss}s"
                }
                paint.textAlign = when {
                    f == 0f -> android.graphics.Paint.Align.LEFT
                    f == 1f -> android.graphics.Paint.Align.RIGHT
                    else -> android.graphics.Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(txt, padL + w * f, size.height - 4.dp.toPx(), paint)
            }
        }

        if (!any) return@Canvas

        val line = Path()
        val fill = Path()
        var open = false
        var firstX = 0f
        var lastX = 0f
        var lastY = 0f
        val bottom = padT + h
        for (s in win) {
            val v = read(s)
            if (v.isNaN()) {
                if (open) {
                    fill.lineTo(lastX, bottom)
                    fill.lineTo(firstX, bottom)
                    fill.close()
                    open = false
                }
                continue
            }
            val x = xOf(s.t)
            val y = yOf(v)
            if (!open) {
                line.moveTo(x, y)
                fill.moveTo(x, y)
                firstX = x
                open = true
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }
        if (open) {
            fill.lineTo(lastX, bottom)
            fill.lineTo(firstX, bottom)
            fill.close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.32f), Color.Transparent), startY = padT, endY = bottom))
        drawPath(line, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color.copy(alpha = 0.35f), 8.dp.toPx(), Offset(lastX, lastY))
        drawCircle(Color.White, 4.dp.toPx(), Offset(lastX, lastY))

        val sel = selected
        if (sel != null && sel.t >= from) {
            val v = read(sel)
            val x = xOf(sel.t)
            drawLine(t.sub.copy(alpha = 0.6f), Offset(x, padT), Offset(x, bottom), strokeWidth = 1.5.dp.toPx())
            if (!v.isNaN()) {
                drawCircle(color, 6.dp.toPx(), Offset(x, yOf(v)))
                drawCircle(Color.White, 3.dp.toPx(), Offset(x, yOf(v)))
            }
        }
    }
}
