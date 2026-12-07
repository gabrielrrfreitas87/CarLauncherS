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
    /** null = ainda não lido */
    val dtcs: List<String>? = null,
    val demo: Boolean = false
)

/**
 * Conexão com adaptador ELM327 via Bluetooth clássico (SPP/RFCOMM).
 * Lê PIDs padrão OBD-II (modo 01) e códigos de falha (modo 03 / 04).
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
        val slow = listOf("0105", "015C", "012F", "0142", "0104", "0111", "010F")
        while (currentCoroutineContext().isActive) {
            val rpmB = bytes(q("010C"), "010C")
            val spdB = bytes(q("010D"), "010D")
            val pid = slow[n++ % slow.size]
            val b = bytes(q(pid), pid)

            val rpm = if (rpmB != null && rpmB.size >= 2) (rpmB[0] * 256 + rpmB[1]) / 4 else null
            val spd = spdB?.firstOrNull()

            _state.update { s ->
                var x = s.copy(
                    rpm = rpm ?: s.rpm,
                    speed = spd ?: s.speed,
                    status = if (rpm == null && spd == null) "Adaptador ok – ECU sem resposta (ligue a ignição)" else "Conectado"
                )
                if (b != null && b.isNotEmpty()) {
                    x = when (pid) {
                        "0105" -> x.copy(coolant = b[0] - 40)
                        "015C" -> x.copy(oil = b[0] - 40)
                        "012F" -> x.copy(fuel = b[0] * 100f / 255f)
                        "0142" -> if (b.size >= 2) x.copy(volt = (b[0] * 256 + b[1]) / 1000f) else x
                        "0104" -> x.copy(load = (b[0] * 100f / 255f).toInt())
                        "0111" -> x.copy(throttle = (b[0] * 100f / 255f).toInt())
                        "010F" -> x.copy(intake = b[0] - 40)
                        else -> x
                    }
                }
                x
            }
            delay(30)
        }
    }

    // ---------- diagnóstico ----------

    suspend fun readDtcs() {
        if (_state.value.demo) {
            _state.update { it.copy(dtcs = listOf("P0301", "P0420", "P0171")) }
            return
        }
        if (socket == null) return
        val resp = q("03")
        val codes = parseDtcs(resp)
        if (codes == null) _state.update { it.copy(status = "Falha ao ler códigos") }
        else _state.update { it.copy(dtcs = codes) }
    }

    suspend fun clearDtcs() {
        if (_state.value.demo) {
            _state.update { it.copy(dtcs = emptyList()) }
            return
        }
        if (socket == null) return
        q("04")
        _state.update { it.copy(dtcs = emptyList()) }
    }

    private fun parseDtcs(resp: String): List<String>? {
        val up = resp.uppercase()
        if (up.contains("NO DATA")) return emptyList()
        if (up.contains("UNABLE") || up.contains("ERROR") || up.contains("?")) return null
        val clean = up.replace("SEARCHING...", "").filter { it in '0'..'9' || it in 'A'..'F' }
        val i = clean.indexOf("43")
        if (i < 0) return null
        var bytes = clean.substring(i + 2).chunked(2).filter { it.length == 2 }
        if (bytes.size % 2 == 1) bytes = bytes.drop(1) // byte de contagem (CAN)
        return bytes.chunked(2).filter { it.size == 2 }.mapNotNull { pair ->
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
        return sb.toString().replace('\r', ' ').replace('\n', ' ').trim()
    }

    private fun bytes(resp: String, pid: String): List<Int>? {
        val clean = resp.replace(" ", "").uppercase()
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
                _state.update {
                    it.copy(
                        connected = true, demo = true, status = "Modo demonstração",
                        rpm = rpm, speed = speed,
                        coolant = (88 + 4 * sin(t * 0.2)).toInt(),
                        oil = (95 + 3 * sin(t * 0.15)).toInt(),
                        intake = (32 + 2 * sin(t * 0.1)).toInt(),
                        fuel = 62f,
                        volt = (13.9 + 0.2 * sin(t)).toFloat(),
                        load = (35 + 25 * sin(t * 0.5)).toInt(),
                        throttle = (20 + 15 * sin(t * 0.5)).toInt()
                    )
                }
                delay(100)
            }
        }
    }
}
