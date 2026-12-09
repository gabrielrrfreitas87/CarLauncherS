package com.gabriel.carlauncher.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.Tab
import com.gabriel.carlauncher.media.MediaInfo
import com.gabriel.carlauncher.obd.ObdState

class Fn(val id: String, val label: String, val icon: ImageVector)

val Functions = listOf(
    Fn("tab:NAV", "Navegação", Icons.Filled.Navigation),
    Fn("tab:OBD", "OBD2", Icons.Filled.Speed),
    Fn("tab:VEICULO", "Veículo", Icons.Filled.DirectionsCar),
    Fn("tab:AJUSTES", "Ajustes", Icons.Filled.SettingsIcon),
    Fn("act:apps", "Aplicativos", Icons.Filled.Apps),
    Fn("act:phone", "Telefone", Icons.Filled.Phone),
    Fn("act:vol_up", "Volume +", Icons.Filled.VolumeUp),
    Fn("act:vol_down", "Volume −", Icons.Filled.VolumeDown),
    Fn("act:wifi", "Wi-Fi", Icons.Filled.Wifi),
    Fn("act:bt", "Bluetooth", Icons.Filled.Bluetooth),
    Fn("act:dark", "Claro/Escuro", Icons.Filled.DarkMode),
    Fn("act:theme", "Trocar tema", Icons.Filled.Palette)
)

