package dev.builderapp

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import kotlinx.coroutines.flow.Flow

val Context.preferences by preferencesDataStore("preferences")

@Entity
data class Project(@PrimaryKey val id: String, val name: String, val updated: Long)

@Entity
data class Run(@PrimaryKey val id: String, val time: Long, val elapsed: Long,
               val log: String, val artifact: Boolean)

@Dao
interface Library {
    @Query("SELECT * FROM Project ORDER BY updated DESC") fun projects(): Flow<List<Project>>
    @Query("SELECT * FROM Run ORDER BY time DESC") fun history(): Flow<List<Run>>
    @Upsert suspend fun save(project: Project)
    @Insert suspend fun record(run: Run)
    @Delete suspend fun delete(project: Project)
    @Delete suspend fun delete(run: Run)
}

@Database(entities = [Project::class, Run::class], version = 1, exportSchema = false)
abstract class LocalData : RoomDatabase() {
    abstract fun library(): Library
}
