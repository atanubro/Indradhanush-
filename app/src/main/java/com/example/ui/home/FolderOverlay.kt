package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.folder.FolderAutoSorter
import com.example.domain.model.AppInfo
import com.example.domain.model.FolderModel
import com.example.domain.model.FolderSortRule
import com.example.domain.model.LauncherSettings
import com.example.launcher.AppIconCache
import com.example.launcher.LauncherHaptics
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.rememberFolderColorPalette
import kotlinx.coroutines.launch

/**
 * Fluid "expand-on-tap" folder overlay transitioning seamlessly from the tapped
 * 2×2 icon group grid bounds into a full blurred overlay screen with spring physics,
 * and collapsing cleanly back to the icon origin on dismiss.
 */
@Composable
fun FolderOverlay(
    folder: FolderModel,
    allApps: List<AppInfo>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    originBounds: Rect? = null,
    onRenameFolder: (String) -> Unit,
    onChangeSortRule: (FolderSortRule) -> Unit = {},
    onLaunchApp: (AppInfo) -> Unit,
    onAddAppToFolder: (AppInfo) -> Unit,
    onRemoveAppFromFolder: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // Spring-driven morph progress: 0f = compact icon group grid at origin, 1f = expanded blurred overlay
    val expansion = remember(folder.id) { Animatable(0f) }
    var isDismissing by remember(folder.id) { mutableStateOf(false) }

    LaunchedEffect(folder.id) {
        expansion.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val animateCollapseAndDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            LauncherHaptics.performGestureComplete(view)
            scope.launch {
                expansion.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 190)
                )
                onDismiss()
            }
        }
    }

    BackHandler(onBack = animateCollapseAndDismiss)

    var titleText by remember(folder.id, folder.title) { mutableStateOf(folder.title) }
    var isEditingTitle by remember { mutableStateOf(false) }
    var showAddAppsPicker by remember { mutableStateOf(false) }
    var editAppsMode by remember { mutableStateOf(false) }

    val sortedFolderApps = remember(folder.apps, settings.folderSortRule) {
        FolderAutoSorter.sortApps(folder.apps, settings.folderSortRule)
    }
    val existingKeys = remember(folder.apps) { folder.apps.map { it.componentKey }.toSet() }
    val availableApps = remember(allApps, existingKeys) {
        allApps.filter { !it.isHidden && it.componentKey !in existingKeys }
    }

    val progress = expansion.value.coerceIn(0f, 1.15f)
    val clampedProgress = progress.coerceIn(0f, 1f)
    val previewGridAlpha = (1f - clampedProgress * 2.5f).coerceIn(0f, 1f)
    val expandedContentAlpha = ((clampedProgress - 0.14f) / 0.86f).coerceIn(0f, 1f)

    val extractedPalette = rememberFolderColorPalette(
        iconCache = iconCache,
        apps = sortedFolderApps,
        enabled = settings.dynamicFolderTintEnabled
    )
    val primaryTint by animateColorAsState(
        targetValue = extractedPalette?.let { Color(it.primaryArgb) } ?: MaterialTheme.colorScheme.primary,
        animationSpec = tween(durationMillis = 360),
        label = "folder_overlay_primary_tint"
    )
    val tertiaryTint by animateColorAsState(
        targetValue = extractedPalette?.let { Color(it.secondaryArgb) } ?: MaterialTheme.colorScheme.tertiary,
        animationSpec = tween(durationMillis = 360),
        label = "folder_overlay_secondary_tint"
    )
    val dynamicSurfaceTint = if (extractedPalette != null) primaryTint else null
    val dynamicBorderColors = if (extractedPalette != null) {
        listOf(
            primaryTint.copy(alpha = 0.62f),
            tertiaryTint.copy(alpha = 0.48f),
            primaryTint.copy(alpha = 0.30f)
        )
    } else null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("folder_blurred_overlay")
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val expandedCardWidthPx = with(density) { minOf(maxWidth - 48.dp, 420.dp).toPx() }.coerceAtLeast(1f)

        // Compute origin-to-center translation and scale factors from the tapped folder icon bounds
        val startScale = if (originBounds != null && originBounds.width > 0f) {
            (originBounds.width / expandedCardWidthPx).coerceIn(0.18f, 0.44f)
        } else {
            0.30f
        }
        val currentScale = startScale + (1f - startScale) * progress

        val originOffsetX = if (originBounds != null) {
            originBounds.center.x - (containerWidthPx * 0.5f)
        } else 0f
        val originOffsetY = if (originBounds != null) {
            originBounds.center.y - (containerHeightPx * 0.5f)
        } else with(density) { 80.dp.toPx() }

        val currentTranslationX = originOffsetX * (1f - clampedProgress)
        val currentTranslationY = originOffsetY * (1f - clampedProgress)
        val animatedCornerRadius = (18f + 14f * clampedProgress).dp

        // Layer 1: Blurred Ambient Overlay Backdrop (paired with HomeScreen blur in MainActivity)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = animateCollapseAndDismiss
                )
        ) {
            if (settings.glassmorphismEnabled && clampedProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(
                            radius = (26f * clampedProgress).dp,
                            edgeTreatment = BlurredEdgeTreatment.Unbounded
                        )
                        .graphicsLayer { alpha = clampedProgress }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primaryTint.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.26f, size.height * 0.30f),
                                radius = size.width * 0.65f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tertiaryTint.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.68f),
                                radius = size.width * 0.60f
                            )
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.54f * clampedProgress))
            )
        }

        // Layer 2: Expanding Folder Container Morphing from 2x2 Icon Group Grid to Full Overlay Card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassSurface(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = currentTranslationX
                        translationY = currentTranslationY
                        scaleX = currentScale
                        scaleY = currentScale
                        alpha = (0.35f + 0.65f * clampedProgress).coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .testTag("folder_popup_card"),
                shape = RoundedCornerShape(animatedCornerRadius),
                glassEnabled = settings.glassmorphismEnabled,
                alpha = 0.88f,
                prismAccentBorder = dynamicBorderColors == null,
                tintColor = dynamicSurfaceTint,
                tintFraction = 0.24f,
                accentBorderColors = dynamicBorderColors
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Morph Source Preview: 2x2 Icon Group Grid visible at the start/end of expansion
                    if (previewGridAlpha > 0.02f) {
                        val previewApps = sortedFolderApps.take(4)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = previewGridAlpha }
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                    previewApps.getOrNull(0)?.let { app ->
                                        AppIconArtwork(
                                            iconCache = iconCache,
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            size = 76.dp,
                                            iconShape = settings.iconShape
                                        )
                                    }
                                    previewApps.getOrNull(1)?.let { app ->
                                        AppIconArtwork(
                                            iconCache = iconCache,
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            size = 76.dp,
                                            iconShape = settings.iconShape
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                    previewApps.getOrNull(2)?.let { app ->
                                        AppIconArtwork(
                                            iconCache = iconCache,
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            size = 76.dp,
                                            iconShape = settings.iconShape
                                        )
                                    }
                                    previewApps.getOrNull(3)?.let { app ->
                                        AppIconArtwork(
                                            iconCache = iconCache,
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            size = 76.dp,
                                            iconShape = settings.iconShape
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Expanded Folder Interactive Content
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .graphicsLayer { alpha = expandedContentAlpha }
                    ) {
                        // Header with inline editable folder title
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (isEditingTitle) {
                                BasicTextField(
                                    value = titleText,
                                    onValueChange = { titleText = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("folder_title_input")
                                )
                                IconButton(
                                    onClick = {
                                        onRenameFolder(titleText)
                                        isEditingTitle = false
                                    },
                                    modifier = Modifier.testTag("folder_title_save_btn")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Save folder name")
                                }
                            } else {
                                Text(
                                    text = folder.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isEditingTitle = true }
                                        .padding(vertical = 4.dp)
                                )
                                Row {
                                    IconButton(
                                        onClick = { isEditingTitle = true },
                                        modifier = Modifier.testTag("folder_rename_btn")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename folder", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(
                                        onClick = { showAddAppsPicker = !showAddAppsPicker },
                                        modifier = Modifier.testTag("folder_add_apps_btn")
                                    ) {
                                        Icon(
                                            if (showAddAppsPicker) Icons.Rounded.Close else Icons.Rounded.Add,
                                            contentDescription = "Add apps to folder"
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (showAddAppsPicker) {
                            Text(
                                text = "Tap an app to add to ${folder.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(availableApps, key = { it.componentKey }) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                LauncherHaptics.performIconTap(view)
                                                onAddAppToFolder(app)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AppIconArtwork(
                                            iconCache = iconCache,
                                            packageName = app.packageName,
                                            activityName = app.activityName,
                                            label = app.label,
                                            size = 38.dp,
                                            iconShape = settings.iconShape
                                        )
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add ${app.label}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        } else {
                            // Automated Folder Sorting rule selector strip
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("folder_sort_rule_strip"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(FolderSortRule.entries) { rule ->
                                    val isRuleSelected = settings.folderSortRule == rule
                                    val ruleIcon = when (rule) {
                                        FolderSortRule.USAGE_FREQUENCY -> Icons.Rounded.LocalFireDepartment
                                        FolderSortRule.INSTALL_DATE -> Icons.Rounded.Schedule
                                        FolderSortRule.ALPHABETICAL -> Icons.Rounded.SortByAlpha
                                        FolderSortRule.MANUAL -> Icons.Rounded.DragIndicator
                                    }
                                    FilterChip(
                                        selected = isRuleSelected,
                                        onClick = {
                                            LauncherHaptics.performSelectionTick(view)
                                            onChangeSortRule(rule)
                                        },
                                        label = {
                                            Text(
                                                text = rule.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isRuleSelected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = ruleIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = primaryTint.copy(alpha = 0.24f),
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                            selectedLeadingIconColor = primaryTint
                                        ),
                                        modifier = Modifier.testTag("folder_sort_rule_${rule.name.lowercase()}")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            val nowMillis = remember(folder.id, settings.folderSortRule) {
                                System.currentTimeMillis()
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 320.dp),
                                contentPadding = PaddingValues(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(sortedFolderApps, key = { it.componentKey }) { app ->
                                    val sortBadge = remember(app, settings.folderSortRule, nowMillis) {
                                        FolderAutoSorter.formatSortBadge(app, settings.folderSortRule, nowMillis)
                                    }
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    LauncherHaptics.performIconTap(view)
                                                    if (editAppsMode) {
                                                        onRemoveAppFromFolder(app)
                                                    } else {
                                                        onLaunchApp(app)
                                                    }
                                                }
                                                .padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                AppIconArtwork(
                                                    iconCache = iconCache,
                                                    packageName = app.packageName,
                                                    activityName = app.activityName,
                                                    label = app.label,
                                                    size = 52.dp,
                                                    iconShape = settings.iconShape,
                                                    isLocked = app.isLocked
                                                )
                                                if (!editAppsMode && sortBadge != null) {
                                                    Surface(
                                                        shape = RoundedCornerShape(99.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                                                        contentColor = MaterialTheme.colorScheme.primary,
                                                        shadowElevation = 2.dp
                                                    ) {
                                                        Text(
                                                            text = sortBadge,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (editAppsMode) {
                                            Surface(
                                                onClick = { onRemoveAppFromFolder(app) },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.error,
                                                contentColor = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Remove ${app.label}",
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    showAddAppsPicker = false
                                    editAppsMode = !editAppsMode
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RemoveCircleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (editAppsMode) "Done Organizing" else "Remove Apps")
                            }
                            TextButton(onClick = animateCollapseAndDismiss) {
                                Text("Close", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
