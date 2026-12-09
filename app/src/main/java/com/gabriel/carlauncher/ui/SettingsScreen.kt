package com.gabriel.carlauncher.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.obd.ObdState

@Composable
private fun Section(text: String, t: CarTheme) {
    Text(text, color = t.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, t: CarTheme, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = t.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun SettingsScreen(vm: MainVM, t: CarTheme, o: ObdState) {
    val ctx = LocalContext.current
    var devices by remember { mutableStateOf(vm.obd.pairedDevices()) }

    var hue by remember { mutableFloatStateOf(200f) }
    var category by remember { mutableStateOf(0) }
    val swatches = listOf(0xFFE8B04A, 0xFF38BDF8, 0xFF22D3EE, 0xFF34D399, 0xFFA3E635, 0xFFFBBF24, 0xFFFB923C, 0xFFF43F5E, 0xFFC084FC)

    Glass(t, Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Aparência", "Inicialização", "Veículo / OBD", "Sistema").forEachIndexed { i, title ->
                    Chip(title, category == i, t) { category = i }
                }
            }
            if (category == 0) {
            Section("Temas prontos", t)
            Text("Cada tema altera a identidade visual e a organização da tela inicial.", color = t.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Themes.forEachIndexed { i, th -> Chip(th.name, vm.themeIdx == i, t) { vm.setTheme(i); vm.updateLayout(-1); vm.updateTexture("theme") } }
            }

            Section("Personalização avançada · RGB", t)
            val baseColor = if (vm.accentArgb == 0) t.accent else Color(vm.accentArgb)
            val red = (baseColor.red * 255f).toInt().coerceIn(0, 255)
            val green = (baseColor.green * 255f).toInt().coerceIn(0, 255)
            val blue = (baseColor.blue * 255f).toInt().coerceIn(0, 255)
            Text("Cor principal  #${"%02X%02X%02X".format(red, green, blue)}", color = t.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            listOf("Vermelho" to red, "Verde" to green, "Azul" to blue).forEachIndexed { index, pair ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(pair.first, color = t.sub, fontSize = 12.sp)
                        Text(pair.second.toString(), color = t.text, fontSize = 12.sp)
                    }
                    Slider(value = pair.second.toFloat(), onValueChange = { value ->
                        val values = intArrayOf(red, green, blue)
                        values[index] = value.toInt()
                        vm.updateAccent(android.graphics.Color.rgb(values[0], values[1], values[2]))
                    }, valueRange = 0f..255f)
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { c ->
                    val argb = c.toInt()
                    Box(Modifier.size(30.dp).clip(CircleShape).background(Color(argb)).border(if (vm.accentArgb == argb) 3.dp else 0.dp, t.text, CircleShape).clickable { vm.updateAccent(argb) })
                }
                OutlinedButton(onClick = { vm.updateAccent(0) }) { Text("Padrão") }
            }
            Section("Cor secundária do gradiente", t)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Matiz", color = t.sub, fontSize = 12.sp)
                Text(if (vm.accent2Argb == 0) "Automática" else "Personalizada", color = t.text, fontSize = 12.sp)
            }
            Slider(value = hue, onValueChange = { value ->
                hue = value
                vm.updateAccent2(android.graphics.Color.HSVToColor(floatArrayOf(value, 0.62f, 1f)))
            }, valueRange = 0f..360f)
            OutlinedButton(onClick = { vm.updateAccent2(0) }) { Text("Usar cor secundária do tema") }
            Section("Gradientes e superfícies", t)
            SwitchRow("Ativar gradientes", vm.gradientEnabled, t) { vm.updateGradient(it) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("theme" to "Do tema", "carbon" to "Fibra de carbono", "matte" to "Preto fosco", "brushed" to "Metal escovado").forEach { (id, label) ->
                    Chip(label, vm.texture == id, t) { vm.updateTexture(id) }
                }
            }
            Section("Modelo da tela inicial", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Automático do tema", vm.layoutOverride == -1, t) { vm.updateLayout(-1) }
                Chip("Orbit", vm.layoutOverride == 0, t) { vm.updateLayout(0) }
                Chip("Lounge", vm.layoutOverride == 1, t) { vm.updateLayout(1) }
                Chip("Apex", vm.layoutOverride == 2, t) { vm.updateLayout(2) }
            }
            OutlinedButton(onClick = { vm.resetAppearance() }) { Text("Restaurar aparência padrão") }

            Section("Tela de início", t)
            Text("Sem fotografia ou modelo 3D. A identidade Chevrolet aparece apenas como assinatura gráfica discreta.", color = t.sub, fontSize = 13.sp)

            Section("Atalhos personalizáveis da dock", t)
            Text("Escolha o destino de cada botão da tela inicial. As alterações ficam salvas automaticamente.", color = t.sub, fontSize = 12.sp)
            val shortcutChoices = listOf(
                "tab:MIDIA" to "Música",
                "tab:NAV" to "Navegação",
                "tab:OBD" to "OBD2",
                "tab:VEICULO" to "Veículo",
                "tab:AJUSTES" to "Ajustes",
                "act:phone" to "Telefone"
            )
            for (slot in 0 until 5) {
                val selected = vm.shortcuts.getOrNull(slot) ?: ""
                Section("Botão ${slot + 1}", t)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    shortcutChoices.forEach { (id, label) ->
                        Chip(label, selected == id, t) { vm.updateShortcut(slot, id) }
                    }
                    vm.apps.take(16).forEach { app ->
                        val id = "app:${app.pkg}"
                        Chip(app.label, selected == id, t) { vm.updateShortcut(slot, id) }
                    }
                }
            }

            Section("Fonte", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Fonts.forEachIndexed { i, (name, _) -> Chip(name, vm.font == i, t) { vm.updateFont(i) } }
            }

            }
            if (category == 1) {
            Section("Vídeo de inicialização", t)
            SwitchRow("Reproduzir vídeo ao abrir a launcher", vm.splashOn, t) { vm.updateSplashOn(it) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { vm.splashShowing = true }) { Text("Testar vídeo de abertura") }
            }
            Text(
                "O vídeo Banguela é reproduzido uma vez, com áudio original. Toque na tela para pular.",
                color = t.sub, fontSize = 12.sp
            )

            }
            if (category == 2) {
            Section("OBD2 (adaptador ELM327 Bluetooth)", t)
            Text(
                "1) Pareie o adaptador nas configurações de Bluetooth (senha 1234 ou 0000).  2) Escolha-o abaixo.  3) Conectar.",
                color = t.sub, fontSize = 13.sp
            )
            Text("Status: ${o.status}", color = t.text, fontSize = 14.sp)
            if (devices.isEmpty()) {
                Text("Nenhum aparelho pareado encontrado.", color = t.sub, fontSize = 13.sp)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { (name, addr) -> Chip(name, vm.obdAddr == addr, t) { vm.updateObdAddr(addr) } }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { vm.connectNow() }) { Text("Conectar") }
                OutlinedButton(onClick = { vm.obd.stop() }) { Text("Desconectar") }
                OutlinedButton(onClick = { devices = vm.obd.pairedDevices() }) { Text("Atualizar lista") }
                OutlinedButton(onClick = { ctx.openSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }) { Text("Abrir Bluetooth") }
            }
            SwitchRow("Conectar automaticamente ao abrir", vm.autoConnect, t) { vm.setAuto(it) }
            SwitchRow("Modo demonstração (dados simulados)", vm.demo, t) { vm.updateDemo(it) }

            Section("Dados do veículo", t)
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
                label = { Text("Marchas: rpm por km/h de cada marcha (1ª a 5ª)") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text(
                "A marcha mostrada é estimada pela relação rpm ÷ velocidade. Ajuste os números até bater com o seu carro.",
                color = t.sub, fontSize = 12.sp
            )

            }
            if (category == 3) {
            Section("Sistema", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) { Text("Liberar acesso à mídia") }
                Button(onClick = { ctx.openSettings(Settings.ACTION_HOME_SETTINGS) }) { Text("Definir como launcher padrão") }
                OutlinedButton(onClick = { ctx.openSettings(Settings.ACTION_SETTINGS) }) { Text("Configurações do Android") }
            }
            }
        }
    }
}
