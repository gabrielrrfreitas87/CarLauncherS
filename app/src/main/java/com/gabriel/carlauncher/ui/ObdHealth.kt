package com.gabriel.carlauncher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.obd.ObdState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

// ------------------------------------------------------------ vista de cima do carro

private class Geom(val ox: Float, val oy: Float, val bw: Float, val bh: Float)

private fun geom(w: Float, h: Float): Geom {
    val ar = 2.3f
    var bw = w
    var bh = bw / ar
    if (bh > h) {
        bh = h
        bw = bh * ar
    }
    return Geom((w - bw) / 2f, (h - bh) / 2f, bw, bh)
}

/** Zonas selecionáveis (x0, y0, x1, y1 em fração do desenho). O carro "olha" para a direita. */
private val Zones = arrayOf(
    floatArrayOf(0.58f, 0.30f, 0.82f, 0.70f), // motor
    floatArrayOf(0.58f, 0.72f, 0.82f, 0.88f), // elétrico
    floatArrayOf(0.84f, 0.30f, 0.93f, 0.70f), // arrefecimento
    floatArrayOf(0.58f, 0.12f, 0.82f, 0.28f), // admissão
    floatArrayOf(0.10f, 0.28f, 0.32f, 0.72f)  // combustível
)

private val ZoneNames = listOf("Motor", "Elétrico", "Arrefec.", "Admissão", "Combust.")

private val ZoneTitles = listOf("Motor", "Sistema elétrico", "Arrefecimento", "Admissão de ar", "Combustível")

private val ZoneDesc = listOf(
    "Rotação, carga calculada e avanço de ignição mostram como o motor está trabalhando agora. Falhas de combustão e sensores de rotação e fase aparecem aqui.",
    "Tensão da bateria e do alternador. Valores baixos com o motor ligado indicam carga fraca; muito altos indicam regulador com problema.",
    "Temperatura do líquido de arrefecimento e do óleo. Alertas aparecem quando passam de 105 °C.",
    "Temperatura do ar, pressão no coletor (MAP) e abertura da borboleta: mostram quanto ar o motor está respirando.",
    "Nível no tanque, consumo estimado e correções de mistura (trims). Correções muito altas indicam mistura pobre ou rica."
)

/** Em qual sistema um código de falha cai (índice de [ZoneNames]). */
private fun zoneOf(code: String): Int {
    val n = code.drop(1).toIntOrNull() ?: return 0
    return when {
        code[0] != 'P' -> 1
        n in 115..119 || n in 125..128 -> 2
        n in 100..114 || n in 120..124 -> 3
        n in 130..175 || n in 190..199 || n in 440..459 -> 4
        n in 560..569 || n in 600..629 -> 1
        else -> 0
    }
}

