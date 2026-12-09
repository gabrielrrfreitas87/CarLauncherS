package com.gabriel.carlauncher.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.res.painterResource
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
    val baseTheme = Themes[vm.themeIdx.coerceIn(0, Themes.lastIndex)].withAccent(vm.accentArgb)
    val t = if (vm.accent2Argb != 0) baseTheme.copy(accent2 = Color(vm.accent2Argb)) else baseTheme
    val obd by vm.obd.state.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()

    BackHandler(enabled = vm.drawerOpen || vm.tab != Tab.INICIO) {
        if (vm.drawerOpen) vm.drawerOpen = false else vm.tab = Tab.INICIO
    }
    // O boot não pode ser pulado pelo botão voltar: aguarda o vídeo terminar.
    BackHandler(enabled = vm.splashShowing) { }

    MaterialTheme(
        colorScheme = if (t.light) lightColorScheme(primary = t.accent) else darkColorScheme(primary = t.accent)
    ) {
      androidx.compose.material3.ProvideTextStyle(
        androidx.compose.ui.text.TextStyle(fontFamily = Fonts[vm.font.coerceIn(0, Fonts.lastIndex)].second)
      ) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (vm.gradientEnabled) listOf(t.bgTop, t.bgBottom) else listOf(t.bgTop, t.bgTop)))) {
            val activeTexture = if (vm.texture == "theme") t.texture else vm.texture
            if (activeTexture == "carbon") {
                Image(
                    painter = painterResource(R.drawable.carbon_fiber),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = if (t.light) 0.10f else 0.22f
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(t.bgTop.copy(alpha = .72f), t.bgBottom.copy(alpha = .94f)))))
            } else {
                Backdrop(t)
                when (activeTexture) {
                    "brushed" -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .055f), Color.Transparent, Color.Black.copy(alpha = .12f)))))
                    "matte" -> Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (t.light) .035f else .12f)))
                }
            }
            Column(
                Modifier.fillMaxSize().displayCutoutPadding().padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                TopBar(vm, t, obd)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (vm.tab) {
                        Tab.INICIO -> HomeScreen(vm, t, obd, media)
                        Tab.VEICULO -> VehicleScreen(vm, t, obd, media)
                        Tab.NAV -> NavScreen(vm, t, obd)
                        Tab.MIDIA -> MediaScreen(vm, t, media)
                        Tab.OBD -> ObdHubScreen(vm, t, obd)
                        Tab.AJUSTES -> SettingsScreen(vm, t, obd)
                    }
                }
                Spacer(Modifier.height(8.dp))
                BottomBar(vm, t)
            }
            if (vm.drawerOpen) Drawer(vm, t)
            if (vm.splashShowing) SplashScreen(vm)
        }
      }
    }
}

// ---------------------------------------------------------------- fundo / topo

@Composable
fun Backdrop(t: CarTheme) {
    Canvas(Modifier.fillMaxSize()) {
        val c = t.text.copy(alpha = if (t.light) 0.10f else 0.06f)
        val w = size.width
        val h = size.height
        val s = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        val p1 = Path().apply {
            moveTo(w * 0.50f, 0f); cubicTo(w * 0.55f, h * 0.3f, w * 0.40f, h * 0.6f, w * 0.52f, h)
        }
        val p2 = Path().apply {
            moveTo(0f, h * 0.35f); cubicTo(w * 0.3f, h * 0.30f, w * 0.6f, h * 0.5f, w, h * 0.42f)
        }
        val p3 = Path().apply {
            moveTo(w * 0.78f, 0f); cubicTo(w * 0.70f, h * 0.4f, w * 0.90f, h * 0.7f, w * 0.82f, h)
        }
        drawPath(p1, c, style = s)
        drawPath(p2, c, style = s)
        drawPath(p3, c, style = s)
    }
}

