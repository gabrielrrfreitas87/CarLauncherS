package com.gabriel.carlauncher

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gabriel.carlauncher.apps.AppItem
import com.gabriel.carlauncher.apps.AppsRepo
import com.gabriel.carlauncher.media.MediaInfo
import com.gabriel.carlauncher.media.MediaRepo
import com.gabriel.carlauncher.obd.ObdManager
import com.gabriel.carlauncher.obd.ObdState
import com.gabriel.carlauncher.obd.Telemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ln

class MainVM(app: Application) : AndroidViewModel(app) {

    private val sp = app.getSharedPreferences("car", Context.MODE_PRIVATE)
    val obd = ObdManager(app)
    val telemetry = Telemetry(app, obd, viewModelScope)
    private val mediaRepo = MediaRepo(app)
    private val appsRepo = AppsRepo(app)

    val media = mediaRepo.flow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MediaInfo())

    // navegação
    var tab by mutableStateOf(Tab.INICIO)
    var drawerOpen by mutableStateOf(false)
    var drawerPick by mutableStateOf(false)

    // apps
    var apps by mutableStateOf<List<AppItem>>(emptyList()); private set
    var dock by mutableStateOf(
        sp.getString("dock", "com.google.android.youtube,com.waze,com.spotify.music,com.android.chrome")!!
            .split(",").filter { it.isNotBlank() }
    ); private set

    // aparência
    var themeIdx by mutableIntStateOf(sp.getInt("theme", 0).coerceIn(0, com.gabriel.carlauncher.ui.Themes.lastIndex)); private set
    var brand by mutableStateOf(sp.getString("brand", "CELTA")!!); private set

    // abertura (vídeo de inicialização)
    var splashOn by mutableStateOf(sp.getBoolean("splash", true)); private set
    var welcome by mutableStateOf(sp.getString("welcome", "Bem-vindo ao Banguela")!!); private set
    var splashLogo by mutableStateOf(sp.getString("splashLogo", null)); private set
    var welcomeAudio by mutableStateOf(sp.getString("welcomeAudio", null)); private set
    var splashShowing by mutableStateOf(sp.getBoolean("splash", true))

    // cor de destaque personalizada (0 = usar a do tema)
    var accentArgb by mutableIntStateOf(sp.getInt("accent", 0)); private set
    var accent2Argb by mutableIntStateOf(sp.getInt("accent2", 0)); private set
    var texture by mutableStateOf(sp.getString("texture", "theme")!!); private set
    var gradientEnabled by mutableStateOf(sp.getBoolean("gradient", true)); private set
    var layoutOverride by mutableIntStateOf(sp.getInt("layoutOverride", -1)); private set

    var shortcuts by mutableStateOf(
        sp.getString("shortcuts", "tab:MIDIA,tab:NAV,act:phone,tab:OBD")!!.split(",")
    ); private set
    var font by mutableIntStateOf(sp.getInt("font", 0)); private set

    // OBD
    var obdAddr by mutableStateOf(sp.getString("obdAddr", "")!!); private set
    var autoConnect by mutableStateOf(sp.getBoolean("auto", true)); private set
    var demo by mutableStateOf(sp.getBoolean("demo", true)); private set

    // dados do veículo (texto, para os campos de edição)
    var tank by mutableStateOf(sp.getString("tank", "47")!!); private set
    var kml by mutableStateOf(sp.getString("kml", "12")!!); private set
    var ratios by mutableStateOf(sp.getString("ratios", "120,68,46,35,28")!!); private set

    // ---------- setters ----------
    fun updateSplashOn(v: Boolean) { splashOn = v; sp.edit().putBoolean("splash", v).apply() }
    fun updateWelcome(v: String) { welcome = v; sp.edit().putString("welcome", v).apply() }
    fun updateSplashLogo(v: String?) { splashLogo = v; sp.edit().putString("splashLogo", v).apply() }
    fun updateWelcomeAudio(v: String?) { welcomeAudio = v; sp.edit().putString("welcomeAudio", v).apply() }
    fun updateAccent(v: Int) { accentArgb = v; sp.edit().putInt("accent", v).apply() }
    fun updateAccent2(v: Int) { accent2Argb = v; sp.edit().putInt("accent2", v).apply() }
    fun updateTexture(v: String) { texture = v; sp.edit().putString("texture", v).apply() }
    fun updateGradient(v: Boolean) { gradientEnabled = v; sp.edit().putBoolean("gradient", v).apply() }
    fun updateLayout(v: Int) { layoutOverride = v; sp.edit().putInt("layoutOverride", v).apply() }
    fun resetAppearance() {
        updateAccent(0); updateAccent2(0); updateTexture("theme"); updateGradient(true); updateLayout(-1); updateFont(0)
    }
    fun updateShortcut(i: Int, id: String) {
        if (i !in 0..4) return
        val next = shortcuts.toMutableList()
        while (next.size <= i) next.add("tab:AJUSTES")
        next[i] = id
        shortcuts = next
        sp.edit().putString("shortcuts", shortcuts.joinToString(",")).apply()
    }
    fun updateFont(i: Int) { font = i; sp.edit().putInt("font", i).apply() }
    fun setTheme(i: Int) { themeIdx = i.coerceIn(0, com.gabriel.carlauncher.ui.Themes.lastIndex); sp.edit().putInt("theme", themeIdx).apply() }
    fun cycleTheme() = setTheme((themeIdx + 1) % com.gabriel.carlauncher.ui.Themes.size)
    fun toggleLightDark() {
        val light = com.gabriel.carlauncher.ui.Themes[themeIdx].light
        setTheme(if (light) 0 else 1)
    }
    fun updateBrand(v: String) { brand = v; sp.edit().putString("brand", v).apply() }
    fun updateObdAddr(v: String) { obdAddr = v; sp.edit().putString("obdAddr", v).apply() }
    fun setAuto(v: Boolean) { autoConnect = v; sp.edit().putBoolean("auto", v).apply() }
    fun updateDemo(v: Boolean) { demo = v; sp.edit().putBoolean("demo", v).apply(); applyObd() }
    fun updateTank(v: String) { tank = v; sp.edit().putString("tank", v).apply() }
    fun updateKml(v: String) { kml = v; sp.edit().putString("kml", v).apply() }
    fun updateRatios(v: String) { ratios = v; sp.edit().putString("ratios", v).apply() }

    fun togglePin(pkg: String) {
        dock = if (pkg in dock) dock - pkg else dock + pkg
        sp.edit().putString("dock", dock.joinToString(",")).apply()
    }

    // ---------- ações ----------
    fun applyObd() {
        obd.stop()
        if (demo) obd.startDemo()
        else if (autoConnect && obdAddr.isNotBlank()) obd.start(obdAddr)
    }

    fun connectNow() {
        if (obdAddr.isNotBlank()) {
            if (demo) updateDemo(false)
            obd.start(obdAddr)
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            apps = withContext(Dispatchers.Default) { appsRepo.load() }
        }
    }

    fun launch(pkg: String) = appsRepo.launch(pkg)
    fun playPause() = mediaRepo.playPause()
    fun next() = mediaRepo.next()
    fun prev() = mediaRepo.prev()

    // ---------- cálculos ----------
    /** Marcha estimada pela relação rpm / velocidade (não vem do OBD). */
    fun gearOf(o: ObdState): String {
        val spd = o.speed ?: return "N"
        val rpm = o.rpm ?: return "N"
        if (spd < 3) return "N"
        val list = ratios.split(",").mapNotNull { it.trim().toFloatOrNull() }.filter { it > 0f }
        if (list.isEmpty()) return "N"
        val r = rpm.toFloat() / spd
        val idx = list.indices.minByOrNull { abs(ln(r) - ln(list[it])) } ?: return "N"
        return (idx + 1).toString()
    }

    fun rangeKm(o: ObdState): Int? {
        val f = o.fuel ?: return null
        val tk = tank.replace(',', '.').toFloatOrNull() ?: return null
        val k = kml.replace(',', '.').toFloatOrNull() ?: return null
        return (f / 100f * tk * k).toInt()
    }

    override fun onCleared() {
        obd.stop()
        super.onCleared()
    }
}
