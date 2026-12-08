package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItemModel
import com.example.domain.model.IconShape
import com.example.launcher.AppIconCache
import com.example.launcher.SystemActionHelper
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.FrostedGlassSurface

@Composable
fun AppContextSheet(
    app: AppInfo,
    homeItem: HomeItemModel?,
    pageCount: Int,
    iconShape: IconShape,
    glassmorphismEnabled: Boolean,
    iconCache: AppIconCache,
    onAddToHome: () -> Unit,
    onPinToDock: () -> Unit,
    onMoveToNextPage: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleHide: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val shortcuts = remember(app.packageName) {
        SystemActionHelper.queryAppShortcuts(context, app.packageName)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        FrostedGlassSurface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("app_context_sheet"),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            glassEnabled = glassmorphismEnabled,
            alpha = 0.92f,
            prismAccentBorder = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppIconArtwork(
                        iconCache = iconCache,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        label = app.label,
                        size = 48.dp,
                        iconShape = iconShape
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                // Real Android App Shortcuts (available when Indradhanush is active default launcher)
                if (shortcuts.isNotEmpty()) {
                    Text(
                        text = "App Shortcuts",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    shortcuts.forEach { shortcut ->
                        ContextSheetActionRow(
                            icon = Icons.Rounded.Bolt,
                            label = shortcut.shortLabel,
                            tag = "shortcut_${shortcut.id}",
                            onClick = {
                                SystemActionHelper.launchAppShortcut(context, shortcut)
                                onDismiss()
                            }
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                if (homeItem == null) {
                    ContextSheetActionRow(
                        icon = Icons.Rounded.Home,
                        label = "Add to Home Screen",
                        tag = "context_add_home",
                        onClick = {
                            onAddToHome()
                            onDismiss()
                        }
                    )
                    ContextSheetActionRow(
                        icon = Icons.Rounded.Dock,
                        label = "Pin to Dock",
                        tag = "context_pin_dock",
                        onClick = {
                            onPinToDock()
                            onDismiss()
                        }
                    )
                } else {
                    if (!homeItem.isInDock && pageCount > 1) {
                        ContextSheetActionRow(
                            icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                            label = "Move to Next Home Page",
                            tag = "context_move_next_page",
                            onClick = {
                                onMoveToNextPage()
                                onDismiss()
                            }
                        )
                    }
                    if (!homeItem.isInDock) {
                        ContextSheetActionRow(
                            icon = Icons.Rounded.Dock,
                            label = "Pin to Dock",
                            tag = "context_pin_dock",
                            onClick = {
                                onPinToDock()
                                onDismiss()
                            }
                        )
                    }
                    ContextSheetActionRow(
                        icon = Icons.Rounded.RemoveCircleOutline,
                        label = if (homeItem.isInDock) "Remove from Dock" else "Remove from Home Screen",
                        tag = "context_remove_home",
                        onClick = {
                            onRemoveFromHome()
                            onDismiss()
                        }
                    )
                }

                ContextSheetActionRow(
                    icon = if (app.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    label = if (app.isLocked) "Unlock App (Privacy Shield)" else "Lock App (Privacy Shield)",
                    tint = MaterialTheme.colorScheme.primary,
                    tag = "context_toggle_lock",
                    onClick = {
                        onToggleLock()
                        onDismiss()
                    }
                )

                ContextSheetActionRow(
                    icon = if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    label = if (app.isHidden) "Unhide from App Drawer" else "Hide from App Drawer",
                    tag = "context_toggle_hide",
                    onClick = {
                        onToggleHide()
                        onDismiss()
                    }
                )

                ContextSheetActionRow(
                    icon = Icons.Rounded.Info,
                    label = "App Info",
                    tag = "context_app_info",
                    onClick = {
                        SystemActionHelper.openAppInfo(context, app.packageName)
                        onDismiss()
                    }
                )

                ContextSheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Uninstall",
                    tint = MaterialTheme.colorScheme.error,
                    tag = "context_uninstall",
                    onClick = {
                        SystemActionHelper.requestUninstall(context, app.packageName)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun ContextSheetActionRow(
    icon: ImageVector,
    label: String,
    tag: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 13.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}