@Composable
fun Clock(t: CarTheme) {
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
        Text(time, color = t.text, fontSize = 42.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Text(date, color = t.sub, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
    }
}

@Composable
fun TempChip(t: CarTheme, o: ObdState) {
    Glass(t, Modifier.height(46.dp), radius = 23.dp) {
        Row(
            Modifier.padding(horizontal = 18.dp).fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.DeviceThermostat, null, tint = t.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text("Água ${o.coolant?.let { "$it°" } ?: "--°"}", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(16.dp))
            Icon(Icons.Filled.Air, null, tint = t.accent2, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ar ${o.intake?.let { "$it°" } ?: "--°"}", color = t.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun TopBar(vm: MainVM, t: CarTheme, o: ObdState) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
        Clock(t)
        Spacer(Modifier.weight(1f))
        RoundBtn(Icons.Filled.Wifi, t, 46.dp) { ctx.openSettings(Settings.ACTION_WIFI_SETTINGS) }
        Spacer(Modifier.width(10.dp))
        RoundBtn(Icons.Filled.Bluetooth, t, 46.dp) { ctx.openSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }
        Spacer(Modifier.width(10.dp))
        RoundBtn(Icons.Filled.DarkMode, t, 46.dp) { vm.toggleLightDark() }
        Spacer(Modifier.width(10.dp))
        RoundBtn(Icons.Filled.SettingsIcon, t, 46.dp, tint = t.accent) { vm.tab = Tab.AJUSTES }
    }
}

// ---------------------------------------------------------------- barra inferior

@Composable
fun DockBtn(t: CarTheme, onClick: () -> Unit, content: @Composable () -> Unit) {
    Glass(t, Modifier.size(46.dp), radius = 15.dp, onClick = onClick) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
fun Dock(vm: MainVM, t: CarTheme, modifier: Modifier) {
    val pinned = vm.dock.mapNotNull { p -> vm.apps.firstOrNull { it.pkg == p } }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        DockBtn(t, onClick = { vm.drawerPick = false; vm.drawerOpen = true }) {
            Icon(Icons.Filled.Apps, null, tint = t.text, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(8.dp))
        LazyRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(pinned, key = { it.pkg }) { app ->
                DockBtn(t, onClick = { vm.launch(app.pkg) }) {
                    Image(app.icon, app.label, Modifier.size(30.dp))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(t.accent)
                .clickable { vm.drawerPick = true; vm.drawerOpen = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
fun TabPill(vm: MainVM, t: CarTheme, modifier: Modifier) {
    Glass(t, modifier.height(56.dp), radius = 28.dp) {
        Row(
            Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.values().filter { it != Tab.AJUSTES }.forEach { tb ->
                val sel = vm.tab == tb
                Row(
                    Modifier.fillMaxHeight().clip(CircleShape)
                        .background(if (sel) t.accent.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable { vm.tab = tb }
                        .padding(horizontal = if (sel) 16.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(tb.icon, tb.label, tint = if (sel) t.accent else t.sub, modifier = Modifier.size(24.dp))
                    if (sel) {
                        Spacer(Modifier.width(6.dp))
                        Text(tb.label, color = t.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun BottomBar(vm: MainVM, t: CarTheme) {
    val ctx = LocalContext.current
    val audio = remember(ctx) { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    Row(
        Modifier.fillMaxWidth().height(68.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Dock de atalhos à esquerda, como na versão anterior.
        Dock(vm, t, Modifier.weight(0.95f))
        // Navegação central compacta: Início, Veículo, Navegação, Mídia e OBD.
        TabPill(vm, t, Modifier.weight(1.45f))
        RoundBtn(Icons.Filled.VolumeDown, t, 46.dp) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        }
        RoundBtn(Icons.Filled.VolumeUp, t, 46.dp) {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
        }
        RoundBtn(Icons.Filled.Palette, t, 46.dp, tint = t.accent) { vm.cycleTheme() }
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
                            if (vm.drawerPick) "Fixar no dock" else "Aplicativos",
                            color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (vm.drawerPick) "Toque para fixar / soltar" else "Segure um app para fixar no dock",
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
                        val pinned = app.pkg in vm.dock
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp))
                                .background(if (pinned) t.accent.copy(alpha = 0.18f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = {
                                        if (vm.drawerPick) vm.togglePin(app.pkg)
                                        else { vm.launch(app.pkg); vm.drawerOpen = false }
                                    },
                                    onLongClick = { vm.togglePin(app.pkg) }
                                )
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
fun VehicleScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(.42f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusCard(vm, t, o, Modifier.weight(1f).fillMaxWidth())
            MediaCard(vm, t, m, Modifier.fillMaxWidth().height(76.dp))
        }
        Column(Modifier.weight(.58f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("DADOS DO VEÍCULO", color = t.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VehicleValue("RPM", o.rpm?.toString() ?: "----", "rotações/min", t, Modifier.weight(1f))
                VehicleValue("VELOCIDADE", o.speed?.toString() ?: "--", "km/h", t, Modifier.weight(1f))
                VehicleValue("ÁGUA", o.coolant?.let { "$it °C" } ?: "-- °C", "temperatura", t, Modifier.weight(1f))
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VehicleValue("TENSÃO", o.volt?.let { "%.1f V".format(it) } ?: "--.- V", "bateria", t, Modifier.weight(1f))
                VehicleValue("CARGA", o.load?.let { "$it%" } ?: "--%", "motor", t, Modifier.weight(1f))
                VehicleValue("COMBUSTÍVEL", o.fuel?.let { "%.0f%%".format(it) } ?: "--%", "estimativa", t, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun VehicleValue(label: String, value: String, detail: String, t: CarTheme, modifier: Modifier = Modifier) {
    Glass(t, modifier) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
            Text(label, color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(value, color = t.text, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = t.sub, fontSize = 10.sp)
        }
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

@Composable
fun MediaCard(vm: MainVM, t: CarTheme, m: MediaInfo, modifier: Modifier) {
    val ctx = LocalContext.current
    Glass(
        t, modifier,
        onClick = {
            if (!m.permission) ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            else vm.tab = Tab.MIDIA
        }
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ArtView(m.art, t, Modifier.size(52.dp), 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (m.permission) m.title else "Liberar acesso à mídia",
                    color = t.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (!m.permission) "Toque para ativar" else if (m.artist.isNotBlank()) m.artist else m.source,
                    color = t.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Filled.SkipPrevious, null, tint = t.text,
                modifier = Modifier.size(30.dp).clip(CircleShape).clickable { vm.prev() }.padding(5.dp)
            )
            Spacer(Modifier.width(4.dp))
            PlayBtn(m.playing, t, 48.dp) { vm.playPause() }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Filled.SkipNext, null, tint = t.text,
                modifier = Modifier.size(30.dp).clip(CircleShape).clickable { vm.next() }.padding(5.dp)
            )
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

// ---------------------------------------------------------------- Painel

@Composable
fun PanelScreen(t: CarTheme, o: ObdState) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        GaugeCard(t, Modifier.weight(1.1f).fillMaxHeight(), o.rpm?.toFloat(), 0f, 8000f, "rotação", "rpm", redFrom = 6500f)
        GaugeCard(t, Modifier.weight(1.3f).fillMaxHeight(), o.speed?.toFloat(), 0f, 240f, "velocidade", "km/h")
        Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GaugeCard(t, Modifier.weight(1f).fillMaxHeight(), o.coolant?.toFloat(), 50f, 130f, "água", "°C", redFrom = 108f)
                GaugeCard(t, Modifier.weight(1f).fillMaxHeight(), o.fuel, 0f, 100f, "combustível", "%")
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GaugeCard(t, Modifier.weight(1f).fillMaxHeight(), o.volt, 9f, 16f, "bateria", "V", decimals = 1)
                GaugeCard(t, Modifier.weight(1f).fillMaxHeight(), o.load?.toFloat(), 0f, 100f, "carga motor", "%")
            }
        }
    }
}

// ---------------------------------------------------------------- Mídia

@Composable
fun MediaScreen(vm: MainVM, t: CarTheme, m: MediaInfo) {
    val ctx = LocalContext.current
    val shortcuts = listOf(
        "com.spotify.music", "com.google.android.apps.youtube.music", "com.google.android.youtube",
        "com.deezer.android.app", "br.com.radios.radiosmobile", "com.amazon.mp3"
    )
    val apps = shortcuts.mapNotNull { p -> vm.apps.firstOrNull { it.pkg == p } }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Glass(t, Modifier.weight(0.42f).fillMaxHeight()) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                ArtView(m.art, t, Modifier.size(minOf(maxWidth, maxHeight)), 24.dp)
            }
        }
        Glass(t, Modifier.weight(0.58f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text(m.source, color = t.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(m.title, color = t.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(m.artist, color = t.sub, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(18.dp))
                Bar(m.progress, t, Modifier.fillMaxWidth())
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    RoundBtn(Icons.Filled.SkipPrevious, t, 60.dp) { vm.prev() }
                    Spacer(Modifier.width(22.dp))
                    PlayBtn(m.playing, t, 80.dp) { vm.playPause() }
                    Spacer(Modifier.width(22.dp))
                    RoundBtn(Icons.Filled.SkipNext, t, 60.dp) { vm.next() }
                }
                if (!m.permission) {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) {
                        Text("Liberar acesso à mídia")
                    }
                }
                if (apps.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        apps.forEach { app ->
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(t.track)
                                    .clickable { vm.launch(app.pkg) },
                                contentAlignment = Alignment.Center
                            ) { Image(app.icon, app.label, Modifier.size(32.dp)) }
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

@Composable
fun DiagScreen(vm: MainVM, t: CarTheme, o: ObdState) {
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Glass(t, Modifier.weight(0.4f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Diagnóstico OBD2", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(o.status, color = t.sub, fontSize = 13.sp)
                Button(onClick = { scope.launch { vm.obd.readDtcs() } }, enabled = o.connected) {
                    Text("Ler códigos de falha")
                }
                OutlinedButton(onClick = { scope.launch { vm.obd.clearDtcs() } }, enabled = o.connected) {
                    Text("Apagar códigos")
                }
                Text(
                    "Apagar códigos também zera os monitores de emissões. Faça com o carro parado.",
                    color = t.sub, fontSize = 12.sp
                )
            }
        }
        Glass(t, Modifier.weight(0.6f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val codes = o.dtcs
                when {
                    codes == null -> Text("Toque em “Ler códigos de falha”.", color = t.sub, fontSize = 16.sp)
                    codes.isEmpty() -> Text("Nenhum código de falha armazenado.", color = t.text, fontSize = 16.sp)
                    else -> codes.forEach { code ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(t.track).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(code, color = t.danger, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(14.dp))
                            Text(DtcInfo[code] ?: "Código genérico/do fabricante — consulte a tabela do seu carro", color = t.text, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
