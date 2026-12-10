package app.ir_remote.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import app.ir_remote.R
import app.ir_remote.ui.components.AppIcons

/** The five main destinations of the app (PLAN.md section 5). */
enum class Destination(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.nav_home, Icons.Filled.Home),
    Remotes("remotes", R.string.nav_remotes, AppIcons.Remote),
    Scenes("scenes", R.string.nav_scenes, AppIcons.Scenes),
    Favorites("favorites", R.string.nav_favorites, Icons.Filled.Star),
    Settings("settings", R.string.nav_settings, Icons.Filled.Settings),
}
