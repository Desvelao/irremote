package app.ir_remote.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.ir_remote.ui.components.ScreenTitle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import app.ir_remote.ui.designer.DesignerScreen
import app.ir_remote.ui.devicesetup.DeviceSetupScreen
import app.ir_remote.ui.favorites.FavoritesScreen
import app.ir_remote.ui.scenes.SceneEditScreen
import app.ir_remote.ui.scenes.ScenesScreen
import app.ir_remote.widget.DEEP_LINK_SCHEME
import app.ir_remote.ui.developer.DeveloperScreen
import app.ir_remote.ui.hardware.HardwareScreen
import app.ir_remote.ui.home.HomeScreen
import app.ir_remote.ui.learn.LearnScreen
import app.ir_remote.ui.remotes.RemoteScreen
import app.ir_remote.ui.remotes.RemotesScreen
import app.ir_remote.ui.settings.SettingsScreen

/** Root of the UI: the five-destination bar and the NavHost. Screens are placeholders until their phases. */
@Composable
fun AppRoot(modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Destination.entries.forEach { d ->
                    NavigationBarItem(
                        selected = current?.destination?.route == d.route,
                        onClick = {
                            nav.navigate(d.route) {
                                popUpTo(Destination.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(d.icon, contentDescription = null) },
                        label = { Text(stringResource(d.label)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Destination.Home.route, modifier = Modifier.padding(padding)) {
            Destination.entries.forEach { d ->
                composable(d.route) {
                    when (d) {
                        Destination.Home -> HomeScreen(onOpenRemote = { nav.navigate("remotes/$it") }, onAddRemote = { nav.navigate(SETUP_ROUTE) })
                        Destination.Remotes -> RemotesScreen(
                            onOpen = { nav.navigate("remotes/$it") },
                            onAdd = { nav.navigate(SETUP_ROUTE) },
                        )
                        Destination.Scenes -> ScenesScreen(onEdit = { nav.navigate("scenes/$it") })
                        Destination.Favorites -> FavoritesScreen(onOpenRemote = { nav.navigate("remotes/$it") })
                        Destination.Settings -> SettingsScreen(onOpenDeveloper = { nav.navigate(DEVELOPER_ROUTE) }, onOpenHardware = { nav.navigate(HARDWARE_ROUTE) })
                        else -> PlaceholderScreen(stringResource(d.label))
                    }
                }
            }
            composable(DEVELOPER_ROUTE) { DeveloperScreen() }
            composable(HARDWARE_ROUTE) { HardwareScreen() }
            composable(SETUP_ROUTE) {
                DeviceSetupScreen(
                    onSaved = { id ->
                        nav.navigate("remotes/$id") { popUpTo(Destination.Remotes.route) }
                    },
                    onExit = { nav.popBackStack() },
                )
            }
            composable(
                "remotes/{deviceId}",
                arguments = listOf(navArgument("deviceId") { type = NavType.StringType }),
                deepLinks = listOf(navDeepLink { uriPattern = "$DEEP_LINK_SCHEME://remote/{deviceId}" }),
            ) {
                RemoteScreen(onLearn = { id -> nav.navigate("remotes/$id/learn") }, onDesign = { id -> nav.navigate("remotes/$id/design") })
            }
            composable("remotes/{deviceId}/design", arguments = listOf(navArgument("deviceId") { type = NavType.StringType })) {
                DesignerScreen(onOpenRemote = { id -> nav.navigate("remotes/$id") { popUpTo(Destination.Remotes.route) } })
            }
            composable("scenes/{sceneId}", arguments = listOf(navArgument("sceneId") { type = NavType.StringType })) {
                SceneEditScreen(onDone = { nav.popBackStack() })
            }
            composable("remotes/{deviceId}/learn", arguments = listOf(navArgument("deviceId") { type = NavType.StringType })) {
                LearnScreen(onDone = { nav.popBackStack() })
            }
        }
    }
}

private const val SETUP_ROUTE = "remotes/setup"
private const val DEVELOPER_ROUTE = "settings/developer"
private const val HARDWARE_ROUTE = "settings/hardware"

@Composable
private fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ScreenTitle(title)
    }
}