@Composable
private fun CarTopView(t: CarTheme, selected: Int, onSelect: ((Int) -> Unit)?, scanning: Boolean, modifier: Modifier) {
    val inf = rememberInfiniteTransition(label = "scan")
    val sweep by inf.animateFloat(
        0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "sw"
    )
    var m = modifier
    if (onSelect != null) {
        m = m.pointerInput(Unit) {
            detectTapGestures { o ->
                val g = geom(size.width.toFloat(), size.height.toFloat())
                val fx = (o.x - g.ox) / g.bw
                val fy = (o.y - g.oy) / g.bh
                val hit = Zones.indexOfFirst { fx >= it[0] && fx <= it[2] && fy >= it[1] && fy <= it[3] }
                if (hit >= 0) onSelect(hit)
            }
        }
    }
    Canvas(m) {
        val g = geom(size.width, size.height)
        fun px(x: Float) = g.ox + x * g.bw
        fun py(y: Float) = g.oy + y * g.bh

        // rodas
        for (wx in listOf(0.20f, 0.70f)) {
            for (wy in listOf(0.02f, 0.88f)) {
                drawRoundRect(
                    t.sub.copy(alpha = 0.45f), Offset(px(wx), py(wy)), Size(0.10f * g.bw, 0.10f * g.bh),
                    CornerRadius(g.bh * 0.04f, g.bh * 0.04f)
                )
            }
        }
        // carroceria
        drawRoundRect(
            t.accent.copy(alpha = 0.05f), Offset(px(0.06f), py(0.10f)), Size(0.88f * g.bw, 0.80f * g.bh),
            CornerRadius(g.bh * 0.3f, g.bh * 0.3f)
        )
        drawRoundRect(
            t.sub.copy(alpha = 0.8f), Offset(px(0.06f), py(0.10f)), Size(0.88f * g.bw, 0.80f * g.bh),
            CornerRadius(g.bh * 0.3f, g.bh * 0.3f), style = Stroke(2.dp.toPx())
        )
        // cabine
        drawRoundRect(
            t.sub.copy(alpha = 0.4f), Offset(px(0.34f), py(0.20f)), Size(0.22f * g.bw, 0.60f * g.bh),
            CornerRadius(g.bh * 0.12f, g.bh * 0.12f), style = Stroke(1.5.dp.toPx())
        )
        // zonas
        Zones.forEachIndexed { i, z ->
            val sel = i == selected
            val tl = Offset(px(z[0]), py(z[1]))
            val sz = Size((z[2] - z[0]) * g.bw, (z[3] - z[1]) * g.bh)
            val cr = CornerRadius(g.bh * 0.05f, g.bh * 0.05f)
            drawRoundRect(t.accent.copy(alpha = if (sel) 0.38f else 0.10f), tl, sz, cr)
            drawRoundRect(
                if (sel) t.accent else t.accent.copy(alpha = 0.4f), tl, sz, cr,
                style = Stroke(if (sel) 2.5.dp.toPx() else 1.5.dp.toPx())
            )
        }
        val cx = px(0.5f)
        val cy = py(0.5f)
        if (scanning) {
            val rad = g.bw * 0.5f
            drawArc(
                t.accent.copy(alpha = 0.2f), sweep - 40f, 40f, true,
                Offset(cx - rad, cy - rad), Size(rad * 2f, rad * 2f)
            )
            val a = Math.toRadians(sweep.toDouble())
            drawLine(
                t.accent, Offset(cx, cy),
                Offset(cx + cos(a).toFloat() * rad, cy + sin(a).toFloat() * rad),
                strokeWidth = 3.dp.toPx()
            )
        } else {
            drawLine(
                t.sub.copy(alpha = 0.25f), Offset(px(0.04f), cy), Offset(px(0.96f), cy), strokeWidth = 1.dp.toPx()
            )
        }
    }
}

// ------------------------------------------------------------ SAÚDE

private class ParamRow(val label: String, val value: String, val warn: Boolean = false)

private fun paramRows(z: Int, o: ObdState, lph: Float?): List<ParamRow> = when (z) {
    0 -> listOf(
        ParamRow("Rotação do motor", "${o.rpm ?: "--"} rpm"),
        ParamRow("Carga calculada", "${o.load ?: "--"} %", (o.load ?: 0) > 95),
        ParamRow("Avanço de ignição", o.advance?.let { "%.1f °".format(it) } ?: "--")
    )
    1 -> listOf(
        ParamRow(
            "Tensão da bateria", o.volt?.let { "%.1f V".format(it) } ?: "--",
            o.volt?.let { it < 11.8f || it > 15.2f } ?: false
        )
    )
    2 -> listOf(
        ParamRow("Temperatura do motor", "${o.coolant ?: "--"} °C", (o.coolant ?: 0) > 105),
        ParamRow("Temperatura do óleo", "${o.oil ?: "--"} °C", (o.oil ?: 0) > 130)
    )
    3 -> listOf(
        ParamRow("Temperatura do ar", "${o.intake ?: "--"} °C", (o.intake ?: 0) > 60),
        ParamRow("Pressão do coletor (MAP)", "${o.map ?: "--"} kPa"),
        ParamRow("Abertura da borboleta", "${o.throttle ?: "--"} %")
    )
    else -> listOf(
        ParamRow("Nível de combustível", o.fuel?.let { "${it.toInt()} %" } ?: "--"),
        ParamRow("Consumo estimado", lph?.let { "%.1f L/h".format(it) } ?: "--"),
        ParamRow("Correção curta (STFT)", o.stft?.let { "%.1f %%".format(it) } ?: "--", (o.stft ?: 0f).let { it > 20f || it < -20f }),
        ParamRow("Correção longa (LTFT)", o.ltft?.let { "%.1f %%".format(it) } ?: "--", (o.ltft ?: 0f).let { it > 20f || it < -20f })
    )
}

