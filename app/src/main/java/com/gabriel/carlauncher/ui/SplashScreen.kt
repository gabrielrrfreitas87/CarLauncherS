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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.viewinterop.AndroidView
import android.net.Uri
import android.widget.VideoView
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
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import com.gabriel.carlauncher.R
import com.gabriel.carlauncher.MainVM
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Abertura clássica (reserva, se o vídeo não abrir). */
@Composable
fun ClassicSplash(vm: MainVM) {
    val ctx = LocalContext.current
    val t = Themes[6].withAccent(vm.accentArgb)

    val logo by produceState<ImageBitmap?>(null, vm.splashLogo) {
        value = vm.splashLogo?.let { withContext(Dispatchers.IO) { loadPhoto(ctx, it) } }
    }

    val logoA = remember { Animatable(0f) }
    val logoS = remember { Animatable(0.65f) }
    val textA = remember { Animatable(0f) }
    val out = remember { Animatable(1f) }
    val prog = remember { Animatable(0f) }
    val car = ImageBitmap.imageResource(R.drawable.celta)

    val inf = rememberInfiniteTransition(label = "splash")
    val ang by inf.animateFloat(
        0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "ang"
    )

    LaunchedEffect(Unit) {
        launch { prog.animateTo(1f, tween(4200, easing = LinearEasing)) }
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

    val words = vm.welcome.trim()
    val cut = words.lastIndexOf(' ')
    val line1 = if (cut > 0) words.substring(0, cut) else ""
    val line2 = if (cut > 0) words.substring(cut + 1) else words
    val gold = Brush.horizontalGradient(listOf(Color(0xFFB8862F), Color(0xFFFFE08A), Color(0xFFD9A441)))

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = out.value }
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                Welcome.stop()
                vm.splashShowing = false
            },
        contentAlignment = Alignment.Center
    ) {
        Image(car, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.55f)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xCC000000), Color(0x66000000), Color(0xEE000000)))
            )
        )
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * 0.80f
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, t.accent, Color.Transparent)),
                Offset(0f, y), Offset(size.width, y - 40.dp.toPx()), 2.dp.toPx())
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, t.accent2.copy(alpha = 0.5f), Color.Transparent)),
                Offset(0f, y + 14.dp.toPx()), Offset(size.width, y - 26.dp.toPx()), 1.dp.toPx())
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(width = 220.dp, height = 110.dp).graphicsLayer {
                    alpha = logoA.value
                    scaleX = logoS.value
                    scaleY = logoS.value
                },
                contentAlignment = Alignment.Center
            ) {
                val l = logo
                if (l != null) Image(l, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                else Badge(t, 96.dp)
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.graphicsLayer { alpha = textA.value }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (line1.isNotEmpty()) {
                    Text(
                        line1, color = Color.White, fontSize = 30.sp,
                        fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
                    )
                }
                Text(
                    line2,
                    style = TextStyle(
                        brush = gold, fontSize = 68.sp, fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic, textAlign = TextAlign.Center
                    )
                )
            }
            Spacer(Modifier.height(26.dp))
            Box(Modifier.width(300.dp).height(5.dp).background(Color(0x33FFFFFF), androidx.compose.foundation.shape.RoundedCornerShape(3.dp))) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = prog.value
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }.background(gold, androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

/** Abertura: toca o vídeo (padrão ou escolhido), escreve a frase por cima e toca a voz. */
@Composable
fun SplashScreen(vm: MainVM) {
    var failed by remember { mutableStateOf(false) }
    if (failed) ClassicSplash(vm) else VideoSplash(vm) { failed = true }
}

@Composable
private fun VideoSplash(vm: MainVM, onFail: () -> Unit) {
    val ctx = LocalContext.current
    val textA = remember { Animatable(0f) }
    var started by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var voiceDone by remember { mutableStateOf(false) }
    val uri = remember(vm.splashVideo) {
        Uri.parse(vm.splashVideo ?: "android.resource://" + ctx.packageName + "/" + R.raw.splash_intro)
    }
    val sound = remember { vm.splashSound }

    LaunchedEffect(started) {
        if (started) {
            delay((vm.splashDelay * 1000).toLong())
            launch { textA.animateTo(1f, tween(600)) }
            Welcome.speak(ctx, vm.welcome, vm.welcomeAudio)
            delay(400)
            var n = 0
            while (Welcome.busy() && n < 60) {
                delay(100)
                n++
            }
            voiceDone = true
        }
    }
    LaunchedEffect(ended, voiceDone) {
        if (ended && voiceDone) {
            delay(500)
            vm.splashShowing = false
        }
    }
    DisposableEffect(Unit) { onDispose { Welcome.stop() } }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val vh = minOf(maxHeight, maxWidth * 9f / 16f)
        val top = (maxHeight - vh) / 2
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                VideoView(c).apply {
                    setOnPreparedListener { mp ->
                        val v = if (sound) 1f else 0f
                        mp.setVolume(v, v)
                        started = true
                    }
                    setOnCompletionListener { ended = true }
                    setOnErrorListener { _, _, _ ->
                        onFail()
                        true
                    }
                    setVideoURI(uri)
                    start()
                }
            }
        )
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = top + vh * 0.865f).height(vh * 0.1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                vm.welcome.uppercase(),
                color = Color.White,
                fontSize = (vh.value * 0.062f).sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.sp,
                maxLines = 1,
                style = androidx.compose.ui.text.TextStyle(shadow = Shadow(Color.Black, blurRadius = 12f)),
                modifier = Modifier.graphicsLayer { alpha = textA.value }
            )
        }
        Box(
            Modifier.fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    Welcome.stop()
                    vm.splashShowing = false
                }
        )
    }
}
