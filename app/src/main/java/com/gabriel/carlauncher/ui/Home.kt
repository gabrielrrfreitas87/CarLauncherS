package com.gabriel.carlauncher.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private data class HomeAction(val label: String, val detail: String, val icon: ImageVector, val tab: Tab)

/** Home Fúria: painel automotivo sem renderização 3D, com mídia e atalhos funcionais. */
@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    val ctx = LocalContext.current
    val actions = listOf(
        HomeAction("NAVEGAÇÃO", "Abrir rota", Icons.Filled.Navigation, Tab.NAV),
        HomeAction("APLICATIVOS", "Todos os apps", Icons.Filled.Apps, Tab.INICIO),
        HomeAction("DIAGNÓSTICO", "Painel OBD2", Icons.Filled.Speed, Tab.OBD),
        HomeAction("VEÍCULO", "Informações", Icons.Filled.DirectionsCar, Tab.VEICULO)
    )

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // Coluna principal: marca, mídia e controles.
        Column(Modifier.weight(1.08f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("BANGUELA", color = t.text, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("DRIVE SYSTEM  /  FÚRIA EDITION", color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Box(Modifier.clip(CircleShape).background(t.accent.copy(alpha = 0.13f)).border(1.dp, t.accent.copy(alpha = 0.55f), CircleShape).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text("SYSTEM ONLINE", color = t.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
            Glass(t, Modifier.weight(1f).fillMaxWidth(), radius = 24.dp) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(88.dp).clip(RoundedCornerShape(20.dp)).background(Brush.radialGradient(listOf(t.accent.copy(alpha = .30f), Color(0xFF050A14), Color(0xFF02050B)))).border(1.dp, t.accent.copy(alpha = .65f), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                            if (m.art != null) ArtView(m.art, t, Modifier.fillMaxSize(.86f), 18.dp)
                            else Icon(Icons.Filled.MusicNote, null, tint = t.accent, modifier = Modifier.size(43.dp))
                        }
                        Spacer(Modifier.width(15.dp))
                        Column(Modifier.weight(1f)) {
                            Text("NOW PLAYING", color = t.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(if (m.permission) m.title else "Aguardando mídia", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(when { !m.permission -> "Toque para liberar o acesso"; m.artist.isNotBlank() -> m.artist; m.source.isNotBlank() -> m.source; else -> "Conecte seu aplicativo de música" }, color = t.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Bar(m.progress, t, Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            androidx.compose.material3.IconButton(onClick = { vm.prev() }, modifier = Modifier.size(48.dp)) { Icon(Icons.Filled.SkipPrevious, null, tint = t.text, modifier = Modifier.size(27.dp)) }
                            Spacer(Modifier.width(12.dp))
                            PlayBtn(m.playing, t, 62.dp) {
                                if (!m.permission) ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) else vm.playPause()
                            }
                            Spacer(Modifier.width(12.dp))
                            androidx.compose.material3.IconButton(onClick = { vm.next() }, modifier = Modifier.size(48.dp)) { Icon(Icons.Filled.SkipNext, null, tint = t.text, modifier = Modifier.size(27.dp)) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusTile("ÁUDIO", if (m.hasSession) "Conectado" else "Em espera", Icons.Filled.MusicNote, t, Modifier.weight(1f))
                StatusTile("VEÍCULO", "Banguela", Icons.Filled.DirectionsCar, t, Modifier.weight(1f))
                StatusTile("OBD2", if (o.connected) "Conectado" else "Desconectado", Icons.Filled.Speed, t, Modifier.weight(1f))
            }
        }

        // Coluna secundária: atalhos grandes em grade, sem carro 3D ou painel decorativo vazio.
        Column(Modifier.weight(.92f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Glass(t, Modifier.weight(.78f).fillMaxWidth(), radius = 24.dp) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("CONTROLE RÁPIDO", color = t.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        Text("Acesso direto às funções", color = t.sub, fontSize = 12.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            actions[0].let { ActionTile(it, t, Modifier.weight(1f)) { vm.tab = it.tab } }
                            actions[1].let { ActionTile(it, t, Modifier.weight(1f)) { vm.drawerPick = false; vm.drawerOpen = true } }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            actions[2].let { ActionTile(it, t, Modifier.weight(1f)) { vm.tab = it.tab } }
                            actions[3].let { ActionTile(it, t, Modifier.weight(1f)) { vm.tab = it.tab } }
                        }
                    }
                }
            }
            Glass(t, Modifier.weight(.42f).fillMaxWidth(), radius = 22.dp, onClick = { vm.tab = Tab.AJUSTES }) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PERSONALIZAÇÃO", color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("Configure sua experiência", color = t.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(Icons.Filled.SettingsIcon, null, tint = t.accent, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionTile(action: HomeAction, t: CarTheme, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.height(92.dp).clip(RoundedCornerShape(17.dp)).background(Brush.verticalGradient(listOf(t.accent.copy(alpha = .16f), Color.Black.copy(alpha = .18f)))).border(1.dp, t.accent.copy(alpha = .30f), RoundedCornerShape(17.dp)).clickable(onClick = onClick).padding(11.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Icon(action.icon, null, tint = t.accent, modifier = Modifier.size(25.dp))
        Column {
            Text(action.label, color = t.text, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .7.sp, maxLines = 1)
            Text(action.detail, color = t.sub, fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun StatusTile(label: String, value: String, icon: ImageVector, t: CarTheme, modifier: Modifier = Modifier) {
    Glass(t, modifier.height(58.dp), radius = 15.dp) {
        Row(Modifier.fillMaxSize().padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = t.accent, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
            Column {
                Text(label, color = t.sub, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                Text(value, color = t.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

