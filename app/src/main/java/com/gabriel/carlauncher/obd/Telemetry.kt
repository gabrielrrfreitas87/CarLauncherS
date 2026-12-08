package com.gabriel.carlauncher.obd

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/** Uma amostra a cada 0,5 s. NaN = sem leitura. */
data class Sample(
    val t: Long,
    val rpm: Float,
    val speed: Float,
    val throttle: Float,
    val load: Float,
    val coolant: Float,
    val volt: Float,
    val map: Float,
    val lph: Float,
    val kml: Float
)

data class TripLive(
    val started: Boolean = false,
    val km: Float = 0f,
    val liters: Float = 0f,
    val seconds: Float = 0f,
    val maxSpeed: Int = 0
)

data class TripRecord(
    val start: Long,
    val km: Float,
    val liters: Float,
    val seconds: Int,
    val avgSpeed: Float,
    val maxSpeed: Int
)

data class ScanRecord(
    val time: Long,
    val confirmed: List<String>,
    val pending: List<String>,
    val permanent: List<String>,
    val mil: Boolean?
)

data class SessionFile(val name: String, val kb: Int, val path: String)

/**
 * Tudo que a aba OBD2 precisa além da leitura crua: histórico para gráficos, viagem,
 * consumo estimado, gravação de sessões em CSV e histórico do scanner.
 */
