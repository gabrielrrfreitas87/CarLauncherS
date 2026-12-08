package com.gabriel.carlauncher.ui

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.R

/** Boot obrigatório: a tela principal só é liberada após o evento de conclusão do vídeo. */
@Composable
fun SplashScreen(vm: MainVM) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(Uri.parse("android.resource://${ctx.packageName}/${R.raw.banguela_boot}"))
                    setOnPreparedListener { player ->
                        player.isLooping = false
                        player.setVolume(1f, 1f)
                        start()
                    }
                    setOnCompletionListener {
                        vm.splashShowing = false
                    }
                    setOnErrorListener { _, _, _ ->
                        // Fallback para não deixar o launcher bloqueado se o codec falhar.
                        vm.splashShowing = false
                        true
                    }
                }
            },
            onRelease = { it.stopPlayback() }
        )
    }
}
