package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserHandle
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.local.AppMetaEntity
import com.example.data.local.LauncherDao
import com.example.domain.categorizer.AppCategorizer
import com.example.domain.model.AppInfo
import com.example.domain.model.ContactSearchResult
import com.example.domain.model.SettingShortcutItem
import com.example.launcher.AppIconCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: LauncherDao,
    private val iconCache: AppIconCache
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val rawInstalledApps = MutableStateFlow<List<AppInfo>>(emptyList())

    val installedAppsFlow: Flow<List<AppInfo>> = combine(
        rawInstalledApps,
        dao.observeAppMeta()
    ) { apps, metaList ->
        val metaMap = metaList.associateBy { it.componentKey }
        apps.map { app ->
            val meta = metaMap[app.componentKey]
            app.copy(
                isHidden = meta?.isHidden ?: false,
                isLocked = meta?.isLocked ?: false,
                launchCount = meta?.launchCount ?: 0,
                lastLaunchedAt = meta?.lastLaunchedAt ?: 0L
            )
        }
    }

    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            iconCache.evictPackage(packageName)
            scope.launch {
                dao.deleteHomeItemsByPackage(packageName)
                dao.deleteFolderItemsByPackage(packageName)
                refreshInstalledApps()
            }
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            scope.launch { refreshInstalledApps() }
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            iconCache.evictPackage(packageName)
            scope.launch { refreshInstalledApps() }
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            scope.launch { refreshInstalledApps() }
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            scope.launch { refreshInstalledApps() }
        }
    }

    init {
        runCatching { launcherApps?.registerCallback(packageCallback) }
        scope.launch { refreshInstalledApps() }
    }

    suspend fun refreshInstalledApps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val discovered = mutableListOf<AppInfo>()

        val activityInfos = runCatching {
            launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        if (activityInfos.isNotEmpty()) {
            for (info in activityInfos) {
                val pkg = info.componentName.packageName
                if (pkg == selfPackage) continue
                val act = info.componentName.className
                val label = info.label?.toString().orEmpty().ifBlank { pkg }
                val appInfo = info.applicationInfo
                val installTime = runCatching {
                    pm.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                discovered.add(
                    AppInfo(
                        packageName = pkg,
                        activityName = act,
                        label = label,
                        installTimeMillis = installTime,
                        categoryHint = AppCategorizer.categorize(appInfo, pkg, label)
                    )
                )
            }
        } else {
            val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(queryIntent, 0)
            for (res in resolved) {
                val pkg = res.activityInfo.packageName
                if (pkg == selfPackage) continue
                val act = res.activityInfo.name
                val label = res.loadLabel(pm).toString().ifBlank { pkg }
                val appInfo = res.activityInfo.applicationInfo
                    ?: runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
                val installTime = runCatching {
                    pm.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                discovered.add(
                    AppInfo(
                        packageName = pkg,
                        activityName = act,
                        label = label,
                        installTimeMillis = installTime,
                        categoryHint = AppCategorizer.categorize(appInfo, pkg, label)
                    )
                )
            }
        }

        rawInstalledApps.value = discovered
            .distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun recordAppLaunch(componentKey: String) = withContext(Dispatchers.IO) {
        val existing = dao.getAppMeta(componentKey)
        dao.upsertAppMeta(
            AppMetaEntity(
                componentKey = componentKey,
                isHidden = existing?.isHidden ?: false,
                isLocked = existing?.isLocked ?: false,
                launchCount = (existing?.launchCount ?: 0) + 1,
                lastLaunchedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setAppHidden(componentKey: String, hidden: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getAppMeta(componentKey)
        dao.upsertAppMeta(
            AppMetaEntity(
                componentKey = componentKey,
                isHidden = hidden,
                isLocked = existing?.isLocked ?: false,
                launchCount = existing?.launchCount ?: 0,
                lastLaunchedAt = existing?.lastLaunchedAt ?: 0L
            )
        )
    }

    suspend fun setAppLocked(componentKey: String, locked: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getAppMeta(componentKey)
        dao.upsertAppMeta(
            AppMetaEntity(
                componentKey = componentKey,
                isHidden = existing?.isHidden ?: false,
                isLocked = locked,
                launchCount = existing?.launchCount ?: 0,
                lastLaunchedAt = existing?.lastLaunchedAt ?: 0L
            )
        )
    }

    suspend fun searchContacts(query: String): List<ContactSearchResult> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext emptyList()

        val results = mutableListOf<ContactSearchResult>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val arg = "%${query.trim()}%"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                arrayOf(arg, arg),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = HashSet<String>()
                while (cursor.moveToNext() && results.size < 8) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    val num = cursor.getString(numIdx).orEmpty()
                    val dedupeKey = "$name:$num"
                    if (name.isNotBlank() && num.isNotBlank() && seen.add(dedupeKey)) {
                        results.add(
                            ContactSearchResult(
                                id = cursor.getString(idIdx),
                                name = name,
                                phoneNumber = num
                            )
                        )
                    }
                }
            }
        }
        results
    }

    fun getSettingsShortcuts(): List<SettingShortcutItem> = listOf(
        SettingShortcutItem("wifi", "Wi-Fi & Internet", "Manage wireless networks", Settings.ACTION_WIFI_SETTINGS, listOf("wifi", "internet", "network", "wireless")),
        SettingShortcutItem("bluetooth", "Bluetooth", "Paired devices & audio", Settings.ACTION_BLUETOOTH_SETTINGS, listOf("bluetooth", "headphones", "pair")),
        SettingShortcutItem("display", "Display & Brightness", "Brightness, dark mode, font size", Settings.ACTION_DISPLAY_SETTINGS, listOf("display", "screen", "brightness", "dark")),
        SettingShortcutItem("sound", "Sound & Vibration", "Volume, ringtones, haptics", Settings.ACTION_SOUND_SETTINGS, listOf("sound", "volume", "audio", "vibration")),
        SettingShortcutItem("battery", "Battery", "Usage & power saving", Intent.ACTION_POWER_USAGE_SUMMARY, listOf("battery", "power", "charge")),
        SettingShortcutItem("apps", "Installed Apps", "Permissions & default apps", Settings.ACTION_APPLICATION_SETTINGS, listOf("apps", "applications", "uninstall", "permissions")),
        SettingShortcutItem("home", "Default Home App", "Switch default Android launcher", Settings.ACTION_HOME_SETTINGS, listOf("launcher", "home", "default")),
        SettingShortcutItem("storage", "Storage", "Manage files & space", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, listOf("storage", "memory", "space")),
        SettingShortcutItem("security", "Security & Privacy", "Screen lock & biometrics", Settings.ACTION_SECURITY_SETTINGS, listOf("security", "lock", "fingerprint", "privacy")),
        SettingShortcutItem("accessibility", "Accessibility", "Text, vision, and interaction", Settings.ACTION_ACCESSIBILITY_SETTINGS, listOf("accessibility", "talkback", "zoom"))
    )
}
