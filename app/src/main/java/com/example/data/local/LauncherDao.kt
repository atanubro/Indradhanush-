package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    // Home & Dock Items
    @Query("SELECT * FROM home_items ORDER BY isInDock ASC, page ASC, cellY ASC, cellX ASC, dockOrder ASC")
    fun observeAllHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items ORDER BY isInDock ASC, page ASC, cellY ASC, cellX ASC, dockOrder ASC")
    suspend fun getAllHomeItemsOnce(): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE id = :id LIMIT 1")
    suspend fun getHomeItemById(id: Long): HomeItemEntity?

    @Query("SELECT * FROM home_items WHERE appWidgetId = :widgetId LIMIT 1")
    suspend fun getHomeItemByWidgetId(widgetId: Int): HomeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItem(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItems(items: List<HomeItemEntity>)

    @Update
    suspend fun updateHomeItem(item: HomeItemEntity)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteHomeItemById(id: Long)

    @Query("DELETE FROM home_items WHERE folderId = :folderId")
    suspend fun deleteHomeItemByFolderId(folderId: Long)

    @Query("DELETE FROM home_items WHERE packageName = :packageName")
    suspend fun deleteHomeItemsByPackage(packageName: String)

    @Query("DELETE FROM home_items")
    suspend fun clearAllHomeItems()

    // Folders
    @Query("SELECT * FROM folders ORDER BY id ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY id ASC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("UPDATE folders SET title = :title WHERE id = :folderId")
    suspend fun renameFolder(folderId: Long, title: String)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    // Folder Items
    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, position ASC")
    fun observeAllFolderItems(): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, position ASC")
    suspend fun getAllFolderItemsOnce(): List<FolderItemEntity>

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY position ASC")
    suspend fun getFolderItemsOnce(folderId: Long): List<FolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItem(item: FolderItemEntity): Long

    @Query("DELETE FROM folder_items WHERE folderId = :folderId AND packageName = :packageName AND activityName = :activityName")
    suspend fun removeAppFromFolder(folderId: Long, packageName: String, activityName: String)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId")
    suspend fun deleteFolderItems(folderId: Long)

    @Query("DELETE FROM folder_items WHERE packageName = :packageName")
    suspend fun deleteFolderItemsByPackage(packageName: String)

    @Query("DELETE FROM folder_items")
    suspend fun clearAllFolderItems()

    // App Metadata (Usage & Hidden state)
    @Query("SELECT * FROM app_meta")
    fun observeAppMeta(): Flow<List<AppMetaEntity>>

    @Query("SELECT * FROM app_meta")
    suspend fun getAllAppMetaOnce(): List<AppMetaEntity>

    @Query("SELECT * FROM app_meta WHERE componentKey = :componentKey LIMIT 1")
    suspend fun getAppMeta(componentKey: String): AppMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppMeta(meta: AppMetaEntity)

    @Query("DELETE FROM app_meta")
    suspend fun clearAllAppMeta()

    // Search Query History (for Trending & Recent Searches)
    @Query("SELECT * FROM search_query_history ORDER BY searchCount DESC, lastSearchedAt DESC")
    fun observeSearchQueryHistory(): Flow<List<SearchQueryHistoryEntity>>

    @Query("SELECT * FROM search_query_history WHERE normalizedQuery = :normalizedQuery LIMIT 1")
    suspend fun getSearchQueryHistory(normalizedQuery: String): SearchQueryHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchQueryHistory(entry: SearchQueryHistoryEntity)

    @Query("DELETE FROM search_query_history WHERE normalizedQuery = :normalizedQuery")
    suspend fun deleteSearchQueryHistory(normalizedQuery: String)

    @Query("DELETE FROM search_query_history")
    suspend fun clearSearchQueryHistory()
}
