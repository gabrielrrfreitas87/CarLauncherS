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
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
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
import androidx.compose.ui.graphics.ImageBitmap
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
    Fn("act:apps", "Apps", Icons.Filled.Apps),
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

/** Início futurista: marcadores + carro 3D com o player "‹ música ›" embaixo e barra de atalhos. */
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
            Text(
                "BANGUELA", color = t.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp, fontFamily = Orbitron,
                modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { vm.tab = Tab.INICIO; vm.themeEditor = true })
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (o.connected) t.accent else t.sub))
            Spacer(Modifier.width(6.dp))
            Text(if (o.connected) "OBD2" else "OBD2 off", color = t.sub, fontSize = 12.sp)
        }

        // marcadores + carro + player
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val strip = 66.dp
            val areaH = maxHeight - strip
            val side = minOf(areaH, maxWidth * 0.27f)
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) {
                Box(Modifier.width(side).height(areaH), contentAlignment = Alignment.Center) {
                    ImgGauge(o.speed?.toFloat(), 0f, 240f, "km/h", t, Modifier.size(side))
                }
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Canvas(Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height * 0.74f
                            val rx = size.width * 0.42f
                            val ry = size.height * 0.07f
                            drawOval(
                                Brush.radialGradient(
                                    listOf(t.accent.copy(alpha = 0.35f), Color.Transparent),
                                    center = Offset(cx, cy), radius = rx
                                ),
                                topLeft = Offset(cx - rx, cy - ry), size = androidx.compose.ui.geometry.Size(rx * 2, ry * 2)
                            )
                        }
                        CarPanel(vm, t, Modifier.fillMaxSize(), showSpeed = false)
                    }
                    MusicStrip(vm, t, m, Modifier.fillMaxWidth().height(strip))
                }
                Box(Modifier.width(side).height(areaH), contentAlignment = Alignment.Center) {
                    ImgGauge(o.rpm?.toFloat(), 0f, 8000f, "rpm", t, Modifier.size(side), redFrom = 6500f)
                }
            }
        }

        // barra inferior (todos os botões com ícone + nome, alinhados)
        Row(
            Modifier.fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockCell(Modifier.width(64.dp), t, "Vol −", Icons.Filled.VolumeDown, null, { runShortcut("act:vol_down", vm, ctx) }, {})
            for (i in 0..6) {
                val id = vm.shortcuts.getOrElse(i) { "act:apps" }
                val fn = Functions.firstOrNull { it.id == id }
                val app = if (id.startsWith("pkg:")) vm.apps.firstOrNull { "pkg:" + it.pkg == id } else null
                val missing = id.startsWith("pkg:") && app == null
                DockCell(
                    Modifier.weight(1f), t, app?.label ?: fn?.label ?: "Apps", fn?.icon ?: Icons.Filled.Apps, app?.icon,
                    { if (missing) vm.drawerOpen = true else runShortcut(id, vm, ctx) }, { editing = i }
                )
            }
            DockCell(Modifier.width(64.dp), t, "Vol +", Icons.Filled.VolumeUp, null, { runShortcut("act:vol_up", vm, ctx) }, {})
        }
    }

    if (editing >= 0) ShortcutPicker(vm, editing) { editing = -1 }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockCell(
    modifier: Modifier, t: CarTheme, label: String, icon: ImageVector, appIcon: ImageBitmap?,
    onClick: () -> Unit, onLong: () -> Unit
) {
    Glass(t, modifier.fillMaxHeight().combinedClickable(onClick = onClick, onLongClick = onLong), radius = 18.dp) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                if (appIcon != null) Image(appIcon, null, Modifier.size(28.dp))
                else Icon(icon, null, tint = t.accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(3.dp))
            Text(label, color = t.sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Player minimalista: ‹ nome da música › — toque no nome para tocar/pausar. */
@Composable
private fun MusicStrip(vm: MainVM, t: CarTheme, m: MediaInfo, modifier: Modifier) {
    val ctx = LocalContext.current
    val musicPkgs = listOf(
        "com.spotify.music", "com.google.android.apps.youtube.music", "com.deezer.android.app", "com.amazon.mp3"
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(72.dp).fillMaxHeight().clickable { vm.prev() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.KeyboardArrowLeft, null, tint = t.accent, modifier = Modifier.size(52.dp)) }
        Column(
            Modifier.weight(1f).fillMaxHeight().clickable {
                if (!m.permission) ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                else if (!m.hasSession) {
                    val app = musicPkgs.firstNotNullOfOrNull { p -> vm.apps.firstOrNull { it.pkg == p } }
                    if (app != null) vm.launch(app.pkg)
                } else vm.playPause()
            },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (m.permission) m.title else "Liberar mídia",
                color = t.text, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (m.permission && m.hasSession) {
                    Icon(if (m.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = t.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    m.artist.ifBlank { m.source }, color = t.accent, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            Modifier.width(72.dp).fillMaxHeight().clickable { vm.next() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.KeyboardArrowRight, null, tint = t.accent, modifier = Modifier.size(52.dp)) }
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
