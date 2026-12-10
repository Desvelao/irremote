package app.ir_remote

import android.app.Application
import app.ir_remote.widget.ShortcutSync
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {
    @Inject lateinit var shortcutSync: ShortcutSync

    override fun onCreate() {
        super.onCreate()
        shortcutSync.start()
    }
}
