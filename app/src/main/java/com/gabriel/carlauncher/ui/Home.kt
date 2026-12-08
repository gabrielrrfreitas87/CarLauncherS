package com.gabriel.carlauncher.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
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
        id.startsWith("tab:") -> {
            val tb = Tab.values().firstOrNull { it.name == id.removePrefix("tab:") }
            if (tb != null) vm.tab = tb
        }
        id.startsWith("pkg:") -> vm.launch(id.removePrefix("pkg:"))
        id == "act:phone" -> try {
            ctx.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
        id == "act:apps" -> { vm.drawerPick = false; vm.drawerOpen = true }
        id == "act:wifi" -> ctx.openSettings(Settings.ACTION_WIFI_SETTINGS)
        id == "act:bt" -> ctx.openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
        id == "act:theme" -> vm.cycleTheme()
    }
}

/** Tela inicial: mídia + atalhos personalizáveis à esquerda, carro à direita. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    val ctx = LocalContext.current
    var editing by remember { mutableIntStateOf(-1) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(0.9f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MediaCard(vm, t, m, Modifier.fillMaxWidth().height(76.dp))
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..1) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0..1) {
                            val i = r * 2 + c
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
                                Row(
                                    Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (app != null) Image(app.icon, null, Modifier.size(28.dp))
                                    else Icon(fn?.icon ?: Icons.Filled.Apps, null, tint = t.accent, modifier = Modifier.size(26.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        app?.label ?: fn?.label ?: "Atalho", color = t.text, fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "Segure um atalho para trocar a função", color = t.sub, fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
        CarPanel(vm, t, Modifier.weight(1.1f).fillMaxHeight(), showSpeed = true, speed = o.speed)
    }

    if (editing >= 0) {
        AlertDialog(
            onDismissRequest = { editing = -1 },
            confirmButton = { TextButton(onClick = { editing = -1 }) { Text("Fechar") } },
            title = { Text("Função do atalho ${editing + 1}") },
            text = {
                LazyColumn(Modifier.fillMaxWidth().height(260.dp)) {
                    items(Functions, key = { it.id }) { f ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.updateShortcut(editing, f.id); editing = -1 }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(f.icon, null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(f.label, fontSize = 16.sp)
                        }
                    }
                    items(vm.apps, key = { "pkg:" + it.pkg }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.updateShortcut(editing, "pkg:" + a.pkg); editing = -1 }.padding(vertical = 8.dp),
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
}
