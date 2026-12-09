package com.gabriel.carlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.gabriel.carlauncher.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cartão "vidro" translúcido, usado em todo o launcher. */
@Composable
fun Glass(
    t: CarTheme,
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    shape: Shape? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = radius * 0.5f
    val shape = shape ?: CutCornerShape(topStart = c, topEnd = 0.dp, bottomEnd = c, bottomStart = 0.dp)
    var m = modifier
        .clip(shape)
        .background(Brush.verticalGradient(listOf(t.card, t.card.copy(alpha = t.card.alpha * 0.55f))))
        .border(1.dp, Brush.linearGradient(listOf(t.cardBorder, t.cardBorder.copy(alpha = t.cardBorder.alpha * 0.25f), t.cardBorder)), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m, content = content)
}

@Composable
fun RoundBtn(icon: ImageVector, t: CarTheme, size: Dp = 52.dp, tint: Color = t.text, onClick: () -> Unit) {
    Glass(t, Modifier.size(size), radius = size / 2, onClick = onClick, shape = CircleShape) {
        Icon(icon, null, tint = tint, modifier = Modifier.align(Alignment.Center).size(size * 0.46f))
    }
}

@Composable
fun PlayBtn(playing: Boolean, t: CarTheme, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(t.accent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            null, tint = Color.White, modifier = Modifier.size(size * 0.55f)
        )
    }
}

@Composable
fun Bar(frac: Float?, t: CarTheme, modifier: Modifier = Modifier) {
    val f by animateFloatAsState((frac ?: 0f).coerceIn(0f, 1f), tween(400), label = "bar")
    Box(modifier.height(6.dp).clip(CircleShape).background(t.track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(CircleShape).background(t.accent))
    }
}

@Composable
fun Chip(label: String, selected: Boolean, t: CarTheme, onClick: () -> Unit) {
    val bg = if (selected) t.accent.copy(alpha = 0.28f) else t.track
    Box(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) t.accent else Color.Transparent, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (selected) t.accent else t.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Marcador circular (arco de 240°) com valor no centro. O tamanho vem do [modifier]. */
@Composable
fun ArcGauge(
    value: Float?,
    min: Float,
    max: Float,
    label: String,
    unit: String,
    t: CarTheme,
    modifier: Modifier = Modifier,
    redFrom: Float? = null,
    decimals: Int = 0
) {
    val target = if (value == null) 0f else ((value - min) / (max - min)).coerceIn(0f, 1f)
    val prog by animateFloatAsState(target, tween(450), label = "gauge")
    val danger = redFrom != null && value != null && value >= redFrom
    val col = if (danger) t.danger else t.accent

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val w = maxWidth.value
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.085f
            val tl = Offset(stroke / 2, stroke / 2)
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(t.track, 150f, 240f, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
            if (prog > 0.001f) {
                drawArc(col, 150f, 240f * prog, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val txt = when {
                value == null -> "--"
                decimals == 0 -> value.toInt().toString()
                else -> "%.${decimals}f".format(value)
            }
            Text(txt, color = if (danger) t.danger else t.text, fontSize = (w * 0.24f).sp, fontWeight = FontWeight.Bold)
            Text(unit, color = t.sub, fontSize = (w * 0.09f).sp)
            if (label.isNotEmpty()) Text(label, color = t.sub, fontSize = (w * 0.085f).sp)
        }
    }
}

/** Cartão de vidro com um marcador que ocupa o maior quadrado possível. */
@Composable
fun GaugeCard(
    t: CarTheme,
    modifier: Modifier,
    value: Float?,
    min: Float,
    max: Float,
    label: String,
    unit: String,
    redFrom: Float? = null,
    decimals: Int = 0
) {
    Glass(t, modifier) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
            val s = minOf(maxWidth, maxHeight)
            ArcGauge(value, min, max, label, unit, t, Modifier.size(s), redFrom, decimals)
        }
    }
}


/** Ícone com brilho neon atrás. */
@Composable
fun GlowIcon(icon: ImageVector, t: CarTheme, size: Dp) {
    Box(Modifier.size(size * 1.8f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(t.accent.copy(alpha = 0.45f), Color.Transparent)))
        }
        Icon(icon, null, tint = t.accent, modifier = Modifier.size(size))
    }
}


/** Marcador com a arte do velocímetro futurista, valor em Orbitron e arco de progresso. */
@Composable
fun ImgGauge(
    value: Float?,
    min: Float,
    max: Float,
    unit: String,
    t: CarTheme,
    modifier: Modifier = Modifier,
    redFrom: Float? = null
) {
    val target = if (value == null) 0f else ((value - min) / (max - min)).coerceIn(0f, 1f)
    val prog by animateFloatAsState(target, tween(450), label = "imgGauge")
    val danger = redFrom != null && value != null && value >= redFrom
    val col = if (danger) t.danger else t.accent
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val w = maxWidth.value
        Image(
            painterResource(R.drawable.gauge), null, Modifier.fillMaxSize(),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(col, androidx.compose.ui.graphics.BlendMode.Modulate)
        )
        Canvas(Modifier.fillMaxSize()) {
            val r = size.width * 0.275f
            val stroke = size.width * 0.016f
            val tl = Offset(size.width / 2 - r, size.height / 2 - r)
            val sz = Size(r * 2, r * 2)
            drawArc(col.copy(alpha = 0.18f), 150f, 240f, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
            if (prog > 0.001f) drawArc(col, 150f, 240f * prog, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value?.toInt()?.toString() ?: "--", color = if (danger) t.danger else t.accent,
                fontSize = (w * 0.15f).sp, fontWeight = FontWeight.Bold,
                fontFamily = Orbitron
            )
            Text(unit, color = t.sub, fontSize = (w * 0.065f).sp)
        }
    }
}
