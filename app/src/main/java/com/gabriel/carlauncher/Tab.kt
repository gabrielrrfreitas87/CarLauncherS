package com.gabriel.carlauncher

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.ui.graphics.vector.ImageVector

enum class Tab(val label: String, val icon: ImageVector) {
    VEICULO("Veículo", Icons.Filled.DirectionsCar),
    NAV("Navegação", Icons.Filled.Navigation),
    PAINEL("Painel", Icons.Filled.Speed),
    MIDIA("Mídia", Icons.Filled.MusicNote),
    DIAG("Diagnóstico", Icons.Filled.Build),
    AJUSTES("Ajustes", Icons.Filled.Settings)
}