@Composable
fun HealthSection(vm: MainVM, t: CarTheme, o: ObdState) {
    var zone by remember { mutableIntStateOf(0) }
    val tel = vm.telemetry
    val scope = rememberCoroutineScope()
    val rows = paramRows(zone, o, tel.fuelRateLph(o))
    val read = o.dtcs != null || o.pending != null || o.permanent != null
    val codes = ((o.dtcs ?: emptyList()) + (o.pending ?: emptyList()) + (o.permanent ?: emptyList()))
        .distinct().filter { zoneOf(it) == zone }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Panel(t, Modifier.weight(1.4f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Cap("Toque em um componente", t)
                CarTopView(t, zone, { zone = it }, false, Modifier.weight(1f).fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZoneNames.forEachIndexed { i, n ->
                        val sel = zone == i
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (sel) t.accent.copy(alpha = 0.22f) else t.track)
                                .border(1.dp, if (sel) t.accent else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable { zone = i },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                n.uppercase(), color = if (sel) t.accent else t.text, fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Panel(t, Modifier.weight(1f).fillMaxHeight(), glow = true) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    ZoneTitles[zone].uppercase(), color = t.text, fontSize = 24.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 3.sp
                )
                Text(ZoneDesc[zone], color = t.sub, fontSize = 13.sp)
                Spacer(Modifier.height(2.dp))
                Cap("Parâmetros", t)
                rows.forEach { r ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.label, color = t.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(
                            r.value, color = if (r.warn) WarnColor else t.text,
                            fontSize = 16.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Cap("Códigos relacionados", t)
                when {
                    !read -> Text("Nenhuma leitura de falhas feita ainda.", color = t.text, fontSize = 14.sp)
                    codes.isEmpty() -> Text("Nenhuma falha neste sistema.", color = t.text, fontSize = 14.sp)
                    else -> codes.forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c, color = WarnColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(10.dp))
                            Text(DtcInfo[c] ?: "Código genérico/do fabricante", color = t.text, fontSize = 12.sp)
                        }
                    }
                }
                OutlinedButton(
                    onClick = { scope.launch { tel.runScan() } },
                    enabled = !tel.scanning && o.connected
                ) { Text(if (tel.scanning) "LENDO…" else "FAZER LEITURA", fontWeight = FontWeight.Bold) }
                Text(
                    "Sem índice de saúde em porcentagem: o OBD2 não traz dados suficientes para medir desgaste de peças. Os alertas em laranja usam faixas de referência genéricas e não substituem uma avaliação mecânica.",
                    color = t.sub, fontSize = 11.sp
                )
            }
        }
    }
}

// ------------------------------------------------------------ SCANNER

