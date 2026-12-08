package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.HomeItemType
import com.example.domain.model.WallpaperSourceType
import com.example.launcher.PrivacyShieldManager
import com.example.launcher.SystemActionHelper
import com.example.launcher.WidgetHostManager
import com.example.ui.LauncherOverlay
import com.example.ui.LauncherViewModel
import com.example.ui.SettingsSection
import com.example.ui.components.PrivacyShieldPinOverlay
import com.example.ui.drawer.AppDrawerScreen
import com.example.ui.home.AppContextSheet
import com.example.ui.home.FolderOverlay
import com.example.ui.home.HomeScreen
import com.example.ui.home.OnboardingOverlay
import com.example.ui.home.QuickCustomizationSheet
import com.example.ui.home.WidgetPickerOverlay
import com.example.ui.search.UniversalSearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.NovaSphereTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    companion object {
        private const val REQUEST_CONFIGURE_APPWIDGET = 4102
    }

    @Inject
    lateinit var widgetHostManager: WidgetHostManager

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NovaSphereLauncherRoot(
                activity = this,
                viewModel = viewModel
            )
        }
    }

    private val startWidgetListeningRunnable = Runnable {
        widgetHostManager.startListening()
    }

    override fun onStart() {
        super.onStart()
        window.decorView.removeCallbacks(startWidgetListeningRunnable)
        window.decorView.post(startWidgetListeningRunnable)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }

    override fun onStop() {
        super.onStop()
        window.decorView.removeCallbacks(startWidgetListeningRunnable)
        widgetHostManager.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Standard Android HOME button behavior: close overlays and return to default Home Page
        if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.closeOverlays()
            viewModel.onPageChanged(viewModel.settings.value.defaultHomePage)
        }
    }

    fun launchWidgetConfigureActivity(appWidgetId: Int) {
        val launched = runCatching {
            widgetHostManager.appWidgetHost.startAppWidgetConfigureActivityForResult(
                this,
                appWidgetId,
                0,
                REQUEST_CONFIGURE_APPWIDGET,
                null
            )
            true
        }.getOrDefault(false)
        if (!launched) {
            // If provider blocks configuration or doesn't allow direct launch, still place the widget gracefully
            viewModel.onWidgetConfigureResult(true)
        }
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_APPWIDGET) {
            val pending = viewModel.pendingConfigureRequest.value
            val existingItem = pending?.let { req ->
                viewModel.homeItems.value.firstOrNull { it.appWidgetId == req.appWidgetId }
            }
            if (existingItem != null && pending != null) {
                viewModel.onWidgetReconfigureFinished(pending.appWidgetId)
            } else {
                viewModel.onWidgetConfigureResult(resultCode == Activity.RESULT_OK)
            }
        }
    }
}

