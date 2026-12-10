package app.ir_remote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.os.Bundle
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import app.ir_remote.MainActivity
import app.ir_remote.R
import app.ir_remote.core.advanced.Favorite
import app.ir_remote.core.advanced.FavoriteKind
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.MacroExecutor
import app.ir_remote.ui.remotes.commandLabel
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun advanced(): AdvancedRepository
    fun executor(): MacroExecutor
}

private fun entry(context: Context) = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

const val ACTION_SEND_FAVORITE = "app.ir_remote.action.SEND_FAVORITE"
const val ACTION_RUN_SCENE = "app.ir_remote.action.RUN_SCENE"
const val EXTRA_ID = "id"
const val DEEP_LINK_SCHEME = "ir-remote"

/**
 * Home-screen widget with up to four favorite commands or scenes. A command is sent from a broadcast receiver
 * (short work, finished within the system's limit); a scene can take a long time, so it opens [ShortcutActivity],
 * which runs it in the foreground.
 */
class FavoritesWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        widgetScope.launch {
            try { render(context, manager, ids) } finally { pending.finish() }
        }
    }

    companion object {
        private val slots = listOf(R.id.widget_slot0, R.id.widget_slot1, R.id.widget_slot2, R.id.widget_slot3)

        /** Redraws all placed widgets. Safe to call when none exist. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FavoritesWidget::class.java))
            if (ids.isEmpty()) return
            widgetScope.launch { render(context, manager, ids) }
        }

        private suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val e = entry(context)
            val favorites = e.advanced().observeFavorites().first().filter { it.kind != FavoriteKind.DEVICE }.take(slots.size)
            val catalog = e.executor().catalog()
            val scenes = e.advanced().observeScenes().first()
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_favorites)
                views.setViewVisibility(R.id.widget_empty, if (favorites.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE)
                slots.forEachIndexed { i, slot ->
                    val f = favorites.getOrNull(i)
                    if (f == null) {
                        views.setViewVisibility(slot, android.view.View.GONE)
                    } else {
                        val label = when (f.kind) {
                            FavoriteKind.SCENE -> scenes.firstOrNull { it.id == f.sceneId }?.name
                            else -> catalog.firstOrNull { it.deviceId == f.deviceId }?.let { d ->
                                val cmd = d.commands.firstOrNull { it.first == f.commandId }
                                cmd?.let { commandLabel(it.first)?.let(context::getString) ?: it.second }
                            }
                        } ?: "?"
                        views.setViewVisibility(slot, android.view.View.VISIBLE)
                        views.setTextViewText(slot, label)
                        views.setOnClickPendingIntent(slot, pendingFor(context, f, i))
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }

        private fun pendingFor(context: Context, f: Favorite, requestCode: Int): PendingIntent {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            return if (f.kind == FavoriteKind.SCENE) {
                val i = Intent(context, ShortcutActivity::class.java).setAction(ACTION_RUN_SCENE).putExtra(EXTRA_ID, f.sceneId)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                PendingIntent.getActivity(context, requestCode, i, flags)
            } else {
                val i = Intent(context, SendFavoriteReceiver::class.java).setAction(ACTION_SEND_FAVORITE).putExtra(EXTRA_ID, f.id)
                PendingIntent.getBroadcast(context, requestCode, i, flags)
            }
        }
    }
}

/** Sends one favorite command when its widget button is tapped. */
class SendFavoriteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SEND_FAVORITE) return
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        val pending = goAsync()
        widgetScope.launch {
            try {
                val e = entry(context)
                val f = e.advanced().observeFavorites().first().firstOrNull { it.id == id } ?: return@launch
                e.executor().run(listOf(MacroStep("widget", f.deviceId, f.commandId)))
            } finally {
                pending.finish()
            }
        }
    }
}

/** Invisible activity that runs a scene started from a shortcut or widget, then closes. */
@AndroidEntryPoint
class ShortcutActivity : ComponentActivity() {
    @Inject lateinit var advanced: AdvancedRepository
    @Inject lateinit var executor: MacroExecutor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sceneId = intent.getStringExtra(EXTRA_ID)
        if (intent.action != ACTION_RUN_SCENE || sceneId == null) { finish(); return }
        lifecycleScope.launch {
            advanced.getScene(sceneId)?.let { executor.run(it.steps) }
            finish()
        }
    }
}

/** Opens a remote from a dynamic shortcut (handled by MainActivity's navigation). */
fun remoteShortcutIntent(context: Context, deviceId: String): Intent =
    Intent(Intent.ACTION_VIEW, "$DEEP_LINK_SCHEME://remote/$deviceId".toUri(), context, MainActivity::class.java)
