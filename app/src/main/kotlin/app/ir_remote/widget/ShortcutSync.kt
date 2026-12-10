package app.ir_remote.widget

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import app.ir_remote.R
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.DeviceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps launcher shortcuts (long-press the app icon: scenes and remotes) and the favorites widget in step with the
 * database. Started once from [app.ir_remote.App].
 */
@Singleton
class ShortcutSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val advanced: AdvancedRepository,
    private val devices: DeviceRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            combine(advanced.observeScenes(), devices.observeDevices(), advanced.observeFavorites()) { scenes, devs, _ ->
                publish(scenes.map { it.id to it.name }, devs.map { it.id to it.name })
                FavoritesWidget.refresh(context)
            }.collect {}
        }
    }

    private fun publish(scenes: List<Pair<String, String>>, devices: List<Pair<String, String>>) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val icon = Icon.createWithResource(context, R.mipmap.ic_launcher)
        val list = scenes.take(2).map { (id, name) ->
            ShortcutInfo.Builder(context, "scene_$id").setShortLabel(name).setIcon(icon)
                .setIntent(Intent(context, ShortcutActivity::class.java).setAction(ACTION_RUN_SCENE).putExtra(EXTRA_ID, id)).build()
        } + devices.take(2).map { (id, name) ->
            ShortcutInfo.Builder(context, "remote_$id").setShortLabel(name).setIcon(icon)
                .setIntent(remoteShortcutIntent(context, id)).build()
        }
        try { manager.dynamicShortcuts = list } catch (e: IllegalStateException) { /* rate limited: try again on the next change */ }
    }
}
