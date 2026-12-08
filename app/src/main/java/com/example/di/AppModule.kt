package com.example.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.LauncherDao
import com.example.data.local.NovaSphereDatabase
import com.example.data.remote.OpenWeatherApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `search_query_history` (
                    `normalizedQuery` TEXT NOT NULL,
                    `displayQuery` TEXT NOT NULL,
                    `matchedComponentKey` TEXT,
                    `searchCount` INTEGER NOT NULL,
                    `lastSearchedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`normalizedQuery`)
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideNovaSphereDatabase(
        @ApplicationContext context: Context
    ): NovaSphereDatabase {
        return Room.databaseBuilder(
            context,
            NovaSphereDatabase::class.java,
            "novasphere_launcher.db"
        )
            .addMigrations(MIGRATION_2_3)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    @Singleton
    fun provideLauncherDao(database: NovaSphereDatabase): LauncherDao {
        return database.launcherDao()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    @Provides
    @Singleton
    fun provideOpenWeatherApiService(
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): OpenWeatherApiService {
        return Retrofit.Builder()
            .baseUrl(OpenWeatherApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenWeatherApiService::class.java)
    }
}
