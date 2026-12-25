package de.mohit.locmock.data.simulations.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.simulations.datasources.local.SimulationDao
import de.mohit.locmock.data.simulations.datasources.local.SimulationDatabase
import javax.inject.Singleton

/** Provides the Room database of the saved simulations and its DAO. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object SimulationDatabaseModule {

    /** Provides the single database instance of the process. */
    @Provides
    @Singleton
    fun provideSimulationDatabase(@ApplicationContext context: Context): SimulationDatabase =
        Room.databaseBuilder(context, SimulationDatabase::class.java, SimulationDatabase.NAME).build()

    /** Provides the DAO of [database]. */
    @Provides
    fun provideSimulationDao(database: SimulationDatabase): SimulationDao = database.simulationDao()
}
