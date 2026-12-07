package com.gabriel.carlauncher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Decodifica a foto escolhida pelo usuário já reduzida, para não estourar a memória. */
fun loadPhoto(ctx: Context, uri: String): ImageBitmap? = try {
    val u = Uri.parse(uri)
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
    var s = 1
    while (o.outWidth / s > 1800) s *= 2
    val o2 = BitmapFactory.Options().apply { inSampleSize = s }
    ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o2)?.asImageBitmap() }
} catch (e: Exception) {
    null
}

/** Palco central: plataforma com anel animado + carro desenhado (ou a foto do usuário). */
@Composable
fun CarStage(t: CarTheme, colorIdx: Int, photo: ImageBitmap?, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "ring")
    val ang by inf.animateFloat(
        0f, 360f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "ang"
    )
    val body = CarColors[colorIdx.coerceIn(0, CarColors.lastIndex)].second

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2
            val cy = size.height * 0.68f
            val rw = size.width * 0.46f
            val rh = rw * 0.26f

            // brilho no chão
            drawOval(
                Brush.radialGradient(
                    listOf(t.accent.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(cx, cy), radius = rw * 1.15f
                ),
                topLeft = Offset(cx - rw * 1.15f, cy - rh * 1.6f),
                size = Size(rw * 2.3f, rh * 3.2f)
            )
            // plataforma
            drawOval(Color.Black.copy(alpha = 0.28f), Offset(cx - rw, cy - rh), Size(rw * 2, rh * 2))
            drawOval(
                t.accent.copy(alpha = 0.40f), Offset(cx - rw, cy - rh), Size(rw * 2, rh * 2),
                style = Stroke(3.dp.toPx())
            )
            // anel animado
            val arcStroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(t.accent2, ang, 70f, false, Offset(cx - rw, cy - rh), Size(rw * 2, rh * 2), style = arcStroke)
            drawArc(t.accent2, ang + 180f, 70f, false, Offset(cx - rw, cy - rh), Size(rw * 2, rh * 2), style = arcStroke)

            if (photo == null) {
                val k = rw * 1.75f / 1000f
                withTransform({
                    translate(cx - 500f * k, cy + rh * 0.1f - 343f * k)
                    scale(k, k, Offset.Zero)
                }) {
                    drawCar(body)
                }
            }
        }
        if (photo != null) {
            Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxHeight(0.8f)
                    .aspectRatio(photo.width.toFloat() / photo.height)
                    .clip(RoundedCornerShape(28.dp))
            )
        }
    }
}

/** Hatch compacto estilo Celta (perfil) em um espaço de 1000 x 380. Rodas tocam o chão em y = 343. */
private fun DrawScope.drawCar(body: Color) {
    val light = lerp(body, Color.White, 0.22f)
    val dark = lerp(body, Color.Black, 0.40f)

    // sombra
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(90f, 318f), Size(840f, 48f))

    // carroceria: traseira quase reta, teto alto, capô curto
    val p = Path().apply {
        moveTo(75f, 285f)
        lineTo(68f, 215f)
        cubicTo(66f, 170f, 75f, 140f, 95f, 118f)
        cubicTo(110f, 100f, 150f, 92f, 200f, 90f)
        lineTo(520f, 90f)
        cubicTo(575f, 92f, 625f, 130f, 690f, 178f)
        lineTo(700f, 183f)
        lineTo(880f, 200f)
        cubicTo(925f, 206f, 950f, 230f, 948f, 262f)
        lineTo(935f, 285f)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(light, body, dark), startY = 90f, endY = 285f))

    // vidros
    val g = Path().apply {
        moveTo(100f, 178f)
        cubicTo(112f, 132f, 135f, 108f, 190f, 106f)
        lineTo(515f, 106f)
        cubicTo(565f, 108f, 615f, 140f, 665f, 178f)
        close()
    }
    drawPath(g, Brush.verticalGradient(listOf(Color(0x8C9BC2E6), Color(0xFF1B2735)), startY = 106f, endY = 178f))
    drawLine(body, Offset(345f, 106f), Offset(345f, 179f), strokeWidth = 12f)

    // portas e linha de ombro
    drawLine(Color.Black.copy(alpha = 0.35f), Offset(345f, 182f), Offset(345f, 272f), strokeWidth = 3f)
    drawLine(Color.Black.copy(alpha = 0.35f), Offset(585f, 182f), Offset(585f, 272f), strokeWidth = 3f)
    drawLine(Color.Black.copy(alpha = 0.35f), Offset(150f, 182f), Offset(150f, 272f), strokeWidth = 3f)
    val shoulder = Path().apply { moveTo(100f, 195f); lineTo(880f, 212f) }
    drawPath(shoulder, Color.White.copy(alpha = 0.22f), style = Stroke(4f))

    // para-choques / saia
    drawRect(Color(0xFF0A0B0E), Offset(75f, 262f), Size(865f, 23f))

    // lanterna e farol
    drawRoundRect(Color(0xFFE53935), Offset(66f, 200f), Size(16f, 42f), CornerRadius(5f, 5f))
    drawOval(Color(0xFFF9FAFB), Offset(893f, 208f), Size(50f, 22f))

    // rodas
    for (cx in listOf(225f, 785f)) {
        val c = Offset(cx, 285f)
        drawArc(Color(0xFF05060A), 180f, 180f, true, Offset(cx - 70f, 285f - 70f), Size(140f, 140f))
        drawCircle(Color(0xFF111318), 58f, c)
        drawCircle(Color(0xFFC9CED6), 36f, c)
        drawCircle(Color(0xFF6B7280), 36f, c, style = Stroke(3f))
        for (i in 0 until 5) {
            val a = Math.toRadians(i * 72.0 + 18.0)
            drawLine(
                Color(0xFF6B7280), c,
                Offset(cx + cos(a).toFloat() * 32f, 285f + sin(a).toFloat() * 32f),
                strokeWidth = 7f
            )
        }
        drawCircle(Color(0xFF3A3F47), 9f, c)
    }
}
