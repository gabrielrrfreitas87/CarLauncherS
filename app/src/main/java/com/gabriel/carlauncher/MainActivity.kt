package com.gabriel.carlauncher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.gabriel.carlauncher.ui.CarApp

class MainActivity : ComponentActivity() {

    private val vm: MainVM by viewModels()

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.applyObd() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // tela cheia, barras do sistema escondidas (deslize da borda para mostrar)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val c = WindowInsetsControllerCompat(window, window.decorView)
        c.hide(WindowInsetsCompat.Type.systemBars())
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // botão HOME pressionado -> volta para a tela inicial do launcher
        addOnNewIntentListener { intent: Intent ->
            if (intent.hasCategory(Intent.CATEGORY_HOME)) {
                vm.drawerOpen = false
                vm.tab = Tab.VEICULO
            }
        }

        setContent { CarApp(vm) }
        startObd()
        vm.eq.start()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshApps()
    }

    private fun startObd() {
        val needsPerm = Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        if (needsPerm) permLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT)) else vm.applyObd()
    }
}
