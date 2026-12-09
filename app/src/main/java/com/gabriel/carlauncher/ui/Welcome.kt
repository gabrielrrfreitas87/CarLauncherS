package com.gabriel.carlauncher.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Voz de boas-vindas. Se o usuário escolheu um arquivo de áudio, toca ele;
 * senão fala a frase com a voz (TextToSpeech) do Android em português.
 */
object Welcome {
    private var tts: TextToSpeech? = null
    private var mp: MediaPlayer? = null

    fun speak(ctx: Context, text: String, audioUri: String?) {
        stop()
        val app = ctx.applicationContext
        if (audioUri != null && playFile(app, audioUri)) return
        if (audioUri == null && playAsset(app)) return
        if (text.isBlank()) return

        tts = TextToSpeech(app) { status ->
            val e = tts ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                release()
                return@TextToSpeech
            }
            val r = e.setLanguage(Locale("pt", "BR"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                e.setLanguage(Locale.getDefault())
            }
            e.setSpeechRate(0.92f)
            e.setPitch(0.85f)
            e.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { release() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { release() }
            })
            e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "welcome")
        }
    }

    private fun playFile(app: Context, uri: String): Boolean = try {
        val p = MediaPlayer()
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        p.setDataSource(app, Uri.parse(uri))
        p.setOnCompletionListener {
            it.release()
            if (mp === it) mp = null
        }
        p.prepare()
        p.start()
        mp = p
        true
    } catch (e: Exception) {
        false
    }

    private fun playAsset(app: Context): Boolean = try {
        val p = MediaPlayer()
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        app.assets.openFd("welcome.mp3").use { fd ->
            p.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
        }
        p.setOnCompletionListener {
            it.release()
            if (mp === it) mp = null
        }
        p.prepare()
        p.start()
        mp = p
        true
    } catch (e: Exception) {
        false
    }

    private fun release() {
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
    }

    /** true enquanto a voz (áudio ou TTS) ainda está tocando. */
    fun busy(): Boolean = try {
        (mp?.isPlaying == true) || (tts?.isSpeaking == true)
    } catch (_: Exception) {
        false
    }

    fun stop() {
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        try { tts?.stop() } catch (_: Exception) {}
        release()
    }
}
