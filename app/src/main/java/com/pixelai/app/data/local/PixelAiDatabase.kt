package com.pixelai.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val originalPath: String,
    val thumbnailPath: String,
    val currentAiPath: String?,
    val lastFilter: String,
    val editCount: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "edit_history")
data class EditHistoryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val label: String,
    val snapshotJson: String,
    val timestampMillis: Long
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMillis DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryStep(step: EditHistoryEntity)

    @Query("SELECT * FROM edit_history WHERE projectId = :projectId ORDER BY timestampMillis ASC")
    suspend fun getHistoryForProject(projectId: String): List<EditHistoryEntity>

    @Query("DELETE FROM edit_history WHERE projectId = :projectId")
    suspend fun deleteHistoryForProject(projectId: String)
}

@Database(
    entities = [ProjectEntity::class, EditHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PixelAiDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
