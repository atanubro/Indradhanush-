package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.AppMetaEntity
import com.example.data.local.FolderEntity
import com.example.data.local.FolderItemEntity
import com.example.data.local.HomeItemEntity
import com.example.data.local.LauncherDao
import com.example.data.local.SettingsDataStore
import com.example.domain.model.AccentPalette
import com.example.domain.model.DrawerSortOrder
import com.example.domain.model.FolderStyle
import com.example.domain.model.GestureAction
import com.example.domain.model.IconShape
import com.example.domain.model.LauncherSettings
import com.example.domain.model.PageTransition
import com.example.domain.model.SearchBarPosition
import com.example.domain.model.SearchBarStyle
import com.example.domain.model.SearchProvider
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperSourceType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: LauncherDao,
    private val settingsDataStore: SettingsDataStore
) {
    suspend fun exportToJsonString(): String = withContext(Dispatchers.IO) {
        val settings = settingsDataStore.getSettingsOnce()
        val homeItems = dao.getAllHomeItemsOnce()
        val folders = dao.getAllFoldersOnce()
        val folderItems = dao.getAllFolderItemsOnce()
        val appMeta = dao.getAllAppMetaOnce()

        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("settings", serializeSettings(settings))
            put("homeItems", JSONArray().apply {
                homeItems.forEach { item ->
                    put(JSONObject().apply {
                        put("page", item.page)
                        put("cellX", item.cellX)
                        put("cellY", item.cellY)
                        put("spanX", item.spanX)
                        put("spanY", item.spanY)
                        put("type", item.type)
                        put("packageName", item.packageName ?: JSONObject.NULL)
                        put("activityName", item.activityName ?: JSONObject.NULL)
                        put("label", item.label)
                        put("folderId", item.folderId ?: JSONObject.NULL)
                        put("widgetProviderComponent", item.widgetProviderComponent ?: JSONObject.NULL)
                        put("isInDock", item.isInDock)
                        put("dockOrder", item.dockOrder)
                    })
                }
            })
            put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("title", f.title)
                    })
                }
            })
            put("folderItems", JSONArray().apply {
                folderItems.forEach { fi ->
                    put(JSONObject().apply {
                        put("folderId", fi.folderId)
                        put("packageName", fi.packageName)
                        put("activityName", fi.activityName)
                        put("position", fi.position)
                    })
                }
            })
            put("appMeta", JSONArray().apply {
                appMeta.forEach { m ->
                    put(JSONObject().apply {
                        put("componentKey", m.componentKey)
                        put("isHidden", m.isHidden)
                        put("isLocked", m.isLocked)
                        put("launchCount", m.launchCount)
                        put("lastLaunchedAt", m.lastLaunchedAt)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportToJsonString()
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open backup destination")
            settingsDataStore.update { it.copy(lastBackupTimestamp = System.currentTimeMillis()) }
        }
    }

    suspend fun writeAutoBackupSnapshot(): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportToJsonString()
            val file = File(context.filesDir, "novasphere_autobackup.json")
            file.writeText(json, Charsets.UTF_8)
            settingsDataStore.update { it.copy(lastBackupTimestamp = System.currentTimeMillis()) }
            file
        }
    }

    suspend fun restoreFromAutoBackup(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, "novasphere_autobackup.json")
            if (!file.exists()) error("No automatic snapshot available yet")
            importFromJsonString(file.readText(Charsets.UTF_8)).getOrThrow()
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error("Unable to read backup file")
            importFromJsonString(text).getOrThrow()
        }
    }

    suspend fun importFromJsonString(jsonText: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText)
            val currentSettings = settingsDataStore.getSettingsOnce()
            val settingsJson = root.optJSONObject("settings")
            if (settingsJson != null) {
                settingsDataStore.save(deserializeSettings(settingsJson, currentSettings))
            }

            // Rebuild folders and home items (note: OS AppWidgetIds cannot be restored across installs,
            // so app shortcuts and folders restore cleanly while widgets remain preserved if local)
            dao.clearAllHomeItems()
            dao.clearAllFolders()
            dao.clearAllFolderItems()

            val oldToNewFolderId = mutableMapOf<Long, Long>()
            val foldersArr = root.optJSONArray("folders")
            if (foldersArr != null) {
                for (i in 0 until foldersArr.length()) {
                    val obj = foldersArr.getJSONObject(i)
                    val oldId = obj.getLong("id")
                    val newId = dao.insertFolder(FolderEntity(title = obj.optString("title", "Folder")))
                    oldToNewFolderId[oldId] = newId
                }
            }

            val folderItemsArr = root.optJSONArray("folderItems")
            if (folderItemsArr != null) {
                for (i in 0 until folderItemsArr.length()) {
                    val obj = folderItemsArr.getJSONObject(i)
                    val mappedId = oldToNewFolderId[obj.getLong("folderId")] ?: continue
                    dao.insertFolderItem(
                        FolderItemEntity(
                            folderId = mappedId,
                            packageName = obj.getString("packageName"),
                            activityName = obj.getString("activityName"),
                            position = obj.optInt("position", i)
                        )
                    )
                }
            }

            val homeArr = root.optJSONArray("homeItems")
            if (homeArr != null) {
                for (i in 0 until homeArr.length()) {
                    val obj = homeArr.getJSONObject(i)
                    val type = obj.optString("type", "APP")
                    if (type == "WIDGET") continue // OS widget bindings are device/session-bound
                    val mappedFolderId = if (obj.isNull("folderId")) null else oldToNewFolderId[obj.getLong("folderId")]
                    dao.insertHomeItem(
                        HomeItemEntity(
                            page = obj.optInt("page", 0),
                            cellX = obj.optInt("cellX", 0),
                            cellY = obj.optInt("cellY", 0),
                            spanX = obj.optInt("spanX", 1),
                            spanY = obj.optInt("spanY", 1),
                            type = type,
                            packageName = if (obj.isNull("packageName")) null else obj.getString("packageName"),
                            activityName = if (obj.isNull("activityName")) null else obj.getString("activityName"),
                            label = obj.optString("label", ""),
                            folderId = mappedFolderId,
                            isInDock = obj.optBoolean("isInDock", false),
                            dockOrder = obj.optInt("dockOrder", 0)
                        )
                    )
                }
            }

            val metaArr = root.optJSONArray("appMeta")
            if (metaArr != null) {
                dao.clearAllAppMeta()
                for (i in 0 until metaArr.length()) {
                    val obj = metaArr.getJSONObject(i)
                    dao.upsertAppMeta(
                        AppMetaEntity(
                            componentKey = obj.getString("componentKey"),
                            isHidden = obj.optBoolean("isHidden", false),
                            isLocked = obj.optBoolean("isLocked", false),
                            launchCount = obj.optInt("launchCount", 0),
                            lastLaunchedAt = obj.optLong("lastLaunchedAt", 0L)
                        )
                    )
                }
            }
        }
    }

    private fun serializeSettings(s: LauncherSettings): JSONObject = JSONObject().apply {
        put("homePageCount", s.homePageCount)
        put("defaultHomePage", s.defaultHomePage)
        put("gridColumns", s.gridColumns)
        put("gridRows", s.gridRows)
        put("homeHorizontalMarginDp", s.homeHorizontalMarginDp)
        put("showClockHeader", s.showClockHeader)
        put("showAtAGlanceWidgets", s.showAtAGlanceWidgets)
        put("use24HourClock", s.use24HourClock)
        put("showPageIndicators", s.showPageIndicators)
        put("pageTransition", s.pageTransition.name)
        put("glassmorphismEnabled", s.glassmorphismEnabled)
        put("showDock", s.showDock)
        put("dockIconCount", s.dockIconCount)
        put("dockIconSizeDp", s.dockIconSizeDp)
        put("dockBackgroundAlpha", s.dockBackgroundAlpha.toDouble())
        put("dockCornerRadiusDp", s.dockCornerRadiusDp)
        put("themeMode", s.themeMode.name)
        put("accentPalette", s.accentPalette.name)
        put("useDynamicColor", s.useDynamicColor)
        put("iconShape", s.iconShape.name)
        put("activeIconPackPackage", s.activeIconPackPackage)
        put("homeIconSizeDp", s.homeIconSizeDp)
        put("showHomeLabels", s.showHomeLabels)
        put("iconLabelSizeSp", s.iconLabelSizeSp)
        put("widgetCornerRadiusDp", s.widgetCornerRadiusDp)
        put("widgetPaddingDp", s.widgetPaddingDp)
        put("drawerColumns", s.drawerColumns)
        put("drawerSortOrder", s.drawerSortOrder.name)
        put("smartDrawerCategoriesEnabled", s.smartDrawerCategoriesEnabled)
        put("showFrequentAppsInDrawer", s.showFrequentAppsInDrawer)
        put("showRecentAppsInDrawer", s.showRecentAppsInDrawer)
        put("showAlphabetRail", s.showAlphabetRail)
        put("showDrawerLabels", s.showDrawerLabels)
        put("folderStyle", s.folderStyle.name)
        put("folderBackgroundAlpha", s.folderBackgroundAlpha.toDouble())
        put("closeFolderOnAppLaunch", s.closeFolderOnAppLaunch)
        put("searchBarPosition", s.searchBarPosition.name)
        put("searchBarStyle", s.searchBarStyle.name)
        put("searchProvider", s.searchProvider.name)
        put("searchContactsEnabled", s.searchContactsEnabled)
        put("searchSettingsEnabled", s.searchSettingsEnabled)
        put("swipeUpAction", s.swipeUpAction.name)
        put("swipeDownAction", s.swipeDownAction.name)
        put("doubleTapAction", s.doubleTapAction.name)
        put("pinchAction", s.pinchAction.name)
        put("wallpaperSourceType", s.wallpaperSourceType.name)
        put("builtInWallpaperId", s.builtInWallpaperId)
        put("wallpaperDimAlpha", s.wallpaperDimAlpha.toDouble())
        put("wallpaperBlurRadiusDp", s.wallpaperBlurRadiusDp)
        put("wallpaperParallaxEnabled", s.wallpaperParallaxEnabled)
    }

    private fun deserializeSettings(o: JSONObject, base: LauncherSettings): LauncherSettings = base.copy(
        homePageCount = o.optInt("homePageCount", base.homePageCount),
        defaultHomePage = o.optInt("defaultHomePage", base.defaultHomePage),
        gridColumns = o.optInt("gridColumns", base.gridColumns),
        gridRows = o.optInt("gridRows", base.gridRows),
        homeHorizontalMarginDp = o.optInt("homeHorizontalMarginDp", base.homeHorizontalMarginDp),
        showClockHeader = o.optBoolean("showClockHeader", base.showClockHeader),
        showAtAGlanceWidgets = o.optBoolean("showAtAGlanceWidgets", base.showAtAGlanceWidgets),
        use24HourClock = o.optBoolean("use24HourClock", base.use24HourClock),
        showPageIndicators = o.optBoolean("showPageIndicators", base.showPageIndicators),
        pageTransition = safeEnum(o.optString("pageTransition"), base.pageTransition),
        glassmorphismEnabled = o.optBoolean("glassmorphismEnabled", base.glassmorphismEnabled),
        showDock = o.optBoolean("showDock", base.showDock),
        dockIconCount = o.optInt("dockIconCount", base.dockIconCount),
        dockIconSizeDp = o.optInt("dockIconSizeDp", base.dockIconSizeDp),
        dockBackgroundAlpha = o.optDouble("dockBackgroundAlpha", base.dockBackgroundAlpha.toDouble()).toFloat(),
        dockCornerRadiusDp = o.optInt("dockCornerRadiusDp", base.dockCornerRadiusDp),
        themeMode = safeEnum(o.optString("themeMode"), base.themeMode),
        accentPalette = safeEnum(o.optString("accentPalette"), base.accentPalette),
        useDynamicColor = o.optBoolean("useDynamicColor", base.useDynamicColor),
        iconShape = safeEnum(o.optString("iconShape"), base.iconShape),
        activeIconPackPackage = o.optString("activeIconPackPackage", base.activeIconPackPackage),
        homeIconSizeDp = o.optInt("homeIconSizeDp", base.homeIconSizeDp),
        showHomeLabels = o.optBoolean("showHomeLabels", base.showHomeLabels),
        iconLabelSizeSp = o.optInt("iconLabelSizeSp", base.iconLabelSizeSp),
        widgetCornerRadiusDp = o.optInt("widgetCornerRadiusDp", base.widgetCornerRadiusDp),
        widgetPaddingDp = o.optInt("widgetPaddingDp", base.widgetPaddingDp),
        drawerColumns = o.optInt("drawerColumns", base.drawerColumns),
        drawerSortOrder = safeEnum(o.optString("drawerSortOrder"), base.drawerSortOrder),
        smartDrawerCategoriesEnabled = o.optBoolean("smartDrawerCategoriesEnabled", base.smartDrawerCategoriesEnabled),
        showFrequentAppsInDrawer = o.optBoolean("showFrequentAppsInDrawer", base.showFrequentAppsInDrawer),
        showRecentAppsInDrawer = o.optBoolean("showRecentAppsInDrawer", base.showRecentAppsInDrawer),
        showAlphabetRail = o.optBoolean("showAlphabetRail", base.showAlphabetRail),
        showDrawerLabels = o.optBoolean("showDrawerLabels", base.showDrawerLabels),
        folderStyle = safeEnum(o.optString("folderStyle"), base.folderStyle),
        folderBackgroundAlpha = o.optDouble("folderBackgroundAlpha", base.folderBackgroundAlpha.toDouble()).toFloat(),
        closeFolderOnAppLaunch = o.optBoolean("closeFolderOnAppLaunch", base.closeFolderOnAppLaunch),
        searchBarPosition = safeEnum(o.optString("searchBarPosition"), base.searchBarPosition),
        searchBarStyle = safeEnum(o.optString("searchBarStyle"), base.searchBarStyle),
        searchProvider = safeEnum(o.optString("searchProvider"), base.searchProvider),
        searchContactsEnabled = o.optBoolean("searchContactsEnabled", base.searchContactsEnabled),
        searchSettingsEnabled = o.optBoolean("searchSettingsEnabled", base.searchSettingsEnabled),
        swipeUpAction = safeEnum(o.optString("swipeUpAction"), base.swipeUpAction),
        swipeDownAction = safeEnum(o.optString("swipeDownAction"), base.swipeDownAction),
        doubleTapAction = safeEnum(o.optString("doubleTapAction"), base.doubleTapAction),
        pinchAction = safeEnum(o.optString("pinchAction"), base.pinchAction),
        wallpaperSourceType = safeEnum(o.optString("wallpaperSourceType"), base.wallpaperSourceType),
        builtInWallpaperId = o.optString("builtInWallpaperId", base.builtInWallpaperId),
        wallpaperDimAlpha = o.optDouble("wallpaperDimAlpha", base.wallpaperDimAlpha.toDouble()).toFloat(),
        wallpaperBlurRadiusDp = o.optInt("wallpaperBlurRadiusDp", base.wallpaperBlurRadiusDp),
        wallpaperParallaxEnabled = o.optBoolean("wallpaperParallaxEnabled", base.wallpaperParallaxEnabled)
    )

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
