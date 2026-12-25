package io.github.woxakv.koreadercompanion.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.woxakv.koreadercompanion.app.widget.WidgetLiveRefresh
import javax.inject.Inject

@HiltAndroidApp
class KoreaderCompanionApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var widgetLiveRefresh: WidgetLiveRefresh

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        widgetLiveRefresh.start(this)
    }
}
