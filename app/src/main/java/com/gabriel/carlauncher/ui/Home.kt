package com.gabriel.carlauncher.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.vector.ImageVector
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
    Fn("tab:MIDIA", "Música", Icons.Filled.MusicNote),
    Fn("tab:NAV", "Navegação", Icons.Filled.Navigation),
    Fn("tab:OBD", "OBD2", Icons.Filled.Speed),
    Fn("tab:VEICULO", "Veículo", Icons.Filled.DirectionsCar),
    Fn("tab:AJUSTES", "Ajustes", Icons.Filled.SettingsIcon),
    Fn("act:phone", "Telefone", Icons.Filled.Phone),
    Fn("act:apps", "Aplicativos", Icons.Filled.Apps),
    Fn("act:wifi", "Wi-Fi", Icons.Filled.Wifi),
    Fn("act:bt", "Bluetooth", Icons.Filled.Bluetooth),
    Fn("act:theme", "Trocar tema", Icons.Filled.Palette)
)

private fun runShortcut(id: String, vm: MainVM, ctx: android.content.Context) {
    when {
        id.startsWith("tab:") -> Tab.values().firstOrNull { it.name == id.removePrefix("tab:") }?.let { vm.tab = it }
        id.startsWith("pkg:") -> vm.launch(id.removePrefix("pkg:"))
        id == "act:phone" -> try { ctx.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
        id == "act:apps" -> { vm.drawerPick = false; vm.drawerOpen = true }
        id == "act:wifi" -> ctx.openSettings(Settings.ACTION_WIFI_SETTINGS)
        id == "act:bt" -> ctx.openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
        id == "act:theme" -> vm.cycleTheme()
    }
}

/** Home premium: mídia em destaque à esquerda e Celta 3D à direita. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    var editing by remember { mutableIntStateOf(-1) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        PremiumMediaPanel(vm, t, m, Modifier.weight(0.44f).fillMaxHeight())
        CarPanel(vm, t, Modifier.weight(0.56f).fillMaxHeight(), showSpeed = false)
    }

    if (editing >= 0) {
        AlertDialog(
            onDismissRequest = { editing = -1 },
            confirmButton = { TextButton(onClick = { editing = -1 }) { Text("Fechar") } },
            title = { Text("Função do atalho ${editing + 1}") },
            text = {
                LazyColumn(Modifier.fillMaxWidth().height(260.dp)) {
                    items(Functions, key = { it.id }) { f ->
                        Row(Modifier.fillMaxWidth().clickable { vm.updateShortcut(editing, f.id); editing = -1 }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(f.icon, null, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(12.dp)); Text(f.label, fontSize = 16.sp)
                        }
                    }
                    items(vm.apps, key = { "pkg:" + it.pkg }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { vm.updateShortcut(editing, "pkg:" + a.pkg); editing = -1 }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.foundation.Image(a.icon, null, Modifier.size(28.dp)); Spacer(Modifier.width(12.dp)); Text(a.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun PremiumMediaPanel(vm: MainVM, t: CarTheme, m: MediaInfo, modifier: Modifier) {
    val ctx = LocalContext.current
    Glass(t, modifier, radius = 28.dp, onClick = {
        if (!m.permission) ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) else vm.tab = Tab.MIDIA
    }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(
                    Modifier.size(142.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF142D55), Color(0xFF050B18), Color(0xFF02050C))))
                        .border(2.dp, t.accent.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.fillMaxSize(0.84f).clip(CircleShape).border(1.dp, t.accent.copy(alpha = 0.20f), CircleShape), contentAlignment = Alignment.Center) {
                        if (m.art != null) ArtView(m.art, t, Modifier.fillMaxSize(0.82f), 100.dp)
                        else Icon(Icons.Filled.MusicNote, null, tint = t.accent, modifier = Modifier.size(64.dp))
                    }
                }
                Box(Modifier.width(1.dp).fillMaxHeight(0.72f).background(t.cardBorder))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text("MÍDIA", color = t.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (m.permission) m.title else "Sem mídia",
                        color = t.text, fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            !m.permission -> "Toque para liberar o acesso à mídia"
                            m.artist.isNotBlank() -> m.artist
                            m.source.isNotBlank() -> m.source
                            else -> "Conecte um dispositivo para curtir suas músicas"
                        }, color = t.sub, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(t.cardBorder))
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                androidx.compose.material3.IconButton(onClick = { vm.prev() }, modifier = Modifier.size(58.dp)) {
                    Icon(Icons.Filled.SkipPrevious, null, tint = t.text, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(14.dp))
                PlayBtn(m.playing, t, 72.dp) { vm.playPause() }
                Spacer(Modifier.width(14.dp))
                androidx.compose.material3.IconButton(onClick = { vm.next() }, modifier = Modifier.size(58.dp)) {
                    Icon(Icons.Filled.SkipNext, null, tint = t.text, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}
