package com.example.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SearchQueryHistoryEntity
import com.example.domain.categorizer.AppCategorizer
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.DrawerSortOrder
import com.example.domain.model.LauncherSettings
import com.example.domain.search.RecentSearchEntry
import com.example.domain.search.RecentSearchManager
import com.example.domain.search.TrendingAppSuggestion
import com.example.domain.search.TrendingQueryChip
import com.example.domain.search.TrendingSearchEngine
import com.example.launcher.AppIconCache
import com.example.launcher.LauncherHaptics
import com.example.ui.components.AppIconArtwork
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.drawerDismissGesture
import com.example.ui.theme.LocalUseDarkTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    searchHistory: List<SearchQueryHistoryEntity>,
    recentSearches: List<RecentSearchEntry>,
    onRecordSearch: (query: String, matchedComponentKey: String?) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onChangeSortOrder: (DrawerSortOrder) -> Unit,
    onOpenDrawerSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var showHiddenOnly by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val focusManager = LocalFocusManager.current
    val isSearchActive = isSearchFocused || searchQuery.isNotBlank()

    BackHandler {
        if (searchQuery.isNotEmpty() || isSearchFocused) {
            searchQuery = ""
            focusManager.clearFocus()
        } else {
            onDismiss()
        }
    }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val hiddenCount = remember(apps) { apps.count { it.isHidden } }

    val baseVisibleApps = remember(apps, showHiddenOnly) {
        if (showHiddenOnly) apps.filter { it.isHidden }
        else apps.filter { !it.isHidden }
    }

    val categorizedGroups = remember(baseVisibleApps, settings.drawerSortOrder) {
        AppCategorizer.groupAndSortByCategory(baseVisibleApps, settings.drawerSortOrder)
    }

    val categoryCounts = remember(categorizedGroups) {
        categorizedGroups.entries.map { it.key to it.value.size }
    }

    val effectiveCategory = if (settings.smartDrawerCategoriesEnabled && !showHiddenOnly) {
        selectedCategory
    } else null

    val mostUsedApps = remember(baseVisibleApps) {
        AppCategorizer.mostUsedApps(baseVisibleApps, limit = 5)
    }

    val recentApps = remember(baseVisibleApps) {
        baseVisibleApps
            .filter { it.installTimeMillis > 0L }
            .sortedByDescending { it.installTimeMillis }
            .take(6)
    }

    val sortedFilteredApps = remember(baseVisibleApps, searchQuery, settings.drawerSortOrder, effectiveCategory) {
        val q = searchQuery.trim().lowercase()
        val categoryFiltered = if (effectiveCategory == null) baseVisibleApps else {
            baseVisibleApps.filter { it.categoryHint == effectiveCategory }
        }
        val filtered = if (q.isEmpty()) categoryFiltered else {
            categoryFiltered.filter {
                it.label.lowercase().contains(q) ||
                    it.packageName.lowercase().contains(q) ||
                    it.categoryHint.label.lowercase().contains(q)
            }
        }
        AppCategorizer.sortApps(filtered, settings.drawerSortOrder)
    }

    val trendingSearchApps = remember(searchHistory, baseVisibleApps, searchQuery) {
        TrendingSearchEngine.computeTrendingApps(
            searchHistory = searchHistory,
            installedApps = baseVisibleApps,
            activeQuery = searchQuery,
            limit = 6
        )
    }

    val fallbackTrendingApps = remember(searchHistory, baseVisibleApps) {
        TrendingSearchEngine.computeTrendingApps(
            searchHistory = searchHistory,
            installedApps = baseVisibleApps,
            activeQuery = "",
            limit = 6
        )
    }

    val trendingQueryChips = remember(searchHistory, searchQuery) {
        TrendingSearchEngine.extractTopTrendingQueries(
            searchHistory = searchHistory,
            activeQuery = searchQuery,
            limit = 5
        )
    }

    val suggestedRecentSearches = remember(recentSearches, searchQuery) {
        RecentSearchManager.suggestRecentSearches(
            history = recentSearches,
            activeQuery = searchQuery,
            limit = 6
        )
    }

    val showTrendingSearchesSection = settings.showTrendingSearchesInDrawer &&
        isSearchActive &&
        !showHiddenOnly &&
        (trendingSearchApps.isNotEmpty() || fallbackTrendingApps.isNotEmpty())
    val showRecentSearchesSection = isSearchActive && !showHiddenOnly &&
        (suggestedRecentSearches.isNotEmpty() || (recentSearches.isEmpty() && searchQuery.isBlank()))

    val launchFromDrawer: (AppInfo) -> Unit = { app ->
        if (searchQuery.isNotBlank()) {
            onRecordSearch(app.label, app.componentKey)
        }
        onLaunchApp(app)
    }

    val showGroupedByCategory = settings.smartDrawerCategoriesEnabled &&
        !showHiddenOnly &&
        !isSearchActive &&
        effectiveCategory == null &&
        categorizedGroups.isNotEmpty()

    val showSmartStrips = !isSearchActive && !showHiddenOnly && effectiveCategory == null &&
        ((settings.showFrequentAppsInDrawer && mostUsedApps.isNotEmpty()) ||
            (settings.showRecentAppsInDrawer && recentApps.isNotEmpty()))

    val letterIndexMap = remember(sortedFilteredApps, showSmartStrips, showGroupedByCategory, showRecentSearchesSection) {
        if (showGroupedByCategory || showRecentSearchesSection) {
            emptyMap()
        } else {
            val headerOffset = if (showSmartStrips) 2 else 0
            val map = LinkedHashMap<Char, Int>()
            sortedFilteredApps.forEachIndexed { index, app ->
                val letter = app.initialLetter
                if (!map.containsKey(letter)) {
                    map[letter] = index + headerOffset
                }
            }
            map
        }
    }

    val cols = settings.drawerColumns.coerceIn(3, 6)
    val darkTheme = LocalUseDarkTheme.current
    val view = LocalView.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_drawer_screen")
    ) {
        // Layer 1: Premium Frosted Glass Blur Mask + Translucent Surface Container
        AppDrawerFrostedBackdrop(
            glassmorphismEnabled = settings.glassmorphismEnabled,
            darkTheme = darkTheme
        )

        // Layer 2: Crisp Foreground App Drawer Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Swipe-Down Dismiss Handle with Haptic Feedback
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawerDismissGesture(onDismiss = onDismiss)
                    .padding(top = 8.dp, bottom = 2.dp)
                    .testTag("drawer_dismiss_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = if (darkTheme) 0.42f else 0.34f
                            )
                        )
                )
            }

            // Drawer Header & Frosted Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (showHiddenOnly) "Search hidden apps…"
                            else "Search ${baseVisibleApps.size} apps or categories…"
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty() || isSearchFocused) {
                            IconButton(
                                onClick = {
                                    if (searchQuery.isNotEmpty()) {
                                        searchQuery = ""
                                    } else {
                                        focusManager.clearFocus()
                                    }
                                },
                                modifier = Modifier.testTag("drawer_clear_search_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val trimmed = searchQuery.trim()
                            if (trimmed.isNotEmpty()) {
                                val exactOrSingleMatch = sortedFilteredApps.firstOrNull {
                                    it.label.equals(trimmed, ignoreCase = true)
                                } ?: sortedFilteredApps.singleOrNull()
                                onRecordSearch(
                                    exactOrSingleMatch?.label ?: trimmed,
                                    exactOrSingleMatch?.componentKey
                                )
                            }
                            focusManager.clearFocus()
                        }
                    ),
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                            alpha = if (settings.glassmorphismEnabled) 0.56f else 0.92f
                        ),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(
                            alpha = if (settings.glassmorphismEnabled) 0.46f else 0.88f
                        ),
                        unfocusedBorderColor = if (darkTheme) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isSearchFocused = it.isFocused }
                        .testTag("drawer_search_input")
                )

                // Sort Picker Menu
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("drawer_sort_btn")
                    ) {
                        Icon(Icons.Rounded.SortByAlpha, contentDescription = "Sort apps")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DrawerSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = order.label,
                                        fontWeight = if (order == settings.drawerSortOrder) FontWeight.Bold else FontWeight.Normal,
                                        color = if (order == settings.drawerSortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onChangeSortOrder(order)
                                    showSortMenu = false
                                }
                            )
                        }
                        if (hiddenCount > 0 || showHiddenOnly) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (showHiddenOnly) "Show Regular Apps" else "Hidden Apps ($hiddenCount)")
                                },
                                leadingIcon = {
                                    Icon(
                                        if (showHiddenOnly) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showHiddenOnly = !showHiddenOnly
                                    showSortMenu = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Drawer Settings") },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = {
                                showSortMenu = false
                                onOpenDrawerSettings()
                            }
                        )
                    }
                }

                IconButton(
                    onClick = {
                        LauncherHaptics.performGestureComplete(view)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("drawer_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close App Drawer")
                }
            }

            // Smart App Category Filter Bar (Social, Games, Productivity, Tools)
            if (settings.smartDrawerCategoriesEnabled && !showHiddenOnly && categoryCounts.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("drawer_smart_categories_row"),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "cat_all") {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = {
                                LauncherHaptics.performSelectionTick(view)
                                selectedCategory = null
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("All (${baseVisibleApps.size})") },
                            modifier = Modifier.testTag("drawer_cat_all")
                        )
                    }
                    items(categoryCounts, key = { it.first.name }) { (category, count) ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                LauncherHaptics.performSelectionTick(view)
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                            leadingIcon = {
                                Icon(categoryIcon(category), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("${category.label} ($count)") },
                            modifier = Modifier.testTag("drawer_cat_${category.name.lowercase()}")
                        )
                    }
                }
            }

            if (showHiddenOnly) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Viewing hidden apps — long-press any app to unhide",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showHiddenOnly = false }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Main Drawer Grid + Alphabetical Fast Index Rail
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (sortedFilteredApps.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AnimatedVisibility(visible = showTrendingSearchesSection) {
                            TrendingSearchesSectionCard(
                                suggestions = trendingSearchApps.ifEmpty { fallbackTrendingApps },
                                trendingQueries = trendingQueryChips,
                                hasSearchHistory = searchHistory.isNotEmpty(),
                                settings = settings,
                                iconCache = iconCache,
                                onSelectTrendingQuery = { chip ->
                                    searchQuery = chip.displayQuery
                                    onRecordSearch(chip.displayQuery, chip.matchedComponentKey)
                                },
                                onLaunchTrending = { suggestion ->
                                    onRecordSearch(suggestion.app.label, suggestion.app.componentKey)
                                    onLaunchApp(suggestion.app)
                                },
                                onLongPressApp = onLongPressApp
                            )
                        }
                        AnimatedVisibility(visible = showRecentSearchesSection) {
                            RecentSearchesSectionCard(
                                suggestions = suggestedRecentSearches,
                                hasAnyHistory = recentSearches.isNotEmpty(),
                                apps = baseVisibleApps,
                                settings = settings,
                                iconCache = iconCache,
                                onSelectSuggestion = { entry ->
                                    val matched = RecentSearchManager.findMatchingApp(entry, baseVisibleApps)
                                    searchQuery = entry.query
                                    onRecordSearch(entry.query, matched?.componentKey)
                                },
                                onRemoveSuggestion = { entry ->
                                    onRemoveRecentSearch(entry.query)
                                },
                                onClearAll = onClearRecentSearches
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (showHiddenOnly) "No hidden apps" else "No matching applications",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                } else {
                    val showAlphaRail = !showGroupedByCategory &&
                        !isSearchActive &&
                        settings.showAlphabetRail &&
                        settings.drawerSortOrder == DrawerSortOrder.ALPHABETICAL_ASC &&
                        letterIndexMap.size > 3 &&
                        searchQuery.isBlank()

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cols),
                        state = gridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("drawer_app_grid"),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = if (showAlphaRail) 4.dp else 14.dp,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (showTrendingSearchesSection) {
                            item(span = { GridItemSpan(cols) }, key = "trending_searches_section") {
                                TrendingSearchesSectionCard(
                                    suggestions = trendingSearchApps.ifEmpty { fallbackTrendingApps },
                                    trendingQueries = trendingQueryChips,
                                    hasSearchHistory = searchHistory.isNotEmpty(),
                                    settings = settings,
                                    iconCache = iconCache,
                                    onSelectTrendingQuery = { chip ->
                                        searchQuery = chip.displayQuery
                                        onRecordSearch(chip.displayQuery, chip.matchedComponentKey)
                                    },
                                    onLaunchTrending = { suggestion ->
                                        onRecordSearch(suggestion.app.label, suggestion.app.componentKey)
                                        onLaunchApp(suggestion.app)
                                    },
                                    onLongPressApp = onLongPressApp
                                )
                            }
                        }

                        if (showRecentSearchesSection) {
                            item(span = { GridItemSpan(cols) }, key = "recent_searches_section") {
                                RecentSearchesSectionCard(
                                    suggestions = suggestedRecentSearches,
                                    hasAnyHistory = recentSearches.isNotEmpty(),
                                    apps = baseVisibleApps,
                                    settings = settings,
                                    iconCache = iconCache,
                                    onSelectSuggestion = { entry ->
                                        val matched = RecentSearchManager.findMatchingApp(entry, baseVisibleApps)
                                        searchQuery = entry.query
                                        onRecordSearch(entry.query, matched?.componentKey)
                                    },
                                    onRemoveSuggestion = { entry ->
                                        onRemoveRecentSearch(entry.query)
                                    },
                                    onClearAll = onClearRecentSearches
                                )
                            }
                        }

                        if (isSearchActive && searchQuery.isNotBlank()) {
                            item(span = { GridItemSpan(cols) }, key = "search_results_header") {
                                Text(
                                    text = "Search Results (${sortedFilteredApps.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                                )
                            }
                        }

                        if (showSmartStrips) {
                            item(span = { GridItemSpan(cols) }, key = "smart_strips_section") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (settings.showFrequentAppsInDrawer && mostUsedApps.isNotEmpty()) {
                                        MostUsedSectionCard(
                                            apps = mostUsedApps,
                                            settings = settings,
                                            iconCache = iconCache,
                                            onLaunch = launchFromDrawer,
                                            onLongPress = onLongPressApp
                                        )
                                    }
                                    if (settings.showRecentAppsInDrawer && recentApps.isNotEmpty()) {
                                        SmartAppStripCard(
                                            title = "Recently Installed",
                                            apps = recentApps,
                                            settings = settings,
                                            iconCache = iconCache,
                                            onLaunch = launchFromDrawer,
                                            onLongPress = onLongPressApp
                                        )
                                    }
                                }
                            }
                        }

                        if (showGroupedByCategory) {
                            categorizedGroups.forEach { (category, categoryApps) ->
                                item(
                                    span = { GridItemSpan(cols) },
                                    key = "cat_header_${category.name}"
                                ) {
                                    CategorySectionHeader(
                                        category = category,
                                        count = categoryApps.size,
                                        glassmorphismEnabled = settings.glassmorphismEnabled,
                                        onClick = { selectedCategory = category }
                                    )
                                }
                                items(
                                    items = categoryApps,
                                    key = { "${category.name}_${it.componentKey}" }
                                ) { app ->
                                    DrawerAppCell(
                                        app = app,
                                        settings = settings,
                                        iconCache = iconCache,
                                        onClick = { launchFromDrawer(app) },
                                        onLongClick = { onLongPressApp(app) }
                                    )
                                }
                            }
                        } else {
                            if (showSmartStrips) {
                                item(span = { GridItemSpan(cols) }, key = "all_apps_divider_header") {
                                    Text(
                                        text = "All Applications",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                    )
                                }
                            }
                            items(
                                items = sortedFilteredApps,
                                key = { it.componentKey }
                            ) { app ->
                                DrawerAppCell(
                                    app = app,
                                    settings = settings,
                                    iconCache = iconCache,
                                    onClick = { launchFromDrawer(app) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                            }
                        }
                    }

                    // A–Z Fast Navigation Rail (shown in flat alphabetical mode)
                    if (showAlphaRail) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(26.dp)
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            letterIndexMap.keys.forEach { letter ->
                                Text(
                                    text = letter.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            LauncherHaptics.performSelectionTick(view)
                                            letterIndexMap[letter]?.let { idx ->
                                                scope.launch { gridState.animateScrollToItem(idx) }
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Premium frosted-glass surface container for the App Drawer.
 * Applies a hardware-accelerated Compose `Modifier.blur` mask over diffused Material You
 * spectrum light accents combined with a translucent glass scrim so foreground icons stay crisp.
 */
@Composable
private fun AppDrawerFrostedBackdrop(
    glassmorphismEnabled: Boolean,
    darkTheme: Boolean
) {
    val primaryTint = MaterialTheme.colorScheme.primary
    val tertiaryTint = MaterialTheme.colorScheme.tertiary
    val surfaceBase = MaterialTheme.colorScheme.surface

    Box(modifier = Modifier.fillMaxSize()) {
        if (glassmorphismEnabled) {
            // Diffused ambient blur mask layer using Compose's blur modifier
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(
                        radius = 30.dp,
                        edgeTreatment = BlurredEdgeTreatment.Unbounded
                    )
                    .testTag("drawer_frosted_blur_mask")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = surfaceBase.copy(alpha = if (darkTheme) 0.56f else 0.64f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryTint.copy(alpha = if (darkTheme) 0.24f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.12f),
                            radius = size.width * 0.72f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiaryTint.copy(alpha = if (darkTheme) 0.20f else 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.86f, size.height * 0.76f),
                            radius = size.width * 0.68f
                        )
                    )
                }
            }

            // Translucent frosted glass surface container scrim with luminous sheen
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = surfaceBase.copy(alpha = if (darkTheme) 0.66f else 0.76f),
                border = BorderStroke(
                    width = 0.8.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (darkTheme) 0.18f else 0.55f),
                            Color.Transparent
                        )
                    )
                )
            ) {}
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))
            )
        }
    }
}

