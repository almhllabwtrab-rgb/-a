package com.lawfirm.manager

import android.app.Application
import com.lawfirm.manager.data.AppDatabase
import com.lawfirm.manager.data.CaseRepository
import com.lawfirm.manager.util.AppPrefs

class AppContainer(private val app: Application) {
    val prefs by lazy { AppPrefs(app) }
    val repo: CaseRepository get() = CaseRepository(AppDatabase.get(app))
}

class LawFirmApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
