package com.gabriel.carlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.MainVM
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Animação de abertura: anel girando, logo aparecendo, frase e voz. Toque para pular. */
@Composable
fun SplashScreen(vm: MainVM) {
    val ctx = LocalContext.current
    val t = Themes[1].withAccent(vm.accentArgb)

    val logo by produceState<ImageBitmap?>(null, vm.splashLogo) {
        value = vm.splashLogo?.let { withContext(Dispatchers.IO) { loadPhoto(ctx, it) } }
    }

    val logoA = remember { Animatable(0f) }
    val logoS = remember { Animatable(0.65f) }
    val textA = remember { Animatable(0f) }
    val out = remember { Animatable(1f) }

    val inf = rememberInfiniteTransition(label = "splash")
    val ang by inf.animateFloat(
        0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "ang"
    )

    LaunchedEffect(Unit) {
        launch { logoA.animateTo(1f, tween(900)) }
        launch { logoS.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)) }
        delay(500)
        Welcome.speak(ctx, vm.welcome, vm.welcomeAudio)
        delay(500)
        textA.animateTo(1f, tween(800))
        delay(1900)
        out.animateTo(0f, tween(600))
        vm.splashShowing = false
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = out.value }
            .background(Brush.radialGradient(listOf(Color(0xFF16233A), Color.Black)))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                Welcome.stop()
                vm.splashShowing = false
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val st = 6.dp.toPx()
                    val tl = Offset(st / 2, st / 2)
                    val sz = Size(size.width - st, size.height - st)
                    drawArc(t.accent.copy(alpha = 0.18f), 0f, 360f, false, tl, sz, style = Stroke(st))
                    drawArc(t.accent2, ang, 80f, false, tl, sz, style = Stroke(st, cap = StrokeCap.Round))
                    drawArc(t.accent, ang + 180f, 80f, false, tl, sz, style = Stroke(st, cap = StrokeCap.Round))
                }
                Box(
                    Modifier.size(150.dp).graphicsLayer {
                        alpha = logoA.value
                        scaleX = logoS.value
                        scaleY = logoS.value
                    },
                    contentAlignment = Alignment.Center
                ) {
                    val l = logo
                    if (l != null) {
                        Image(l, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    } else {
                        Badge(t, 120.dp)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                vm.welcome,
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = textA.value }
            )
        }
    }
}
