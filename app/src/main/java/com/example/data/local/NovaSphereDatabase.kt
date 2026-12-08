package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        HomeItemEntity::class,
        FolderEntity::class,
        FolderItemEntity::class,
        AppMetaEntity::class,
        SearchQueryHistoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NovaSphereDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao
}
