package com.example.data.repository

import com.example.data.local.FolderEntity
import com.example.data.local.FolderItemEntity
import com.example.data.local.HomeItemEntity
import com.example.data.local.LauncherDao
import com.example.domain.grid.GridPlacementEngine
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.FolderModel
import com.example.domain.model.HomeItemModel
import com.example.domain.model.HomeItemType
import com.example.launcher.WidgetHostManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeLayoutRepository @Inject constructor(
    private val dao: LauncherDao,
    private val widgetHostManager: WidgetHostManager
) {
    val homeItemsFlow: Flow<List<HomeItemModel>> = dao.observeAllHomeItems().map { entities ->
        entities.map { it.toDomain() }
    }

    fun observeFolders(appsFlow: Flow<List<AppInfo>>): Flow<Map<Long, FolderModel>> = combine(
        dao.observeFolders(),
        dao.observeAllFolderItems(),
        appsFlow
    ) { folders, folderItems, apps ->
        val appMap = apps.associateBy { it.componentKey }
        val itemsByFolder = folderItems.groupBy { it.folderId }
        folders.associate { folder ->
            val resolvedApps = itemsByFolder[folder.id].orEmpty().mapNotNull { fi ->
                appMap["${fi.packageName}/${fi.activityName}"]
            }
            folder.id to FolderModel(
                id = folder.id,
                title = folder.title,
                apps = resolvedApps
            )
        }
    }

    suspend fun ensureDefaultLayoutSeeded(
        installedApps: List<AppInfo>,
        gridColumns: Int,
        gridRows: Int,
        dockCount: Int
    ) = withContext(Dispatchers.IO) {
        if (installedApps.isEmpty()) return@withContext
        val existing = dao.getAllHomeItemsOnce()
        if (existing.isNotEmpty()) return@withContext

        // Pick common core apps for the dock first
        val dockKeywords = listOf("dialer", "phone", "messaging", "sms", "chrome", "browser", "camera", "settings")
        val dockApps = mutableListOf<AppInfo>()
        for (kw in dockKeywords) {
            if (dockApps.size >= dockCount) break
            val match = installedApps.firstOrNull { app ->
                app !in dockApps && (app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw))
            }
            if (match != null) dockApps.add(match)
        }
        // Fill remaining dock slots from installed apps
        for (app in installedApps) {
            if (dockApps.size >= dockCount) break
            if (app !in dockApps) dockApps.add(app)
        }

        val itemsToInsert = mutableListOf<HomeItemEntity>()
        dockApps.forEachIndexed { idx, app ->
            itemsToInsert.add(
                HomeItemEntity(
                    page = 0,
                    cellX = idx,
                    cellY = 0,
                    spanX = 1,
                    spanY = 1,
                    type = HomeItemType.APP.name,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = app.label,
                    isInDock = true,
                    dockOrder = idx
                )
            )
        }

        // Place a clean row of popular apps near the lower workspace on page 0
        val workspaceCandidates = installedApps.filter { it !in dockApps }.take(gridColumns)
        val bottomRow = (gridRows - 1).coerceAtLeast(0)
        workspaceCandidates.forEachIndexed { col, app ->
            itemsToInsert.add(
                HomeItemEntity(
                    page = 0,
                    cellX = col,
                    cellY = bottomRow,
                    spanX = 1,
                    spanY = 1,
                    type = HomeItemType.APP.name,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = app.label,
                    isInDock = false
                )
            )
        }

        dao.insertHomeItems(itemsToInsert)
    }

    suspend fun addAppToHome(
        app: AppInfo,
        preferredPage: Int,
        totalPages: Int,
        gridColumns: Int,
        gridRows: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getAllHomeItemsOnce().map { it.toDomain() }
        val spot = GridPlacementEngine.findFirstAvailableSpot(
            items = current,
            preferredPage = preferredPage,
            totalPages = totalPages,
            spanX = 1,
            spanY = 1,
            gridColumns = gridColumns,
            gridRows = gridRows
        ) ?: return@withContext false

        dao.insertHomeItem(
            HomeItemEntity(
                page = spot.first,
                cellX = spot.second,
                cellY = spot.third,
                spanX = 1,
                spanY = 1,
                type = HomeItemType.APP.name,
                packageName = app.packageName,
                activityName = app.activityName,
                label = app.label,
                isInDock = false
            )
        )
        true
    }

    suspend fun addAppToDock(app: AppInfo, maxDockCount: Int): Boolean = withContext(Dispatchers.IO) {
        val dockItems = dao.getAllHomeItemsOnce().filter { it.isInDock }.sortedBy { it.dockOrder }
        if (dockItems.any { it.packageName == app.packageName && it.activityName == app.activityName }) {
            return@withContext true
        }
        if (dockItems.size >= maxDockCount) {
            return@withContext false
        }
        val nextOrder = (dockItems.maxOfOrNull { it.dockOrder } ?: -1) + 1
        dao.insertHomeItem(
            HomeItemEntity(
                page = 0,
                cellX = nextOrder,
                cellY = 0,
                spanX = 1,
                spanY = 1,
                type = HomeItemType.APP.name,
                packageName = app.packageName,
                activityName = app.activityName,
                label = app.label,
                isInDock = true,
                dockOrder = nextOrder
            )
        )
        true
    }

    /**
     * Pins a dragged home screen app into the bottom dock at [targetSlotIndex].
     * - If the app is already pinned in the dock, reorders it to [targetSlotIndex].
     * - If the dock has free capacity, moves the dragged item cleanly into the dock.
     * - If the dock is full, swaps the dragged home app with the dock item at [targetSlotIndex]
     *   so drag-and-drop pinning always succeeds gracefully.
     */
    suspend fun pinHomeItemToDock(
        itemId: Long,
        targetSlotIndex: Int,
        maxDockCount: Int
    ): DockPinOutcome = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllHomeItemsOnce()
        val moving = allEntities.firstOrNull { it.id == itemId }
            ?: return@withContext DockPinOutcome.FAILED
        if (moving.type != HomeItemType.APP.name || moving.packageName == null || moving.activityName == null) {
            return@withContext DockPinOutcome.FAILED
        }

        val dockItems = allEntities
            .filter { it.isInDock }
            .sortedBy { it.dockOrder }
            .toMutableList()

        // If already in the dock (same component), simply reorder it cleanly
        val existingSameApp = dockItems.firstOrNull {
            it.packageName == moving.packageName && it.activityName == moving.activityName
        }
        if (existingSameApp != null) {
            dockItems.remove(existingSameApp)
            val insertAt = targetSlotIndex.coerceIn(0, dockItems.size)
            dockItems.add(insertAt, existingSameApp)
            dockItems.forEachIndexed { idx, entity ->
                dao.updateHomeItem(entity.copy(dockOrder = idx, cellX = idx))
            }
            if (existingSameApp.id != moving.id) {
                dao.deleteHomeItemById(moving.id)
            }
            return@withContext DockPinOutcome.REORDERED
        }

        val clampedMax = maxDockCount.coerceIn(1, 6)
        if (dockItems.size < clampedMax) {
            val insertAt = targetSlotIndex.coerceIn(0, dockItems.size)
            val pinnedEntity = moving.copy(
                isInDock = true,
                dockOrder = insertAt,
                page = 0,
                cellX = insertAt,
                cellY = 0
            )
            dockItems.add(insertAt, pinnedEntity)
            dockItems.forEachIndexed { idx, entity ->
                dao.updateHomeItem(entity.copy(isInDock = true, dockOrder = idx, cellX = idx))
            }
            return@withContext DockPinOutcome.PINNED(moving.label)
        } else {
            // Dock is full — swap with the targeted dock slot so the displaced app moves to the vacated home cell
            val swapIndex = targetSlotIndex.coerceIn(0, (dockItems.size - 1).coerceAtLeast(0))
            val displaced = dockItems[swapIndex]
            dao.updateHomeItem(
                displaced.copy(
                    isInDock = false,
                    dockOrder = 0,
                    page = moving.page,
                    cellX = moving.cellX,
                    cellY = moving.cellY
                )
            )
            dao.updateHomeItem(
                moving.copy(
                    isInDock = true,
                    dockOrder = swapIndex,
                    page = 0,
                    cellX = swapIndex,
                    cellY = 0
                )
            )
            return@withContext DockPinOutcome.SWAPPED(moving.label, displaced.label)
        }
    }

    suspend fun reorderDockItem(
        itemId: Long,
        targetSlotIndex: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val dockItems = dao.getAllHomeItemsOnce()
            .filter { it.isInDock }
            .sortedBy { it.dockOrder }
            .toMutableList()
        val currentIdx = dockItems.indexOfFirst { it.id == itemId }
        if (currentIdx < 0) return@withContext false
        val clampedTarget = targetSlotIndex.coerceIn(0, (dockItems.size - 1).coerceAtLeast(0))
        if (currentIdx == clampedTarget) return@withContext false

        val moved = dockItems.removeAt(currentIdx)
        dockItems.add(clampedTarget, moved)
        dockItems.forEachIndexed { idx, entity ->
            dao.updateHomeItem(entity.copy(dockOrder = idx, cellX = idx))
        }
        true
    }

    suspend fun unpinDockItemToHome(
        itemId: Long,
        preferredPage: Int,
        totalPages: Int,
        gridColumns: Int,
        gridRows: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllHomeItemsOnce()
        val target = allEntities.firstOrNull { it.id == itemId && it.isInDock }
            ?: return@withContext false
        val spot = GridPlacementEngine.findFirstAvailableSpot(
            items = allEntities.map { it.toDomain() },
            preferredPage = preferredPage,
            totalPages = totalPages,
            spanX = 1,
            spanY = 1,
            gridColumns = gridColumns,
            gridRows = gridRows,
            ignoreItemId = target.id
        ) ?: return@withContext false

        dao.updateHomeItem(
            target.copy(
                isInDock = false,
                dockOrder = 0,
                page = spot.first,
                cellX = spot.second,
                cellY = spot.third
            )
        )
        // Re-pack remaining dock orders cleanly
        val remainingDock = allEntities
            .filter { it.isInDock && it.id != target.id }
            .sortedBy { it.dockOrder }
        remainingDock.forEachIndexed { idx, entity ->
            dao.updateHomeItem(entity.copy(dockOrder = idx, cellX = idx))
        }
        true
    }

    suspend fun addWidgetToHome(
        appWidgetId: Int,
        providerComponent: String,
        label: String,
        preferredPage: Int,
        totalPages: Int,
        spanX: Int,
        spanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): Long? = withContext(Dispatchers.IO) {
        val current = dao.getAllHomeItemsOnce().map { it.toDomain() }
        val spot = GridPlacementEngine.findFirstAvailableSpot(
            items = current,
            preferredPage = preferredPage,
            totalPages = totalPages,
            spanX = spanX,
            spanY = spanY,
            gridColumns = gridColumns,
            gridRows = gridRows
        ) ?: return@withContext null

        dao.insertHomeItem(
            HomeItemEntity(
                page = spot.first,
                cellX = spot.second,
                cellY = spot.third,
                spanX = spanX.coerceIn(1, gridColumns),
                spanY = spanY.coerceIn(1, gridRows),
                type = HomeItemType.WIDGET.name,
                label = label,
                appWidgetId = appWidgetId,
                widgetProviderComponent = providerComponent,
                isInDock = false
            )
        )
    }

    suspend fun moveOrMergeItem(
        itemId: Long,
        targetPage: Int,
        targetCellX: Int,
        targetCellY: Int,
        gridColumns: Int,
        gridRows: Int
    ): MoveOutcome = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllHomeItemsOnce()
        val allModels = allEntities.map { it.toDomain() }
        val moving = allEntities.firstOrNull { it.id == itemId } ?: return@withContext MoveOutcome.FAILED
        val movingModel = moving.toDomain()

        // Check if dropping directly on another 1x1 item for folder creation/merge
        val occupant = GridPlacementEngine.findItemAtCell(allModels, targetPage, targetCellX, targetCellY)
        if (occupant != null && occupant.id != moving.id && movingModel.type == HomeItemType.APP) {
            if (occupant.type == HomeItemType.APP &&
                occupant.packageName != null && occupant.activityName != null &&
                moving.packageName != null && moving.activityName != null
            ) {
                val folderId = dao.insertFolder(FolderEntity(title = "Folder"))
                dao.insertFolderItem(
                    FolderItemEntity(
                        folderId = folderId,
                        packageName = occupant.packageName,
                        activityName = occupant.activityName,
                        position = 0
                    )
                )
                dao.insertFolderItem(
                    FolderItemEntity(
                        folderId = folderId,
                        packageName = moving.packageName,
                        activityName = moving.activityName,
                        position = 1
                    )
                )
                // Replace occupant with folder item and delete moved app item
                val occEntity = allEntities.first { it.id == occupant.id }
                dao.updateHomeItem(
                    occEntity.copy(
                        type = HomeItemType.FOLDER.name,
                        packageName = null,
                        activityName = null,
                        label = "Folder",
                        folderId = folderId
                    )
                )
                dao.deleteHomeItemById(moving.id)
                return@withContext MoveOutcome.CREATED_FOLDER(folderId)
            } else if (occupant.type == HomeItemType.FOLDER &&
                occupant.folderId != null &&
                moving.packageName != null && moving.activityName != null
            ) {
                val existingInFolder = dao.getFolderItemsOnce(occupant.folderId)
                val alreadyExists = existingInFolder.any {
                    it.packageName == moving.packageName && it.activityName == moving.activityName
                }
                if (!alreadyExists) {
                    dao.insertFolderItem(
                        FolderItemEntity(
                            folderId = occupant.folderId,
                            packageName = moving.packageName,
                            activityName = moving.activityName,
                            position = existingInFolder.size
                        )
                    )
                }
                dao.deleteHomeItemById(moving.id)
                return@withContext MoveOutcome.ADDED_TO_FOLDER(occupant.folderId)
            }
        }

        // Standard grid move with collision check
        val canPlace = GridPlacementEngine.canPlaceItem(
            items = allModels,
            page = targetPage,
            cellX = targetCellX,
            cellY = targetCellY,
            spanX = moving.spanX,
            spanY = moving.spanY,
            gridColumns = gridColumns,
            gridRows = gridRows,
            ignoreItemId = moving.id
        )
        if (!canPlace) return@withContext MoveOutcome.BLOCKED

        dao.updateHomeItem(
            moving.copy(
                page = targetPage,
                cellX = targetCellX,
                cellY = targetCellY,
                isInDock = false
            )
        )
        MoveOutcome.MOVED
    }

    suspend fun resizeWidget(
        itemId: Long,
        newSpanX: Int,
        newSpanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllHomeItemsOnce()
        val target = allEntities.firstOrNull { it.id == itemId } ?: return@withContext false
        val placement = GridPlacementEngine.findBestPlacementForResize(
            items = allEntities.map { it.toDomain() },
            item = target.toDomain(),
            targetSpanX = newSpanX,
            targetSpanY = newSpanY,
            gridColumns = gridColumns,
            gridRows = gridRows
        ) ?: return@withContext false

        dao.updateHomeItem(
            target.copy(
                cellX = placement.first,
                cellY = placement.second,
                spanX = newSpanX.coerceIn(1, gridColumns),
                spanY = newSpanY.coerceIn(1, gridRows)
            )
        )
        true
    }

    /**
     * Resizes a widget directly to exact [targetCellX]/[targetCellY] and [newSpanX]/[newSpanY]
     * (used when dragging left, top, right, or bottom resize handles). Falls back to nearest
     * valid placement if the exact bounds collide near a boundary.
     */
    suspend fun resizeWidgetToBounds(
        itemId: Long,
        targetCellX: Int,
        targetCellY: Int,
        newSpanX: Int,
        newSpanY: Int,
        gridColumns: Int,
        gridRows: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllHomeItemsOnce()
        val target = allEntities.firstOrNull { it.id == itemId } ?: return@withContext false
        val allModels = allEntities.map { it.toDomain() }
        val clampedSpanX = newSpanX.coerceIn(1, gridColumns)
        val clampedSpanY = newSpanY.coerceIn(1, gridRows)
        val clampedX = targetCellX.coerceIn(0, (gridColumns - clampedSpanX).coerceAtLeast(0))
        val clampedY = targetCellY.coerceIn(0, (gridRows - clampedSpanY).coerceAtLeast(0))

        val exactFits = GridPlacementEngine.canPlaceItem(
            items = allModels,
            page = target.page,
            cellX = clampedX,
            cellY = clampedY,
            spanX = clampedSpanX,
            spanY = clampedSpanY,
            gridColumns = gridColumns,
            gridRows = gridRows,
            ignoreItemId = target.id
        )

        val finalPlacement = if (exactFits) {
            clampedX to clampedY
        } else {
            GridPlacementEngine.findBestPlacementForResize(
                items = allModels,
                item = target.toDomain(),
                targetSpanX = clampedSpanX,
                targetSpanY = clampedSpanY,
                gridColumns = gridColumns,
                gridRows = gridRows
            ) ?: return@withContext false
        }

        dao.updateHomeItem(
            target.copy(
                cellX = finalPlacement.first,
                cellY = finalPlacement.second,
                spanX = clampedSpanX,
                spanY = clampedSpanY
            )
        )
        true
    }

    suspend fun moveItemToPage(
        itemId: Long,
        targetPage: Int,
        gridColumns: Int,
        gridRows: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllHomeItemsOnce()
        val target = allEntities.firstOrNull { it.id == itemId } ?: return@withContext false
        val spot = GridPlacementEngine.findFirstAvailableSpot(
            items = allEntities.map { it.toDomain() },
            preferredPage = targetPage,
            totalPages = targetPage + 1,
            spanX = target.spanX,
            spanY = target.spanY,
            gridColumns = gridColumns,
            gridRows = gridRows,
            ignoreItemId = target.id
        ) ?: return@withContext false

        if (spot.first != targetPage) return@withContext false
        dao.updateHomeItem(
            target.copy(
                page = spot.first,
                cellX = spot.second,
                cellY = spot.third,
                isInDock = false
            )
        )
        true
    }

    suspend fun removeHomeItem(item: HomeItemModel) = withContext(Dispatchers.IO) {
        if (item.type == HomeItemType.WIDGET && item.appWidgetId != null) {
            widgetHostManager.deleteWidgetId(item.appWidgetId)
        }
        if (item.type == HomeItemType.FOLDER && item.folderId != null) {
            dao.deleteFolderItems(item.folderId)
            dao.deleteFolder(item.folderId)
        }
        dao.deleteHomeItemById(item.id)
    }

    suspend fun createFolderWithApps(
        title: String,
        apps: List<AppInfo>,
        preferredPage: Int,
        totalPages: Int,
        gridColumns: Int,
        gridRows: Int
    ): Long? = withContext(Dispatchers.IO) {
        if (apps.isEmpty()) return@withContext null
        val current = dao.getAllHomeItemsOnce().map { it.toDomain() }
        val spot = GridPlacementEngine.findFirstAvailableSpot(
            items = current,
            preferredPage = preferredPage,
            totalPages = totalPages,
            spanX = 1,
            spanY = 1,
            gridColumns = gridColumns,
            gridRows = gridRows
        ) ?: return@withContext null

        val folderId = dao.insertFolder(FolderEntity(title = title.ifBlank { "Folder" }))
        apps.forEachIndexed { idx, app ->
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    position = idx
                )
            )
        }
        dao.insertHomeItem(
            HomeItemEntity(
                page = spot.first,
                cellX = spot.second,
                cellY = spot.third,
                spanX = 1,
                spanY = 1,
                type = HomeItemType.FOLDER.name,
                label = title.ifBlank { "Folder" },
                folderId = folderId,
                isInDock = false
            )
        )
        folderId
    }

    suspend fun createSmartFolderForCategory(
        category: AppCategory,
        installedApps: List<AppInfo>,
        preferredPage: Int,
        totalPages: Int,
        gridColumns: Int,
        gridRows: Int
    ): Long? {
        val matching = installedApps.filter { !it.isHidden && it.categoryHint == category }.take(12)
        if (matching.isEmpty()) return null
        return createFolderWithApps(
            title = category.label,
            apps = matching,
            preferredPage = preferredPage,
            totalPages = totalPages,
            gridColumns = gridColumns,
            gridRows = gridRows
        )
    }

    suspend fun renameFolder(folderId: Long, newTitle: String) = withContext(Dispatchers.IO) {
        val sanitized = newTitle.trim().ifBlank { "Folder" }
        dao.renameFolder(folderId, sanitized)
        val homeItem = dao.getAllHomeItemsOnce().firstOrNull { it.folderId == folderId }
        if (homeItem != null) {
            dao.updateHomeItem(homeItem.copy(label = sanitized))
        }
    }

    suspend fun addAppToFolder(folderId: Long, app: AppInfo) = withContext(Dispatchers.IO) {
        val existing = dao.getFolderItemsOnce(folderId)
        if (existing.any { it.packageName == app.packageName && it.activityName == app.activityName }) return@withContext
        dao.insertFolderItem(
            FolderItemEntity(
                folderId = folderId,
                packageName = app.packageName,
                activityName = app.activityName,
                position = existing.size
            )
        )
    }

    suspend fun removeAppFromFolder(folderId: Long, app: AppInfo) = withContext(Dispatchers.IO) {
        dao.removeAppFromFolder(folderId, app.packageName, app.activityName)
        val remaining = dao.getFolderItemsOnce(folderId)
        if (remaining.isEmpty()) {
            dao.deleteFolder(folderId)
            dao.deleteHomeItemByFolderId(folderId)
        }
    }

    suspend fun getTrackedWidgetIds(): Set<Int> = withContext(Dispatchers.IO) {
        dao.getAllHomeItemsOnce().mapNotNull { it.appWidgetId }.toSet()
    }

    private fun HomeItemEntity.toDomain(): HomeItemModel = HomeItemModel(
        id = id,
        page = page,
        cellX = cellX,
        cellY = cellY,
        spanX = spanX,
        spanY = spanY,
        type = runCatching { HomeItemType.valueOf(type) }.getOrDefault(HomeItemType.APP),
        packageName = packageName,
        activityName = activityName,
        label = label,
        folderId = folderId,
        appWidgetId = appWidgetId,
        widgetProviderComponent = widgetProviderComponent,
        isInDock = isInDock,
        dockOrder = dockOrder
    )
}

sealed interface MoveOutcome {
    data object MOVED : MoveOutcome
    data class CREATED_FOLDER(val folderId: Long) : MoveOutcome
    data class ADDED_TO_FOLDER(val folderId: Long) : MoveOutcome
    data object BLOCKED : MoveOutcome
    data object FAILED : MoveOutcome
}

sealed interface DockPinOutcome {
    data class PINNED(val label: String) : DockPinOutcome
    data class SWAPPED(val pinnedLabel: String, val displacedLabel: String) : DockPinOutcome
    data object REORDERED : DockPinOutcome
    data object FAILED : DockPinOutcome
}
