package com.example.data.backup

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.NovaSphereDatabase
import com.example.data.local.SettingsDataStore
import java.util.concurrent.TimeUnit

/**
 * Lightweight periodic background worker using WorkManager to maintain
 * an up-to-date local recovery snapshot of the user's NovaSphere layout and settings.
 */
class LayoutBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsStore = SettingsDataStore(applicationContext)
        val settings = settingsStore.getSettingsOnce()
        if (!settings.autoBackupEnabled) return Result.success()

        val db = Room.databaseBuilder(
            applicationContext,
            NovaSphereDatabase::class.java,
            "novasphere_launcher.db"
        ).build()

        return try {
            val backupManager = BackupManager(applicationContext, db.launcherDao(), settingsStore)
            backupManager.writeAutoBackupSnapshot()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            db.close()
        }
    }

    companion object {
        private const val WORK_NAME = "novasphere_periodic_layout_backup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<LayoutBackupWorker>(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
