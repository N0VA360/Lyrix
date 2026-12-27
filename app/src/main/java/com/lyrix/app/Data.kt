package com.lyrix.app

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String, val artist: String, val album: String,
    val audioUri: String, val durationMs: Long
)

@Entity(
    foreignKeys = [ForeignKey(entity = Project::class, parentColumns = ["id"],
        childColumns = ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId")]
)
data class Line(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long, val position: Int, val text: String,
    val startMs: Long? = null // null = sin marcar; nunca se inventan tiempos
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM Project ORDER BY id DESC") fun all(): Flow<List<Project>>
    @Query("SELECT * FROM Project WHERE id = :id") suspend fun get(id: Long): Project?
    @Query("SELECT * FROM Line WHERE projectId = :id ORDER BY position") suspend fun lines(id: Long): List<Line>
    @Insert suspend fun insert(p: Project): Long
    @Insert suspend fun insertLines(lines: List<Line>)
    @Query("DELETE FROM Line WHERE projectId = :id") suspend fun clearLines(id: Long)
    @Delete suspend fun delete(p: Project)
    @Transaction suspend fun replaceLines(id: Long, lines: List<Line>) {
        clearLines(id)
        insertLines(lines.mapIndexed { i, l -> l.copy(id = 0, projectId = id, position = i) })
    }
}

@Database(entities = [Project::class, Line::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): ProjectDao
    companion object {
        @Volatile private var instance: AppDb? = null
        fun get(c: Context) = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "lyrix.db")
                .build().also { instance = it }
        }
    }
}
