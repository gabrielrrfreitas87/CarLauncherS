package com.gabriel.carlauncher.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.R
import com.gabriel.carlauncher.Tab
import com.gabriel.carlauncher.media.MediaInfo
import com.gabriel.carlauncher.obd.ObdState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Context.openSettings(action: String) {
    try {
        startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

@Composable
fun CarApp(vm: MainVM) {
    val t = Themes[vm.themeIdx.coerceIn(0, Themes.lastIndex)].withAccent(vm.accentArgb).withText(vm.textArgb).withLine(vm.lineArgb).withCard(vm.cardArgb)
    val obd by vm.obd.state.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()

    BackHandler(enabled = vm.drawerOpen || vm.tab != Tab.INICIO) {
        if (vm.drawerOpen) vm.drawerOpen = false else vm.tab = Tab.INICIO
    }
    BackHandler(enabled = vm.splashShowing) {
        Welcome.stop()
        vm.splashShowing = false
    }

    MaterialTheme(
        colorScheme = if (t.light) lightColorScheme(primary = t.accent) else darkColorScheme(primary = t.accent)
    ) {
        androidx.compose.material3.ProvideTextStyle(
            androidx.compose.ui.text.TextStyle(fontFamily = Fonts[vm.font.coerceIn(0, Fonts.lastIndex)].second)
        ) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(t.bgTop, t.bgBottom)))) {
                Backdrop(t, vm.tab == Tab.INICIO, vm.bgMode, vm.color1, vm.color2, vm.bgSpeed)
                Column(
                    Modifier.fillMaxSize().displayCutoutPadding().padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    if (vm.tab == Tab.INICIO) {
                        HomeScreen(vm, t, obd, media)
                    } else {
                        if (vm.tab != Tab.OBD) {
                            SubHeader(vm, t)
                            Spacer(Modifier.height(10.dp))
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (vm.tab) {
                                Tab.VEICULO -> VehicleScreen(vm, t, obd)
                                Tab.NAV -> NavScreen(vm, t, obd)
                                Tab.OBD -> ObdHubScreen(vm, t, obd)
                                Tab.AJUSTES -> SettingsScreen(vm, t, obd)
                                else -> {}
                            }
                        }
                    }
                }
                if (vm.themeEditor) ThemeEditor(vm, t)
                if (vm.drawerOpen) Drawer(vm, t)
                if (vm.splashShowing) SplashScreen(vm)
            }
        }
    }
}

/** Fundo: dois brilhos suaves nas cores de destaque. */
@Composable
fun Backdrop(t: CarTheme, home: Boolean, mode: Int, c1: Int, c2: Int, seconds: Float) {
    if (mode == 0) {
        Box(Modifier.fillMaxSize()) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(com.gabriel.carlauncher.R.drawable.bg_road), null,
                Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
            Box(
                Modifier.fillMaxSize().background(
                    if (home) Brush.verticalGradient(listOf(t.bgBottom.copy(alpha = 0.10f), t.bgBottom.copy(alpha = 0.45f)))
                    else Brush.verticalGradient(listOf(t.bgTop.copy(alpha = 0.86f), t.bgBottom.copy(alpha = 0.94f)))
                )
            )
        }
        return
    }
    val a = Color(c1)
    val b = Color(c2)
    val f = if (mode == 2) {
        val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "bg")
        tr.animateFloat(
            0f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween((seconds.coerceIn(1f, 60f) * 1000).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing),
                androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "bgf"
        )
    } else null
    Canvas(Modifier.fillMaxSize()) {
        val k = f?.value ?: 0f
        val w = size.width
        val h = size.height
        val top = androidx.compose.ui.graphics.lerp(a, b, k)
        val bot = androidx.compose.ui.graphics.lerp(b, a, k)
        drawRect(Brush.linearGradient(listOf(top, bot), start = Offset(0f, 0f), end = Offset(w, h)))
        if (f != null) {
            // brilhos suaves que andam pela tela
            drawRect(
                Brush.radialGradient(
                    listOf(b.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * (0.15f + 0.7f * k), h * 0.30f), radius = w * 0.45f
                )
            )
            drawRect(
                Brush.radialGradient(
                    listOf(a.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(w * (0.85f - 0.7f * k), h * 0.85f), radius = w * 0.40f
                )
            )
            // faixas de luz diagonais (formas retas, para não ficar tudo redondo)
            val bw = w * 0.10f
            for (n in 0..2) {
                val x = ((k * 0.5f + n * 0.37f) % 1.3f - 0.15f) * w
                val path = Path().apply {
                    moveTo(x, 0f); lineTo(x + bw, 0f); lineTo(x + bw - h * 0.45f, h); lineTo(x - h * 0.45f, h); close()
                }
                drawPath(
                    path,
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                        startX = x - h * 0.45f, endX = x + bw
                    )
                )
            }
        }
    }
}

