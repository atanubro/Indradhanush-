package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.color.FolderColorPalette
import com.example.domain.folder.FolderAutoSorter
import com.example.domain.model.AppInfo
import com.example.domain.model.FolderModel
import com.example.domain.model.FolderSortRule
import com.example.domain.model.FolderStyle
import com.example.domain.model.IconShape
import com.example.launcher.AdaptiveIconMaskHelper
import com.example.launcher.AppIconCache

fun iconShapeFor(shape: IconShape): Shape = AdaptiveIconMaskHelper.adaptiveIconShape(shape)

@Composable
fun rememberAppIcon(
    iconCache: AppIconCache,
    packageName: String?,
    activityName: String?,
    iconShape: IconShape = IconShape.SYSTEM_DEFAULT,
    useAdaptiveMask: Boolean = true
): ImageBitmap? {
    val activePack by iconCache.activeIconPackFlow.collectAsStateWithLifecycle()
    val key = if (packageName != null && activityName != null) "$packageName/$activityName" else null
    var bitmap by remember(key, activePack, iconShape, useAdaptiveMask) {
        mutableStateOf(
            key?.let {
                if (useAdaptiveMask) iconCache.getCachedMaskedIcon(it, iconShape)
                else iconCache.getCachedIcon(it)
            }
        )
    }

    LaunchedEffect(key, activePack, iconShape, useAdaptiveMask) {
        if (bitmap == null && packageName != null && activityName != null) {
            bitmap = if (useAdaptiveMask) {
                iconCache.loadMaskedAppIcon(packageName, activityName, iconShape)
            } else {
                iconCache.loadAppIcon(packageName, activityName)
            }
        }
    }
    return bitmap
}

