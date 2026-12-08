package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItemModel
import com.example.domain.model.LauncherSettings
import com.example.launcher.AppIconCache
import com.example.launcher.IconPackInfo
import com.example.ui.SettingsSection

@Composable
fun SettingsScreen(
    initialSection: SettingsSection?,
    settings: LauncherSettings,
    installedApps: List<AppInfo>,
    installedIconPacks: List<IconPackInfo>,
    isScanningIconPacks: Boolean,
    iconCache: AppIconCache,
    homeItems: List<HomeItemModel>,
    isDefaultLauncher: Boolean,
    isDeviceAdminActive: Boolean,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onToggleHideApp: (AppInfo) -> Unit,
    onToggleLockApp: (AppInfo) -> Unit,
    onOpenSetupPrivacyPin: () -> Unit,
    onClearPrivacyPin: () -> Unit,
    onSelectIconPack: (String) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onFocusWidgetForResize: (HomeItemModel) -> Unit,
    onRemoveHomeItem: (HomeItemModel) -> Unit,
    onPruneOrphanedWidgets: () -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onOpenLiveWallpaperPicker: () -> Unit,
    onRequestEnableDeviceAdmin: () -> Unit,
    onDisableDeviceAdmin: () -> Unit,
    onCreateSmartFolder: (AppCategory) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSaveInstantSnapshot: () -> Unit,
    onRestoreInstantSnapshot: () -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("launcher_settings_screen")
    ) {
        val isTwoPane = maxWidth >= 700.dp

        BackHandler {
            if (!isTwoPane && activeSection != null) {
                activeSection = null
            } else {
                onDismiss()
            }
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (!isTwoPane && activeSection != null) {
                                activeSection = null
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.testTag("settings_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = if (!isTwoPane && activeSection != null) activeSection!!.title else "Indradhanush Settings",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        if (!isTwoPane && activeSection == null) {
                            Text(
                                text = "Customize every detail of your home screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isTwoPane) {
                    val detailSection = activeSection ?: SettingsSection.HOME_SCREEN
                    Row(modifier = Modifier.weight(1f)) {
                        SettingsSectionList(
                            selectedSection = detailSection,
                            onSelectSection = { activeSection = it },
                            modifier = Modifier
                                .width(300.dp)
                                .fillMaxHeight()
                        )
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp)
                        ) {
                            SettingsSectionContent(
                                section = detailSection,
                                settings = settings,
                                installedApps = installedApps,
                                installedIconPacks = installedIconPacks,
                                isScanningIconPacks = isScanningIconPacks,
                                iconCache = iconCache,
                                homeItems = homeItems,
                                isDefaultLauncher = isDefaultLauncher,
                                isDeviceAdminActive = isDeviceAdminActive,
                                onUpdateSettings = onUpdateSettings,
                                onToggleHideApp = onToggleHideApp,
                                onToggleLockApp = onToggleLockApp,
                                onOpenSetupPrivacyPin = onOpenSetupPrivacyPin,
                                onClearPrivacyPin = onClearPrivacyPin,
                                onSelectIconPack = onSelectIconPack,
                                onRefreshIconPacks = onRefreshIconPacks,
                                onOpenWidgetPicker = onOpenWidgetPicker,
                                onFocusWidgetForResize = onFocusWidgetForResize,
                                onRemoveHomeItem = onRemoveHomeItem,
                                onPruneOrphanedWidgets = onPruneOrphanedWidgets,
                                onPickCustomWallpaper = onPickCustomWallpaper,
                                onOpenLiveWallpaperPicker = onOpenLiveWallpaperPicker,
                                onRequestEnableDeviceAdmin = onRequestEnableDeviceAdmin,
                                onDisableDeviceAdmin = onDisableDeviceAdmin,
                                onCreateSmartFolder = onCreateSmartFolder,
                                onRequestContactsPermission = onRequestContactsPermission,
                                onExportBackup = onExportBackup,
                                onImportBackup = onImportBackup,
                                onSaveInstantSnapshot = onSaveInstantSnapshot,
                                onRestoreInstantSnapshot = onRestoreInstantSnapshot,
                                onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                                onShowMessage = onShowMessage
                            )
                        }
                    }
                } else {
                    if (activeSection == null) {
                        SettingsSectionList(
                            selectedSection = null,
                            onSelectSection = { activeSection = it },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            SettingsSectionContent(
                                section = activeSection!!,
                                settings = settings,
                                installedApps = installedApps,
                                installedIconPacks = installedIconPacks,
                                isScanningIconPacks = isScanningIconPacks,
                                iconCache = iconCache,
                                homeItems = homeItems,
                                isDefaultLauncher = isDefaultLauncher,
                                isDeviceAdminActive = isDeviceAdminActive,
                                onUpdateSettings = onUpdateSettings,
                                onToggleHideApp = onToggleHideApp,
                                onToggleLockApp = onToggleLockApp,
                                onOpenSetupPrivacyPin = onOpenSetupPrivacyPin,
                                onClearPrivacyPin = onClearPrivacyPin,
                                onSelectIconPack = onSelectIconPack,
                                onRefreshIconPacks = onRefreshIconPacks,
                                onOpenWidgetPicker = onOpenWidgetPicker,
                                onFocusWidgetForResize = onFocusWidgetForResize,
                                onRemoveHomeItem = onRemoveHomeItem,
                                onPruneOrphanedWidgets = onPruneOrphanedWidgets,
                                onPickCustomWallpaper = onPickCustomWallpaper,
                                onOpenLiveWallpaperPicker = onOpenLiveWallpaperPicker,
                                onRequestEnableDeviceAdmin = onRequestEnableDeviceAdmin,
                                onDisableDeviceAdmin = onDisableDeviceAdmin,
                                onCreateSmartFolder = onCreateSmartFolder,
                                onRequestContactsPermission = onRequestContactsPermission,
                                onExportBackup = onExportBackup,
                                onImportBackup = onImportBackup,
                                onSaveInstantSnapshot = onSaveInstantSnapshot,
                                onRestoreInstantSnapshot = onRestoreInstantSnapshot,
                                onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                                onShowMessage = onShowMessage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionList(
    selectedSection: SettingsSection?,
    onSelectSection: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(SettingsSection.entries, key = { it.name }) { section ->
            val isSelected = selectedSection == section
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSection(section) }
                    .testTag("settings_section_${section.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = sectionIcon(section),
                                contentDescription = section.title,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = section.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun sectionIcon(section: SettingsSection): ImageVector = when (section) {
    SettingsSection.HOME_SCREEN -> Icons.Rounded.Home
    SettingsSection.APP_DRAWER -> Icons.Rounded.Apps
    SettingsSection.WIDGETS -> Icons.Rounded.Widgets
    SettingsSection.ICONS_THEMES -> Icons.Rounded.Palette
    SettingsSection.WALLPAPER -> Icons.Rounded.Wallpaper
    SettingsSection.GESTURES -> Icons.Rounded.Swipe
    SettingsSection.FOLDERS -> Icons.Rounded.Folder
    SettingsSection.SEARCH -> Icons.Rounded.Search
    SettingsSection.BACKUP_RESTORE -> Icons.Rounded.Backup
    SettingsSection.ABOUT -> Icons.Rounded.Info
}
