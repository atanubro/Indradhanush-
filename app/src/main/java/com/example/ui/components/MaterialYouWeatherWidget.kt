package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.WeatherConditionCategory
import com.example.domain.model.WeatherSnapshot
import com.example.domain.model.WeatherUiState
import com.example.launcher.LauncherHaptics
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Custom Material You Weather Widget powered by the OpenWeatherMap API.
 * Dynamically adapts its surface container, tonal gradient, and iconography to both
 * the user's Material You color scheme and live local weather conditions.
 */
@Composable
fun MaterialYouWeatherWidget(
    weatherState: WeatherUiState,
    glassmorphismEnabled: Boolean,
    onDarkWallpaper: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleUnit: () -> Unit,
    onOpenWeatherDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val activeSnapshot = when (weatherState) {
        is WeatherUiState.Ready -> weatherState.snapshot
        is WeatherUiState.Error -> weatherState.lastSnapshot
        else -> null
    }

    val conditionTint = conditionAccentColor(
        category = activeSnapshot?.conditionCategory,
        fallback = MaterialTheme.colorScheme.primary
    )
    val baseContainer = if (glassmorphismEnabled) {
        if (onDarkWallpaper) {
            lerp(MaterialTheme.colorScheme.surfaceContainerHigh, conditionTint, 0.16f).copy(alpha = 0.72f)
        } else {
            lerp(MaterialTheme.colorScheme.surfaceContainerLowest, conditionTint, 0.12f).copy(alpha = 0.84f)
        }
    } else {
        lerp(MaterialTheme.colorScheme.secondaryContainer, conditionTint, 0.12f).copy(alpha = 0.94f)
    }

    val animatedContainer by animateColorAsState(
        targetValue = baseContainer,
        animationSpec = tween(durationMillis = 360),
        label = "weather_widget_container"
    )
    val animatedBorderTint by animateColorAsState(
        targetValue = conditionTint.copy(alpha = if (onDarkWallpaper) 0.42f else 0.28f),
        animationSpec = tween(durationMillis = 360),
        label = "weather_widget_border"
    )
    val primaryTextColor = if (glassmorphismEnabled && onDarkWallpaper) {
        Color(0xFFF8FAFC)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = if (glassmorphismEnabled && onDarkWallpaper) {
        Color(0xFFCBD5E1)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val borderStroke = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                animatedBorderTint,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
            )
        )
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = animatedContainer,
        border = borderStroke,
        tonalElevation = if (glassmorphismEnabled) 2.dp else 4.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("material_you_weather_widget")
    ) {
        when (weatherState) {
            is WeatherUiState.Ready -> {
                ReadyWeatherContent(
                    snapshot = weatherState.snapshot,
                    isRefreshing = weatherState.isRefreshing,
                    accentTint = conditionTint,
                    primaryText = primaryTextColor,
                    secondaryText = secondaryTextColor,
                    onToggleUnit = {
                        LauncherHaptics.performSelectionTick(view)
                        onToggleUnit()
                    },
                    onRefresh = {
                        LauncherHaptics.performIconTap(view)
                        onRefreshWeather()
                    },
                    onCardClick = {
                        LauncherHaptics.performIconTap(view)
                        onOpenWeatherDetails()
                    }
                )
            }

            is WeatherUiState.Error -> {
                if (weatherState.lastSnapshot != null) {
                    ReadyWeatherContent(
                        snapshot = weatherState.lastSnapshot,
                        isRefreshing = false,
                        accentTint = conditionTint,
                        primaryText = primaryTextColor,
                        secondaryText = secondaryTextColor,
                        statusNote = weatherState.message,
                        onToggleUnit = {
                            LauncherHaptics.performSelectionTick(view)
                            onToggleUnit()
                        },
                        onRefresh = {
                            LauncherHaptics.performIconTap(view)
                            onRefreshWeather()
                        },
                        onCardClick = {
                            LauncherHaptics.performIconTap(view)
                            onRefreshWeather()
                        }
                    )
                } else {
                    CompactStatusWeatherRow(
                        icon = Icons.Rounded.CloudOff,
                        iconTint = MaterialTheme.colorScheme.error,
                        title = stringResource(R.string.weather_unavailable_title),
                        subtitle = weatherState.message,
                        primaryText = primaryTextColor,
                        secondaryText = secondaryTextColor,
                        actionLabel = stringResource(R.string.weather_retry),
                        actionTestTag = "weather_retry_btn",
                        onAction = {
                            LauncherHaptics.performIconTap(view)
                            onRefreshWeather()
                        }
                    )
                }
            }

            WeatherUiState.NeedsLocationPermission -> {
                CompactStatusWeatherRow(
                    icon = Icons.Rounded.LocationOn,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.weather_location_title),
                    subtitle = stringResource(R.string.weather_location_subtitle),
                    primaryText = primaryTextColor,
                    secondaryText = secondaryTextColor,
                    actionLabel = stringResource(R.string.weather_enable_location),
                    actionTestTag = "weather_enable_location_btn",
                    onAction = {
                        LauncherHaptics.performIconTap(view)
                        onRequestLocationPermission()
                    }
                )
            }

            WeatherUiState.MissingApiKey -> {
                CompactStatusWeatherRow(
                    icon = Icons.Rounded.VpnKey,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    title = stringResource(R.string.weather_setup_title),
                    subtitle = stringResource(R.string.weather_setup_subtitle),
                    primaryText = primaryTextColor,
                    secondaryText = secondaryTextColor,
                    actionLabel = null,
                    actionTestTag = "weather_missing_key_card",
                    onAction = null
                )
            }

            WeatherUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("weather_loading_state"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.weather_loading_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTextColor
                        )
                        Text(
                            text = stringResource(R.string.weather_loading_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadyWeatherContent(
    snapshot: WeatherSnapshot,
    isRefreshing: Boolean,
    accentTint: Color,
    primaryText: Color,
    secondaryText: Color,
    statusNote: String? = null,
    onToggleUnit: () -> Unit,
    onRefresh: () -> Unit,
    onCardClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Expressive Material You Condition Emblem + Temperature & City
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(accentTint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = conditionIcon(snapshot.conditionCategory),
                    contentDescription = snapshot.conditionDescription,
                    tint = accentTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = snapshot.formattedTemperature,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    letterSpacing = (-1).sp
                ),
                color = primaryText,
                modifier = Modifier.testTag("weather_temperature_text")
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = snapshot.conditionDescription,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("weather_condition_text")
                )
                Text(
                    text = statusNote ?: "${snapshot.locationLabel} • ${snapshot.formattedHighLow}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${snapshot.formattedFeelsLike} • ${snapshot.humidity}% RH",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Right: Compact Unit Toggle (°C/°F) + Refresh Button (accessible 48dp touch area)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Surface(
                onClick = onToggleUnit,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("weather_unit_toggle_btn")
            ) {
                Text(
                    text = snapshot.unitSymbol,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.testTag("weather_refresh_btn")
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = accentTint
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.weather_refresh_cd),
                        tint = secondaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStatusWeatherRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    primaryText: Color,
    secondaryText: Color,
    actionLabel: String?,
    actionTestTag: String,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(iconTint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.width(4.dp))
            FilledTonalButton(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag(actionTestTag)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun conditionIcon(category: WeatherConditionCategory): ImageVector = when (category) {
    WeatherConditionCategory.CLEAR_DAY -> Icons.Rounded.WbSunny
    WeatherConditionCategory.CLEAR_NIGHT -> Icons.Rounded.NightsStay
    WeatherConditionCategory.PARTLY_CLOUDY -> Icons.Rounded.FilterDrama
    WeatherConditionCategory.CLOUDY -> Icons.Rounded.Cloud
    WeatherConditionCategory.DRIZZLE -> Icons.Rounded.Grain
    WeatherConditionCategory.RAIN -> Icons.Rounded.WaterDrop
    WeatherConditionCategory.THUNDERSTORM -> Icons.Rounded.Thunderstorm
    WeatherConditionCategory.SNOW -> Icons.Rounded.AcUnit
    WeatherConditionCategory.ATMOSPHERE -> Icons.Rounded.BlurOn
}

private fun conditionAccentColor(
    category: WeatherConditionCategory?,
    fallback: Color
): Color = when (category) {
    WeatherConditionCategory.CLEAR_DAY -> Color(0xFFF59E0B)
    WeatherConditionCategory.CLEAR_NIGHT -> Color(0xFF818CF8)
    WeatherConditionCategory.PARTLY_CLOUDY -> Color(0xFF38BDF8)
    WeatherConditionCategory.CLOUDY -> Color(0xFF94A3B8)
    WeatherConditionCategory.DRIZZLE -> Color(0xFF22D3EE)
    WeatherConditionCategory.RAIN -> Color(0xFF3B82F6)
    WeatherConditionCategory.THUNDERSTORM -> Color(0xFFA855F7)
    WeatherConditionCategory.SNOW -> Color(0xFF67E8F9)
    WeatherConditionCategory.ATMOSPHERE -> Color(0xFFCBD5E1)
    null -> fallback
}
