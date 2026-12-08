package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentPalette
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.BuiltInWallpaper
import com.example.domain.model.DrawerSortOrder
import com.example.domain.model.FolderStyle
import com.example.domain.model.GestureAction
import com.example.domain.model.HomeItemModel
import com.example.domain.model.HomeItemType
import com.example.domain.model.IconShape
import com.example.domain.model.LauncherSettings
import com.example.domain.model.PageTransition
import com.example.domain.model.SearchBarPosition
import com.example.domain.model.SearchBarStyle
import com.example.domain.model.SearchProvider
import com.example.domain.model.ThemeMode
import com.example.domain.model.WallpaperSourceType
import com.example.launcher.AdaptiveIconMaskHelper
import com.example.launcher.AppIconCache
import com.example.launcher.IconPackInfo
import com.example.launcher.PrivacyShieldManager
import com.example.launcher.SystemActionHelper
import com.example.ui.SettingsSection
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.BuiltInWallpaperSurface
import com.example.ui.components.builtInWallpaperDrawableRes
import com.example.ui.theme.accentPreviewColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSectionContent(
    section: SettingsSection,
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
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (section) {
            SettingsSection.HOME_SCREEN -> {
                SettingsCard("Workspace Grid & Pages") {
                    SettingsSliderRow(
                        title = "Home Screen Pages",
                        valueLabel = "${settings.homePageCount} pages",
                        value = settings.homePageCount.toFloat(),
                        valueRange = 1f..7f,
                        steps = 5,
                        onValueChange = { v -> onUpdateSettings { it.copy(homePageCount = v.roundToInt()) } }
                    )
                    SettingsSliderRow(
                        title = "Grid Columns",
                        valueLabel = "${settings.gridColumns} columns",
                        value = settings.gridColumns.toFloat(),
                        valueRange = 3f..6f,
                        steps = 2,
                        onValueChange = { v -> onUpdateSettings { it.copy(gridColumns = v.roundToInt()) } }
                    )
                    SettingsSliderRow(
                        title = "Grid Rows",
                        valueLabel = "${settings.gridRows} rows",
                        value = settings.gridRows.toFloat(),
                        valueRange = 4f..7f,
                        steps = 2,
                        onValueChange = { v -> onUpdateSettings { it.copy(gridRows = v.roundToInt()) } }
                    )
                    SettingsSliderRow(
                        title = "Side Margins",
                        valueLabel = "${settings.homeHorizontalMarginDp} dp",
                        value = settings.homeHorizontalMarginDp.toFloat(),
                        valueRange = 4f..28f,
                        onValueChange = { v -> onUpdateSettings { it.copy(homeHorizontalMarginDp = v.roundToInt()) } }
                    )
                    SettingsSwitchRow(
                        title = "Grid Assistant Visualizer",
                        subtitle = "Display temporary alignment guides, center axes, and sibling snap lines while dragging icons or resizing widgets",
                        checked = settings.gridAssistantEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(gridAssistantEnabled = c) } }
                    )
                }

                SettingsCard("Clock, At-a-Glance & Glass UI") {
                    SettingsSwitchRow(
                        title = "Show Clock & Date Header",
                        subtitle = "Minimalist time and date on the primary home page",
                        checked = settings.showClockHeader,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showClockHeader = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Weather & Live Battery Strip",
                        subtitle = "Display quick Weather shortcut and real-time battery status under date",
                        checked = settings.showAtAGlanceWidgets,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showAtAGlanceWidgets = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Frosted Glassmorphism UI",
                        subtitle = "Apply translucent glass surfaces to drawer, folders, search bar, and dock",
                        checked = settings.glassmorphismEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(glassmorphismEnabled = c) } }
                    )
                    SettingsSwitchRow(
                        title = "24-Hour Clock Format",
                        subtitle = "Display time in 24-hour format",
                        checked = settings.use24HourClock,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(use24HourClock = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Page Indicators",
                        subtitle = "Show subtle dots and drawer cue above the dock",
                        checked = settings.showPageIndicators,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showPageIndicators = c) } }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Page Transition Animation", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PageTransition.entries.forEach { t ->
                            FilterChip(
                                selected = settings.pageTransition == t,
                                onClick = { onUpdateSettings { it.copy(pageTransition = t) } },
                                label = { Text(t.label) }
                            )
                        }
                    }
                }

                SettingsCard("App Dock") {
                    SettingsSwitchRow(
                        title = "Show App Dock",
                        subtitle = "Persistent bottom bar across all home screen pages",
                        checked = settings.showDock,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showDock = c) } }
                    )
                    SettingsSliderRow(
                        title = "Dock Icon Slots",
                        valueLabel = "${settings.dockIconCount} apps",
                        value = settings.dockIconCount.toFloat(),
                        valueRange = 3f..6f,
                        steps = 2,
                        onValueChange = { v -> onUpdateSettings { it.copy(dockIconCount = v.roundToInt()) } }
                    )
                    SettingsSliderRow(
                        title = "Dock Icon Size",
                        valueLabel = "${settings.dockIconSizeDp} dp",
                        value = settings.dockIconSizeDp.toFloat(),
                        valueRange = 40f..64f,
                        onValueChange = { v -> onUpdateSettings { it.copy(dockIconSizeDp = v.roundToInt()) } }
                    )
                    SettingsSliderRow(
                        title = "Dock Background Opacity",
                        valueLabel = "${(settings.dockBackgroundAlpha * 100).roundToInt()}%",
                        value = settings.dockBackgroundAlpha,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateSettings { it.copy(dockBackgroundAlpha = v) } }
                    )
                }
            }

            SettingsSection.APP_DRAWER -> {
                val hiddenApps = installedApps.filter { it.isHidden }
                val lockedApps = installedApps.filter { it.isLocked }
                val biometricReady = PrivacyShieldManager.isBiometricAvailable(context)

                SettingsCard("Drawer Layout & Smart Categories") {
                    SettingsSwitchRow(
                        title = "Smart App Categories",
                        subtitle = "Auto-sort apps into Social, Games, Productivity, and Tools using manifest categories",
                        checked = settings.smartDrawerCategoriesEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(smartDrawerCategoriesEnabled = c) } }
                    )
                    SettingsSliderRow(
                        title = "Drawer Columns",
                        valueLabel = "${settings.drawerColumns} columns",
                        value = settings.drawerColumns.toFloat(),
                        valueRange = 3f..6f,
                        steps = 2,
                        onValueChange = { v -> onUpdateSettings { it.copy(drawerColumns = v.roundToInt()) } }
                    )
                    Text("Default Sort Order", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DrawerSortOrder.entries.forEach { order ->
                            FilterChip(
                                selected = settings.drawerSortOrder == order,
                                onClick = { onUpdateSettings { it.copy(drawerSortOrder = order) } },
                                label = { Text(order.label) }
                            )
                        }
                    }
                    SettingsSwitchRow(
                        title = "Most Used Section",
                        subtitle = "Dynamically sort your top apps by launch frequency at the top of the drawer",
                        checked = settings.showFrequentAppsInDrawer,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showFrequentAppsInDrawer = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Recently Installed Strip",
                        subtitle = "Quickly find newly installed applications",
                        checked = settings.showRecentAppsInDrawer,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showRecentAppsInDrawer = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Trending Searches",
                        subtitle = "Suggest popular and frequently searched apps from local Room search history when searching",
                        checked = settings.showTrendingSearchesInDrawer,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showTrendingSearchesInDrawer = c) } }
                    )
                    SettingsSwitchRow(
                        title = "A–Z Fast Scroller Rail",
                        subtitle = "Jump directly to letters when sorted alphabetically",
                        checked = settings.showAlphabetRail,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showAlphabetRail = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Show App Labels",
                        subtitle = "Display application names below drawer icons",
                        checked = settings.showDrawerLabels,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showDrawerLabels = c) } }
                    )
                }

                SettingsCard("Privacy Shield — App Lock (${lockedApps.size})") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.hasPrivacyPin) "4-Digit PIN Configured" else "No Privacy PIN Set",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Long-press any app on your home screen or drawer to lock it behind Fingerprint or PIN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenSetupPrivacyPin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_setup_pin_btn")
                        ) {
                            Text(if (settings.hasPrivacyPin) "Change PIN" else "Set 4-Digit PIN")
                        }
                        if (settings.hasPrivacyPin) {
                            OutlinedButton(
                                onClick = onClearPrivacyPin,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear PIN")
                            }
                        }
                    }
                    SettingsSwitchRow(
                        title = "Fingerprint / Biometric Unlock",
                        subtitle = if (biometricReady) "Prompt device biometrics automatically for locked apps"
                        else "No biometric hardware enrolled on this device — PIN unlock will be used",
                        checked = settings.privacyBiometricEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(privacyBiometricEnabled = c) } }
                    )
                    if (lockedApps.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        lockedApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onToggleLockApp(app) }) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Unlock")
                                }
                            }
                        }
                    }
                }

                SettingsCard("Hidden Applications (${hiddenApps.size})") {
                    if (hiddenApps.isEmpty()) {
                        Text(
                            text = "No apps are currently hidden. Long-press any app in the drawer to hide it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        hiddenApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onToggleHideApp(app) }) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Unhide")
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.WIDGETS -> {
                val activeWidgets = homeItems.filter { it.type == HomeItemType.WIDGET }
                SettingsCard("Widget Styling") {
                    SettingsSliderRow(
                        title = "Widget Corner Radius",
                        valueLabel = "${settings.widgetCornerRadiusDp} dp",
                        value = settings.widgetCornerRadiusDp.toFloat(),
                        valueRange = 0f..32f,
                        onValueChange = { v -> onUpdateSettings { it.copy(widgetCornerRadiusDp = v.roundToInt()) } }
                    )
                    SettingsSliderRow(
                        title = "Widget Cell Padding",
                        valueLabel = "${settings.widgetPaddingDp} dp",
                        value = settings.widgetPaddingDp.toFloat(),
                        valueRange = 0f..14f,
                        onValueChange = { v -> onUpdateSettings { it.copy(widgetPaddingDp = v.roundToInt()) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onOpenWidgetPicker, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Widget")
                        }
                        OutlinedButton(onClick = onPruneOrphanedWidgets, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Clean Host")
                        }
                    }
                }

                SettingsCard("Active Hosted Widgets (${activeWidgets.size})") {
                    if (activeWidgets.isEmpty()) {
                        Text(
                            text = "No widgets added yet. Tap Add Widget above or long-press an empty space on your home screen to add native Android widgets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        activeWidgets.forEach { widget ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(widget.label.ifBlank { "App Widget" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "Page ${widget.page + 1} • ${widget.spanX}×${widget.spanY} cells (ID #${widget.appWidgetId ?: "-"})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { onFocusWidgetForResize(widget) },
                                        modifier = Modifier.testTag("settings_widget_resize_${widget.id}")
                                    ) {
                                        Icon(Icons.Rounded.AspectRatio, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Resize")
                                    }
                                    IconButton(onClick = { onRemoveHomeItem(widget) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove widget", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.ICONS_THEMES -> {
                SettingsCard("Theme & Colors") {
                    Text("Appearance Mode", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsSwitchRow(
                            title = "Material You Dynamic Color",
                            subtitle = "Automatically adapt accents to your system wallpaper palette",
                            checked = settings.useDynamicColor,
                            onCheckedChange = { c -> onUpdateSettings { it.copy(useDynamicColor = c) } }
                        )
                    }
                    Text("Accent Palette", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val selected = !settings.useDynamicColor && settings.accentPalette == palette
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accentPreviewColor(palette))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(useDynamicColor = false, accentPalette = palette)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = palette.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                SettingsCard("Icons & Typography") {
                    Text("Icon Shape", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Select the adaptive icon mask applied across the Home Screen, Dock, and App Drawer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconShapeMaskSelector(
                        selectedShape = settings.iconShape,
                        onSelectShape = { shape -> onUpdateSettings { it.copy(iconShape = shape) } }
                    )
                    SettingsSliderRow(
                        title = "Home Icon Size",
                        valueLabel = "${settings.homeIconSizeDp} dp",
                        value = settings.homeIconSizeDp.toFloat(),
                        valueRange = 40f..68f,
                        onValueChange = { v -> onUpdateSettings { it.copy(homeIconSizeDp = v.roundToInt()) } }
                    )
                    SettingsSwitchRow(
                        title = "Show Home Screen Labels",
                        subtitle = "Display app and folder names under home icons",
                        checked = settings.showHomeLabels,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showHomeLabels = c) } }
                    )
                    SettingsSliderRow(
                        title = "Label Font Size",
                        valueLabel = "${settings.iconLabelSizeSp} sp",
                        value = settings.iconLabelSizeSp.toFloat(),
                        valueRange = 9f..15f,
                        steps = 5,
                        onValueChange = { v -> onUpdateSettings { it.copy(iconLabelSizeSp = v.roundToInt()) } }
                    )
                }

                SettingsCard("Icon Pack Engine") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (installedIconPacks.isEmpty()) "System Default Active"
                                else "${installedIconPacks.size} installed icon pack${if (installedIconPacks.size == 1) "" else "s"} detected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Scans ADW, Nova, Apex, GO & Xperia icon packs and dynamically applies appfilter resources & fallback masks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onRefreshIconPacks,
                            enabled = !isScanningIconPacks,
                            modifier = Modifier.testTag("settings_refresh_icon_packs_btn")
                        ) {
                            if (isScanningIconPacks) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan installed icon packs")
                            }
                        }
                    }

                    // Live Dynamic Icon Preview Strip (updates instantly when icon pack or shape changes)
                    val previewApps = remember(installedApps) {
                        installedApps.filter { !it.isHidden }.take(5)
                    }
                    if (previewApps.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("icon_pack_live_preview_strip")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Live Preview (${if (settings.activeIconPackPackage.isBlank()) "System Default" else installedIconPacks.firstOrNull { it.packageName == settings.activeIconPackPackage }?.label ?: "Custom Pack"})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    previewApps.forEach { app ->
                                        AppIconArtwork(
                                            iconCache = iconCache,
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            size = 44.dp,
                                            iconShape = settings.iconShape
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selectable System Default Card
                    IconPackOptionRow(
                        label = "System Default",
                        subtitle = "Original Android adaptive app icons",
                        packageName = null,
                        iconCache = iconCache,
                        selected = settings.activeIconPackPackage.isBlank(),
                        onClick = { onSelectIconPack("") },
                        testTag = "icon_pack_default"
                    )

                    // Selectable Scanned Installed Icon Pack Cards
                    installedIconPacks.forEach { pack ->
                        val metaParts = buildList {
                            if (pack.mappedIconCount > 0) add("${pack.mappedIconCount} icons")
                            if (pack.hasMaskingSupport) add("Auto-masking")
                            if (pack.versionName.isNotBlank()) add("v${pack.versionName}")
                        }
                        IconPackOptionRow(
                            label = pack.label,
                            subtitle = metaParts.joinToString(" • ").ifBlank { pack.packageName },
                            packageName = pack.packageName,
                            iconCache = iconCache,
                            selected = settings.activeIconPackPackage == pack.packageName,
                            onClick = { onSelectIconPack(pack.packageName) },
                            testTag = "icon_pack_${pack.packageName}"
                        )
                    }

                    if (installedIconPacks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No third-party icon packs detected on this device yet. Install any compatible Android icon pack (Nova, ADW, Apex, or GO format) and tap Refresh to scan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            SettingsSection.WALLPAPER -> {
                SettingsCard("Wallpaper Source") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickCustomWallpaper,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_pick_photo_wallpaper")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Choose Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdateSettings { it.copy(wallpaperSourceType = WallpaperSourceType.SYSTEM_LIVE) }
                                onOpenLiveWallpaperPicker()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_live_wallpaper_btn")
                        ) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("System / Live")
                        }
                    }
                    if (settings.wallpaperSourceType == WallpaperSourceType.SYSTEM_LIVE) {
                        Text(
                            text = "Using transparent window mode to display your Android System or Live Wallpaper directly behind Indradhanush.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                SettingsCard("Built-in Curated Wallpapers") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BuiltInWallpaper.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { wp ->
                                    val selected = settings.wallpaperSourceType == WallpaperSourceType.BUILT_IN &&
                                        settings.builtInWallpaperId == wp.id
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                                .clickable {
                                                    onUpdateSettings {
                                                        it.copy(
                                                            wallpaperSourceType = WallpaperSourceType.BUILT_IN,
                                                            builtInWallpaperId = wp.id
                                                        )
                                                    }
                                                }
                                        ) {
                                            BuiltInWallpaperSurface(
                                                wallpaper = wp,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (selected) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp)
                                                        .size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(wp.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                            val resId = builtInWallpaperDrawableRes(wp)
                                            if (resId != null) {
                                                Text(
                                                    text = "Apply OS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable {
                                                            val ok = SystemActionHelper.applyDrawableToSystemWallpaper(context, resId)
                                                            onShowMessage(if (ok) "Applied ${wp.title} as system wallpaper" else "Could not update system wallpaper")
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                SettingsCard("Wallpaper Effects") {
                    SettingsSliderRow(
                        title = "Wallpaper Dimming",
                        valueLabel = "${(settings.wallpaperDimAlpha * 100).roundToInt()}%",
                        value = settings.wallpaperDimAlpha,
                        valueRange = 0f..0.7f,
                        onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDimAlpha = v) } }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsSliderRow(
                            title = "Wallpaper Blur",
                            valueLabel = "${settings.wallpaperBlurRadiusDp} dp",
                            value = settings.wallpaperBlurRadiusDp.toFloat(),
                            valueRange = 0f..24f,
                            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperBlurRadiusDp = v.roundToInt()) } }
                        )
                    } else {
                        Text(
                            text = "Real-time GPU wallpaper blur requires Android 12 (API 31) or higher.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SettingsSwitchRow(
                        title = "Wallpaper Parallax Scrolling",
                        subtitle = "Gently shift wallpaper depth as you swipe between home pages",
                        checked = settings.wallpaperParallaxEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(wallpaperParallaxEnabled = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Automated Drawer Brightness Filter",
                        subtitle = "Automatically analyze wallpaper luminance and subtly dim the background when the App Drawer is open for frosted glass legibility",
                        checked = settings.autoWallpaperBrightnessFilter,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(autoWallpaperBrightnessFilter = c) } }
                    )
                }
            }

            SettingsSection.GESTURES -> {
                SettingsCard("Home Screen Gestures") {
                    GesturePickerRow(
                        title = "Swipe Up",
                        selected = settings.swipeUpAction,
                        onSelect = { a -> onUpdateSettings { it.copy(swipeUpAction = a) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    GesturePickerRow(
                        title = "Swipe Down",
                        selected = settings.swipeDownAction,
                        onSelect = { a -> onUpdateSettings { it.copy(swipeDownAction = a) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    GesturePickerRow(
                        title = "Double Tap Empty Area",
                        selected = settings.doubleTapAction,
                        onSelect = { a -> onUpdateSettings { it.copy(doubleTapAction = a) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    GesturePickerRow(
                        title = "Two-Finger Pinch",
                        selected = settings.pinchAction,
                        onSelect = { a -> onUpdateSettings { it.copy(pinchAction = a) } }
                    )
                }

                SettingsCard("Double-Tap Screen Lock Permission") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDeviceAdminActive) "Screen Lock Permission Active" else "Optional Permission Not Enabled",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Android requires explicit Device Administrator authorization to lock the screen programmatically. Indradhanush requests only the minimal force-lock policy and never activates it unless you opt in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isDeviceAdminActive) {
                        OutlinedButton(
                            onClick = onDisableDeviceAdmin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Revoke Screen Lock Permission")
                        }
                    } else {
                        Button(
                            onClick = onRequestEnableDeviceAdmin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enable Optional Screen Lock Permission")
                        }
                    }
                }
            }

            SettingsSection.FOLDERS -> {
                SettingsCard("Folder Appearance & Behavior") {
                    Text("Folder Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FolderStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.folderStyle == style,
                                onClick = { onUpdateSettings { it.copy(folderStyle = style) } },
                                label = { Text(style.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Automated Folder Sorting", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = settings.folderSortRule.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.example.domain.model.FolderSortRule.entries.forEach { rule ->
                            FilterChip(
                                selected = settings.folderSortRule == rule,
                                onClick = { onUpdateSettings { it.copy(folderSortRule = rule) } },
                                label = { Text(rule.label) },
                                modifier = Modifier.testTag("settings_folder_sort_${rule.name.lowercase()}")
                            )
                        }
                    }
                    SettingsSliderRow(
                        title = "Folder Tile Opacity",
                        valueLabel = "${(settings.folderBackgroundAlpha * 100).roundToInt()}%",
                        value = settings.folderBackgroundAlpha,
                        valueRange = 0.2f..1f,
                        onValueChange = { v -> onUpdateSettings { it.copy(folderBackgroundAlpha = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Dynamic Icon Color Tinting",
                        subtitle = "Tint folder backgrounds and expanded overlays using the dominant colors of the apps inside",
                        checked = settings.dynamicFolderTintEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(dynamicFolderTintEnabled = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Auto-Close Folder on Launch",
                        subtitle = "Return cleanly to your home screen after opening an app inside a folder",
                        checked = settings.closeFolderOnAppLaunch,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(closeFolderOnAppLaunch = c) } }
                    )
                }

                SettingsCard("Smart Folder Generator") {
                    Text(
                        text = "Automatically group installed apps by category into ready-to-use folders on your home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppCategory.entries.forEach { category ->
                            FilterChip(
                                selected = false,
                                onClick = { onCreateSmartFolder(category) },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Create ${category.label}") }
                            )
                        }
                    }
                }
            }

            SettingsSection.SEARCH -> {
                SettingsCard("Home Search Bar") {
                    Text("Position", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SearchBarPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = settings.searchBarPosition == pos,
                                onClick = { onUpdateSettings { it.copy(searchBarPosition = pos) } },
                                label = { Text(pos.label) }
                            )
                        }
                    }
                    Text("Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SearchBarStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.searchBarStyle == style,
                                onClick = { onUpdateSettings { it.copy(searchBarStyle = style) } },
                                label = { Text(style.label) }
                            )
                        }
                    }
                }

                SettingsCard("Universal Search Sources") {
                    Text("Web Search Provider", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SearchProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = settings.searchProvider == provider,
                                onClick = { onUpdateSettings { it.copy(searchProvider = provider) } },
                                label = { Text(provider.label) }
                            )
                        }
                    }
                    SettingsSwitchRow(
                        title = "Search Android Settings Shortcuts",
                        subtitle = "Match Wi-Fi, Bluetooth, Battery, Display, and System settings",
                        checked = settings.searchSettingsEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(searchSettingsEnabled = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Search Contacts (Optional Permission)",
                        subtitle = "Query local phone contacts directly from Universal Search",
                        checked = settings.searchContactsEnabled,
                        onCheckedChange = { c ->
                            onUpdateSettings { it.copy(searchContactsEnabled = c) }
                            if (c) onRequestContactsPermission()
                        }
                    )
                }
            }

            SettingsSection.BACKUP_RESTORE -> {
                val lastBackupLabel = if (settings.lastBackupTimestamp > 0L) {
                    SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(settings.lastBackupTimestamp))
                } else {
                    "Not backed up yet"
                }

                SettingsCard("Export & Import Layout (JSON)") {
                    Text(
                        text = "Last backup: $lastBackupLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Exports all customization preferences, home pages, dock apps, folders, and hidden apps. Note: Android security prevents restoring third-party AppWidget bindings across different devices or fresh installs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("backup_export_btn")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Export File")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("backup_import_btn")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Import File")
                        }
                    }
                }

                SettingsCard("Automatic Local Recovery (WorkManager)") {
                    SettingsSwitchRow(
                        title = "Daily Automatic Snapshots",
                        subtitle = "Periodically saves a lightweight local recovery copy without background services",
                        checked = settings.autoBackupEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(autoBackupEnabled = c) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onSaveInstantSnapshot, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Save Now")
                        }
                        OutlinedButton(onClick = onRestoreInstantSnapshot, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            SettingsSection.ABOUT -> {
                SettingsCard("Indradhanush") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column {
                            Text("Indradhanush Launcher", style = MaterialTheme.typography.titleMedium)
                            Text("Version 1.0.0 • Jetpack Compose & Material You", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default Home App", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (isDefaultLauncher) "Active default launcher" else "Not set as default home app yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDefaultLauncher) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onRequestSetDefaultLauncher,
                            modifier = Modifier.testTag("about_set_default_btn")
                        ) {
                            Text(if (isDefaultLauncher) "Switch" else "Set Default")
                        }
                    }
                }

                SettingsCard("Android Platform Transparency") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No Root Required", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "• App Shortcuts require Indradhanush to be selected as your Default Home App.\n" +
                                    "• App Widgets use Android's official AppWidgetHost & AppWidgetManager APIs.\n" +
                                    "• Privacy Shield uses native Android BiometricPrompt and SHA-256 hashed PINs.\n" +
                                    "• Double-tap screen lock uses optional Device Admin force-lock only if enabled.\n" +
                                    "• Photo wallpaper selection uses Android's zero-permission Photo Picker.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GesturePickerRow(
    title: String,
    selected: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GestureAction.entries.forEach { action ->
                FilterChip(
                    selected = selected == action,
                    onClick = { onSelect(action) },
                    label = { Text(action.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
private fun IconShapeMaskSelector(
    selectedShape: IconShape,
    onSelectShape: (IconShape) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_icon_shape_selector"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconShape.entries.forEach { shape ->
            val selected = selectedShape == shape
            val maskShape = remember(shape) { AdaptiveIconMaskHelper.adaptiveIconShape(shape) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                },
                border = BorderStroke(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectShape(shape) }
                    .testTag("settings_icon_shape_${shape.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(maskShape)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = if (selected) {
                                            listOf(primaryColor, tertiaryColor)
                                        } else {
                                            listOf(
                                                primaryColor.copy(alpha = 0.55f),
                                                tertiaryColor.copy(alpha = 0.45f)
                                            )
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = shape.label,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (selected) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = shape.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun IconPackOptionRow(
    label: String,
    subtitle: String,
    packageName: String?,
    iconCache: AppIconCache,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    var packIcon by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName) {
        packIcon = packageName?.let { iconCache.loadPackageIcon(it) }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (packIcon != null) {
                    Image(
                        bitmap = packIcon!!,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (packageName == null) Icons.Rounded.Apps else Icons.Rounded.Palette,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active icon pack",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}


