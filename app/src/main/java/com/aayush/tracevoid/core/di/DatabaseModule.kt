package com.aayush.tracevoid.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import com.aayush.tracevoid.core.database.TraceVoidDatabase
import com.aayush.tracevoid.core.database.TrackerRuleSeederCallback
import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.database.dao.TrackerRuleDao
import com.aayush.tracevoid.core.database.preferences.UserPreferencesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides Room 3 database, DAOs, and Jetpack Preferences [DataStore] instances.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTraceVoidDatabase(
        @ApplicationContext context: Context,
        seederCallback: TrackerRuleSeederCallback,
    ): TraceVoidDatabase {
        return Room.databaseBuilder<TraceVoidDatabase>(
            context = context,
            name = TraceVoidDatabase.DATABASE_NAME,
        )
            .addCallback(seederCallback)
            .build()
    }

    @Provides
    fun provideConnectionLogDao(database: TraceVoidDatabase): ConnectionLogDao {
        return database.connectionLogDao()
    }

    @Provides
    fun provideTrackerRuleDao(database: TraceVoidDatabase): TrackerRuleDao {
        return database.trackerRuleDao()
    }

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = {
                context.preferencesDataStoreFile(UserPreferencesRepository.DATASTORE_NAME)
            },
        )
    }
}