@Composable
fun Clock(t: CarTheme, big: Boolean = true) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(5000)
        }
    }
    val time = now.format(DateTimeFormatter.ofPattern("HH:mm"))
    val date = now.format(DateTimeFormatter.ofPattern("EEE, d 'de' MMM", Locale("pt", "BR")))
        .replaceFirstChar { it.uppercase() }
    Row(verticalAlignment = Alignment.Bottom) {
        Text(time, color = t.text, fontSize = if (big) 40.sp else 26.sp, fontWeight = FontWeight.Bold, fontFamily = Orbitron)
        Spacer(Modifier.width(10.dp))
        Text(date, color = t.sub, fontSize = if (big) 14.sp else 12.sp, modifier = Modifier.padding(bottom = if (big) 7.dp else 4.dp))
    }
}

/** Cabeçalho das telas internas: voltar + título + relógio. */
@Composable
fun SubHeader(vm: MainVM, t: CarTheme) {
    Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundBtn(Icons.Filled.ArrowBack, t, 44.dp) { vm.tab = Tab.INICIO }
        Spacer(Modifier.width(12.dp))
        Text(vm.tab.label, color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Clock(t, big = false)
    }
}

// ---------------------------------------------------------------- gaveta de apps

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Drawer(vm: MainVM, t: CarTheme) {
    var q by remember { mutableStateOf("") }
    val list = remember(vm.apps, q) { vm.apps.filter { it.label.contains(q, ignoreCase = true) } }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                vm.drawerOpen = false
            }
    ) {
        Glass(t, Modifier.fillMaxSize().displayCutoutPadding().padding(20.dp), radius = 28.dp, onClick = {}) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(
                            "Aplicativos",
                            color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Toque para abrir",
                            color = t.sub, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedTextField(
                        value = q, onValueChange = { q = it }, singleLine = true,
                        placeholder = { Text("Buscar app") }, modifier = Modifier.width(260.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    RoundBtn(Icons.Filled.Close, t, 48.dp) { vm.drawerOpen = false }
                }
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    GridCells.Adaptive(96.dp), Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gridItems(list, key = { it.pkg }) { app ->
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp))
                                .clickable { vm.launch(app.pkg); vm.drawerOpen = false }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(app.icon, null, Modifier.size(56.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(app.label, color = t.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- tela Veículo

@Composable
fun VehicleScreen(vm: MainVM, t: CarTheme, o: ObdState) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        StatusCard(vm, t, o, Modifier.weight(0.42f).fillMaxHeight())
        CarPanel(vm, t, Modifier.weight(0.58f).fillMaxHeight(), showSpeed = false)
    }
}

@Composable
fun Badge(t: CarTheme, size: Dp = 42.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(t.accent, t.accent2))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun RowScope.Mini(label: String, value: String, t: CarTheme) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.track).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(label, color = t.sub, fontSize = 10.sp)
    }
}

