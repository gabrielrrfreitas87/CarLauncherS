package com.gabriel.carlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
        HubHeader(vm, t, o) { section = 6 }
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
private fun HubHeader(vm: MainVM, t: CarTheme, o: ObdState, onConnect: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundBtn(Icons.Filled.ArrowBack, t, 44.dp) { vm.tab = com.gabriel.carlauncher.Tab.INICIO }
        Spacer(Modifier.width(12.dp))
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
    val frac by animateFloatAsState(((o.rpm ?: 0) / 8000f).coerceIn(0f, 1f), tween(250), label = "rpm")
    val paint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val s = minOf(maxWidth, maxHeight)
        val sv = s.value
        Box(Modifier.size(s), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val m = size.minDimension
                val stroke = m * 0.05f
                val tickOuter = m / 2f - 2.dp.toPx()
                val majLen = m * 0.05f
                val minLen = m * 0.025f
                val arcR = tickOuter - majLen - stroke / 2f - 6.dp.toPx()
                val numR = arcR - stroke / 2f - m * 0.045f
                val c = Offset(size.width / 2f, size.height / 2f)
                val tl = Offset(c.x - arcR, c.y - arcR)
                val sz = Size(arcR * 2f, arcR * 2f)

                drawArc(t.track, 135f, 270f, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(
                    t.danger.copy(alpha = 0.5f), 135f + 270f * 7f / 8f, 270f / 8f, false, tl, sz,
                    style = Stroke(stroke, cap = StrokeCap.Butt)
                )
                if (frac > 0.003f) {
                    drawArc(
                        t.accent.copy(alpha = 0.25f), 135f, 270f * frac, false, tl, sz,
                        style = Stroke(stroke * 1.7f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        if (frac > 7f / 8f) t.danger else t.accent, 135f, 270f * frac, false, tl, sz,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                for (i in 0..32) {
                    val major = i % 4 == 0
                    val ang = Math.toRadians(135.0 + 270.0 * i / 32.0)
                    val r1 = tickOuter - (if (major) majLen else minLen)
                    val col = if (i >= 28) t.danger else t.sub
                    drawLine(
                        col.copy(alpha = if (major) 0.95f else 0.5f),
                        Offset(c.x + cos(ang).toFloat() * r1, c.y + sin(ang).toFloat() * r1),
                        Offset(c.x + cos(ang).toFloat() * tickOuter, c.y + sin(ang).toFloat() * tickOuter),
                        strokeWidth = if (major) 2.5.dp.toPx() else 1.5.dp.toPx()
                    )
                }
                paint.textSize = m * 0.05f
                for (k in 0..8) {
                    val ang = Math.toRadians(135.0 + 270.0 * k / 8.0)
                    paint.color = (if (k >= 7) t.danger else t.text).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        k.toString(),
                        c.x + cos(ang).toFloat() * numR,
                        c.y + sin(ang).toFloat() * numR + paint.textSize / 3f,
                        paint
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Cap("Velocidade", t)
                Text(
                    o.speed?.toString() ?: "--", color = t.text,
                    fontSize = (sv * 0.26f).sp, fontWeight = FontWeight.Bold
                )
                Text(
                    "KM/H", color = t.accent, fontSize = (sv * 0.05f).sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 3.sp
                )
                Spacer(Modifier.height((sv * 0.03f).dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        o.rpm?.toString() ?: "--", color = t.text,
                        fontSize = (sv * 0.075f).sp, fontWeight = FontWeight.Bold
                    )
                    Text(" RPM", color = t.sub, fontSize = (sv * 0.04f).sp, modifier = Modifier.padding(bottom = 3.dp))
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        fmtVal(lph, 1), color = t.accent,
                        fontSize = (sv * 0.06f).sp, fontWeight = FontWeight.Bold
                    )
                    Text(" L/H", color = t.sub, fontSize = (sv * 0.035f).sp, modifier = Modifier.padding(bottom = 2.dp))
                }
                Text(
                    "média ${fmtVal(tripKml, 1)} · partida ${fmtVal(startKml, 1)} km/l",
                    color = t.sub, fontSize = (sv * 0.034f).sp
                )
                if (o.mil == true) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "LUZ DE INJEÇÃO ACESA" + if (o.demo) " (SIMULAÇÃO)" else "",
                        color = WarnColor, fontSize = 11.sp, letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                }
            }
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
