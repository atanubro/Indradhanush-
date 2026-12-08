package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.HomeItemType

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val page: Int = 0,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val type: String = HomeItemType.APP.name,
    val packageName: String? = null,
    val activityName: String? = null,
    val label: String = "",
    val folderId: Long? = null,
    val appWidgetId: Int? = null,
    val widgetProviderComponent: String? = null,
    val isInDock: Boolean = false,
    val dockOrder: Int = 0
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String
)

@Entity(tableName = "folder_items")
data class FolderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val folderId: Long,
    val packageName: String,
    val activityName: String,
    val position: Int = 0
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val componentKey: String,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)

@Entity(tableName = "search_query_history")
data class SearchQueryHistoryEntity(
    @PrimaryKey val normalizedQuery: String,
    val displayQuery: String,
    val matchedComponentKey: String? = null,
    val searchCount: Int = 1,
    val lastSearchedAt: Long = System.currentTimeMillis()
)
