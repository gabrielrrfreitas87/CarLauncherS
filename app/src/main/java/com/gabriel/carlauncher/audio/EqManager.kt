package com.gabriel.carlauncher.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqState(
    val supported: Boolean = false,
    val status: String = "Equalizador não iniciado",
    val enabled: Boolean = true,
    val freqs: List<Int> = emptyList(),   // Hz
    val levels: List<Int> = emptyList(),  // milibéis (100 = 1 dB)
    val minLevel: Int = -1500,
    val maxLevel: Int = 1500,
    val presets: List<String> = emptyList(),
    val preset: String = "",              // "" = personalizado
    val bass: Int = 0,                    // 0..1000
    val bassOk: Boolean = false,
    val loud: Int = 0,                    // 0..1000 mB
    val loudOk: Boolean = false
)

/**
 * Equalizador global: aplica Equalizer + BassBoost + LoudnessEnhancer na sessão de áudio 0
 * (mixagem de saída). Em muitas centrais Android isso afeta todos os apps; em alguns
 * aparelhos o sistema recusa — nesse caso o status avisa.
 */
class EqManager(private val ctx: Context) {

    private val sp = ctx.getSharedPreferences("eq", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    private var eq: Equalizer? = null
    private var bb: BassBoost? = null
    private var le: LoudnessEnhancer? = null

    fun start() {
        release()
        var err = ""
        try {
            eq = Equalizer(0, 0)
        } catch (e: Exception) {
            err = e.message ?: e.javaClass.simpleName
        }
        try {
            val b = BassBoost(0, 0)
            if (b.strengthSupported) bb = b else b.release()
        } catch (_: Exception) {
        }
        try {
            le = LoudnessEnhancer(0)
        } catch (_: Exception) {
        }

        val e = eq
        if (e == null) {
            _state.value = EqState(
                supported = false,
                status = "Este aparelho não aceitou o equalizador global ($err). Use o EQ do sistema."
            )
            return
        }

        try {
            val n = e.numberOfBands.toInt()
            val range = e.bandLevelRange
            val lo = range[0].toInt()
            val hi = range[1].toInt()
            val saved = sp.getString("levels", null)?.split(",")?.mapNotNull { it.toIntOrNull() }
            if (saved != null && saved.size == n) {
                for (i in 0 until n) e.setBandLevel(i.toShort(), saved[i].coerceIn(lo, hi).toShort())
            }
            e.setEnabled(sp.getBoolean("on", true))

            val bass = sp.getInt("bass", 0).coerceIn(0, 1000)
            bb?.setStrength(bass.toShort())
            bb?.setEnabled(bass > 0)

            val loud = sp.getInt("loud", 0).coerceIn(0, 1000)
            le?.setTargetGain(loud)
            le?.setEnabled(loud > 0)
        } catch (ex: Exception) {
            _state.value = EqState(supported = false, status = "Falha ao aplicar o equalizador: ${ex.message}")
            return
        }
        publish(sp.getString("preset", "") ?: "")
    }

    private fun publish(preset: String) {
        val e = eq ?: return
        try {
            val n = e.numberOfBands.toInt()
            val range = e.bandLevelRange
            val names = ArrayList<String>()
            for (i in 0 until e.numberOfPresets.toInt()) names.add(e.getPresetName(i.toShort()))
            names.add("Banguela")
            names.add("Plano")
            _state.value = EqState(
                supported = true,
                status = if (e.enabled) "Ativo (sessão global de áudio)" else "Desligado",
                enabled = e.enabled,
                freqs = (0 until n).map { e.getCenterFreq(it.toShort()) / 1000 },
                levels = (0 until n).map { e.getBandLevel(it.toShort()).toInt() },
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt(),
                presets = names,
                preset = preset,
                bass = sp.getInt("bass", 0),
                bassOk = bb != null,
                loud = sp.getInt("loud", 0),
                loudOk = le != null
            )
        } catch (ex: Exception) {
            _state.value = EqState(supported = false, status = "Erro ao ler o equalizador: ${ex.message}")
        }
    }

    private fun save(preset: String) {
        val s = _state.value
        sp.edit()
            .putString("levels", s.levels.joinToString(","))
            .putBoolean("on", s.enabled)
            .putString("preset", preset)
            .apply()
    }

    fun setOn(on: Boolean) {
        val e = eq ?: return
        try { e.setEnabled(on) } catch (_: Exception) {}
        sp.edit().putBoolean("on", on).apply()
        publish(_state.value.preset)
    }

    fun setBand(i: Int, level: Int) {
        val e = eq ?: return
        val s = _state.value
        try {
            e.setBandLevel(i.toShort(), level.coerceIn(s.minLevel, s.maxLevel).toShort())
        } catch (_: Exception) {}
        publish("")
        save("")
    }

    fun usePreset(name: String) {
        val e = eq ?: return
        val s = _state.value
        try {
            when (name) {
                "Plano" -> for (i in s.levels.indices) e.setBandLevel(i.toShort(), 0)
                "Banguela" -> {
                    // graves fortes, subgrave contido, médios claros e agudos suavizados
                    for (i in s.levels.indices) {
                        val f = s.freqs.getOrElse(i) { 1000 }
                        val g = when {
                            f < 40 -> -900
                            f < 80 -> 200
                            f < 200 -> 400
                            f < 500 -> 100
                            f < 3000 -> 0
                            f < 6000 -> -300
                            else -> -600
                        }
                        e.setBandLevel(i.toShort(), g.coerceIn(s.minLevel, s.maxLevel).toShort())
                    }
                    if (bb != null) setBassInternal(500)
                }
                else -> {
                    val idx = s.presets.indexOf(name)
                    if (idx >= 0) e.usePreset(idx.toShort())
                }
            }
        } catch (_: Exception) {}
        publish(name)
        save(name)
    }

    private fun setBassInternal(v: Int) {
        val b = bb ?: return
        try {
            b.setStrength(v.coerceIn(0, 1000).toShort())
            b.setEnabled(v > 0)
        } catch (_: Exception) {}
        sp.edit().putInt("bass", v.coerceIn(0, 1000)).apply()
    }

    fun setBass(v: Int) {
        setBassInternal(v)
        publish(_state.value.preset)
    }

    fun setLoud(v: Int) {
        val l = le ?: return
        try {
            l.setTargetGain(v.coerceIn(0, 1000))
            l.setEnabled(v > 0)
        } catch (_: Exception) {}
        sp.edit().putInt("loud", v.coerceIn(0, 1000)).apply()
        publish(_state.value.preset)
    }

    fun release() {
        try { eq?.release() } catch (_: Exception) {}
        try { bb?.release() } catch (_: Exception) {}
        try { le?.release() } catch (_: Exception) {}
        eq = null
        bb = null
        le = null
    }
}
