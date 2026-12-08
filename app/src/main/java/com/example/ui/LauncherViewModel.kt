package com.example.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.local.SearchQueryHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.repository.DockPinOutcome
import com.example.data.repository.HomeLayoutRepository
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.MoveOutcome
import com.example.data.repository.SearchHistoryRepository
import com.example.data.repository.WeatherRepository
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.ContactSearchResult
import com.example.domain.model.FolderModel
import com.example.domain.model.GestureAction
import com.example.domain.model.HomeItemModel
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SettingShortcutItem
import com.example.domain.model.WallpaperSourceType
import com.example.domain.model.WeatherUiState
import com.example.domain.model.WidgetProviderModel
import com.example.domain.search.RecentSearchEntry
import com.example.domain.grid.WidgetGridBounds
import com.example.launcher.AppIconCache
import com.example.launcher.IconPackInfo
import com.example.launcher.IconPackManager
import com.example.launcher.PrivacyShieldManager
import com.example.launcher.SmartWidgetManager
import com.example.launcher.SystemActionHelper
import com.example.launcher.WidgetHostManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface LauncherOverlay {
    data object None : LauncherOverlay
    data object AppDrawer : LauncherOverlay
    data object UniversalSearch : LauncherOverlay
    data object WidgetPicker : LauncherOverlay
    data object QuickCustomization : LauncherOverlay
    data class Settings(val initialSection: SettingsSection? = null) : LauncherOverlay
    data class FolderPopup(val folderId: Long) : LauncherOverlay
    data object Onboarding : LauncherOverlay
}

enum class SettingsSection(val title: String, val subtitle: String) {
    HOME_SCREEN("Home Screen", "Pages, grid size, clock, transitions"),
    APP_DRAWER("App Drawer", "Columns, sorting, smart rows, hidden apps"),
    WIDGETS("Widgets", "Active widgets, spacing, corner radius"),
    ICONS_THEMES("Icons & Themes", "Theme mode, Material You, accents, shapes"),
    WALLPAPER("Wallpaper", "Gallery, custom photo, live wallpaper, blur"),
    GESTURES("Gestures", "Swipes, pinch, optional screen lock"),
    FOLDERS("Folders", "Appearance, behavior, smart folders"),
    SEARCH("Search", "Search engine, contacts, settings shortcuts"),
    BACKUP_RESTORE("Backup & Restore", "Export/import JSON & automatic snapshots"),
    ABOUT("About", "Default launcher status & Android guide")
}

data class PendingWidgetSession(
    val appWidgetId: Int,
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val spanX: Int,
    val spanY: Int,
    val targetPage: Int
)

