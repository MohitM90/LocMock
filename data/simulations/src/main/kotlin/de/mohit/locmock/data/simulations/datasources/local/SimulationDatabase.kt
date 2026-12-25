package de.mohit.locmock.data.simulations.datasources.local

import androidx.room.Database
import androidx.room.RoomDatabase

/** The Room database holding the saved simulations. */
@Database(
    entities = [SimulationEntity::class, WaypointEntity::class],
    version = 1,
    exportSchema = true,
)
internal abstract class SimulationDatabase : RoomDatabase() {

    /** Returns the DAO for simulations and their waypoints. */
    abstract fun simulationDao(): SimulationDao

    companion object {
        /** The file name of the database. */
        const val NAME = "simulations.db"
    }
}
