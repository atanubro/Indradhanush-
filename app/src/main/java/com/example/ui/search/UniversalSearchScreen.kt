package com.example.ui.search

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AppInfo
import com.example.domain.model.ContactSearchResult
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SettingShortcutItem
import com.example.launcher.AppIconCache
import com.example.launcher.SystemActionHelper
import com.example.ui.SettingsSection
import com.example.ui.components.AppIconArtwork

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UniversalSearchScreen(
    query: String,
    apps: List<AppInfo>,
    contacts: List<ContactSearchResult>,
    settingsShortcuts: List<SettingShortcutItem>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: (SettingsSection?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val contactsPermissionGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val q = query.trim().lowercase()

    val matchingApps = remember(apps, q) {
        val visible = apps.filter { !it.isHidden }
        if (q.isEmpty()) {
            visible.sortedByDescending { it.launchCount }.take(8)
        } else {
            visible.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }.sortedBy {
                if (it.label.lowercase().startsWith(q)) 0 else 1
            }.take(12)
        }
    }

    val matchingSettings = remember(settingsShortcuts, q, settings.searchSettingsEnabled) {
        if (!settings.searchSettingsEnabled) emptyList()
        else if (q.isEmpty()) settingsShortcuts.take(4)
        else settingsShortcuts.filter { s ->
            s.title.lowercase().contains(q) ||
                s.subtitle.lowercase().contains(q) ||
                s.keywords.any { it.contains(q) }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("universal_search_screen"),
        color = MaterialTheme.colorScheme.background.copy(
            alpha = if (settings.glassmorphismEnabled) 0.86f else 0.98f
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Search Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("search_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to home")
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search apps, settings, or ${settings.searchProvider.label}…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("universal_search_input")
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Actions Strip
                item(key = "quick_actions_row") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                AssistChip(
                                    onClick = { SystemActionHelper.openSystemSettings(context) },
                                    label = { Text("System Settings") },
                                    leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(17.dp)) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = { onOpenSettings(SettingsSection.WALLPAPER) },
                                    label = { Text("Wallpapers") },
                                    leadingIcon = { Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(17.dp)) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = onOpenWidgets,
                                    label = { Text("Add Widget") },
                                    leadingIcon = { Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(17.dp)) }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = { onOpenSettings(null) },
                                    label = { Text("Launcher Settings") },
                                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(17.dp)) }
                                )
                            }
                        }
                    }
                }

                // Web Search Action Card when query is entered
                if (q.isNotEmpty()) {
                    item(key = "web_search_card") {
                        Surface(
                            onClick = {
                                SystemActionHelper.openWebSearch(context, settings.searchProvider, query)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_web_action")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Search \"${query.trim()}\" on ${settings.searchProvider.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Open in default browser",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                // Matching Applications
                if (matchingApps.isNotEmpty()) {
                    item(key = "apps_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (q.isEmpty()) "Suggested Apps" else "Applications",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(matchingApps, key = { it.componentKey }) { app ->
                                        Column(
                                            modifier = Modifier
                                                .width(68.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .combinedClickable(
                                                    onClick = { onLaunchApp(app) },
                                                    onLongClick = { onLongPressApp(app) }
                                                )
                                                .padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            AppIconArtwork(
                                                iconCache = iconCache,
                                                packageName = app.packageName,
                                                activityName = app.activityName,
                                                label = app.label,
                                                size = 48.dp,
                                                iconShape = settings.iconShape,
                                                isLocked = app.isLocked
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Optional Contacts Search
                if (settings.searchContactsEnabled) {
                    if (!contactsPermissionGranted) {
                        item(key = "contacts_permission_card") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Contacts, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Contacts Search Enabled", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Grant Contacts permission to search people directly here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(onClick = onRequestContactsPermission) {
                                        Text("Allow")
                                    }
                                }
                            }
                        }
                    } else if (contacts.isNotEmpty()) {
                        item(key = "contacts_header") {
                            Text(
                                text = "Contacts",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(contacts, key = { "contact_${it.id}_${it.phoneNumber}" }) { contact ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Person, contentDescription = null)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(contact.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            contact.phoneNumber,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { SystemActionHelper.dialPhoneNumber(context, contact.phoneNumber) }) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Call ${contact.name}")
                                    }
                                    IconButton(onClick = { SystemActionHelper.messagePhoneNumber(context, contact.phoneNumber) }) {
                                        Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = "Message ${contact.name}")
                                    }
                                }
                            }
                        }
                    }
                }

                // Android Settings Shortcuts
                if (matchingSettings.isNotEmpty()) {
                    item(key = "settings_shortcuts_header") {
                        Text(
                            text = "Android Settings",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(matchingSettings, key = { "setting_${it.id}" }) { shortcut ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    SystemActionHelper.openSystemSettings(context, shortcut.intentAction)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shortcut.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        shortcut.subtitle,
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
    }
}
