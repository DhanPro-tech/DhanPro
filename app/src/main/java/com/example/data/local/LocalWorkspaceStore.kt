package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_workspace_records")
data class LocalWorkspaceRecord(
    @PrimaryKey val compositeKey: String,
    val userId: String,
    val collection: String,
    val docId: String,
    val payloadJson: String,
    val updatedAtMillis: Long
)

@Dao
interface LocalWorkspaceDao {
    @Query("SELECT * FROM local_workspace_records WHERE userId = :userId AND collection = :collection ORDER BY updatedAtMillis DESC")
    fun observeCollection(userId: String, collection: String): Flow<List<LocalWorkspaceRecord>>

    @Query("SELECT * FROM local_workspace_records WHERE userId = :userId AND collection = :collection")
    suspend fun getCollectionOnce(userId: String, collection: String): List<LocalWorkspaceRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LocalWorkspaceRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<LocalWorkspaceRecord>)

    @Query("DELETE FROM local_workspace_records WHERE userId = :userId AND collection = :collection AND docId = :docId")
    suspend fun deleteRecord(userId: String, collection: String, docId: String)

    @Query("DELETE FROM local_workspace_records WHERE userId = :userId AND collection = :collection")
    suspend fun clearCollection(userId: String, collection: String)
}

@Database(entities = [LocalWorkspaceRecord::class], version = 1, exportSchema = false)
abstract class DhanProLocalDatabase : RoomDatabase() {
    abstract fun workspaceDao(): LocalWorkspaceDao

    companion object {
        @Volatile
        private var INSTANCE: DhanProLocalDatabase? = null

        fun getInstance(context: Context): DhanProLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DhanProLocalDatabase::class.java,
                    "dhanpro_offline_workspace.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
