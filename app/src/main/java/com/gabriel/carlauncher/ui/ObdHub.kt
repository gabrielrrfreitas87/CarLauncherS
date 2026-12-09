package com.gabriel.carlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.obd.ObdState
import com.gabriel.carlauncher.obd.Sample
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private class HubSection(val name: String, val icon: ImageVector)

private val HubSections = listOf(
    HubSection("Cockpit", Icons.Filled.Speed),
    HubSection("Viagem", Icons.Filled.Map),
    HubSection("Análise", Icons.Filled.Timeline),
    HubSection("Saúde", Icons.Filled.Favorite),
    HubSection("Scanner", Icons.Filled.Build),
    HubSection("Telemetria", Icons.Filled.BarChart),
    HubSection("Conexão", Icons.Filled.Link)
)

/** Aba OBD2: menu lateral + 7 seções, todas na cor de destaque do launcher. */
@Composable
fun ObdHubScreen(vm: MainVM, t: CarTheme, o: ObdState) {
    var section by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        HubHeader(t, o) { section = 6 }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(
                Modifier.width(104.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HubSections.forEachIndexed { i, s ->
                    RailItem(s.name, s.icon, section == i, t) { section = i }
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (section) {
                    0 -> CockpitSection(vm, t, o)
                    1 -> TripSection(vm, t, o)
                    2 -> AnalysisSection(vm, t)
                    3 -> HealthSection(vm, t, o)
                    4 -> ScannerSection(vm, t, o)
                    5 -> TelemetrySection(vm, t, o)
                    else -> ConnectionSection(vm, t, o)
                }
            }
        }
    }
}

@Composable
private fun HubHeader(t: CarTheme, o: ObdState, onConnect: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("OBD2", color = t.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Cap("Leitura do veículo", t)
        }
        Spacer(Modifier.weight(1f))
        if (o.demo) {
            Box(
                Modifier.clip(CircleShape)
                    .border(1.5.dp, WarnColor, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("DEMO · DADOS SIMULADOS", color = WarnColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            Spacer(Modifier.width(10.dp))
        }
        Panel(t, Modifier.height(46.dp), onClick = onConnect) {
            Row(Modifier.padding(horizontal = 14.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(12.dp).clip(CircleShape)
                        .background(if (o.connected && !o.demo) t.accent else t.track)
                )
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        when {
                            o.demo -> "SIMULAÇÃO"
                            o.connected -> "ADAPTADOR CONECTADO"
                            else -> "SEM ADAPTADOR"
                        },
                        color = t.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp
                    )
                    Text(
                        if (o.connected && !o.demo) "%.0f leituras/s".format(o.hz) else "Toque para conectar",
                        color = t.sub, fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RailItem(name: String, icon: ImageVector, selected: Boolean, t: CarTheme, onClick: () -> Unit) {
    Panel(t, Modifier.fillMaxWidth().height(64.dp), glow = selected, onClick = onClick) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = if (selected) t.accent else t.sub, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                name.uppercase(), color = if (selected) t.text else t.sub,
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1
            )
        }
    }
}

// ============================================================ COCKPIT

@Composable
private fun CockpitSection(vm: MainVM, t: CarTheme, o: ObdState) {
    val tel = vm.telemetry
    val lph = tel.fuelRateLph(o)
    val trip = tel.trip
    val tripKml = if (trip.liters > 0.01f && trip.km > 0.2f) trip.km / trip.liters else null
    val startKml = if (tel.sinceL > 0.01f && tel.sinceKm > 0.2f) tel.sinceKm / tel.sinceL else null

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        RpmDial(t, o, lph, tripKml, startKml, Modifier.weight(1.1f).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val c = o.coolant
                MetricCard("Motor", fmtVal(c?.toFloat(), 0), "°C", c?.let { (it - 40) / 80f }, t, c != null && c > 105)
                val a = o.intake
                MetricCard("Admissão", fmtVal(a?.toFloat(), 0), "°C", a?.let { it / 80f }, t, a != null && a > 60)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val v = o.volt
                MetricCard("Bateria", fmtVal(v, 1), "V", v?.let { (it - 9f) / 7f }, t, v != null && (v < 11.8f || v > 15.2f))
                val l = o.load
                MetricCard("Carga", fmtVal(l?.toFloat(), 0), "%", l?.let { it / 100f }, t, l != null && l > 95)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val th = o.throttle
                MetricCard("Acelerador", fmtVal(th?.toFloat(), 0), "%", th?.let { it / 100f }, t, false)
                val m = o.map
                MetricCard("MAP", fmtVal(m?.toFloat(), 0), "kPa", m?.let { it / 110f }, t, false)
            }
        }
    }
}

@Composable
private fun RowScope.MetricCard(label: String, value: String, unit: String, frac: Float?, t: CarTheme, warn: Boolean) {
    Panel(t, Modifier.weight(1f).fillMaxHeight()) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Cap(label, t)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value, color = if (warn) WarnColor else t.text,
                    fontSize = 34.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Text(unit, color = t.sub, fontSize = 14.sp, modifier = Modifier.padding(bottom = 6.dp))
            }
            SegBar(frac, t, color = if (warn) WarnColor else t.accent)
        }
    }
}