private fun runShortcut(id: String, vm: MainVM, ctx: Context) {
    when {
        id.startsWith("tab:") -> {
            val tb = Tab.values().firstOrNull { it.name == id.removePrefix("tab:") }
            if (tb != null) vm.tab = tb
        }
        id.startsWith("pkg:") -> vm.launch(id.removePrefix("pkg:"))
        id == "act:phone" -> try {
            ctx.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
        id == "act:apps" -> vm.drawerOpen = true
        id == "act:wifi" -> ctx.openSettings(Settings.ACTION_WIFI_SETTINGS)
        id == "act:bt" -> ctx.openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
        id == "act:dark" -> vm.toggleLightDark()
        id == "act:theme" -> vm.cycleTheme()
        id == "act:vol_up" -> adjustVolume(ctx, AudioManager.ADJUST_RAISE)
        id == "act:vol_down" -> adjustVolume(ctx, AudioManager.ADJUST_LOWER)
    }
}

private fun adjustVolume(ctx: Context, dir: Int) {
    try {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
    } catch (_: Exception) {
    }
}

/** Início futurista: faixa superior, marcadores + carro 3D, três cartões e barra inferior. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    var editing by remember { mutableIntStateOf(-1) }
    val ctx = LocalContext.current

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // faixa superior
        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Clock(t, big = false)
            Spacer(Modifier.weight(1f))
            Text("BANGUELA", color = t.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (o.connected) t.accent else t.sub))
            Spacer(Modifier.width(6.dp))
            Text(if (o.connected) "OBD2" else "OBD2 off", color = t.sub, fontSize = 12.sp)
        }

        // marcadores + carro na estrada
        Row(Modifier.fillMaxWidth().weight(1.1f), verticalAlignment = Alignment.CenterVertically) {
            ArcGauge(o.speed?.toFloat(), 0f, 240f, "", "km/h", t, Modifier.fillMaxHeight().aspectRatio(1f).padding(4.dp))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val vx = w / 2f
                    val vy = h * 0.35f
                    for (i in -4..4) {
                        drawLine(
                            Brush.verticalGradient(listOf(Color.Transparent, t.accent.copy(alpha = 0.55f)), startY = vy, endY = h),
                            Offset(vx + i * 6f, vy), Offset(vx + i * w * 0.14f, h), strokeWidth = 2f
                        )
                    }
                    for (k in 1..5) {
                        val y = vy + (h - vy) * (k / 5f) * (k / 5f)
                        drawLine(t.accent.copy(alpha = 0.25f), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                    }
                }
                CarPanel(vm, t, Modifier.fillMaxSize(), showSpeed = false)
            }
            ArcGauge(
                o.rpm?.toFloat(), 0f, 8000f, "", "rpm", t,
                Modifier.fillMaxHeight().aspectRatio(1f).padding(4.dp), redFrom = 6500f
            )
        }

        // três cartões
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MusicTile(vm, t, m, Modifier.weight(1.3f).fillMaxHeight())
            for (i in 0..1) {
                val id = vm.shortcuts.getOrElse(i) { "act:apps" }
                val fn = Functions.firstOrNull { it.id == id }
                val app = if (id.startsWith("pkg:")) vm.apps.firstOrNull { "pkg:" + it.pkg == id } else null
                val missing = id.startsWith("pkg:") && app == null
                Glass(
                    t,
                    Modifier.weight(1f).fillMaxHeight().combinedClickable(
                        onClick = { if (missing) vm.drawerOpen = true else runShortcut(id, vm, ctx) },
                        onLongClick = { editing = i }
                    ),
                    radius = 28.dp
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(8.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (app != null) Image(app.icon, null, Modifier.size(40.dp))
                        else GlowIcon(fn?.icon ?: Icons.Filled.Apps, t, 34.dp)
                        Text(
                            (app?.label ?: fn?.label ?: "Aplicativos"), color = t.text, fontSize = 14.sp,
                            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // barra inferior
        Row(
            Modifier.fillMaxWidth().height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Glass(
                t, Modifier.width(46.dp).fillMaxHeight(), radius = 18.dp,
                onClick = { runShortcut("act:vol_down", vm, ctx) }
            ) { Icon(Icons.Filled.VolumeDown, null, tint = t.accent, modifier = Modifier.align(Alignment.Center).size(22.dp)) }
            for (i in 2..6) {
                val id = vm.shortcuts.getOrElse(i) { "act:apps" }
                val fn = Functions.firstOrNull { it.id == id }
                val app = if (id.startsWith("pkg:")) vm.apps.firstOrNull { "pkg:" + it.pkg == id } else null
                Glass(
                    t,
                    Modifier.weight(1f).fillMaxHeight().combinedClickable(
                        onClick = { runShortcut(id, vm, ctx) },
                        onLongClick = { editing = i }
                    ),
                    radius = 18.dp
                ) {
                    if (app != null) Image(app.icon, null, Modifier.align(Alignment.Center).size(26.dp))
                    else Icon(fn?.icon ?: Icons.Filled.Apps, null, tint = t.accent, modifier = Modifier.align(Alignment.Center).size(24.dp))
                }
            }
            Glass(
                t, Modifier.width(46.dp).fillMaxHeight(), radius = 18.dp,
                onClick = { runShortcut("act:vol_up", vm, ctx) }
            ) { Icon(Icons.Filled.VolumeUp, null, tint = t.accent, modifier = Modifier.align(Alignment.Center).size(22.dp)) }
        }
    }

    if (editing >= 0) ShortcutPicker(vm, editing) { editing = -1 }
}

/** Cartão de música minimalista: ícone, nome da faixa e anterior / play-pause / próxima. */
@Composable
private fun MusicTile(vm: MainVM, t: CarTheme, m: MediaInfo, modifier: Modifier) {
    val ctx = LocalContext.current
    val musicPkgs = listOf(
        "com.spotify.music", "com.google.android.apps.youtube.music", "com.deezer.android.app", "com.amazon.mp3"
    )
    Glass(
        t,
        modifier.clickable {
            if (!m.permission) ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            else if (!m.hasSession) {
                val app = musicPkgs.firstNotNullOfOrNull { p -> vm.apps.firstOrNull { it.pkg == p } }
                if (app != null) vm.launch(app.pkg)
            }
        },
        radius = 28.dp
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlowIcon(Icons.Filled.MusicNote, t, 26.dp)
            Text(
                if (m.permission) m.title else "Toque para liberar a mídia",
                color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundBtn(Icons.Filled.SkipPrevious, t, 44.dp, t.accent) { vm.prev() }
                RoundBtn(if (m.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, t, 52.dp, t.accent) { vm.playPause() }
                RoundBtn(Icons.Filled.SkipNext, t, 44.dp, t.accent) { vm.next() }
            }
        }
    }
}

@Composable
private fun ShortcutPicker(vm: MainVM, slot: Int, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Fechar") } },
        title = { Text("Função do atalho ${slot + 1}") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().height(260.dp)) {
                items(Functions, key = { it.id }) { f ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.updateShortcut(slot, f.id); onClose() }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(f.icon, null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(f.label, fontSize = 16.sp)
                    }
                }
                items(vm.apps, key = { "pkg:" + it.pkg }) { a ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.updateShortcut(slot, "pkg:" + a.pkg); onClose() }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(a.icon, null, Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(a.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    )
}
