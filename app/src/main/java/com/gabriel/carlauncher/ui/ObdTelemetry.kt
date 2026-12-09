package com.gabriel.carlauncher.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.obd.ObdState

// ============================================================ TELEMETRIA

@Composable
fun TelemetrySection(vm: MainVM, t: CarTheme, o: ObdState) {
    val tel = vm.telemetry
    val hist by tel.history.collectAsStateWithLifecycle()
    var showSessions by remember { mutableStateOf(false) }
    var sessions by remember { mutableStateOf(tel.sessions()) }
    val shown = listOf("rpm", "vel", "acel", "carga", "motor", "bat", "map", "kml")
        .mapNotNull { k -> ObdMetrics.firstOrNull { it.key == k } }
    val answered = listOf(o.rpm, o.speed, o.coolant, o.load, o.throttle, o.map, o.intake).count { it != null } +
        (if (o.volt != null) 1 else 0)
    val quality = if (o.connected) answered * 100 / 8 else 0
    val age = if (o.updated > 0L) (System.currentTimeMillis() - o.updated) / 1000 else -1L

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Panel(t, Modifier.fillMaxWidth().height(66.dp)) {
            Row(
                Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfoCell("CONEXÃO", if (o.demo) "Simulação" else if (o.connected) "ELM327" else "Desconectado", t, true)
                InfoCell("FREQUÊNCIA", "%.1f Hz".format(o.hz), t, false)
                InfoCell("QUALIDADE", "$quality%", t, false)
                InfoCell("ATUALIZAÇÃO", if (age < 0) "--" else if (age < 2) "agora" else "há ${age}s", t, false)
                Text(if (tel.paused) "PAUSADO" else "AO VIVO", color = if (tel.paused) WarnColor else t.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        if (showSessions) {
            Panel(t, Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Cap("SESSÕES GRAVADAS", t, Modifier.weight(1f))
                        OutlinedButton(onClick = { sessions = tel.sessions() }) { Text("ATUALIZAR", fontSize = 11.sp) }
                    }
                    Text("Pasta: ${tel.dirPath()}", color = t.sub, fontSize = 10.sp, maxLines = 1)
                    if (sessions.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Nenhuma sessão gravada ainda.", color = t.sub, fontSize = 14.sp)
                        }
                    } else {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            sessions.forEach { f ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.track).padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(f.name, color = t.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("${f.kb} KB", color = t.sub, fontSize = 10.sp)
                                    }
                                    OutlinedButton(onClick = { tel.deleteSession(f.name); sessions = tel.sessions() }) { Text("APAGAR", fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..1) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0..3) {
                            val d = shown[r * 4 + c]
                            val cur = hist.lastOrNull()?.let { d.read(it) }
                            Panel(t, Modifier.weight(1f).fillMaxHeight()) {
                                Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(d.label.uppercase(), color = t.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(fmtVal(cur, d.decimals), color = t.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Spacer(Modifier.width(3.dp))
                                        Text(d.unit, color = t.sub, fontSize = 9.sp, maxLines = 1, modifier = Modifier.padding(bottom = 2.dp))
                                    }
                                    LineChart(
                                        samples = hist, read = d.read, windowMs = 60_000L, t = t,
                                        modifier = Modifier.weight(1f).fillMaxWidth(), fixedMin = d.min
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().height(50.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { tel.togglePause() }, modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                Text(if (tel.paused) "RETOMAR" else "PAUSAR", fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                    .background(Brush.horizontalGradient(if (tel.recording) listOf(WarnColor, WarnColor) else listOf(t.accent, t.accent2)))
                    .clickable { tel.toggleRecording() }.padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(if (tel.recording) "PARAR · ${tel.recordedRows}" else "GRAVAR SESSÃO", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
            OutlinedButton(
                onClick = { showSessions = !showSessions; sessions = tel.sessions() },
                modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) { Text(if (showSessions) "VER GRÁFICOS" else "SESSÕES", fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1) }
        }
    }
}

@Composable
private fun InfoCell(label: String, value: String, t: CarTheme, accent: Boolean) {
    Column {
        Cap(label, t)
        Text(value, color = if (accent) t.accent else t.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

// ============================================================ CONEXÃO

@Composable
fun ConnectionSection(vm: MainVM, t: CarTheme, o: ObdState) {
    val ctx = LocalContext.current
    val tel = vm.telemetry
    var devices by remember { mutableStateOf(vm.obd.pairedDevices()) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Panel(t, Modifier.weight(1f).fillMaxHeight(), glow = true) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ADAPTADOR OBD2", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("Status: ${o.status}", color = t.sub, fontSize = 13.sp)
                Text(
                    "1) Pareie o ELM327 no Bluetooth do Android (senha 1234 ou 0000).  2) Escolha-o abaixo.  3) Conectar.",
                    color = t.sub, fontSize = 12.sp
                )
                if (devices.isEmpty()) {
                    Text("Nenhum aparelho pareado encontrado.", color = WarnColor, fontSize = 13.sp)
                } else {
                    devices.forEach { (name, addr) ->
                        val sel = vm.obdAddr == addr
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (sel) t.accent.copy(alpha = 0.2f) else t.track)
                                .border(1.dp, if (sel) t.accent else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable { vm.updateObdAddr(addr) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (sel) t.accent else t.sub))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(addr, color = t.sub, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { vm.connectNow() }) { Text("CONECTAR") }
                    OutlinedButton(onClick = { vm.obd.stop() }) { Text("DESCONECTAR") }
                    OutlinedButton(onClick = { devices = vm.obd.pairedDevices() }) { Text("ATUALIZAR") }
                    OutlinedButton(onClick = {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                        }
                    }) { Text("BLUETOOTH") }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Conectar automaticamente ao abrir", color = t.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = vm.autoConnect, onCheckedChange = { vm.setAuto(it) })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo demonstração (dados simulados)", color = t.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = vm.demo, onCheckedChange = { vm.updateDemo(it) })
                }
            }
        }
        Panel(t, Modifier.weight(1f).fillMaxHeight()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Cap("Dados do veículo", t, color = t.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = vm.tank, onValueChange = { vm.updateTank(it) }, label = { Text("Tanque (L)") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = vm.kml, onValueChange = { vm.updateKml(it) }, label = { Text("Consumo (km/l)") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = vm.ratios, onValueChange = { vm.updateRatios(it) },
                    label = { Text("Marchas: rpm por km/h (1ª a 5ª)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Cap("Cálculo do consumo", t, color = t.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Gasolina", tel.fuelType == 0, t) { tel.updateFuelType(0) }
                    Chip("Etanol", tel.fuelType == 1, t) { tel.updateFuelType(1) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tel.engineL, onValueChange = { tel.updateEngineL(it.take(5)) }, label = { Text("Motor (L)") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tel.ve, onValueChange = { tel.updateVe(it.take(4)) }, label = { Text("Eficiência (%)") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tel.calib, onValueChange = { tel.updateCalib(it.take(5)) }, label = { Text("Fator") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "O consumo é estimado pelos sensores (MAF, ou MAP + rpm + temperatura do ar). Para acertar, abasteça, compare o litro real com o mostrado e ajuste o “Fator” (ex.: 1,15 se o app mostra menos que o real).",
                    color = t.sub, fontSize = 11.sp, textAlign = TextAlign.Start
                )
            }
        }
    }
}
