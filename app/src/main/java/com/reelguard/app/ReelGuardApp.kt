package com.reelguard.app

import android.app.Application
import com.reelguard.app.core.security.PinManager
import com.reelguard.app.data.db.ReelGuardDatabase
import com.reelguard.app.data.prefs.PreferencesRepository
import com.reelguard.app.data.repository.ReelGuardRepository
import com.reelguard.app.data.usage.UsageStatsRepository
import com.reelguard.app.service.DailyReportWorker
import com.reelguard.app.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    val database = ReelGuardDatabase.getInstance(app)
    val prefs = PreferencesRepository(app)
    val pinManager = PinManager(prefs)
    val usageStats = UsageStatsRepository(app)
    val repository = ReelGuardRepository(
        context = app,
        dao = database.dao(),
        prefs = prefs,
        usageStats = usageStats
    )
}

class ReelGuardApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        appScope.launch {
            container.repository.ensureSeeded()
            val p = container.prefs.current()
            DailyReportWorker.schedule(this@ReelGuardApp, p.dailySummaryHour, p.dailySummaryMinute)
        }
    }
}
