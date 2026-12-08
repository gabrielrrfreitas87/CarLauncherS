package com.gabriel.carlauncher.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.gabriel.carlauncher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** Tela inicial: mídia, navegação, atalhos rápidos e rodapé. */
@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    val ctx = LocalContext.current
    val photoBmp by produceState<ImageBitmap?>(null, vm.photo) {
        value = vm.photo?.let { withContext(Dispatchers.IO) { loadPhoto(ctx, it) } }
    }
    val defaultCar = ImageBitmap.imageResource(R.drawable.celta)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Glass(t, Modifier.weight(0.95f).fillMaxHeight(), onClick = { vm.tab = Tab.MIDIA }) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtView(m.art, t, Modifier.size(110.dp), 16.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (m.permission) m.title else "Liberar acesso à mídia",
                                color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                                maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (!m.permission) "Toque para ativar" else m.artist.ifBlank { m.source },
                                color = t.sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Bar(m.progress, t, Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        RoundBtn(Icons.Filled.SkipPrevious, t, 52.dp) { vm.prev() }
                        Spacer(Modifier.width(20.dp))
                        PlayBtn(m.playing, t, 64.dp) { vm.playPause() }
                        Spacer(Modifier.width(20.dp))
                        RoundBtn(Icons.Filled.SkipNext, t, 52.dp) { vm.next() }
                    }
                }
            }
            Glass(t, Modifier.weight(1.05f).fillMaxHeight()) {
                Box(Modifier.fillMaxSize().padding(6.dp)) {
                    if (vm.car3d) Car3dView(t, Modifier.fillMaxSize())
                    else CarStage(t, vm.carColor, photoBmp ?: defaultCar, Modifier.fillMaxSize())
                    Row(Modifier.align(Alignment.TopEnd).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Foto", !vm.car3d, t) { vm.updateCar3d(false) }
                        Chip("3D", vm.car3d, t) { vm.updateCar3d(true) }
                    }
                    Text(
                        (o.speed?.toString() ?: "--") + " km/h", color = t.text, fontSize = 18.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Shortcut("Música", Icons.Filled.MusicNote, t, Modifier.weight(1f)) { vm.tab = Tab.MIDIA }
            Shortcut("Navegação", Icons.Filled.Navigation, t, Modifier.weight(1f)) { vm.tab = Tab.NAV }
            Shortcut("Telefone", Icons.Filled.Phone, t, Modifier.weight(1f)) {
                try {
                    ctx.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                }
            }
            Shortcut("Aplicativos", Icons.Filled.Apps, t, Modifier.weight(1f)) {
                vm.drawerPick = false; vm.drawerOpen = true
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DeviceThermostat, null, tint = t.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Água ${o.coolant?.let { "$it°C" } ?: "--"}", color = t.sub, fontSize = 13.sp)
            Spacer(Modifier.width(24.dp))
            Text("OBD2: ${o.status}", color = t.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Shortcut(label: String, icon: ImageVector, t: CarTheme, modifier: Modifier, onClick: () -> Unit) {
    Glass(t, modifier.fillMaxHeight(), radius = 20.dp, onClick = onClick) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = t.accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, color = t.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