@Composable
fun ScannerSection(vm: MainVM, t: CarTheme, o: ObdState) {
    var page by remember { mutableIntStateOf(0) }
    val tel = vm.telemetry
    val scope = rememberCoroutineScope()
    val scans by tel.scans.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")) }
    val has = o.dtcs != null || o.pending != null || o.permanent != null

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("LEITURA", page == 0, t) { page = 0 }
            Chip("HISTÓRICO", page == 1, t) { page = 1 }
        }
        if (page == 0) {
            Panel(t, Modifier.weight(1f).fillMaxWidth()) {
                Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CarTopView(t, -1, null, tel.scanning, Modifier.weight(1f).fillMaxHeight())
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "SCANNER DE FALHAS", color = t.text, fontSize = 24.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 3.sp
                        )
                        Text(
                            "Lê os códigos confirmados, pendentes e permanentes da central do motor e o estado da luz de injeção. Deixe a ignição ligada; o motor pode estar ligado ou desligado.",
                            color = t.sub, fontSize = 13.sp
                        )
                        if (!has || tel.scanning) {
                            Box(
                                Modifier.size(150.dp).clip(CircleShape)
                                    .border(2.dp, t.accent.copy(alpha = 0.6f), CircleShape)
                                    .clickable(enabled = !tel.scanning) { scope.launch { tel.runScan() } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (tel.scanning) {
                                    CircularProgressIndicator(color = t.accent, modifier = Modifier.size(56.dp))
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("INICIAR", color = t.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                                        Cap("Leitura", t, color = t.accent)
                                    }
                                }
                            }
                            if (!o.connected && !tel.scanning) {
                                Text("Conecte o adaptador (ou ligue a demonstração) em Conexão.", color = WarnColor, fontSize = 12.sp)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Cap("Luz de injeção", t, Modifier.weight(1f))
                                Text(
                                    when (o.mil) { true -> "ACESA"; false -> "APAGADA"; null -> "--" },
                                    color = if (o.mil == true) WarnColor else t.text,
                                    fontSize = 16.sp, fontWeight = FontWeight.Bold
                                )
                            }
                            CodeGroup("Confirmados", o.dtcs ?: emptyList(), t)
                            CodeGroup("Pendentes", o.pending ?: emptyList(), t)
                            CodeGroup("Permanentes", o.permanent ?: emptyList(), t)
                            if ((o.dtcs ?: emptyList()).isEmpty() && (o.pending ?: emptyList()).isEmpty() &&
                                (o.permanent ?: emptyList()).isEmpty()
                            ) {
                                Text("Nenhuma falha armazenada.", color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { confirm = false; scope.launch { tel.runScan() } }) {
                                    Text("NOVA LEITURA", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = {
                                    if (!confirm) confirm = true
                                    else {
                                        confirm = false
                                        scope.launch { tel.clearCodes() }
                                    }
                                }) { Text(if (confirm) "CONFIRMAR APAGAR" else "APAGAR CÓDIGOS", fontWeight = FontWeight.Bold) }
                            }
                            if (confirm) {
                                Text(
                                    "Apagar os códigos também zera os monitores de emissões. Faça com o carro parado.",
                                    color = WarnColor, fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Panel(t, Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Cap("Leituras anteriores", t, Modifier.weight(1f))
                        if (scans.isNotEmpty()) {
                            OutlinedButton(onClick = { tel.clearScanHistory() }) { Text("LIMPAR HISTÓRICO") }
                        }
                    }
                    if (scans.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Nenhuma leitura salva ainda.", color = t.sub, fontSize = 14.sp, textAlign = TextAlign.Center)
                        }
                    } else {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            scans.forEach { r ->
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.track).padding(12.dp)
                                ) {
                                    Text(fmt.format(Date(r.time)), color = t.sub, fontSize = 11.sp)
                                    Text(
                                        "${r.confirmed.size} confirmados · ${r.pending.size} pendentes · ${r.permanent.size} permanentes" +
                                            if (r.mil == true) " · luz acesa" else "",
                                        color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Bold
                                    )
                                    val all = (r.confirmed + r.pending + r.permanent).distinct()
                                    if (all.isNotEmpty()) Text(all.joinToString("  "), color = WarnColor, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeGroup(title: String, list: List<String>, t: CarTheme) {
    if (list.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Cap("$title (${list.size})", t, color = t.accent)
        list.forEach { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c, color = WarnColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Text(DtcInfo[c] ?: "Código genérico/do fabricante — consulte a tabela do seu carro", color = t.text, fontSize = 12.sp)
            }
        }
    }
}