@Composable
private fun NovaSphereLauncherRoot(
    activity: MainActivity,
    viewModel: LauncherViewModel
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val widgetProviders by viewModel.widgetProviders.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val selectedEditItemId by viewModel.selectedEditItemId.collectAsStateWithLifecycle()
    val contextApp by viewModel.contextApp.collectAsStateWithLifecycle()
    val contextHomeItem by viewModel.contextHomeItem.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val contactResults by viewModel.contactResults.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    val isDeviceAdminActive by viewModel.isDeviceAdminActive.collectAsStateWithLifecycle()
    val pendingBindRequest by viewModel.pendingBindIntentRequest.collectAsStateWithLifecycle()
    val pendingConfigureRequest by viewModel.pendingConfigureRequest.collectAsStateWithLifecycle()
    val installedIconPacks by viewModel.installedIconPacks.collectAsStateWithLifecycle()
    val isScanningIconPacks by viewModel.isScanningIconPacks.collectAsStateWithLifecycle()
    val roomSearchHistory by viewModel.roomSearchHistory.collectAsStateWithLifecycle()
    val recentDrawerSearches by viewModel.recentDrawerSearches.collectAsStateWithLifecycle()
    val privacyLockedApp by viewModel.privacyLockedApp.collectAsStateWithLifecycle()
    val privacyUnlockError by viewModel.privacyUnlockError.collectAsStateWithLifecycle()
    val showSetupPrivacyPin by viewModel.showSetupPrivacyPin.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()

    val activeWidgets = remember(homeItems) {
        homeItems.filter { it.type == HomeItemType.WIDGET }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var biometricAvailable by remember(activity) { mutableStateOf(false) }
    LaunchedEffect(activity) {
        biometricAvailable = withContext(Dispatchers.IO) {
            PrivacyShieldManager.isBiometricAvailable(activity)
        }
    }
    var activeFolderOriginBounds by remember { mutableStateOf<Rect?>(null) }

    // Automatically trigger BiometricPrompt when a locked app is opened and biometric is enabled
    LaunchedEffect(privacyLockedApp, settings.privacyBiometricEnabled) {
        val targetApp = privacyLockedApp ?: return@LaunchedEffect
        if (settings.privacyBiometricEnabled && biometricAvailable) {
            PrivacyShieldManager.showBiometricPrompt(
                activity = activity,
                title = "Unlock ${targetApp.label}",
                subtitle = "Indradhanush Privacy Shield",
                onSuccess = { viewModel.onBiometricUnlockSuccess() },
                onFallbackToPin = { /* PIN overlay remains visible underneath */ }
            )
        }
    }

    // ActivityResult Launchers
    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetBindResult(result.resultCode == Activity.RESULT_OK)
    }

    val defaultLauncherChooser = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStatus()
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStatus()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.applyCustomWallpaperFromUri(uri)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri)
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.showMessage("Contacts search enabled")
            viewModel.updateSearchQuery(searchQuery)
        } else {
            viewModel.showMessage("Contacts permission denied — apps & settings search remain active")
        }
    }

    val weatherLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onLocationPermissionResult(granted)
    }

    // Trigger native AppWidget bind permission dialog when needed
    LaunchedEffect(pendingBindRequest) {
        val req = pendingBindRequest ?: return@LaunchedEffect
        val intent = viewModel.widgetHostManager.createBindIntent(req.appWidgetId, req.providerInfo.provider)
        bindWidgetLauncher.launch(intent)
    }

    // Trigger native AppWidget configuration screen when provider requires/supports it
    LaunchedEffect(pendingConfigureRequest) {
        val req = pendingConfigureRequest ?: return@LaunchedEffect
        activity.launchWidgetConfigureActivity(req.appWidgetId)
    }

    // Snackbar messaging
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    // Root Back handling (prevents closing a HOME launcher)
    BackHandler {
        viewModel.handleBackNavigation()
    }

    NovaSphereTheme(
        themeMode = settings.themeMode,
        accentPalette = settings.accentPalette,
        dynamicColor = settings.useDynamicColor
    ) {
        val isFolderOverlayOpen = overlay is LauncherOverlay.FolderPopup
        val backdropBlur by animateDpAsState(
            targetValue = when {
                isFolderOverlayOpen -> 24.dp
                overlay == LauncherOverlay.AppDrawer && settings.glassmorphismEnabled -> 22.dp
                else -> 0.dp
            },
            label = "home_backdrop_blur"
        )

        Box(modifier = Modifier.fillMaxSize()) {
            // Core Home Screen Layer (dynamically blurred behind frosted glass App Drawer or expanded Folder Overlay)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (backdropBlur > 0.dp) {
                            Modifier.blur(
                                radius = backdropBlur,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                HomeScreen(
                    settings = settings,
                    homeItems = homeItems,
                    folders = folders,
                    installedApps = installedApps,
                    currentPage = currentPage,
                    isEditMode = isEditMode,
                    selectedEditItemId = selectedEditItemId,
                    isAppDrawerOpen = overlay == LauncherOverlay.AppDrawer,
                    weatherState = weatherState,
                    iconCache = viewModel.iconCache,
                    widgetHostManager = viewModel.widgetHostManager,
                    smartWidgetManager = viewModel.smartWidgetManager,
                    onPageChanged = viewModel::onPageChanged,
                    onGesture = viewModel::executeGesture,
                    onRequestWeatherLocationPermission = {
                        weatherLocationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onRefreshWeather = { viewModel.refreshWeather(forceRefresh = true) },
                    onToggleWeatherUnit = viewModel::toggleWeatherUnit,
                    onOpenSearch = { viewModel.setOverlay(LauncherOverlay.UniversalSearch) },
                    onOpenDrawer = { viewModel.setOverlay(LauncherOverlay.AppDrawer) },
                    onOpenWidgetPicker = { viewModel.setOverlay(LauncherOverlay.WidgetPicker) },
                    onOpenCustomization = { viewModel.setOverlay(LauncherOverlay.QuickCustomization) },
                    onOpenSettings = { viewModel.setOverlay(LauncherOverlay.Settings()) },
                    onAddPage = viewModel::addHomePage,
                    onCreateQuickFolder = {
                        val starter = installedApps.filter { !it.isHidden }.take(3)
                        viewModel.createEmptyOrSeededFolder("Collection", starter)
                    },
                    onToggleEditMode = { viewModel.setEditMode(it) },
                    onSelectEditItem = viewModel::selectEditItem,
                    onLaunchHomeApp = viewModel::launchHomeApp,
                    onOpenFolder = { id, originBounds ->
                        activeFolderOriginBounds = originBounds
                        viewModel.setOverlay(LauncherOverlay.FolderPopup(id))
                    },
                    onLongPressHomeApp = { app, homeItem -> viewModel.openAppContextMenu(app, homeItem) },
                    onMoveOrMergeItem = viewModel::moveOrMergeHomeItem,
                    onPinDraggedItemToDock = viewModel::pinDraggedItemToDock,
                    onReorderDockItem = viewModel::reorderDockItem,
                    onUnpinDockItemToHome = viewModel::unpinDockItemToHome,
                    onResizeWidget = viewModel::resizeWidget,
                    onResizeWidgetToBounds = viewModel::resizeWidgetToBounds,
                    onMoveItemToPage = viewModel::moveItemToPage,
                    onReconfigureWidget = viewModel::requestReconfigureWidget,
                    onRemoveHomeItem = viewModel::removeHomeItem
                )
            }

            // App Drawer Overlay
            AnimatedVisibility(
                visible = overlay == LauncherOverlay.AppDrawer,
                enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
            ) {
                AppDrawerScreen(
                    apps = installedApps,
                    settings = settings,
                    iconCache = viewModel.iconCache,
                    searchHistory = roomSearchHistory,
                    recentSearches = recentDrawerSearches,
                    onRecordSearch = viewModel::recordDrawerSearch,
                    onRemoveRecentSearch = viewModel::removeDrawerSearch,
                    onClearRecentSearches = viewModel::clearDrawerSearches,
                    onLaunchApp = { viewModel.launchApp(it) },
                    onLongPressApp = { viewModel.openAppContextMenu(it, null) },
                    onChangeSortOrder = { order -> viewModel.updateSettings { it.copy(drawerSortOrder = order) } },
                    onOpenDrawerSettings = { viewModel.setOverlay(LauncherOverlay.Settings(SettingsSection.APP_DRAWER)) },
                    onDismiss = { viewModel.setOverlay(LauncherOverlay.None) }
                )
            }

            // Universal Search Overlay
            AnimatedVisibility(
                visible = overlay == LauncherOverlay.UniversalSearch,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 8 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 8 })
            ) {
                UniversalSearchScreen(
                    query = searchQuery,
                    apps = installedApps,
                    contacts = contactResults,
                    settingsShortcuts = viewModel.settingsShortcuts,
                    settings = settings,
                    iconCache = viewModel.iconCache,
                    onQueryChange = viewModel::updateSearchQuery,
                    onLaunchApp = { app ->
                        if (searchQuery.isNotBlank()) {
                            viewModel.recordDrawerSearch(app.label, app.componentKey)
                        }
                        viewModel.launchApp(app)
                    },
                    onLongPressApp = { viewModel.openAppContextMenu(it, null) },
                    onRequestContactsPermission = {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onOpenWidgets = { viewModel.setOverlay(LauncherOverlay.WidgetPicker) },
                    onOpenSettings = { section -> viewModel.setOverlay(LauncherOverlay.Settings(section)) },
                    onDismiss = { viewModel.setOverlay(LauncherOverlay.None) }
                )
            }

            // Native Widget Picker Overlay
            AnimatedVisibility(
                visible = overlay == LauncherOverlay.WidgetPicker,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
            ) {
                WidgetPickerOverlay(
                    providers = widgetProviders,
                    iconCache = viewModel.iconCache,
                    onSelectWidget = viewModel::beginAddWidget,
                    onDismiss = { viewModel.setOverlay(LauncherOverlay.None) }
                )
            }

            // Quick Customization Sheet (Long-press Home Screen)
            AnimatedVisibility(
                visible = overlay == LauncherOverlay.QuickCustomization,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                QuickCustomizationSheet(
                    settings = settings,
                    activeWidgets = activeWidgets,
                    onDismiss = { viewModel.setOverlay(LauncherOverlay.None) },
                    onOpenWidgets = { viewModel.setOverlay(LauncherOverlay.WidgetPicker) },
                    onFocusWidgetForResize = viewModel::focusWidgetForResize,
                    onOpenWallpaperSettings = { viewModel.setOverlay(LauncherOverlay.Settings(SettingsSection.WALLPAPER)) },
                    onOpenThemeSettings = { viewModel.setOverlay(LauncherOverlay.Settings(SettingsSection.ICONS_THEMES)) },
                    onOpenFullSettings = { section -> viewModel.setOverlay(LauncherOverlay.Settings(section)) },
                    onEnterEditMode = { viewModel.setEditMode(true) },
                    onAddPage = viewModel::addHomePage,
                    onGridPresetSelected = { cols, rows ->
                        viewModel.updateSettings { it.copy(gridColumns = cols, gridRows = rows) }
                        viewModel.showMessage("Home grid updated to ${cols}×${rows}")
                    },
                    onCreateSmartFolder = viewModel::createSmartFolder
                )
            }

            // Fluid Expand-on-Tap Folder Blurred Overlay
            val folderOverlay = overlay as? LauncherOverlay.FolderPopup
            val activeFolder = folderOverlay?.let { folders[it.folderId] }
            if (activeFolder != null) {
                FolderOverlay(
                    folder = activeFolder,
                    allApps = installedApps,
                    settings = settings,
                    iconCache = viewModel.iconCache,
                    originBounds = activeFolderOriginBounds,
                    onRenameFolder = { title -> viewModel.renameFolder(activeFolder.id, title) },
                    onChangeSortRule = { rule ->
                        viewModel.updateSettings { it.copy(folderSortRule = rule) }
                    },
                    onLaunchApp = { app -> viewModel.launchApp(app, fromFolder = true) },
                    onAddAppToFolder = { app -> viewModel.addAppToFolder(activeFolder.id, app) },
                    onRemoveAppFromFolder = { app -> viewModel.removeAppFromFolder(activeFolder.id, app) },
                    onDismiss = {
                        activeFolderOriginBounds = null
                        viewModel.setOverlay(LauncherOverlay.None)
                    }
                )
            }

            // Dedicated 10-Section Settings Overlay
            val settingsOverlay = overlay as? LauncherOverlay.Settings
            AnimatedVisibility(
                visible = settingsOverlay != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 })
            ) {
                if (settingsOverlay != null) {
                    SettingsScreen(
                        initialSection = settingsOverlay.initialSection,
                        settings = settings,
                        installedApps = installedApps,
                        installedIconPacks = installedIconPacks,
                        isScanningIconPacks = isScanningIconPacks,
                        iconCache = viewModel.iconCache,
                        homeItems = homeItems,
                        isDefaultLauncher = isDefaultLauncher,
                        isDeviceAdminActive = isDeviceAdminActive,
                        onUpdateSettings = viewModel::updateSettings,
                        onToggleHideApp = viewModel::toggleHideApp,
                        onToggleLockApp = viewModel::toggleLockApp,
                        onOpenSetupPrivacyPin = viewModel::openSetupPrivacyPin,
                        onClearPrivacyPin = viewModel::clearPrivacyPin,
                        onSelectIconPack = viewModel::selectIconPack,
                        onRefreshIconPacks = { viewModel.refreshIconPacks(notifyUser = true) },
                        onOpenWidgetPicker = { viewModel.setOverlay(LauncherOverlay.WidgetPicker) },
                        onFocusWidgetForResize = viewModel::focusWidgetForResize,
                        onRemoveHomeItem = viewModel::removeHomeItem,
                        onPruneOrphanedWidgets = viewModel::pruneOrphanedWidgets,
                        onPickCustomWallpaper = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenLiveWallpaperPicker = {
                            SystemActionHelper.openLiveWallpaperPicker(activity)
                        },
                        onRequestEnableDeviceAdmin = {
                            deviceAdminLauncher.launch(SystemActionHelper.createEnableDeviceAdminIntent(activity))
                        },
                        onDisableDeviceAdmin = {
                            SystemActionHelper.disableDeviceAdmin(activity)
                            viewModel.refreshSystemStatus()
                            viewModel.showMessage("Screen lock permission revoked")
                        },
                        onCreateSmartFolder = viewModel::createSmartFolder,
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onExportBackup = {
                            exportBackupLauncher.launch("indradhanush_backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                        onSaveInstantSnapshot = viewModel::createInstantSnapshot,
                        onRestoreInstantSnapshot = viewModel::restoreInstantSnapshot,
                        onRequestSetDefaultLauncher = {
                            defaultLauncherChooser.launch(SystemActionHelper.createDefaultLauncherIntent(activity))
                        },
                        onShowMessage = viewModel::showMessage,
                        onDismiss = { viewModel.setOverlay(LauncherOverlay.None) }
                    )
                }
            }

            // First-Launch Default Home Onboarding Overlay
            AnimatedVisibility(
                visible = overlay == LauncherOverlay.Onboarding,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                OnboardingOverlay(
                    settings = settings,
                    isDefaultLauncher = isDefaultLauncher,
                    onSelectBuiltInWallpaper = { wp ->
                        viewModel.updateSettings {
                            it.copy(
                                wallpaperSourceType = WallpaperSourceType.BUILT_IN,
                                builtInWallpaperId = wp.id
                            )
                        }
                    },
                    onRequestSetDefaultLauncher = {
                        defaultLauncherChooser.launch(SystemActionHelper.createDefaultLauncherIntent(activity))
                    },
                    onContinue = viewModel::completeOnboarding
                )
            }

            // App Action Context Sheet (Long-press any app on Home, Dock, Drawer, or Search)
            AnimatedVisibility(
                visible = contextApp != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                contextApp?.let { app ->
                    AppContextSheet(
                        app = app,
                        homeItem = contextHomeItem,
                        pageCount = settings.homePageCount,
                        iconShape = settings.iconShape,
                        glassmorphismEnabled = settings.glassmorphismEnabled,
                        iconCache = viewModel.iconCache,
                        onAddToHome = { viewModel.addAppToHome(app) },
                        onPinToDock = { viewModel.pinAppToDock(app) },
                        onMoveToNextPage = {
                            contextHomeItem?.let { item ->
                                val nextPage = (item.page + 1) % settings.homePageCount.coerceAtLeast(1)
                                viewModel.moveItemToPage(item.id, nextPage)
                            }
                        },
                        onRemoveFromHome = {
                            contextHomeItem?.let { viewModel.removeHomeItem(it) }
                        },
                        onToggleLock = { viewModel.toggleLockApp(app) },
                        onToggleHide = { viewModel.toggleHideApp(app) },
                        onDismiss = viewModel::dismissAppContextMenu
                    )
                }
            }

            // Privacy Shield Unlock Overlay (PIN + Fingerprint)
            AnimatedVisibility(
                visible = privacyLockedApp != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                privacyLockedApp?.let { targetApp ->
                    PrivacyShieldPinOverlay(
                        title = "Unlock ${targetApp.label}",
                        subtitle = "Enter your 4-digit Privacy Shield PIN",
                        isSetupMode = false,
                        showBiometricButton = settings.privacyBiometricEnabled && biometricAvailable,
                        errorMessage = privacyUnlockError,
                        onPinComplete = viewModel::verifyPrivacyPinAndLaunch,
                        onRequestBiometric = {
                            PrivacyShieldManager.showBiometricPrompt(
                                activity = activity,
                                title = "Unlock ${targetApp.label}",
                                subtitle = "Indradhanush Privacy Shield",
                                onSuccess = { viewModel.onBiometricUnlockSuccess() },
                                onFallbackToPin = {}
                            )
                        },
                        onDismiss = viewModel::dismissPrivacyUnlock
                    )
                }
            }

            // Privacy Shield 4-Digit PIN Setup Overlay
            AnimatedVisibility(
                visible = showSetupPrivacyPin,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PrivacyShieldPinOverlay(
                    title = "Set Privacy Shield PIN",
                    subtitle = "Choose a 4-digit PIN to protect locked apps",
                    isSetupMode = true,
                    showBiometricButton = false,
                    onPinComplete = viewModel::savePrivacyPin,
                    onDismiss = viewModel::dismissSetupPrivacyPin
                )
            }

            // Floating Snackbar Feedback
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp)
            )
        }
    }
}
