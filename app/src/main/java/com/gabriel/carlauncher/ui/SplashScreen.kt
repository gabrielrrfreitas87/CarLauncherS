package com.gabriel.carlauncher.ui

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.gabriel.carlauncher.MainVM
import com.gabriel.carlauncher.R

/** Reproduz o vídeo de boot uma única vez e libera a tela inicial ao terminar. */
@Composable
fun SplashScreen(vm: MainVM) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { vm.splashShowing = false }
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
                        vm.splashShowing = false
                        true
                    }
                    setOnClickListener {
                        stopPlayback()
                        vm.splashShowing = false
                    }
                }
            },
            onRelease = { it.stopPlayback() }
        )
    }
}