@Composable
private fun CategorySectionHeader(
    category: AppCategory,
    count: Int,
    glassmorphismEnabled: Boolean,
    onClick: () -> Unit
) {
    FrostedGlassSurface(
        shape = RoundedCornerShape(14.dp),
        glassEnabled = glassmorphismEnabled,
        alpha = 0.62f,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("drawer_section_header_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = category.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppCell(
    app: AppInfo,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val view = LocalView.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    LauncherHaptics.performIconTap(view)
                    onClick()
                },
                onLongClick = {
                    LauncherHaptics.performIconLongPress(view)
                    onLongClick()
                }
            )
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("drawer_app_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconArtwork(
            iconCache = iconCache,
            packageName = app.packageName,
            activityName = app.activityName,
            label = app.label,
            size = settings.homeIconSizeDp.coerceIn(44, 60).dp,
            iconShape = settings.iconShape,
            isLocked = app.isLocked
        )
        if (settings.showDrawerLabels) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = settings.iconLabelSizeSp.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MostUsedSectionCard(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit
) {
    val view = LocalView.current
    val hasUsageHistory = remember(apps) { apps.any { it.launchCount > 0 } }

    FrostedGlassSurface(
        shape = RoundedCornerShape(22.dp),
        glassEnabled = settings.glassmorphismEnabled,
        alpha = 0.68f,
        prismAccentBorder = settings.glassmorphismEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_most_used_section")
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Most Used",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (hasUsageHistory) "By launch frequency" else "Adapts as you launch",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(apps, key = { "most_used_${it.componentKey}" }) { app ->
                    Column(
                        modifier = Modifier
                            .width(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    LauncherHaptics.performIconTap(view)
                                    onLaunch(app)
                                },
                                onLongClick = {
                                    LauncherHaptics.performIconLongPress(view)
                                    onLongPress(app)
                                }
                            )
                            .padding(4.dp)
                            .testTag("drawer_most_used_${app.packageName}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            AppIconArtwork(
                                iconCache = iconCache,
                                packageName = app.packageName,
                                activityName = app.activityName,
                                label = app.label,
                                size = 48.dp,
                                iconShape = settings.iconShape,
                                isLocked = app.isLocked
                            )
                            if (app.launchCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    tonalElevation = 2.dp
                                ) {
                                    Text(
                                        text = "${app.launchCount}×",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartAppStripCard(
    title: String,
    apps: List<AppInfo>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit
) {
    val view = LocalView.current
    FrostedGlassSurface(
        shape = RoundedCornerShape(20.dp),
        glassEnabled = settings.glassmorphismEnabled,
        alpha = 0.66f,
        prismAccentBorder = settings.glassmorphismEnabled
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(apps, key = { "strip_${title}_${it.componentKey}" }) { app ->
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    LauncherHaptics.performIconTap(view)
                                    onLaunch(app)
                                },
                                onLongClick = {
                                    LauncherHaptics.performIconLongPress(view)
                                    onLongPress(app)
                                }
                            )
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIconArtwork(
                            iconCache = iconCache,
                            packageName = app.packageName,
                            activityName = app.activityName,
                            label = app.label,
                            size = 46.dp,
                            iconShape = settings.iconShape,
                            isLocked = app.isLocked
                        )
                        Spacer(modifier = Modifier.height(4.dp))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentSearchesSectionCard(
    suggestions: List<RecentSearchEntry>,
    hasAnyHistory: Boolean,
    apps: List<AppInfo>,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onSelectSuggestion: (RecentSearchEntry) -> Unit,
    onRemoveSuggestion: (RecentSearchEntry) -> Unit,
    onClearAll: () -> Unit
) {
    val view = LocalView.current
    FrostedGlassSurface(
        shape = RoundedCornerShape(22.dp),
        glassEnabled = settings.glassmorphismEnabled,
        alpha = 0.72f,
        prismAccentBorder = settings.glassmorphismEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_recent_searches_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Recent Searches",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (hasAnyHistory) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("drawer_clear_recent_searches_btn")
                    )
                } else {
                    Text(
                        text = "Frequently searched",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (suggestions.isEmpty()) {
                Text(
                    text = "Apps you search for will appear here sorted by search frequency for one-tap access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { entry ->
                        val matchedApp = remember(entry.query, apps) {
                            RecentSearchManager.findMatchingApp(entry, apps)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                                alpha = if (settings.glassmorphismEnabled) 0.72f else 0.96f
                            ),
                            border = BorderStroke(
                                width = 0.8.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    LauncherHaptics.performSelectionTick(view)
                                    onSelectSuggestion(entry)
                                }
                                .testTag("drawer_recent_search_${entry.query.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (matchedApp != null) {
                                    AppIconArtwork(
                                        iconCache = iconCache,
                                        packageName = matchedApp.packageName,
                                        activityName = matchedApp.activityName,
                                        label = matchedApp.label,
                                        size = 20.dp,
                                        iconShape = settings.iconShape
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = entry.query,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.searchCount > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ) {
                                        Text(
                                            text = "${entry.searchCount}×",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onRemoveSuggestion(entry) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove ${entry.query}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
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

private fun categoryIcon(category: AppCategory): ImageVector = when (category) {
    AppCategory.SOCIAL -> Icons.Rounded.Groups
    AppCategory.GAMES -> Icons.Rounded.SportsEsports
    AppCategory.PRODUCTIVITY -> Icons.Rounded.WorkOutline
    AppCategory.TOOLS -> Icons.Rounded.Build
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrendingSearchesSectionCard(
    suggestions: List<TrendingAppSuggestion>,
    trendingQueries: List<TrendingQueryChip>,
    hasSearchHistory: Boolean,
    settings: LauncherSettings,
    iconCache: AppIconCache,
    onSelectTrendingQuery: (TrendingQueryChip) -> Unit,
    onLaunchTrending: (TrendingAppSuggestion) -> Unit,
    onLongPressApp: (AppInfo) -> Unit
) {
    val view = LocalView.current
    FrostedGlassSurface(
        shape = RoundedCornerShape(22.dp),
        glassEnabled = settings.glassmorphismEnabled,
        alpha = 0.74f,
        prismAccentBorder = settings.glassmorphismEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_trending_searches_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Trending Searches",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (hasSearchHistory) "Based on search history" else "Popular apps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (trendingQueries.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trendingQueries, key = { "trending_q_${it.normalizedQuery}" }) { chip ->
                        Surface(
                            onClick = {
                                LauncherHaptics.performSelectionTick(view)
                                onSelectTrendingQuery(chip)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.testTag("drawer_trending_query_${chip.normalizedQuery.replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = chip.displayQuery,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                if (chip.searchCount > 1) {
                                    Text(
                                        text = "${chip.searchCount}×",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(suggestions, key = { "trending_${it.app.componentKey}" }) { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                            alpha = if (settings.glassmorphismEnabled) 0.72f else 0.96f
                        ),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .width(88.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = {
                                    LauncherHaptics.performIconTap(view)
                                    onLaunchTrending(suggestion)
                                },
                                onLongClick = {
                                    LauncherHaptics.performIconLongPress(view)
                                    onLongPressApp(suggestion.app)
                                }
                            )
                            .testTag("drawer_trending_app_${suggestion.app.packageName}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            AppIconArtwork(
                                iconCache = iconCache,
                                packageName = suggestion.app.packageName,
                                activityName = suggestion.app.activityName,
                                label = suggestion.app.label,
                                size = 44.dp,
                                iconShape = settings.iconShape,
                                isLocked = suggestion.app.isLocked
                            )
                            Text(
                                text = suggestion.app.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (suggestion.searchHits > 0) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                },
                                contentColor = if (suggestion.searchHits > 0) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            ) {
                                Text(
                                    text = suggestion.reasonBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