@HiltViewModel
class LauncherViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    val iconCache: AppIconCache,
    val widgetHostManager: WidgetHostManager,
    val smartWidgetManager: SmartWidgetManager,
    private val iconPackManager: IconPackManager,
    private val settingsDataStore: SettingsDataStore,
    private val appsRepository: InstalledAppsRepository,
    private val homeLayoutRepository: HomeLayoutRepository,
    private val searchHistoryRepository: SearchHistoryRepository,
    private val weatherRepository: WeatherRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val weatherState: StateFlow<WeatherUiState> = weatherRepository.weatherState

    val settings: StateFlow<LauncherSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val roomSearchHistory: StateFlow<List<SearchQueryHistoryEntity>> =
        searchHistoryRepository.searchHistoryFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentDrawerSearches: StateFlow<List<RecentSearchEntry>> =
        searchHistoryRepository.searchHistoryFlow
            .map { entities ->
                entities.map { entity ->
                    RecentSearchEntry(
                        query = entity.displayQuery,
                        searchCount = entity.searchCount,
                        lastSearchedAt = entity.lastSearchedAt
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val installedApps: StateFlow<List<AppInfo>> = appsRepository.installedAppsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeItems: StateFlow<List<HomeItemModel>> = homeLayoutRepository.homeItemsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<Map<Long, FolderModel>> = homeLayoutRepository
        .observeFolders(installedApps)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _widgetProviders = MutableStateFlow<List<WidgetProviderModel>>(emptyList())
    val widgetProviders: StateFlow<List<WidgetProviderModel>> = _widgetProviders.asStateFlow()

    private val _overlay = MutableStateFlow<LauncherOverlay>(LauncherOverlay.None)
    val overlay: StateFlow<LauncherOverlay> = _overlay.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    private val _selectedEditItemId = MutableStateFlow<Long?>(null)
    val selectedEditItemId: StateFlow<Long?> = _selectedEditItemId.asStateFlow()

    private val _contextApp = MutableStateFlow<AppInfo?>(null)
    val contextApp: StateFlow<AppInfo?> = _contextApp.asStateFlow()

    private val _contextHomeItem = MutableStateFlow<HomeItemModel?>(null)
    val contextHomeItem: StateFlow<HomeItemModel?> = _contextHomeItem.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _contactResults = MutableStateFlow<List<ContactSearchResult>>(emptyList())
    val contactResults: StateFlow<List<ContactSearchResult>> = _contactResults.asStateFlow()

    val settingsShortcuts: List<SettingShortcutItem> = appsRepository.getSettingsShortcuts()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(false)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

    private val _isDeviceAdminActive = MutableStateFlow(false)
    val isDeviceAdminActive: StateFlow<Boolean> = _isDeviceAdminActive.asStateFlow()

    private val _pendingWidget = MutableStateFlow<PendingWidgetSession?>(null)
    val pendingWidget: StateFlow<PendingWidgetSession?> = _pendingWidget.asStateFlow()

    private val _pendingBindIntentRequest = MutableStateFlow<PendingWidgetSession?>(null)
    val pendingBindIntentRequest: StateFlow<PendingWidgetSession?> = _pendingBindIntentRequest.asStateFlow()

    private val _pendingConfigureRequest = MutableStateFlow<PendingWidgetSession?>(null)
    val pendingConfigureRequest: StateFlow<PendingWidgetSession?> = _pendingConfigureRequest.asStateFlow()

    private val _installedIconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val installedIconPacks: StateFlow<List<IconPackInfo>> = _installedIconPacks.asStateFlow()

    private val _isScanningIconPacks = MutableStateFlow(false)
    val isScanningIconPacks: StateFlow<Boolean> = _isScanningIconPacks.asStateFlow()

    private val _privacyLockedApp = MutableStateFlow<AppInfo?>(null)
    val privacyLockedApp: StateFlow<AppInfo?> = _privacyLockedApp.asStateFlow()

    private val _privacyUnlockError = MutableStateFlow<String?>(null)
    val privacyUnlockError: StateFlow<String?> = _privacyUnlockError.asStateFlow()

    private val _showSetupPrivacyPin = MutableStateFlow(false)
    val showSetupPrivacyPin: StateFlow<Boolean> = _showSetupPrivacyPin.asStateFlow()

    private var pendingLockAppAfterPinSetup: AppInfo? = null
    private var lockedAppFromFolder: Boolean = false

    private var hasCheckedOnboarding = false
    private var hasSeededLayout = false
    private var contactSearchJob: Job? = null

    init {
        viewModelScope.launch {
            combine(settings, installedApps) { s, apps -> s to apps }.collect { (s, apps) ->
                iconCache.setActiveIconPack(s.activeIconPackPackage)
                if (!hasCheckedOnboarding && !s.onboardingCompleted) {
                    hasCheckedOnboarding = true
                    _overlay.value = LauncherOverlay.Onboarding
                } else if (s.onboardingCompleted) {
                    hasCheckedOnboarding = true
                }
                if (!hasSeededLayout && apps.isNotEmpty()) {
                    hasSeededLayout = true
                    homeLayoutRepository.ensureDefaultLayoutSeeded(
                        installedApps = apps,
                        gridColumns = s.gridColumns,
                        gridRows = s.gridRows,
                        dockCount = s.dockIconCount
                    )
                }
            }
        }
        viewModelScope.launch {
            // Yield briefly so MainActivity completes its initial SurfaceSyncGroup draw without contention
            delay(250)
            refreshSystemStatus(refreshApps = false)
            refreshWidgetProviders()
            refreshIconPacks()
            refreshWeather(forceRefresh = false)
        }
    }

    private var lastSystemRefreshMillis: Long = 0L

    fun refreshSystemStatus(refreshApps: Boolean = true) {
        val now = System.currentTimeMillis()
        val shouldThrottleApps = now - lastSystemRefreshMillis < 1_500L
        lastSystemRefreshMillis = now

        viewModelScope.launch {
            val (defaultHome, deviceAdmin) = withContext(Dispatchers.IO) {
                SystemActionHelper.isDefaultLauncher(context) to
                    SystemActionHelper.isDeviceAdminActive(context)
            }
            _isDefaultLauncher.value = defaultHome
            _isDeviceAdminActive.value = deviceAdmin
            if (refreshApps && !shouldThrottleApps) {
                appsRepository.refreshInstalledApps()
                refreshIconPacks()
            }
            refreshWeather(forceRefresh = false)
        }
    }

    fun refreshWeather(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            val useFahrenheit = settingsDataStore.getSettingsOnce().weatherUseFahrenheit
            weatherRepository.refreshWeather(
                useFahrenheit = useFahrenheit,
                forceRefresh = forceRefresh
            )
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            refreshWeather(forceRefresh = true)
        } else {
            showMessage("Location permission needed for local OpenWeatherMap updates")
            refreshWeather(forceRefresh = false)
        }
    }

    fun toggleWeatherUnit() {
        viewModelScope.launch {
            val nextFahrenheit = !settings.value.weatherUseFahrenheit
            settingsDataStore.update { it.copy(weatherUseFahrenheit = nextFahrenheit) }
            weatherRepository.refreshWeather(
                useFahrenheit = nextFahrenheit,
                forceRefresh = true
            )
        }
    }

    fun refreshIconPacks(notifyUser: Boolean = false) {
        viewModelScope.launch {
            _isScanningIconPacks.value = true
            val scanned = withContext(Dispatchers.IO) {
                iconPackManager.getInstalledIconPacks()
            }
            _installedIconPacks.value = scanned
            // If previously selected pack was uninstalled, fall back gracefully to system icons
            val activePack = settings.value.activeIconPackPackage
            if (activePack.isNotBlank() && scanned.none { it.packageName == activePack }) {
                iconCache.setActiveIconPack("")
                settingsDataStore.update { it.copy(activeIconPackPackage = "") }
            }
            _isScanningIconPacks.value = false
            if (notifyUser) {
                showMessage(
                    if (scanned.isEmpty()) "No third-party icon packs found on this device"
                    else "Found ${scanned.size} installed icon pack${if (scanned.size == 1) "" else "s"}"
                )
            }
        }
    }

    fun refreshWidgetProviders() {
        viewModelScope.launch(Dispatchers.IO) {
            val s = settings.value
            val providers = widgetHostManager.getInstalledWidgetProviders(s.gridColumns, s.gridRows)
            _widgetProviders.value = providers
        }
    }

    fun onPageChanged(page: Int) {
        _currentPage.value = page
    }

    fun setOverlay(target: LauncherOverlay) {
        if (target != LauncherOverlay.None) {
            _isEditMode.value = false
            _selectedEditItemId.value = null
            _contextApp.value = null
            _contextHomeItem.value = null
        }
        if (target == LauncherOverlay.WidgetPicker) {
            refreshWidgetProviders()
        }
        if (target == LauncherOverlay.UniversalSearch) {
            _searchQuery.value = ""
            _contactResults.value = emptyList()
        }
        _overlay.value = target
    }

    fun closeOverlays() {
        _overlay.value = LauncherOverlay.None
        _isEditMode.value = false
        _selectedEditItemId.value = null
        _contextApp.value = null
        _contextHomeItem.value = null
    }

    fun handleBackNavigation(): Boolean {
        if (_contextApp.value != null || _contextHomeItem.value != null) {
            _contextApp.value = null
            _contextHomeItem.value = null
            return true
        }
        if (_overlay.value != LauncherOverlay.None) {
            if (_overlay.value == LauncherOverlay.Onboarding) {
                completeOnboarding()
            } else {
                _overlay.value = LauncherOverlay.None
            }
            return true
        }
        if (_selectedEditItemId.value != null) {
            _selectedEditItemId.value = null
            return true
        }
        if (_isEditMode.value) {
            _isEditMode.value = false
            return true
        }
        if (_currentPage.value != settings.value.defaultHomePage) {
            _currentPage.value = settings.value.defaultHomePage
            return true
        }
        return true // Launchers stay on home screen on Back press
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsDataStore.update { it.copy(onboardingCompleted = true) }
            if (_overlay.value == LauncherOverlay.Onboarding) {
                _overlay.value = LauncherOverlay.None
            }
        }
    }

    fun setEditMode(enabled: Boolean, selectedItemId: Long? = null) {
        _isEditMode.value = enabled
        _selectedEditItemId.value = if (enabled) selectedItemId else null
    }

    fun selectEditItem(itemId: Long?) {
        _selectedEditItemId.value = itemId
        if (itemId != null) {
            _isEditMode.value = true
        }
    }

    fun openAppContextMenu(app: AppInfo, homeItem: HomeItemModel? = null) {
        _contextApp.value = app
        _contextHomeItem.value = homeItem
    }

    fun dismissAppContextMenu() {
        _contextApp.value = null
        _contextHomeItem.value = null
    }

    fun launchApp(app: AppInfo, fromFolder: Boolean = false) {
        if (app.isLocked) {
            lockedAppFromFolder = fromFolder
            _privacyUnlockError.value = null
            _privacyLockedApp.value = app
            return
        }
        launchAppUnlocked(app, fromFolder)
    }

    private fun launchAppUnlocked(app: AppInfo, fromFolder: Boolean) {
        val launched = SystemActionHelper.launchApp(context, app.packageName, app.activityName)
        if (launched) {
            viewModelScope.launch {
                appsRepository.recordAppLaunch(app.componentKey)
            }
            if (fromFolder && settings.value.closeFolderOnAppLaunch) {
                _overlay.value = LauncherOverlay.None
            } else if (_overlay.value == LauncherOverlay.AppDrawer || _overlay.value == LauncherOverlay.UniversalSearch) {
                _overlay.value = LauncherOverlay.None
            }
        } else {
            showMessage("Could not launch ${app.label}")
        }
    }

    fun launchHomeApp(item: HomeItemModel) {
        val pkg = item.packageName ?: return
        val act = item.activityName ?: return
        val matched = installedApps.value.firstOrNull { it.packageName == pkg && it.activityName == act }
        if (matched != null && matched.isLocked) {
            lockedAppFromFolder = false
            _privacyUnlockError.value = null
            _privacyLockedApp.value = matched
            return
        }
        val launched = SystemActionHelper.launchApp(context, pkg, act)
        if (launched) {
            viewModelScope.launch {
                appsRepository.recordAppLaunch("$pkg/$act")
            }
        } else {
            showMessage("App is no longer installed")
        }
    }

    fun verifyPrivacyPinAndLaunch(enteredPin: String) {
        val target = _privacyLockedApp.value ?: return
        val storedHash = settings.value.privacyPinHash
        if (PrivacyShieldManager.verifyPin(enteredPin, storedHash)) {
            _privacyLockedApp.value = null
            _privacyUnlockError.value = null
            launchAppUnlocked(target, lockedAppFromFolder)
        } else {
            _privacyUnlockError.value = "Incorrect PIN — try again"
        }
    }

    fun onBiometricUnlockSuccess() {
        val target = _privacyLockedApp.value ?: return
        _privacyLockedApp.value = null
        _privacyUnlockError.value = null
        launchAppUnlocked(target, lockedAppFromFolder)
    }

    fun dismissPrivacyUnlock() {
        _privacyLockedApp.value = null
        _privacyUnlockError.value = null
    }

    fun toggleLockApp(app: AppInfo) {
        val s = settings.value
        if (!app.isLocked && !s.hasPrivacyPin && !PrivacyShieldManager.isBiometricAvailable(context)) {
            // Prompt user to set a 4-digit PIN before locking their first app
            pendingLockAppAfterPinSetup = app
            _showSetupPrivacyPin.value = true
            return
        }
        if (!app.isLocked && !s.hasPrivacyPin) {
            // Encourage setting a fallback 4-digit PIN before locking an app
            pendingLockAppAfterPinSetup = app
            _showSetupPrivacyPin.value = true
            return
        }
        viewModelScope.launch {
            appsRepository.setAppLocked(app.componentKey, !app.isLocked)
            showMessage(
                if (!app.isLocked) "${app.label} protected with Privacy Shield"
                else "Removed Privacy Shield lock from ${app.label}"
            )
        }
    }

    fun openSetupPrivacyPin() {
        pendingLockAppAfterPinSetup = null
        _showSetupPrivacyPin.value = true
    }

    fun dismissSetupPrivacyPin() {
        pendingLockAppAfterPinSetup = null
        _showSetupPrivacyPin.value = false
    }

    fun savePrivacyPin(pin: String) {
        viewModelScope.launch {
            val hash = PrivacyShieldManager.hashPin(pin)
            settingsDataStore.update { it.copy(privacyPinHash = hash) }
            _showSetupPrivacyPin.value = false
            val pendingApp = pendingLockAppAfterPinSetup
            pendingLockAppAfterPinSetup = null
            if (pendingApp != null) {
                appsRepository.setAppLocked(pendingApp.componentKey, true)
                showMessage("Privacy PIN saved & ${pendingApp.label} locked")
            } else {
                showMessage("Privacy Shield PIN saved")
            }
        }
    }

    fun clearPrivacyPin() {
        viewModelScope.launch {
            settingsDataStore.update { it.copy(privacyPinHash = "") }
            showMessage("Privacy Shield PIN cleared")
        }
    }

    fun selectIconPack(packPackageName: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                iconPackManager.loadIconPack(packPackageName)
            }
            iconCache.setActiveIconPack(packPackageName)
            settingsDataStore.update { it.copy(activeIconPackPackage = packPackageName) }
            val packLabel = _installedIconPacks.value
                .firstOrNull { it.packageName == packPackageName }
                ?.label
            showMessage(
                if (packPackageName.isBlank()) "Restored system default icons"
                else "Applied ${packLabel ?: "icon pack"} to all apps"
            )
        }
    }

    fun toggleHideApp(app: AppInfo) {
        viewModelScope.launch {
            appsRepository.setAppHidden(app.componentKey, !app.isHidden)
            showMessage(if (!app.isHidden) "${app.label} hidden from drawer" else "${app.label} restored to drawer")
        }
    }

    fun addAppToHome(app: AppInfo) {
        viewModelScope.launch {
            val s = settings.value
            val placed = homeLayoutRepository.addAppToHome(
                app = app,
                preferredPage = _currentPage.value,
                totalPages = s.homePageCount,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (placed) {
                showMessage("Added ${app.label} to Home")
            } else {
                // Auto-expand page count if below 7
                if (s.homePageCount < 7) {
                    val newCount = s.homePageCount + 1
                    settingsDataStore.update { it.copy(homePageCount = newCount) }
                    homeLayoutRepository.addAppToHome(
                        app = app,
                        preferredPage = newCount - 1,
                        totalPages = newCount,
                        gridColumns = s.gridColumns,
                        gridRows = s.gridRows
                    )
                    _currentPage.value = newCount - 1
                    showMessage("Added ${app.label} to new Page $newCount")
                } else {
                    showMessage("Home screen pages are full")
                }
            }
        }
    }

    fun pinAppToDock(app: AppInfo) {
        viewModelScope.launch {
            val added = homeLayoutRepository.addAppToDock(app, settings.value.dockIconCount)
            showMessage(
                if (added) "${app.label} pinned to Dock"
                else "Dock is full (${settings.value.dockIconCount} icons max)"
            )
        }
    }

    fun pinDraggedItemToDock(itemId: Long, targetSlotIndex: Int) {
        viewModelScope.launch {
            when (val outcome = homeLayoutRepository.pinHomeItemToDock(
                itemId = itemId,
                targetSlotIndex = targetSlotIndex,
                maxDockCount = settings.value.dockIconCount
            )) {
                is DockPinOutcome.PINNED -> showMessage("Pinned ${outcome.label} to Dock")
                is DockPinOutcome.SWAPPED -> showMessage("Pinned ${outcome.pinnedLabel} to Dock")
                DockPinOutcome.REORDERED -> Unit
                DockPinOutcome.FAILED -> Unit
            }
        }
    }

    fun reorderDockItem(itemId: Long, targetSlotIndex: Int) {
        viewModelScope.launch {
            homeLayoutRepository.reorderDockItem(itemId, targetSlotIndex)
        }
    }

    fun unpinDockItemToHome(itemId: Long) {
        viewModelScope.launch {
            val s = settings.value
            val moved = homeLayoutRepository.unpinDockItemToHome(
                itemId = itemId,
                preferredPage = _currentPage.value,
                totalPages = s.homePageCount,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (moved) {
                showMessage("Moved app from Dock to Home")
            } else {
                showMessage("No free space on Home screen")
            }
        }
    }

    fun moveOrMergeHomeItem(itemId: Long, targetPage: Int, targetCellX: Int, targetCellY: Int) {
        viewModelScope.launch {
            val s = settings.value
            when (val outcome = homeLayoutRepository.moveOrMergeItem(
                itemId = itemId,
                targetPage = targetPage,
                targetCellX = targetCellX,
                targetCellY = targetCellY,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )) {
                is MoveOutcome.CREATED_FOLDER -> {
                    _selectedEditItemId.value = null
                    showMessage("Folder created")
                    _overlay.value = LauncherOverlay.FolderPopup(outcome.folderId)
                }
                is MoveOutcome.ADDED_TO_FOLDER -> {
                    _selectedEditItemId.value = null
                    showMessage("Added to folder")
                }
                MoveOutcome.MOVED -> Unit
                MoveOutcome.BLOCKED -> showMessage("Target space is occupied")
                MoveOutcome.FAILED -> Unit
            }
        }
    }

    fun moveItemToPage(itemId: Long, targetPage: Int) {
        viewModelScope.launch {
            val s = settings.value
            val moved = homeLayoutRepository.moveItemToPage(
                itemId = itemId,
                targetPage = targetPage,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (moved) {
                _currentPage.value = targetPage
                showMessage("Moved to Page ${targetPage + 1}")
            } else {
                showMessage("Not enough space on Page ${targetPage + 1}")
            }
        }
    }

    fun resizeWidget(item: HomeItemModel, deltaX: Int, deltaY: Int) {
        viewModelScope.launch {
            val s = settings.value
            val constraints = smartWidgetManager.getResizeConstraints(
                appWidgetId = item.appWidgetId,
                currentSpanX = item.spanX,
                currentSpanY = item.spanY,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            val targetX = (item.spanX + deltaX).coerceIn(constraints.minSpanX, constraints.maxSpanX)
            val targetY = (item.spanY + deltaY).coerceIn(constraints.minSpanY, constraints.maxSpanY)
            if (targetX == item.spanX && targetY == item.spanY) return@launch
            val resized = homeLayoutRepository.resizeWidget(
                itemId = item.id,
                newSpanX = targetX,
                newSpanY = targetY,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (!resized) {
                showMessage("No space to expand widget to ${targetX}×${targetY}")
            }
        }
    }

    fun resizeWidgetToBounds(item: HomeItemModel, bounds: WidgetGridBounds) {
        viewModelScope.launch {
            val s = settings.value
            if (bounds.cellX == item.cellX &&
                bounds.cellY == item.cellY &&
                bounds.spanX == item.spanX &&
                bounds.spanY == item.spanY
            ) return@launch
            val resized = homeLayoutRepository.resizeWidgetToBounds(
                itemId = item.id,
                targetCellX = bounds.cellX,
                targetCellY = bounds.cellY,
                newSpanX = bounds.spanX,
                newSpanY = bounds.spanY,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (!resized) {
                showMessage("Cannot resize widget to ${bounds.spanX}×${bounds.spanY} — space is occupied")
            }
        }
    }

    fun focusWidgetForResize(item: HomeItemModel) {
        _overlay.value = LauncherOverlay.None
        _currentPage.value = item.page.coerceIn(0, (settings.value.homePageCount - 1).coerceAtLeast(0))
        _isEditMode.value = true
        _selectedEditItemId.value = item.id
        showMessage("Drag widget handles to resize ${item.label.ifBlank { "widget" }}")
    }

    fun removeHomeItem(item: HomeItemModel) {
        viewModelScope.launch {
            if (_selectedEditItemId.value == item.id) {
                _selectedEditItemId.value = null
            }
            homeLayoutRepository.removeHomeItem(item)
            showMessage("Removed ${item.label.ifBlank { "item" }}")
        }
    }

    // --- Folders ---
    fun createSmartFolder(category: AppCategory) {
        viewModelScope.launch {
            val s = settings.value
            val id = homeLayoutRepository.createSmartFolderForCategory(
                category = category,
                installedApps = installedApps.value,
                preferredPage = _currentPage.value,
                totalPages = s.homePageCount,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (id != null) {
                showMessage("Created ${category.label} folder")
                _overlay.value = LauncherOverlay.FolderPopup(id)
            } else {
                showMessage("No matching apps or free grid slot for ${category.label}")
            }
        }
    }

    fun createEmptyOrSeededFolder(title: String, selectedApps: List<AppInfo>) {
        viewModelScope.launch {
            val s = settings.value
            val id = homeLayoutRepository.createFolderWithApps(
                title = title,
                apps = selectedApps,
                preferredPage = _currentPage.value,
                totalPages = s.homePageCount,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            if (id != null) {
                showMessage("Folder \"$title\" created")
                _overlay.value = LauncherOverlay.FolderPopup(id)
            } else {
                showMessage("No free grid space for a new folder")
            }
        }
    }

    fun renameFolder(folderId: Long, newTitle: String) {
        viewModelScope.launch {
            homeLayoutRepository.renameFolder(folderId, newTitle)
        }
    }

    fun addAppToFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            homeLayoutRepository.addAppToFolder(folderId, app)
        }
    }

    fun removeAppFromFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            homeLayoutRepository.removeAppFromFolder(folderId, app)
            val remaining = folders.value[folderId]?.apps?.size ?: 0
            if (remaining <= 1) {
                _overlay.value = LauncherOverlay.None
            }
        }
    }

    // --- Native Android App Widget Binding & Configuration Flow ---
    fun beginAddWidget(widget: WidgetProviderModel) {
        val allocatedId = widgetHostManager.allocateWidgetId()
        val session = PendingWidgetSession(
            appWidgetId = allocatedId,
            providerInfo = widget.providerInfo,
            label = widget.label,
            spanX = widget.defaultSpanX,
            spanY = widget.defaultSpanY,
            targetPage = _currentPage.value
        )
        _pendingWidget.value = session
        _overlay.value = LauncherOverlay.None

        val bound = widgetHostManager.bindWidgetIfAllowed(allocatedId, widget.providerInfo.provider)
        if (bound) {
            proceedAfterWidgetBound(session)
        } else {
            _pendingBindIntentRequest.value = session
        }
    }

    fun onWidgetBindResult(success: Boolean) {
        val session = _pendingBindIntentRequest.value ?: _pendingWidget.value
        _pendingBindIntentRequest.value = null
        if (session == null) return

        if (success) {
            proceedAfterWidgetBound(session)
        } else {
            widgetHostManager.deleteWidgetId(session.appWidgetId)
            _pendingWidget.value = null
            showMessage("Widget permission was cancelled")
        }
    }

    private fun proceedAfterWidgetBound(session: PendingWidgetSession) {
        if (widgetHostManager.requiresInitialConfiguration(session.providerInfo)) {
            _pendingConfigureRequest.value = session
        } else {
            finalizeWidgetPlacement(session)
        }
    }

    fun onWidgetConfigureResult(success: Boolean) {
        val session = _pendingConfigureRequest.value ?: _pendingWidget.value
        _pendingConfigureRequest.value = null
        if (session == null) return

        if (success) {
            finalizeWidgetPlacement(session)
        } else {
            widgetHostManager.deleteWidgetId(session.appWidgetId)
            _pendingWidget.value = null
            showMessage("Widget configuration cancelled")
        }
    }

    fun requestReconfigureWidget(item: HomeItemModel) {
        val widgetId = item.appWidgetId ?: return
        val info = widgetHostManager.getAppWidgetInfo(widgetId) ?: return
        if (!widgetHostManager.supportsReconfigure(info)) {
            showMessage("This widget does not provide configuration options")
            return
        }
        val session = PendingWidgetSession(
            appWidgetId = widgetId,
            providerInfo = info,
            label = item.label,
            spanX = item.spanX,
            spanY = item.spanY,
            targetPage = item.page
        )
        _pendingConfigureRequest.value = session
    }

    fun onWidgetReconfigureFinished(appWidgetId: Int) {
        _pendingConfigureRequest.value = null
        widgetHostManager.invalidateHostView(appWidgetId)
        showMessage("Widget updated")
    }

    private fun finalizeWidgetPlacement(session: PendingWidgetSession) {
        viewModelScope.launch {
            // Check if this widgetId already exists (reconfigure case)
            val existing = homeItems.value.firstOrNull { it.appWidgetId == session.appWidgetId }
            if (existing != null) {
                widgetHostManager.invalidateHostView(session.appWidgetId)
                _pendingWidget.value = null
                return@launch
            }

            val s = settings.value
            val (smartSpanX, smartSpanY) = smartWidgetManager.resolveSmartInitialSpan(
                info = session.providerInfo,
                preferredSpanX = session.spanX,
                preferredSpanY = session.spanY,
                existingItems = homeItems.value,
                preferredPage = session.targetPage,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )
            var placedId = homeLayoutRepository.addWidgetToHome(
                appWidgetId = session.appWidgetId,
                providerComponent = session.providerInfo.provider.flattenToShortString(),
                label = session.label,
                preferredPage = session.targetPage,
                totalPages = s.homePageCount,
                spanX = smartSpanX,
                spanY = smartSpanY,
                gridColumns = s.gridColumns,
                gridRows = s.gridRows
            )

            // If current pages are full, auto-create a new page for the widget (up to 7 pages)
            if (placedId == null && s.homePageCount < 7) {
                val newPageCount = s.homePageCount + 1
                settingsDataStore.update { it.copy(homePageCount = newPageCount) }
                placedId = homeLayoutRepository.addWidgetToHome(
                    appWidgetId = session.appWidgetId,
                    providerComponent = session.providerInfo.provider.flattenToShortString(),
                    label = session.label,
                    preferredPage = newPageCount - 1,
                    totalPages = newPageCount,
                    spanX = session.spanX,
                    spanY = session.spanY,
                    gridColumns = s.gridColumns,
                    gridRows = s.gridRows
                )
                if (placedId != null) {
                    _currentPage.value = newPageCount - 1
                }
            }

            _pendingWidget.value = null
            if (placedId != null) {
                _isEditMode.value = true
                _selectedEditItemId.value = placedId
                showMessage("Added ${session.label} widget — drag or resize freely")
            } else {
                widgetHostManager.deleteWidgetId(session.appWidgetId)
                showMessage("Not enough free grid space for ${session.label}")
            }
        }
    }

    fun pruneOrphanedWidgets() {
        viewModelScope.launch {
            val tracked = homeLayoutRepository.getTrackedWidgetIds()
            val cleaned = withContext(Dispatchers.IO) {
                widgetHostManager.pruneOrphanedWidgets(tracked)
            }
            showMessage(
                if (cleaned > 0) "Cleaned $cleaned unused widget allocation(s)"
                else "All widget host allocations are clean"
            )
        }
    }

    // --- Gestures ---
    fun executeGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_APP_DRAWER -> setOverlay(LauncherOverlay.AppDrawer)
            GestureAction.OPEN_SEARCH -> setOverlay(LauncherOverlay.UniversalSearch)
            GestureAction.EXPAND_NOTIFICATIONS -> {
                val ok = SystemActionHelper.expandNotificationsShade(context)
                if (!ok) {
                    showMessage("Swipe down from the top status bar to open notifications on this Android version")
                }
            }
            GestureAction.LOCK_SCREEN -> {
                val locked = SystemActionHelper.lockScreenIfAdminEnabled(context)
                if (!locked) {
                    showMessage("Enable optional Screen Lock permission in Settings → Gestures")
                }
            }
            GestureAction.OPEN_CUSTOMIZATION -> setOverlay(LauncherOverlay.QuickCustomization)
            GestureAction.OPEN_SETTINGS -> setOverlay(LauncherOverlay.Settings())
        }
    }

    // --- Universal Search ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        contactSearchJob?.cancel()
        if (settings.value.searchContactsEnabled && query.trim().length >= 2) {
            contactSearchJob = viewModelScope.launch {
                delay(120)
                _contactResults.value = appsRepository.searchContacts(query)
            }
        } else {
            _contactResults.value = emptyList()
        }
    }

    // --- App Drawer Trending & Recent Searches (Room-backed) ---
    fun recordDrawerSearch(query: String, matchedComponentKey: String? = null) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        viewModelScope.launch {
            searchHistoryRepository.recordSearchQuery(
                rawQuery = trimmed,
                matchedComponentKey = matchedComponentKey
            )
        }
    }

    fun removeDrawerSearch(query: String) {
        viewModelScope.launch {
            searchHistoryRepository.removeSearchQuery(query)
        }
    }

    fun clearDrawerSearches() {
        viewModelScope.launch {
            searchHistoryRepository.clearAllHistory()
        }
    }

    // --- Pages & Settings ---
    fun addHomePage() {
        viewModelScope.launch {
            val current = settings.value.homePageCount
            if (current < 7) {
                settingsDataStore.update { it.copy(homePageCount = current + 1) }
                _currentPage.value = current
                showMessage("Added Page ${current + 1}")
            } else {
                showMessage("Maximum of 7 home screen pages reached")
            }
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            settingsDataStore.update(transform)
        }
    }

    fun applyCustomWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                SystemActionHelper.copyUriToInternalWallpaper(context, uri)
            }
            if (savedPath != null) {
                settingsDataStore.update {
                    it.copy(
                        wallpaperSourceType = WallpaperSourceType.CUSTOM_IMAGE,
                        customWallpaperPath = savedPath
                    )
                }
                showMessage("Custom wallpaper applied")
            } else {
                showMessage("Could not load selected image")
            }
        }
    }

    // --- Backup & Restore ---
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportToUri(uri)
            showMessage(
                if (result.isSuccess) "Backup exported successfully"
                else "Backup failed: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.importFromUri(uri)
            showMessage(
                if (result.isSuccess) "Layout and settings restored"
                else "Restore failed: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun createInstantSnapshot() {
        viewModelScope.launch {
            val result = backupManager.writeAutoBackupSnapshot()
            showMessage(
                if (result.isSuccess) "Local recovery snapshot saved"
                else "Snapshot failed"
            )
        }
    }

    fun restoreInstantSnapshot() {
        viewModelScope.launch {
            val result = backupManager.restoreFromAutoBackup()
            showMessage(
                if (result.isSuccess) "Restored from local snapshot"
                else result.exceptionOrNull()?.message ?: "No snapshot found"
            )
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }
}
