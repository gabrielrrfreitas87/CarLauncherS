package com.gabriel.carlauncher.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import kotlin.math.max
import kotlin.math.sin

data class ObdState(
    val connected: Boolean = false,
    val status: String = "Desconectado",
    val rpm: Int? = null,
    val speed: Int? = null,
    val coolant: Int? = null,
    val oil: Int? = null,
    val intake: Int? = null,
    val fuel: Float? = null,
    val volt: Float? = null,
    val load: Int? = null,
    val throttle: Int? = null,
    val map: Int? = null,
    val advance: Float? = null,
    val maf: Float? = null,
    val stft: Float? = null,
    val ltft: Float? = null,
    val hz: Float = 0f,
    val mil: Boolean? = null,
    /** confirmados (modo 03); null = ainda não lido */
    val dtcs: List<String>? = null,
    /** pendentes (modo 07) */
    val pending: List<String>? = null,
    /** permanentes (modo 0A) */
    val permanent: List<String>? = null,
    val demo: Boolean = false,
    val updated: Long = 0L
)

/**
 * Conexão com adaptador ELM327 via Bluetooth clássico (SPP/RFCOMM).
 * Lê PIDs padrão OBD-II (modo 01) e códigos de falha (modos 03, 07 e 0A).
 */
@SuppressLint("MissingPermission")
class ObdManager(private val ctx: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(ObdState())
    val state: StateFlow<ObdState> = _state.asStateFlow()

    private var job: Job? = null
    @Volatile private var socket: BluetoothSocket? = null
    private val lock = Mutex()
    private val spp: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    /** Lista (nome, endereço) dos aparelhos Bluetooth já pareados. */
    fun pairedDevices(): List<Pair<String, String>> = try {
        val adapter = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        adapter?.bondedDevices?.map { (it.name ?: "Sem nome") to it.address } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    fun stop() {
        job?.cancel()
        job = null
        try { socket?.close() } catch (_: Exception) {}
        socket = null
        _state.value = ObdState()
    }

    /** Conecta (e reconecta sozinho a cada 5 s se cair). */
    fun start(address: String) {
        stop()
        job = scope.launch {
            while (isActive) {
                try {
                    _state.update { it.copy(connected = false, status = "Conectando…") }
                    val adapter = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
                        ?: throw IllegalStateException("Sem Bluetooth")
                    adapter.cancelDiscovery()
                    val s = adapter.getRemoteDevice(address).createRfcommSocketToServiceRecord(spp)
                    s.connect()
                    socket = s
                    for (c in listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0")) {
                        raw(c)
                        if (c == "ATZ") delay(800)
                    }
                    _state.update { it.copy(connected = true, status = "Conectado") }
                    poll()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { ObdState(status = "Sem conexão – tentando de novo…") }
                } finally {
                    try { socket?.close() } catch (_: Exception) {}
                    socket = null
                }
                delay(5000)
            }
        }
    }

    private suspend fun poll() {
        var n = 0
        var loops = 0
        var cnt = 0
        var t0 = System.currentTimeMillis()
        var hz = 0f
        val slow = listOf(
            "0105", "015C", "012F", "0142", "0104", "0111", "010F",
            "010B", "010E", "0110", "0106", "0107", "0101"
        )
        val fails = HashMap<String, Int>()
        while (currentCoroutineContext().isActive) {
            val rpmB = bytes(q("010C"), "010C")
            val spdB = bytes(q("010D"), "010D")

            if (loops++ % 300 == 0) fails.clear()
            val active = slow.filter { (fails[it] ?: 0) < 3 }
            var pid: String? = null
            var b: List<Int>? = null
            if (active.isNotEmpty()) {
                val p = active[n++ % active.size]
                pid = p
                b = bytes(q(p), p)
                if (b == null) fails[p] = (fails[p] ?: 0) + 1 else fails[p] = 0
            }

            cnt++
            val now = System.currentTimeMillis()
            if (now - t0 >= 1000) {
                hz = cnt * 1000f / (now - t0)
                cnt = 0
                t0 = now
            }

            val rpm = if (rpmB != null && rpmB.size >= 2) (rpmB[0] * 256 + rpmB[1]) / 4 else null
            val spd = spdB?.firstOrNull()
            val pidNow = pid
            val bb = b

            _state.update { s ->
                var x = s.copy(
                    rpm = rpm ?: s.rpm,
                    speed = spd ?: s.speed,
                    hz = hz,
                    updated = now,
                    status = if (rpm == null && spd == null) "Adaptador ok – ECU sem resposta (ligue a ignição)" else "Conectado"
                )
                if (pidNow != null && bb != null && bb.isNotEmpty()) {
                    x = when (pidNow) {
                        "0105" -> x.copy(coolant = bb[0] - 40)
                        "015C" -> x.copy(oil = bb[0] - 40)
                        "012F" -> x.copy(fuel = bb[0] * 100f / 255f)
                        "0142" -> if (bb.size >= 2) x.copy(volt = (bb[0] * 256 + bb[1]) / 1000f) else x
                        "0104" -> x.copy(load = (bb[0] * 100f / 255f).toInt())
                        "0111" -> x.copy(throttle = (bb[0] * 100f / 255f).toInt())
                        "010F" -> x.copy(intake = bb[0] - 40)
                        "010B" -> x.copy(map = bb[0])
                        "010E" -> x.copy(advance = bb[0] / 2f - 64f)
                        "0110" -> if (bb.size >= 2) x.copy(maf = (bb[0] * 256 + bb[1]) / 100f) else x
                        "0106" -> x.copy(stft = (bb[0] - 128) * 100f / 128f)
                        "0107" -> x.copy(ltft = (bb[0] - 128) * 100f / 128f)
                        "0101" -> x.copy(mil = (bb[0] and 0x80) != 0)
                        else -> x
                    }
                }
                x
            }
            delay(30)
        }
    }

    // ---------- diagnóstico ----------

    /** Lê só os códigos confirmados (modo 03). */
    suspend fun readDtcs() {
        if (_state.value.demo) {
            _state.update { it.copy(dtcs = listOf("P0301", "P0420", "P0171")) }
            return
        }
        if (socket == null) return
        val codes = try { parseDtcs(q("03"), "43") } catch (e: Exception) { null }
        if (codes == null) _state.update { it.copy(status = "Falha ao ler códigos") }
        else _state.update { it.copy(dtcs = codes) }
    }

    /** Lê confirmados (03), pendentes (07), permanentes (0A) e a luz de injeção (0101). */
    suspend fun scanAll() {
        if (_state.value.demo) {
            _state.update {
                it.copy(
                    dtcs = listOf("P0420"), pending = listOf("P0301"),
                    permanent = emptyList(), mil = true
                )
            }
            return
        }
        if (socket == null) {
            _state.update { it.copy(status = "Conecte o adaptador antes de ler as falhas") }
            return
        }
        try {
            val c = parseDtcs(q("03"), "43")
            val p = parseDtcs(q("07"), "47")
            val r = parseDtcs(q("0A"), "4A")
            val m = bytes(q("0101"), "0101")
            val mil = m?.firstOrNull()?.let { (it and 0x80) != 0 }
            _state.update {
                it.copy(
                    dtcs = c ?: emptyList(),
                    pending = p ?: emptyList(),
                    permanent = r ?: emptyList(),
                    mil = mil ?: it.mil
                )
            }
        } catch (e: Exception) {
            _state.update { it.copy(status = "Falha ao ler códigos") }
        }
    }

    suspend fun clearDtcs() {
        if (_state.value.demo) {
            _state.update { it.copy(dtcs = emptyList(), pending = emptyList(), mil = false) }
            return
        }
        if (socket == null) return
        try { q("04") } catch (_: Exception) {}
        _state.update { it.copy(dtcs = emptyList(), pending = emptyList()) }
    }

    /** Junta só os bytes úteis da resposta, ignorando índices de quadro CAN ("0:") e linhas de tamanho. */
    private fun hexPayload(resp: String): String {
        val sb = StringBuilder()
        for (rawLine in resp.uppercase().split('\n')) {
            var line = rawLine.trim()
            if (line.isEmpty() || line.contains("SEARCHING") || line.contains("BUS") || line.contains("STOPPED")) continue
            line = line.replace(Regex("^[0-9A-F]:"), "").replace(" ", "")
            if (Regex("^[0-9A-F]{3}$").matches(line)) continue
            sb.append(line.filter { it in '0'..'9' || it in 'A'..'F' })
        }
        return sb.toString()
    }

    private fun parseDtcs(resp: String, header: String): List<String>? {
        val up = resp.uppercase()
        if (up.contains("NO DATA")) return emptyList()
        if (up.contains("UNABLE") || up.contains("ERROR") || up.contains("?")) return null
        val clean = hexPayload(resp)
        val i = clean.indexOf(header)
        if (i < 0) return null
        var list = clean.substring(i + header.length).chunked(2).filter { it.length == 2 }
        if (list.size % 2 == 1) list = list.drop(1) // byte de contagem (CAN)
        return list.chunked(2).filter { it.size == 2 }.mapNotNull { pair ->
            val a = pair[0].toInt(16)
            val b = pair[1].toInt(16)
            if (a == 0 && b == 0) null
            else {
                val type = "PCBU"[a shr 6]
                val d1 = (a shr 4) and 3
                val d2 = (a and 0xF).toString(16).uppercase()
                val low = b.toString(16).uppercase().padStart(2, '0')
                "$type$d1$d2$low"
            }
        }
    }

    // ---------- baixo nível ----------

    private suspend fun q(cmd: String): String = lock.withLock { withContext(Dispatchers.IO) { raw(cmd) } }

    private fun raw(cmd: String): String {
        val s = socket ?: throw IOException("sem socket")
        val out = s.outputStream
        val inp = s.inputStream
        out.write((cmd + "\r").toByteArray())
        out.flush()
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + 4000
        while (System.currentTimeMillis() < deadline) {
            if (inp.available() > 0) {
                val c = inp.read()
                if (c < 0) throw IOException("fim do fluxo")
                if (c.toChar() == '>') break
                sb.append(c.toChar())
            } else {
                Thread.sleep(5)
            }
        }
        return sb.toString().replace("\r", "\n").lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    private fun bytes(resp: String, pid: String): List<Int>? {
        val clean = resp.replace(" ", "").replace("\n", "").uppercase()
        val header = "41" + pid.substring(2)
        val i = clean.indexOf(header)
        if (i < 0) return null
        return clean.substring(i + header.length).chunked(2)
            .filter { it.length == 2 }
            .mapNotNull { it.toIntOrNull(16) }
    }

    // ---------- modo demonstração ----------

    fun startDemo() {
        stop()
        job = scope.launch {
            val ratios = listOf(120f, 68f, 46f, 35f, 28f)
            var t = 0.0
            while (isActive) {
                t += 0.1
                val speed = max(0, (58 + 57 * sin(t * 0.3)).toInt())
                val gear = when {
                    speed < 18 -> 0
                    speed < 35 -> 1
                    speed < 55 -> 2
                    speed < 80 -> 3
                    else -> 4
                }
                val rpm = max(850, (speed * ratios[gear]).toInt() + (40 * sin(t * 3)).toInt())
                val load = (35 + 25 * sin(t * 0.5)).toInt()
                _state.update {
                    it.copy(
                        connected = true, demo = true, status = "Modo demonstração",
                        rpm = rpm, speed = speed,
                        coolant = (88 + 4 * sin(t * 0.2)).toInt(),
                        oil = (95 + 3 * sin(t * 0.15)).toInt(),
                        intake = (32 + 2 * sin(t * 0.1)).toInt(),
                        fuel = 62f,
                        volt = (13.9 + 0.2 * sin(t)).toFloat(),
                        load = load,
                        throttle = (20 + 15 * sin(t * 0.5)).toInt(),
                        map = (28 + load * 0.9).toInt(),
                        advance = (14 + 8 * sin(t * 0.5)).toFloat(),
                        stft = (2 * sin(t * 0.7)).toFloat(),
                        ltft = 1.5f,
                        mil = it.mil ?: false,
                        hz = 10f,
                        updated = System.currentTimeMillis()
                    )
                }
                delay(100)
            }
        }
    }
}
