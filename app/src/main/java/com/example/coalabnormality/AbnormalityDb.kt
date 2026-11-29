package com.example.coalabnormality

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "abnormalities")
data class Abnormality(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mill: String,
    val area: String,
    val title: String,
    val observation: String,
    val action: String,
    val status: String = "Open",
    val mediaUri: String = "",
    val mediaType: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val shift: String
)

@Dao
interface AbnormalityDao {
    @Insert suspend fun insert(item: Abnormality)
    @Query("SELECT * FROM abnormalities ORDER BY createdAt DESC") fun all(): Flow<List<Abnormality>>
    @Query("SELECT * FROM abnormalities WHERE mill = :mill ORDER BY createdAt DESC") fun byMill(mill: String): Flow<List<Abnormality>>
    @Query("UPDATE abnormalities SET status = :status WHERE id = :id") suspend fun updateStatus(id: Long, status: String)
}

@Database(entities = [Abnormality::class], version = 1, exportSchema = false)
abstract class AbnormalityDb : RoomDatabase() {
    abstract fun dao(): AbnormalityDao
    companion object {
        @Volatile private var INSTANCE: AbnormalityDb? = null
        fun get(context: Context) = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AbnormalityDb::class.java, "coal-mill-abnormalities.db").build().also { INSTANCE = it }
        }
    }
}
