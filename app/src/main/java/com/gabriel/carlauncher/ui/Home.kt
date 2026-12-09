package com.gabriel.carlauncher.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.Tab
import com.gabriel.carlauncher.media.MediaInfo
import com.gabriel.carlauncher.obd.ObdState

@Composable
fun HomeScreen(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    val layout = if (vm.layoutOverride >= 0) vm.layoutOverride else t.layoutStyle
    when (layout) {
        1 -> LoungeHome(vm, t, o, m)
        2 -> ApexHome(vm, t, o, m)
        else -> OrbitHome(vm, t, o, m)
    }
}

@Composable
private fun OrbitHome(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    val context = LocalContext.current
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1.05f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BrandHeader(t)
            HomePanel(t, Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(17.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Album(m, t, 94.dp)
                        Spacer(Modifier.width(15.dp))
                        Column(Modifier.weight(1f)) {
                            Eyebrow("MÚSICA AGORA", t)
                            Text(if (m.hasSession) m.title else "Sua trilha começa aqui", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (m.artist.isNotBlank()) m.artist else if (!m.permission) "Libere o acesso à mídia" else "Nenhum aplicativo tocando", color = t.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        IconButton(onClick = { vm.prev() }) { Icon(Icons.Filled.SkipPrevious, null, tint = t.text) }
                        Box(Modifier.padding(horizontal = 12.dp).size(58.dp).clip(CircleShape).background(Brush.linearGradient(listOf(t.accent, t.accent2))).clickable {
                            if (!m.permission) { try { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) { } } else vm.playPause()
                        }, contentAlignment = Alignment.Center) {
                            Text(if (m.playing) "Ⅱ" else "▶", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { vm.next() }) { Icon(Icons.Filled.SkipNext, null, tint = t.text) }
                    }
                }
            }
        }
        Column(Modifier.weight(.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Metric("VELOCIDADE", o.speed?.toString() ?: "--", "km/h", t, Modifier.weight(1f))
                Metric("ROTAÇÃO", o.rpm?.toString() ?: "----", "RPM", t, Modifier.weight(1f))
                Metric("ÁGUA", o.coolant?.toString() ?: "--", "°C", t, Modifier.weight(1f))
            }
            HomePanel(t, Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Eyebrow("CENTRAL DE COMANDO", t)
                            Text("Acesso direto", color = t.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        }
                        ChevroletMark(t.accent, Modifier.size(52.dp, 30.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Action("Navegação", Icons.Filled.Navigation, t, Modifier.weight(1f)) { vm.tab = Tab.NAV }
                        Action("Aplicativos", Icons.Filled.Apps, t, Modifier.weight(1f)) { vm.drawerOpen = true }
                        Action("Diagnóstico", Icons.Filled.Speed, t, Modifier.weight(1f)) { vm.tab = Tab.OBD }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Action("Mídia", Icons.Filled.MusicNote, t, Modifier.weight(1f)) { vm.tab = Tab.MIDIA }
                        Action("Veículo", Icons.Filled.DirectionsCar, t, Modifier.weight(1f)) { vm.tab = Tab.VEICULO }
                        Action("Personalizar", Icons.Filled.Tune, t, Modifier.weight(1f)) { vm.tab = Tab.AJUSTES }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoungeHome(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BANGUELA", color = t.text, fontSize = 29.sp, fontWeight = FontWeight.Light, letterSpacing = 5.sp)
                Eyebrow("PERSONAL DRIVE EXPERIENCE", t)
            }
            ChevroletMark(t.accent, Modifier.size(66.dp, 38.dp))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HomePanel(t, Modifier.weight(1.2f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Eyebrow("EM REPRODUÇÃO", t)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Album(m, t, 112.dp)
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (m.hasSession) m.title else "Silêncio também é trilha", color = t.text, fontSize = 25.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(m.artist.ifBlank { "Aguardando conexão" }, color = t.sub, fontSize = 14.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = vm::prev) { Icon(Icons.Filled.SkipPrevious, null, tint = t.text) }
                        Text(if (m.playing) "PAUSAR" else "REPRODUZIR", color = t.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(30.dp)).border(1.dp, t.accent.copy(.55f), RoundedCornerShape(30.dp)).clickable { vm.playPause() }.padding(horizontal = 22.dp, vertical = 12.dp))
                        IconButton(onClick = vm::next) { Icon(Icons.Filled.SkipNext, null, tint = t.text) }
                    }
                }
            }
            Column(Modifier.weight(.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric("VELOCIDADE", o.speed?.toString() ?: "--", "KM/H", t, Modifier.weight(1f))
                Metric("MOTOR", o.rpm?.toString() ?: "----", "RPM", t, Modifier.weight(1f))
                Metric("TENSÃO", o.volt?.let { "%.1f".format(it) } ?: "--.-", "V", t, Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Action("Navegar", Icons.Filled.Navigation, t, Modifier.weight(1f)) { vm.tab = Tab.NAV }
            Action("Aplicativos", Icons.Filled.Apps, t, Modifier.weight(1f)) { vm.drawerOpen = true }
            Action("Rádio", Icons.Filled.Radio, t, Modifier.weight(1f)) { vm.tab = Tab.MIDIA }
            Action("OBD2", Icons.Filled.Speed, t, Modifier.weight(1f)) { vm.tab = Tab.OBD }
            Action("Ajustes", Icons.Filled.Settings, t, Modifier.weight(1f)) { vm.tab = Tab.AJUSTES }
        }
    }
}

@Composable
private fun ApexHome(vm: MainVM, t: CarTheme, o: ObdState, m: MediaInfo) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(.72f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HomePanel(t, Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(15.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Eyebrow("LIVE TELEMETRY", t)
                    Column {
                        Text(o.speed?.toString() ?: "---", color = t.text, fontSize = 68.sp, fontWeight = FontWeight.Black, lineHeight = 70.sp)
                        Text("KM/H", color = t.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DataLine("RPM", o.rpm?.toString() ?: "----", t)
                        DataLine("TEMP. ÁGUA", o.coolant?.let { "$it °C" } ?: "-- °C", t)
                        DataLine("BATERIA", o.volt?.let { "%.1f V".format(it) } ?: "--.- V", t)
                    }
                }
            }
        }
        Column(Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("BANGUELA", color = t.text, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Eyebrow("APEX CONTROL", t)
                }
                ChevroletMark(t.accent, Modifier.size(54.dp, 30.dp))
            }
            HomePanel(t, Modifier.weight(1f).fillMaxWidth()) {
                Row(Modifier.fillMaxSize().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Album(m, t, 86.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Eyebrow("PLAYER", t)
                        Text(if (m.hasSession) m.title else "Sem mídia", color = t.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(m.artist.ifBlank { "Conecte seu app" }, color = t.sub, fontSize = 12.sp, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = vm::prev) { Icon(Icons.Filled.SkipPrevious, null, tint = t.text) }
                            IconButton(onClick = vm::playPause) { Text(if (m.playing) "Ⅱ" else "▶", color = t.accent, fontSize = 22.sp) }
                            IconButton(onClick = vm::next) { Icon(Icons.Filled.SkipNext, null, tint = t.text) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action("GPS", Icons.Filled.Navigation, t, Modifier.weight(1f)) { vm.tab = Tab.NAV }
                Action("APPS", Icons.Filled.Apps, t, Modifier.weight(1f)) { vm.drawerOpen = true }
                Action("OBD", Icons.Filled.Equalizer, t, Modifier.weight(1f)) { vm.tab = Tab.OBD }
                Action("SETUP", Icons.Filled.Settings, t, Modifier.weight(1f)) { vm.tab = Tab.AJUSTES }
            }
        }
    }
}

@Composable
private fun BrandHeader(t: CarTheme) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("BANGUELA", color = t.text, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Eyebrow("PERSONAL DRIVE SYSTEM", t)
        }
        ChevroletMark(t.accent, Modifier.size(54.dp, 30.dp))
    }
}

@Composable
private fun HomePanel(t: CarTheme, modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(t.card.copy(alpha = .98f), t.card.copy(alpha = .78f)))).border(1.dp, t.cardBorder, RoundedCornerShape(22.dp))) { content() }
}

@Composable
private fun Eyebrow(value: String, t: CarTheme) {
    Text(value, color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
}

@Composable
private fun Album(m: MediaInfo, t: CarTheme, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(t.accent.copy(.28f), t.card, t.accent2.copy(.20f)))).border(1.dp, t.accent.copy(.5f), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
        if (m.art != null) androidx.compose.foundation.Image(m.art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else Icon(Icons.Filled.MusicNote, null, tint = t.accent, modifier = Modifier.size(size * .42f))
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String, t: CarTheme, modifier: Modifier = Modifier) {
    HomePanel(t, modifier) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 11.dp), verticalArrangement = Arrangement.Center) {
            Eyebrow(label, t)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = t.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Text(unit, color = t.sub, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
private fun DataLine(label: String, value: String, t: CarTheme) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = t.sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(value, color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Action(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, t: CarTheme, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(15.dp)).background(t.card.copy(alpha = .85f)).border(1.dp, t.cardBorder, RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, tint = t.accent, modifier = Modifier.size(23.dp))
        Text(label, color = t.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ChevroletMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * .08f, h * .28f); lineTo(w * .92f, h * .28f); lineTo(w * .84f, h * .72f)
            lineTo(w * .16f, h * .72f); close()
        }
        drawPath(p, color, style = Stroke(width = 2.dp.toPx()))
        val inner = Path().apply {
            moveTo(w * .28f, h * .39f); lineTo(w * .72f, h * .39f); lineTo(w * .68f, h * .61f)
            lineTo(w * .32f, h * .61f); close()
        }
        drawPath(inner, color.copy(alpha = .20f))
    }
}

