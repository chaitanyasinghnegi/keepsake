package com.keepsake.app.di

import android.content.Context
import androidx.room.Room
import com.keepsake.app.data.db.KeepsakeDatabase
import com.keepsake.app.data.db.dao.EntryDao
import com.keepsake.app.data.db.dao.EventDao
import com.keepsake.app.data.db.dao.HabitDao
import com.keepsake.app.data.db.dao.PersonDao
import com.keepsake.app.data.db.dao.PomodoroDao
import com.keepsake.app.data.db.dao.SearchDao
import com.keepsake.app.data.db.dao.SettingDao
import com.keepsake.app.data.db.dao.TagDao
import com.keepsake.app.domain.Clock
import com.keepsake.app.domain.SystemClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideClock(): Clock = SystemClock()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KeepsakeDatabase {
        return Room.databaseBuilder(
            context,
            KeepsakeDatabase::class.java,
            KeepsakeDatabase.DATABASE_NAME
        )
            .addMigrations(KeepsakeDatabase.MIGRATION_1_2, KeepsakeDatabase.MIGRATION_2_3)
            .addCallback(KeepsakeDatabase.callback())
            .build()
    }

    @Provides
    fun provideEntryDao(database: KeepsakeDatabase): EntryDao = database.entryDao()

    @Provides
    fun provideEventDao(database: KeepsakeDatabase): EventDao = database.eventDao()

    @Provides
    fun provideTagDao(database: KeepsakeDatabase): TagDao = database.tagDao()

    @Provides
    fun providePersonDao(database: KeepsakeDatabase): PersonDao = database.personDao()

    @Provides
    fun provideSettingDao(database: KeepsakeDatabase): SettingDao = database.settingDao()

    @Provides
    fun provideSearchDao(database: KeepsakeDatabase): SearchDao = database.searchDao()

    @Provides
    fun provideHabitDao(database: KeepsakeDatabase): HabitDao = database.habitDao()

    @Provides
    fun providePomodoroDao(database: KeepsakeDatabase): PomodoroDao = database.pomodoroDao()
}