@Composable
fun AppIconArtwork(
    iconCache: AppIconCache,
    packageName: String?,
    activityName: String?,
    label: String,
    size: Dp,
    iconShape: IconShape,
    isLocked: Boolean = false,
    useAdaptiveMask: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberAppIcon(
        iconCache = iconCache,
        packageName = packageName,
        activityName = activityName,
        iconShape = iconShape,
        useAdaptiveMask = useAdaptiveMask
    )
    val shape = remember(iconShape) { iconShapeFor(iconShape) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(elevation = 3.dp, shape = shape, clip = false)
                .clip(shape)
                .background(
                    if (useAdaptiveMask && bitmap != null) Color.Transparent
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
        if (isLocked) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked with Privacy Shield",
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AppGridItemContent(
    iconCache: AppIconCache,
    packageName: String?,
    activityName: String?,
    label: String,
    iconSizeDp: Int,
    iconShape: IconShape,
    showLabel: Boolean,
    labelSizeSp: Int,
    onDarkWallpaper: Boolean,
    isLocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppIconArtwork(
            iconCache = iconCache,
            packageName = packageName,
            activityName = activityName,
            label = label,
            size = iconSizeDp.dp,
            iconShape = iconShape,
            isLocked = isLocked
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            WallpaperAwareLabel(
                text = label,
                fontSizeSp = labelSizeSp,
                onDarkWallpaper = onDarkWallpaper
            )
        }
    }
}

@Composable
fun rememberFolderColorPalette(
    iconCache: AppIconCache,
    apps: List<AppInfo>,
    enabled: Boolean = true
): FolderColorPalette? {
    val activePack by iconCache.activeIconPackFlow.collectAsStateWithLifecycle()
    val sampleKey = remember(apps) {
        apps.take(4).joinToString("|") { it.componentKey }
    }

    var palette by remember(sampleKey, activePack, enabled) {
        mutableStateOf(
            if (enabled && apps.isNotEmpty()) iconCache.getCachedFolderPalette(apps)
            else null
        )
    }

    LaunchedEffect(sampleKey, activePack, enabled) {
        if (!enabled || apps.isEmpty()) {
            palette = null
        } else if (palette == null) {
            palette = iconCache.extractFolderPalette(apps)
        }
    }
    return palette
}

@Composable
fun FolderTileContent(
    iconCache: AppIconCache,
    folder: FolderModel?,
    fallbackTitle: String,
    iconSizeDp: Int,
    folderStyle: FolderStyle,
    folderAlpha: Float,
    showLabel: Boolean,
    labelSizeSp: Int,
    onDarkWallpaper: Boolean,
    dynamicColorTintEnabled: Boolean = true,
    folderSortRule: FolderSortRule = FolderSortRule.USAGE_FREQUENCY,
    modifier: Modifier = Modifier
) {
    val shape = when (folderStyle) {
        FolderStyle.CIRCLE_BADGE -> CircleShape
        FolderStyle.FROSTED_GLASS -> RoundedCornerShape(percent = 28)
        FolderStyle.MINIMAL_OUTLINE -> RoundedCornerShape(percent = 26)
        FolderStyle.TINTED_SOLID -> RoundedCornerShape(percent = 28)
    }

    val sortedApps: List<AppInfo> = remember(folder?.apps, folderSortRule) {
        FolderAutoSorter.sortApps(folder?.apps.orEmpty(), folderSortRule)
    }
    val previewApps: List<AppInfo> = sortedApps.take(4)
    val extractedPalette = rememberFolderColorPalette(
        iconCache = iconCache,
        apps = previewApps,
        enabled = dynamicColorTintEnabled
    )
    val dominantColor = extractedPalette?.let { Color(it.primaryArgb) }

    val baseContainerColor = when (folderStyle) {
        FolderStyle.FROSTED_GLASS -> {
            if (onDarkWallpaper) Color(0xFF151C2C).copy(alpha = folderAlpha * 0.85f)
            else Color.White.copy(alpha = folderAlpha * 0.88f)
        }
        FolderStyle.CIRCLE_BADGE -> {
            if (onDarkWallpaper) Color(0xFF1C2438).copy(alpha = folderAlpha)
            else Color.White.copy(alpha = folderAlpha)
        }
        FolderStyle.MINIMAL_OUTLINE -> Color.Transparent
        FolderStyle.TINTED_SOLID -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = folderAlpha)
    }

    val targetContainerColor = if (dominantColor != null) {
        when (folderStyle) {
            FolderStyle.FROSTED_GLASS -> lerp(
                baseContainerColor,
                dominantColor.copy(alpha = baseContainerColor.alpha),
                if (onDarkWallpaper) 0.34f else 0.24f
            )
            FolderStyle.CIRCLE_BADGE -> lerp(
                baseContainerColor,
                dominantColor.copy(alpha = baseContainerColor.alpha),
                if (onDarkWallpaper) 0.36f else 0.26f
            )
            FolderStyle.TINTED_SOLID -> lerp(
                baseContainerColor,
                dominantColor.copy(alpha = folderAlpha),
                if (onDarkWallpaper) 0.50f else 0.38f
            )
            FolderStyle.MINIMAL_OUTLINE -> dominantColor.copy(alpha = 0.14f)
        }
    } else {
        baseContainerColor
    }

    val animatedContainerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(durationMillis = 320),
        label = "folder_tile_bg_tint"
    )

    val targetBorderColor = when {
        dominantColor != null && folderStyle == FolderStyle.MINIMAL_OUTLINE ->
            dominantColor.copy(alpha = 0.82f)
        dominantColor != null ->
            dominantColor.copy(alpha = if (onDarkWallpaper) 0.52f else 0.38f)
        folderStyle == FolderStyle.MINIMAL_OUTLINE ->
            if (onDarkWallpaper) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.4f)
        else ->
            if (onDarkWallpaper) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.1f)
    }

    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 320),
        label = "folder_tile_border_tint"
    )

    val borderStroke = BorderStroke(
        width = if (folderStyle == FolderStyle.MINIMAL_OUTLINE) 1.5.dp else 1.dp,
        color = animatedBorderColor
    )

    val miniSize = ((iconSizeDp - 14) / 2).coerceAtLeast(14).dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(iconSizeDp.dp),
            shape = shape,
            color = animatedContainerColor,
            border = borderStroke,
            shadowElevation = if (folderStyle == FolderStyle.MINIMAL_OUTLINE) 0.dp else 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniFolderAppSlot(iconCache, previewApps.getOrNull(0), miniSize)
                        MiniFolderAppSlot(iconCache, previewApps.getOrNull(1), miniSize)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniFolderAppSlot(iconCache, previewApps.getOrNull(2), miniSize)
                        MiniFolderAppSlot(iconCache, previewApps.getOrNull(3), miniSize)
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            WallpaperAwareLabel(
                text = folder?.title ?: fallbackTitle,
                fontSizeSp = labelSizeSp,
                onDarkWallpaper = onDarkWallpaper
            )
        }
    }
}

@Composable
private fun MiniFolderAppSlot(
    iconCache: AppIconCache,
    app: AppInfo?,
    size: Dp
) {
    if (app == null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.08f))
        )
    } else {
        val bitmap = rememberAppIcon(iconCache, app.packageName, app.activityName)
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(5.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            )
        }
    }
}

@Composable
fun WallpaperAwareLabel(
    text: String,
    fontSizeSp: Int,
    onDarkWallpaper: Boolean,
    modifier: Modifier = Modifier
) {
    val textColor = if (onDarkWallpaper) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val shadowColor = if (onDarkWallpaper) Color(0xCC000000) else Color(0xAAFFFFFF)

    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 3).sp,
            color = textColor,
            shadow = Shadow(
                color = shadowColor,
                offset = Offset(0f, 1.5f),
                blurRadius = 4f
            )
        ),
        modifier = modifier
            .padding(horizontal = 2.dp)
            .border(0.dp, Color.Transparent)
    )
}
