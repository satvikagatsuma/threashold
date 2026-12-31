package com.threshold.gatekeeper

import android.app.Application
import com.threshold.gatekeeper.data.db.ThresholdDatabase
import com.threshold.gatekeeper.data.prefs.UserPreferencesRepository
import com.threshold.gatekeeper.data.repo.ThresholdRepository
import com.threshold.gatekeeper.engine.AntiBypassManager
import com.threshold.gatekeeper.engine.GatekeeperEngine
import com.threshold.gatekeeper.service.InstalledAppsProvider
import com.threshold.gatekeeper.service.UsageTracker

class ThresholdApp : Application() {
    lateinit var database: ThresholdDatabase
        private set
    lateinit var preferences: UserPreferencesRepository
        private set
    lateinit var repository: ThresholdRepository
        private set
    lateinit var gatekeeperEngine: GatekeeperEngine
        private set
    lateinit var antiBypassManager: AntiBypassManager
        private set
    lateinit var usageTracker: UsageTracker
        private set
    lateinit var installedAppsProvider: InstalledAppsProvider
        private set

    override fun onCreate() {
        super.onCreate()
        database = ThresholdDatabase.getInstance(this)
        preferences = UserPreferencesRepository(this)
        gatekeeperEngine = GatekeeperEngine()
        antiBypassManager = AntiBypassManager()
        usageTracker = UsageTracker(this)
        installedAppsProvider = InstalledAppsProvider(this)
        repository = ThresholdRepository(
            db = database,
            prefs = preferences,
            antiBypassManager = antiBypassManager
        )
    }
}
