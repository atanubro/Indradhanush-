package com.example

import android.app.Application
import com.example.data.backup.LayoutBackupWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class NovaSphereApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Defer WorkManager database initialization off the main thread so startup frames render immediately
        appScope.launch {
            runCatching { LayoutBackupWorker.schedule(applicationContext) }
        }
    }
}
