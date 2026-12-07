package com.gabriel.carlauncher.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/** Serviço vazio: só existe para o Android liberar o acesso às sessões de mídia. */
class MediaListener : NotificationListenerService()

data class MediaInfo(
    val permission: Boolean = true,
    val hasSession: Boolean = false,
    val title: String = "Sem mídia",
    val artist: String = "",
    val source: String = "Mídia do celular",
    val art: Bitmap? = null,
    val playing: Boolean = false,
    val progress: Float = 0f
)

class MediaRepo(private val ctx: Context) {

    @Volatile private var controller: MediaController? = null

    fun flow(): Flow<MediaInfo> = flow {
        while (true) {
            emit(read())
            delay(1000)
        }
    }.flowOn(Dispatchers.Default)

    private fun read(): MediaInfo {
        return try {
            val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val list = msm.getActiveSessions(ComponentName(ctx, MediaListener::class.java))
            val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: list.firstOrNull()
            controller = c
            if (c == null) return MediaInfo()

            val md = c.metadata
            val ps = c.playbackState
            val playing = ps?.state == PlaybackState.STATE_PLAYING
            val dur = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            var pos = ps?.position ?: 0L
            if (playing && ps != null) {
                pos += ((SystemClock.elapsedRealtime() - ps.lastPositionUpdateTime) * ps.playbackSpeed).toLong()
            }
            val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            val label = try {
                val pm = ctx.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0)).toString()
            } catch (e: Exception) {
                c.packageName
            }
            MediaInfo(
                permission = true,
                hasSession = true,
                title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Sem título",
                artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: "",
                source = label,
                art = art,
                playing = playing,
                progress = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            )
        } catch (e: SecurityException) {
            MediaInfo(permission = false)
        } catch (e: Exception) {
            MediaInfo()
        }
    }

    fun playPause() {
        val c = controller
        if (c == null) {
            key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        } else if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun next() {
        val c = controller
        if (c == null) key(KeyEvent.KEYCODE_MEDIA_NEXT) else c.transportControls.skipToNext()
    }

    fun prev() {
        val c = controller
        if (c == null) key(KeyEvent.KEYCODE_MEDIA_PREVIOUS) else c.transportControls.skipToPrevious()
    }

    private fun key(code: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
