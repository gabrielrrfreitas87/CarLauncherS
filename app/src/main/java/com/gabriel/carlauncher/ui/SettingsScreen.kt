package com.gabriel.carlauncher.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.toArgb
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

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            vm.updatePhoto(uri.toString())
        }
    }

    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            vm.updateSplashLogo(uri.toString())
        }
    }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            vm.updateSplashVideo(uri.toString())
        }
    }
    val pickAudio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            vm.updateWelcomeAudio(uri.toString())
        }
    }
    var hue by remember { mutableFloatStateOf(200f) }
    val swatches = listOf(0xFFE8B04A, 0xFF38BDF8, 0xFF22D3EE, 0xFF34D399, 0xFFA3E635, 0xFFFBBF24, 0xFFFB923C, 0xFFF43F5E, 0xFFC084FC)

    Glass(t, Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Section("Tema", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Themes.forEachIndexed { i, th -> Chip(th.name, vm.themeIdx == i, t) { vm.setTheme(i) } }
            }

            Section("Cor de destaque (vale para o launcher e para a aba OBD2)", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                swatches.forEach { c ->
                    val argb = c.toInt()
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(Color(argb))
                            .border(if (vm.accentArgb == argb) 3.dp else 0.dp, Color.White, CircleShape)
                            .clickable { vm.updateAccent(argb) }
                    )
                }
                OutlinedButton(onClick = { vm.updateAccent(0) }) { Text("Padrão do tema") }
            }
            Text("Ou escolha qualquer cor deslizando:", color = t.sub, fontSize = 13.sp)
            Slider(
                value = hue, onValueChange = {
                    hue = it
                    vm.updateAccent(android.graphics.Color.HSVToColor(floatArrayOf(it, 0.75f, 1f)))
                }, valueRange = 0f..360f
            )

            Section("Fundo e cores", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Estrada", vm.bgMode == 0, t) { vm.updateBgMode(0) }
                Chip("Gradiente", vm.bgMode == 1, t) { vm.updateBgMode(1) }
                Chip("Animado", vm.bgMode == 2, t) { vm.updateBgMode(2) }
            }
            if (vm.bgMode != 0) {
                ColorPicker("Cor 1", vm.color1, t, { vm.updateColor1(it) }, null)
                ColorPicker("Cor 2", vm.color2, t, { vm.updateColor2(it) }, null)
            } else {
                Text("Escolha Gradiente ou Animado para usar a Cor 1 e a Cor 2 no fundo.", color = t.sub, fontSize = 13.sp)
            }
            if (vm.bgMode == 2) {
                Text("Troca entre as cores a cada ${"%.0f".format(vm.bgSpeed)} s", color = t.sub, fontSize = 13.sp)
                Slider(value = vm.bgSpeed, onValueChange = { vm.updateBgSpeed(it) }, valueRange = 2f..20f)
            }
            ColorPicker("Cor do texto (fontes)", if (vm.textArgb == 0) t.text.toArgb() else vm.textArgb, t, { vm.updateTextColor(it) }, { vm.updateTextColor(0) })

            Section("Tela inicial", t)
            Text("Segure um dos 7 atalhos da tela inicial para trocar a função (tela, app, volume, Wi-Fi...).", color = t.sub, fontSize = 13.sp)

            Section("Fonte", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Fonts.forEachIndexed { i, (name, _) -> Chip(name, vm.font == i, t) { vm.updateFont(i) } }
            }

            Section("Abertura (animação e voz)", t)
            SwitchRow("Mostrar animação ao abrir", vm.splashOn, t) { vm.updateSplashOn(it) }
            OutlinedTextField(
                value = vm.welcome, onValueChange = { vm.updateWelcome(it.take(40)) },
                label = { Text("Frase de boas-vindas") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            SwitchRow("Manter o som do vídeo", vm.splashSound, t) { vm.updateSplashSound(it) }
            Text("A frase e a voz entram em ${"%.1f".format(vm.splashDelay)} s", color = t.sub, fontSize = 13.sp)
            Slider(
                value = vm.splashDelay, onValueChange = { vm.updateSplashDelay(it) },
                valueRange = 0f..10f
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { pickVideo.launch(arrayOf("video/*")) }) { Text("Escolher vídeo") }
                if (vm.splashVideo != null) OutlinedButton(onClick = { vm.updateSplashVideo(null) }) { Text("Voltar ao vídeo padrão") }
                Button(onClick = { pickAudio.launch(arrayOf("audio/*")) }) { Text("Escolher áudio da voz") }
                if (vm.welcomeAudio != null) OutlinedButton(onClick = { vm.updateWelcomeAudio(null) }) { Text("Voltar à voz do Kratos") }
                OutlinedButton(onClick = { vm.splashShowing = true }) { Text("Testar abertura") }
            }
            Text(
                "A voz padrão é o áudio do Kratos que já vem no app. A frase acima aparece escrita no vídeo.",
                color = t.sub, fontSize = 12.sp
            )

            Section("Seu carro", t)
            OutlinedTextField(
                value = vm.brand, onValueChange = { vm.updateBrand(it.take(18)) },
                label = { Text("Nome no painel") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )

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

            Section("Sistema", t)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { ctx.openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) { Text("Liberar acesso à mídia") }
                Button(onClick = { ctx.openSettings(Settings.ACTION_HOME_SETTINGS) }) { Text("Definir como launcher padrão") }
                OutlinedButton(onClick = { ctx.openSettings(Settings.ACTION_SETTINGS) }) { Text("Configurações do Android") }
            }
        }
    }
}


private val PickSwatches = listOf(
    0xFFFFFFFFL, 0xFFF2F4F8L, 0xFF000000L, 0xFF07112BL, 0xFF1E5BFFL, 0xFF35D0FFL, 0xFF14B8A6L,
    0xFF2ECC71L, 0xFFFFD54FL, 0xFFFB8C00L, 0xFFE53935L, 0xFFD946EFL, 0xFF7B3FE4L
)

@Composable
private fun ColorPicker(title: String, argb: Int, t: CarTheme, onPick: (Int) -> Unit, onReset: (() -> Unit)?) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) } }
    var h by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1].coerceAtLeast(0.05f)) }
    var v by remember { mutableFloatStateOf(hsv[2]) }
    Text(title, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Color(argb)).border(2.dp, t.sub, CircleShape))
        PickSwatches.forEach { c ->
            val ci = c.toInt()
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(ci))
                    .border(1.dp, t.sub, CircleShape)
                    .clickable { onPick(ci) }
            )
        }
        if (onReset != null) OutlinedButton(onClick = onReset) { Text("Padrão do tema") }
    }
    Text("Matiz", color = t.sub, fontSize = 12.sp)
    Slider(value = h, onValueChange = { h = it; onPick(android.graphics.Color.HSVToColor(floatArrayOf(h, sat, v))) }, valueRange = 0f..360f)
    Text("Brilho", color = t.sub, fontSize = 12.sp)
    Slider(value = v, onValueChange = { v = it; onPick(android.graphics.Color.HSVToColor(floatArrayOf(h, sat, v))) }, valueRange = 0f..1f)
}
