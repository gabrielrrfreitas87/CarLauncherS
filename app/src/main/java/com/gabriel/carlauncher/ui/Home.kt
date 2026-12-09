package com.gabriel.carlauncher.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Navigation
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

/** Início: player grande à esquerda; relógio, carro 3D e atalhos à direita. */
@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    var editing by remember { mutableIntStateOf(-1) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        PlayerHero(vm, t, m, Modifier.weight(1.3f).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Clock(t)
                Spacer(Modifier.weight(1f))
                Text(o.speed?.toString() ?: "--", color = t.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(" km/h", color = t.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
            CarPanel(vm, t, Modifier.weight(1f).fillMaxWidth(), showSpeed = false)
            ShortcutRow(vm, t) { editing = it }
        }
    }

    if (editing >= 0) ShortcutPicker(vm, editing) { editing = -1 }
}

@Composable
private fun PlayerHero(vm: MainVM, t: CarTheme, m: MediaInfo, modifier: Modifier) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(28.dp)
    val artBmp = remember(m.art) { m.art?.asImageBitmap() }
    val musicApps = remember(vm.apps) {
        listOf(
            "com.spotify.music", "com.google.android.apps.youtube.music", "com.google.android.youtube",
            "com.deezer.android.app", "com.amazon.mp3"
        ).mapNotNull { p -> vm.apps.firstOrNull { it.pkg == p } }
    }
    Box(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(t.card, t.card.copy(alpha = t.card.alpha * 0.5f))))
            .border(1.dp, t.cardBorder, shape)
    ) {
        if (artBmp != null) {
            Image(artBmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.22f)
        }
        if (m.playing) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(t.accent.copy(alpha = 0.20f), Color.Transparent))))
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(16.dp)) {
            val side = minOf(maxHeight, maxWidth * 0.44f)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ArtView(m.art, t, Modifier.align(Alignment.CenterVertically).size(side), 24.dp)
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            m.source.uppercase(), color = t.accent, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (m.permission) m.title else "Liberar acesso à mídia",
                            color = t.text, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 30.sp
                        )
                        if (m.permission && m.artist.isNotBlank()) {
                            Text(m.artist, color = t.sub, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!m.permission) {
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = { ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) {
                                Text("Liberar")
                            }
                        }
                    }
                    Column {
                        if (m.permission && !m.hasSession && musicApps.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                musicApps.forEach { app ->
                                    Box(
                                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(t.track)
                                            .clickable { vm.launch(app.pkg) },
                                        contentAlignment = Alignment.Center
                                    ) { Image(app.icon, app.label, Modifier.size(28.dp)) }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Bar(m.progress, t, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoundBtn(Icons.Filled.SkipPrevious, t, 54.dp) { vm.prev() }
                            PlayBtn(m.playing, t, 70.dp) { vm.playPause() }
                            RoundBtn(Icons.Filled.SkipNext, t, 54.dp) { vm.next() }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutRow(vm: MainVM, t: CarTheme, onEdit: (Int) -> Unit) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().height(62.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0..4) {
            val id = vm.shortcuts.getOrElse(i) { "act:apps" }
            val fn = Functions.firstOrNull { it.id == id }
            val app = if (id.startsWith("pkg:")) vm.apps.firstOrNull { "pkg:" + it.pkg == id } else null
            Glass(
                t,
                Modifier.weight(1f).fillMaxHeight().combinedClickable(
                    onClick = { runShortcut(id, vm, ctx) },
                    onLongClick = { onEdit(i) }
                ),
                radius = 18.dp
            ) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (app != null) Image(app.icon, null, Modifier.size(26.dp))
                    else Icon(fn?.icon ?: Icons.Filled.Apps, null, tint = t.accent, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        app?.label ?: fn?.label ?: "Atalho", color = t.sub, fontSize = 10.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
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
