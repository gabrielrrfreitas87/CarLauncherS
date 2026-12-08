package com.gabriel.carlauncher

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val label: String, val icon: ImageVector) {
    INICIO("Início", Icons.Filled.Home),
    VEICULO("Veículo", Icons.Filled.DirectionsCar),
    NAV("Navegação", Icons.Filled.Navigation),
    MIDIA("Mídia", Icons.Filled.MusicNote),
    SOM("Som", Icons.Filled.Equalizer),
    OBD("OBD2", Icons.Filled.Speed),
    AJUSTES("Ajustes", Icons.Filled.Settings)
}