class Telemetry(
    private val ctx: Context,
    private val obd: ObdManager,
    scope: CoroutineScope
) {
    private val sp = ctx.getSharedPreferences("obdhub", Context.MODE_PRIVATE)

    // ---------- ajustes para o cálculo do consumo ----------
    var price by mutableStateOf(sp.getString("price", "")!!); private set
    var engineL by mutableStateOf(sp.getString("engineL", "1.0")!!); private set
    var ve by mutableStateOf(sp.getString("ve", "80")!!); private set
    var fuelType by mutableIntStateOf(sp.getInt("fuelType", 0)); private set
    var calib by mutableStateOf(sp.getString("calib", "1.0")!!); private set

    fun updatePrice(v: String) { price = v; sp.edit().putString("price", v).apply() }
    fun updateEngineL(v: String) { engineL = v; sp.edit().putString("engineL", v).apply() }
    fun updateVe(v: String) { ve = v; sp.edit().putString("ve", v).apply() }
    fun updateFuelType(v: Int) { fuelType = v; sp.edit().putInt("fuelType", v).apply() }
    fun updateCalib(v: String) { calib = v; sp.edit().putString("calib", v).apply() }

    // ---------- estado ao vivo ----------
    var paused by mutableStateOf(false); private set
    fun togglePause() { paused = !paused }

    val history = MutableStateFlow<List<Sample>>(emptyList())
    private val buf = ArrayDeque<Sample>()

    var trip by mutableStateOf(TripLive()); private set
    var sinceKm by mutableStateOf(0f); private set
    var sinceL by mutableStateOf(0f); private set

    val trips = MutableStateFlow(loadTrips())
    val scans = MutableStateFlow(loadScans())

    var scanning by mutableStateOf(false); private set

    var recording by mutableStateOf(false); private set
    var recordedRows by mutableIntStateOf(0); private set
    private var writer: BufferedWriter? = null

    init {
        scope.launch {
            var last = System.currentTimeMillis()
            while (true) {
                delay(500)
                val now = System.currentTimeMillis()
                val dt = (now - last) / 1000f
                last = now
                val o = obd.state.value
                if (!paused && o.connected) tick(o, now, dt)
            }
        }
    }

    // ---------- consumo estimado ----------
    /** Litros por hora. Usa MAF se existir; senão estima por MAP + rpm + temperatura do ar. */
    fun fuelRateLph(o: ObdState): Float? {
        val afr = if (fuelType == 1) 9.0 else 13.5
        val density = if (fuelType == 1) 789.0 else 755.0
        val maf = o.maf
        val map = o.map
        val rpm = o.rpm
        val iat = o.intake
        val airGs: Double? = when {
            maf != null -> maf.toDouble()
            map != null && rpm != null && iat != null -> {
                val disp = engineL.replace(',', '.').toDoubleOrNull() ?: 1.0
                val vol = (ve.replace(',', '.').toDoubleOrNull() ?: 80.0) / 100.0
                val imap = rpm * map / (iat + 273.15) / 2.0
                imap / 60.0 * vol * disp * 28.97 / 8.314
            }
            else -> null
        }
        val cal = calib.replace(',', '.').toDoubleOrNull() ?: 1.0
        return airGs?.let { (it / afr * 3600.0 / density * cal).toFloat() }
    }

    private fun f(v: Number?): Float = v?.toFloat() ?: Float.NaN

    private fun tick(o: ObdState, now: Long, dt: Float) {
        val lph = fuelRateLph(o)
        val spd = o.speed
        val kml = if (lph != null && lph > 0.05f && spd != null) spd / lph else Float.NaN
        val s = Sample(
            now, f(o.rpm), f(o.speed), f(o.throttle), f(o.load),
            f(o.coolant), f(o.volt), f(o.map), lph ?: Float.NaN, kml
        )
        buf.addLast(s)
        while (buf.size > 1800) buf.removeFirst()
        history.value = buf.toList()

        if (spd != null) {
            val dKm = spd * dt / 3600f
            val dL = (lph ?: 0f) * dt / 3600f
            sinceKm += dKm
            sinceL += dL
            val t0 = trip
            if (t0.started || spd > 0) {
                trip = t0.copy(
                    started = true,
                    km = t0.km + dKm,
                    liters = t0.liters + dL,
                    seconds = t0.seconds + dt,
                    maxSpeed = max(t0.maxSpeed, spd)
                )
            }
        }

        val w = writer
        if (recording && w != null) {
            try {
                val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(now))
                w.write(
                    "$ts,${n(s.rpm)},${n(s.speed)},${n(s.throttle)},${n(s.load)},${n(s.coolant)}," +
                        "${n(s.volt)},${n(s.map)},${n(s.lph)},${n(s.kml)}\n"
                )
                recordedRows++
                if (recordedRows % 20 == 0) w.flush()
            } catch (_: Exception) {
                stopRecording()
            }
        }
    }

    private fun n(v: Float): String = if (v.isNaN()) "" else "%.2f".format(Locale.US, v)

    // ---------- viagens ----------
    fun newTrip() {
        val t0 = trip
        if (t0.started && t0.km > 0.05f) {
            val secs = t0.seconds.toInt()
            val avg = if (t0.seconds > 1f) t0.km / (t0.seconds / 3600f) else 0f
            val rec = TripRecord(System.currentTimeMillis() - secs * 1000L, t0.km, t0.liters, secs, avg, t0.maxSpeed)
            val list = (listOf(rec) + trips.value).take(20)
            trips.value = list
            saveTrips(list)
        }
        trip = TripLive()
    }

    private fun saveTrips(list: List<TripRecord>) {
        val txt = list.joinToString("\n") { "${it.start}|${it.km}|${it.liters}|${it.seconds}|${it.avgSpeed}|${it.maxSpeed}" }
        sp.edit().putString("trips", txt).apply()
    }

    private fun loadTrips(): List<TripRecord> {
        val txt = sp.getString("trips", "") ?: ""
        return txt.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 6) null
            else try {
                TripRecord(p[0].toLong(), p[1].toFloat(), p[2].toFloat(), p[3].toInt(), p[4].toFloat(), p[5].toInt())
            } catch (_: Exception) {
                null
            }
        }
    }

    // ---------- scanner ----------
    suspend fun runScan() {
        if (scanning) return
        scanning = true
        try {
            val t0 = System.currentTimeMillis()
            obd.scanAll()
            val wait = 2800L - (System.currentTimeMillis() - t0)
            if (wait > 0) delay(wait)
            val o = obd.state.value
            val rec = ScanRecord(
                System.currentTimeMillis(),
                o.dtcs ?: emptyList(), o.pending ?: emptyList(), o.permanent ?: emptyList(), o.mil
            )
            val list = (listOf(rec) + scans.value).take(30)
            scans.value = list
            saveScans(list)
        } finally {
            scanning = false
        }
    }

    suspend fun clearCodes() {
        obd.clearDtcs()
    }

    fun clearScanHistory() {
        scans.value = emptyList()
        saveScans(emptyList())
    }

    private fun saveScans(list: List<ScanRecord>) {
        val txt = list.joinToString("\n") {
            val mil = when (it.mil) { true -> "1"; false -> "0"; null -> "-" }
            "${it.time}|${it.confirmed.joinToString(",")}|${it.pending.joinToString(",")}|${it.permanent.joinToString(",")}|$mil"
        }
        sp.edit().putString("scans", txt).apply()
    }

    private fun loadScans(): List<ScanRecord> {
        val txt = sp.getString("scans", "") ?: ""
        return txt.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 5) null
            else try {
                ScanRecord(
                    p[0].toLong(),
                    p[1].split(",").filter { it.isNotBlank() },
                    p[2].split(",").filter { it.isNotBlank() },
                    p[3].split(",").filter { it.isNotBlank() },
                    when (p[4]) { "1" -> true; "0" -> false; else -> null }
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    // ---------- gravação de sessões (CSV) ----------
    private fun dir(): File {
        val base = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        val d = File(base, "sessoes")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun dirPath(): String = dir().absolutePath

    fun toggleRecording() {
        if (recording) stopRecording() else startRecording()
    }

    private fun startRecording() {
        try {
            val name = "sessao_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".csv"
            val w = BufferedWriter(FileWriter(File(dir(), name)))
            w.write("hora,rpm,velocidade_kmh,acelerador_pct,carga_pct,motor_c,bateria_v,map_kpa,consumo_lh,consumo_kml\n")
            writer = w
            recordedRows = 0
            recording = true
        } catch (_: Exception) {
            recording = false
        }
    }

    private fun stopRecording() {
        try { writer?.flush(); writer?.close() } catch (_: Exception) {}
        writer = null
        recording = false
    }

    fun sessions(): List<SessionFile> =
        (dir().listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".csv") }
            .sortedByDescending { it.lastModified() }
            .map { SessionFile(it.name, (it.length() / 1024).toInt(), it.absolutePath) }

    fun deleteSession(name: String) {
        try { File(dir(), name).delete() } catch (_: Exception) {}
    }
}