@Composable
private fun RpmDial(
    t: CarTheme, o: ObdState, lph: Float?, tripKml: Float?, startKml: Float?, modifier: Modifier
) {
    val rpm = o.rpm
    val rpmFraction = ((rpm ?: 0).toFloat() / 8000f).coerceIn(0f, 1f)
    val rpmColor = if (rpm != null && rpm >= 6500) WarnColor else t.accent
    Panel(t, modifier, glow = true) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Cap("VELOCIDADE DO VEÍCULO", t, color = t.accent)
                    Text("DADOS AO VIVO", color = t.sub, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Box(
                    Modifier.clip(RoundedCornerShape(30.dp))
                        .background(if (o.connected && !o.demo) t.accent.copy(alpha = .16f) else WarnColor.copy(alpha = .12f))
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (o.demo) "DEMO" else if (o.connected) "ONLINE" else "OFFLINE",
                        color = if (o.connected && !o.demo) t.accent else WarnColor,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text(o.speed?.toString() ?: "--", color = t.text, fontSize = 76.sp, fontWeight = FontWeight.Light, lineHeight = 78.sp)
                Text("km/h", color = t.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp, bottom = 12.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Cap("ROTAÇÃO DO MOTOR", t)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(rpm?.toString() ?: "----", color = if (rpm != null && rpm >= 6500) WarnColor else t.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(" rpm", color = t.sub, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
                Box(Modifier.fillMaxWidth().height(13.dp).clip(RoundedCornerShape(8.dp)).background(t.track)) {
                    Box(
                        Modifier.fillMaxWidth(rpmFraction).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(t.accent, rpmColor)))
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("0", color = t.sub, fontSize = 9.sp)
                    Text("4.000", color = t.sub, fontSize = 9.sp)
                    Text("8.000 rpm", color = t.sub, fontSize = 9.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CockpitStat("CONSUMO", fmtVal(lph, 1), "L/h", t, Modifier.weight(1f))
                CockpitStat("MÉDIA VIAGEM", fmtVal(tripKml, 1), "km/l", t, Modifier.weight(1f))
                CockpitStat("DESDE PARTIDA", fmtVal(startKml, 1), "km/l", t, Modifier.weight(1f))
            }
            if (o.mil == true) {
                Text(
                    "ATENÇÃO · LUZ DE INJEÇÃO ACESA" + if (o.demo) " · SIMULAÇÃO" else "",
                    color = WarnColor, fontSize = 11.sp, letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(WarnColor.copy(alpha = .10f)).padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun CockpitStat(label: String, value: String, unit: String, t: CarTheme, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(t.track).padding(10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(label, color = t.sub, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, color = t.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.width(3.dp))
            Text(unit, color = t.accent, fontSize = 10.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

// ============================================================ VIAGEM

@Composable
private fun TripSection(vm: MainVM, t: CarTheme, o: ObdState) {
    val tel = vm.telemetry
    val trip = tel.trip
    val trips by tel.trips.collectAsStateWithLifecycle()

    val kml = if (trip.liters > 0.01f && trip.km > 0.2f) trip.km / trip.liters else null
    val startKml = if (tel.sinceL > 0.01f && tel.sinceKm > 0.2f) tel.sinceKm / tel.sinceL else null
    val priceD = tel.price.replace(',', '.').toFloatOrNull()
    val cost = if (priceD != null && trip.liters > 0f) priceD * trip.liters else null
    val avg = if (trip.seconds > 5f) trip.km / (trip.seconds / 3600f) else null
    val tank = vm.tank.replace(',', '.').toFloatOrNull()
    val fuelPct = o.fuel
    val ref = kml ?: startKml
    val range = if (fuelPct != null && tank != null && ref != null) fuelPct / 100f * tank * ref else null
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Panel(t, Modifier.weight(1.5f).fillMaxHeight(), glow = true) {
            Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Cap("Viagem atual", t, color = t.accent)
                        Text("Começa sozinha quando o OBD2 conectar e o carro andar", color = t.sub, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = { tel.newTrip() }) { Text("NOVA VIAGEM", fontWeight = FontWeight.Bold) }
                }
                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(fmtVal(kml, 1), color = t.text, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                            Text(" KM/L", color = t.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                        }
                        Cap("Média da viagem", t)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Cap("Média da partida", t)
                        Text("${fmtVal(startKml, 1)} km/l", color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Cap("Autonomia", t)
                        Text(
                            if (range != null) "${range.toInt()} km" else "-- km",
                            color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold
                        )
                        if (range == null) Text("informe o tanque em Conexão", color = t.sub, fontSize = 11.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Distância", "${fmtVal(trip.km.takeIf { trip.started }, 1)} km", t)
                    StatBox("Combustível", "${fmtVal(trip.liters.takeIf { trip.started }, 2)} litros", t)
                    StatBox("Custo", if (cost != null) "R$ " + "%.2f".format(cost) else "--", t)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Tempo", if (trip.started) fmtTime(trip.seconds) else "--", t)
                    StatBox("Velocidade média", "${fmtVal(avg, 0)} km/h", t)
                    StatBox("Velocidade máxima", "${if (trip.started) trip.maxSpeed.toString() else "--"} km/h", t)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tel.price, onValueChange = { tel.updatePrice(it.take(6)) },
                        label = { Text("Preço do litro (R$)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(200.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (o.demo) "Demonstração: a viagem real só soma com o OBD2 conectado."
                        else "Consumo estimado pelos sensores; ajuste o fator em Conexão.",
                        color = if (o.demo) WarnColor else t.sub, fontSize = 12.sp
                    )
                }
            }
        }
        Panel(t, Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Cap("Viagens anteriores", t)
                if (trips.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "Ao tocar em “Nova viagem”, a atual vem para cá.",
                            color = t.sub, fontSize = 14.sp, textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trips.forEach { r ->
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.track).padding(12.dp)
                            ) {
                                Text(fmt.format(Date(r.start)), color = t.sub, fontSize = 11.sp)
                                Text(
                                    "%.1f km · %s".format(r.km, if (r.liters > 0.01f) "%.1f km/l".format(r.km / r.liters) else "-- km/l"),
                                    color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${fmtTime(r.seconds.toFloat())} · máx ${r.maxSpeed} km/h",
                                    color = t.sub, fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.StatBox(label: String, value: String, t: CarTheme) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.track).padding(12.dp)
    ) {
        Cap(label, t)
        Spacer(Modifier.height(4.dp))
        Text(value, color = t.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ============================================================ ANÁLISE

@Composable
private fun AnalysisSection(vm: MainVM, t: CarTheme) {
    var mi by remember { mutableIntStateOf(0) }
    var wi by remember { mutableIntStateOf(1) }
    var sel by remember { mutableStateOf<Sample?>(null) }
    val hist by vm.telemetry.history.collectAsStateWithLifecycle()
    val windows = listOf("30 s" to 30_000L, "2 min" to 120_000L, "5 min" to 300_000L, "15 min" to 900_000L)
    val def = ObdMetrics[mi]
    val winMs = windows[wi].second
    val last = hist.lastOrNull()
    val from = (last?.t ?: 0L) - winMs
    val vals = hist.filter { it.t >= from }.map { def.read(it) }.filter { !it.isNaN() }
    val cur = vals.lastOrNull()
    val mn = vals.minOrNull()
    val mx = vals.maxOrNull()
    val avg = if (vals.isEmpty()) null else vals.average().toFloat()

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ObdMetrics.forEachIndexed { i, d -> Chip(d.label, mi == i, t) { mi = i; sel = null } }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Panel(t, Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Cap(def.label + " · " + def.unit, t)
                            val s = sel
                            Text(
                                if (s != null && last != null)
                                    "${fmtVal(def.read(s), def.decimals)} ${def.unit} · há ${(last.t - s.t) / 1000} s"
                                else "Toque ou arraste no gráfico para ver um ponto",
                                color = t.sub, fontSize = 12.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            windows.forEachIndexed { i, w -> Chip(w.first, wi == i, t) { wi = i; sel = null } }
                        }
                    }
                    LineChart(
                        samples = hist, read = def.read, windowMs = winMs, t = t,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        axes = true, fixedMin = def.min, selected = sel, onInspect = { sel = it }
                    )
                }
            }
            Column(Modifier.width(180.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Atual", cur, def, t, true)
                StatCard("Mínimo", mn, def, t, false)
                StatCard("Média", avg, def, t, false)
                StatCard("Máximo", mx, def, t, false)
            }
        }
    }
}

@Composable
private fun ColumnScope.StatCard(label: String, v: Float?, def: MetricDef, t: CarTheme, hot: Boolean) {
    Panel(t, Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.Center) {
            Cap(label, t, color = if (hot) t.accent else t.sub)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(fmtVal(v, def.decimals), color = t.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                Text(def.unit, color = t.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}