@Composable
fun StatusCard(vm: MainVM, t: CarTheme, o: ObdState, modifier: Modifier) {
    val gear = vm.gearOf(o)
    val range = vm.rangeKm(o)
    Glass(t, modifier) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val h = maxHeight
            val showMinis = h >= 290.dp
            val showGauge = h >= 235.dp
            val showGear = h >= 175.dp
            Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(t)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(vm.brand, color = t.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(o.status, color = t.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(o.speed?.toString() ?: "--", color = t.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(" km/h", color = t.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
                }
                if (showGauge) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        ArcGauge(o.rpm?.toFloat(), 0f, 8000f, "", "rpm", t, Modifier.size(78.dp), redFrom = 6500f)
                    }
                }
                if (showGear) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        listOf("R", "N", "1", "2", "3", "4", "5").forEach { g ->
                            val sel = g == gear
                            Box(
                                Modifier.padding(horizontal = 3.dp).size(26.dp).clip(CircleShape)
                                    .background(if (sel) t.accent else t.track),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(g, color = if (sel) Color.White else t.sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Autonomia", color = t.sub, fontSize = 14.sp)
                    Text(range?.let { "$it km" } ?: "-- km", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bateria", color = t.sub, fontSize = 13.sp)
                            Text(o.volt?.let { "%.1f V".format(it) } ?: "-- V", color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Bar(o.volt?.let { (it - 10f) / 5f }, t, Modifier.fillMaxWidth())
                    }
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Combustível", color = t.sub, fontSize = 13.sp)
                            Text(o.fuel?.let { "${it.toInt()} %" } ?: "-- %", color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Bar(o.fuel?.let { it / 100f }, t, Modifier.fillMaxWidth())
                    }
                }
                if (showMinis) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Mini("Água", o.coolant?.let { "$it°" } ?: "--", t)
                        Mini("Óleo", o.oil?.let { "$it°" } ?: "--", t)
                        Mini("Carga", o.load?.let { "$it%" } ?: "--", t)
                        Mini("Acel.", o.throttle?.let { "$it%" } ?: "--", t)
                    }
                }
            }
        }
    }
}

@Composable
fun ArtView(art: android.graphics.Bitmap?, t: CarTheme, modifier: Modifier, radius: Dp = 18.dp) {
    Box(modifier.clip(RoundedCornerShape(radius)).background(t.track), contentAlignment = Alignment.Center) {
        if (art != null) {
            Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Filled.MusicNote, null, tint = t.accent, modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

// ---------------------------------------------------------------- Navegação

@Composable
fun NavScreen(vm: MainVM, t: CarTheme, o: ObdState) {
    val known = listOf(
        "com.waze", "com.google.android.apps.maps", "com.here.app.maps", "app.organicmaps", "net.osmand"
    )
    val installed = known.mapNotNull { p -> vm.apps.firstOrNull { it.pkg == p } }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        GaugeCard(t, Modifier.weight(0.4f).fillMaxHeight(), o.speed?.toFloat(), 0f, 200f, "velocidade", "km/h")
        Glass(t, Modifier.weight(0.6f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Navegação", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                if (installed.isEmpty()) {
                    Text(
                        "Nenhum app de navegação encontrado. Instale o Waze ou o Google Maps.",
                        color = t.sub, fontSize = 15.sp
                    )
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        installed.forEach { app ->
                            Glass(t, Modifier.weight(1f).height(150.dp), onClick = { vm.launch(app.pkg) }) {
                                Column(
                                    Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Image(app.icon, null, Modifier.size(64.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text(app.label, color = t.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Diagnóstico

val DtcInfo = mapOf(
    "P0100" to "Circuito do medidor de fluxo de ar (MAF)",
    "P0101" to "Medidor de fluxo de ar (MAF) fora da faixa",
    "P0105" to "Circuito do sensor de pressão do coletor (MAP)",
    "P0113" to "Sensor de temperatura do ar de admissão: sinal alto",
    "P0117" to "Sensor de temperatura do motor: sinal baixo",
    "P0118" to "Sensor de temperatura do motor: sinal alto",
    "P0122" to "Sensor de posição da borboleta: sinal baixo",
    "P0123" to "Sensor de posição da borboleta: sinal alto",
    "P0130" to "Sonda lambda (banco 1, sensor 1): circuito",
    "P0171" to "Mistura pobre (banco 1)",
    "P0172" to "Mistura rica (banco 1)",
    "P0300" to "Falhas de ignição aleatórias",
    "P0301" to "Falha de ignição no cilindro 1",
    "P0302" to "Falha de ignição no cilindro 2",
    "P0303" to "Falha de ignição no cilindro 3",
    "P0304" to "Falha de ignição no cilindro 4",
    "P0335" to "Sensor de rotação (CKP): circuito",
    "P0340" to "Sensor de fase (CMP): circuito",
    "P0420" to "Eficiência do catalisador abaixo do limite (banco 1)",
    "P0500" to "Sensor de velocidade do veículo",
    "P0505" to "Controle da marcha lenta",
    "P0562" to "Tensão do sistema baixa",
    "P0563" to "Tensão do sistema alta"
)

